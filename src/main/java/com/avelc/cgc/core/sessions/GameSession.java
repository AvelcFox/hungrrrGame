package com.avelc.cgc.core.sessions;

import com.avelc.cgc.core.api.GameMode;
import com.avelc.cgc.core.api.GamePhase;
import com.avelc.cgc.core.configuration.ConfigNode;
import com.avelc.cgc.core.events.EventBus;
import com.avelc.cgc.core.events.standard.*;
import com.avelc.cgc.core.lifecycle.SessionLifecycle;
import com.avelc.cgc.core.lifecycle.SessionState;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.players.PlayerManager;
import com.avelc.cgc.core.scheduler.TaskScheduler;
import com.avelc.cgc.core.state.GameState;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.core.teams.TeamManager;
import com.avelc.cgc.shared.contracts.Cleanable;
import com.avelc.cgc.shared.contracts.Identifiable;
import com.avelc.cgc.shared.contracts.Tickable;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GameSession implements Identifiable<String>, Tickable, Cleanable {
    private final String id;
    private final String gameModeId;
    private final GameMode gameMode;
    private final SessionLifecycle lifecycle;
    private final EventBus sessionEventBus;
    private final EventBus globalEventBus;
    private final PlayerManager playerManager;
    private final TeamManager teamManager;
    private final GameState gameState;
    private final TaskScheduler scheduler;
    private final ConfigNode config;

    private final List<GamePhase> phases = new ArrayList<>();
    private int currentPhaseIndex = -1;
    private int phaseTicksRemaining = 0;

    private final long createdAt;
    private volatile long startedAt = 0;
    private volatile long endedAt = 0;

    public GameSession(String id, String gameModeId, GameMode gameMode,
                       EventBus globalEventBus, TaskScheduler scheduler, ConfigNode config) {
        this.id = Preconditions.checkNotNull(id, "id cannot be null");
        this.gameModeId = Preconditions.checkNotNull(gameModeId, "gameModeId cannot be null");
        this.gameMode = Preconditions.checkNotNull(gameMode, "gameMode cannot be null");
        this.globalEventBus = globalEventBus;
        this.scheduler = Preconditions.checkNotNull(scheduler, "scheduler cannot be null");
        this.config = config != null ? config : new ConfigNode();

        this.lifecycle = new SessionLifecycle();
        this.sessionEventBus = new EventBus();
        this.playerManager = new PlayerManager();
        this.teamManager = new TeamManager();
        this.gameState = new GameState(id);
        this.createdAt = System.currentTimeMillis();

        // Forward local session events to global bus
        this.sessionEventBus.subscribeAll(event -> {
            if (this.globalEventBus != null) {
                this.globalEventBus.dispatch(event);
            }
        });
    }

    @Override
    public String getId() {
        return id;
    }

    public String getGameModeId() {
        return gameModeId;
    }

    public GameMode getGameMode() {
        return gameMode;
    }

    public SessionLifecycle getLifecycle() {
        return lifecycle;
    }

    public SessionState getState() {
        return lifecycle.getState();
    }

    public EventBus getEventBus() {
        return sessionEventBus;
    }

    public PlayerManager getPlayerManager() {
        return playerManager;
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }

    public GameState getGameState() {
        return gameState;
    }

    public TaskScheduler getScheduler() {
        return scheduler;
    }

    public ConfigNode getConfig() {
        return config;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getStartedAt() {
        return startedAt;
    }

    public long getEndedAt() {
        return endedAt;
    }

    public List<GamePhase> getPhases() {
        return Collections.unmodifiableList(phases);
    }

    public void addPhase(GamePhase phase) {
        Preconditions.checkNotNull(phase, "phase cannot be null");
        phases.add(phase);
    }

    public void clearPhases() {
        phases.clear();
        currentPhaseIndex = -1;
        phaseTicksRemaining = 0;
    }

    public GamePhase getCurrentPhase() {
        if (currentPhaseIndex >= 0 && currentPhaseIndex < phases.size()) {
            return phases.get(currentPhaseIndex);
        }
        return null;
    }

    public int getCurrentPhaseIndex() {
        return currentPhaseIndex;
    }

    public int getPhaseTicksRemaining() {
        return phaseTicksRemaining;
    }

    public void initialize() {
        lifecycle.transitionTo(SessionState.INITIALIZING);
        gameMode.onSessionCreated(this);
        sessionEventBus.dispatch(new MatchCreatedEvent(id, gameModeId));
        lifecycle.transitionTo(SessionState.WAITING);
    }

    public void start() {
        MatchStartingEvent startingEvent = new MatchStartingEvent(id, 0);
        sessionEventBus.dispatch(startingEvent);
        if (startingEvent.isCancelled()) {
            return;
        }

        lifecycle.transitionTo(SessionState.STARTING);
        this.startedAt = System.currentTimeMillis();
        gameMode.onPrepare(this);

        if (!phases.isEmpty()) {
            currentPhaseIndex = 0;
            initPhase(phases.get(0));
        }

        lifecycle.transitionTo(SessionState.RUNNING);
        sessionEventBus.dispatch(new MatchStartedEvent(id));
        gameMode.onStart(this);
    }

    private void initPhase(GamePhase phase) {
        phaseTicksRemaining = phase.getDurationTicks();
        String oldName = currentPhaseIndex > 0 ? phases.get(currentPhaseIndex - 1).getName() : null;
        sessionEventBus.dispatch(new GamePhaseChangedEvent(id, oldName, phase.getName(), currentPhaseIndex, phases.size()));
        phase.onStart(this);
    }

    public void nextPhase() {
        if (currentPhaseIndex >= 0 && currentPhaseIndex < phases.size()) {
            phases.get(currentPhaseIndex).onEnd(this);
        }
        currentPhaseIndex++;
        if (currentPhaseIndex < phases.size()) {
            initPhase(phases.get(currentPhaseIndex));
        }
    }

    public void pause(String reason) {
        lifecycle.transitionTo(SessionState.PAUSED);
        sessionEventBus.dispatch(new MatchPausedEvent(id, reason));
    }

    public void resume() {
        lifecycle.transitionTo(SessionState.RUNNING);
        sessionEventBus.dispatch(new MatchResumedEvent(id));
    }

    public void end(String winnerId, String reason) {
        if (lifecycle.getState().isTerminal()) return;

        lifecycle.transitionTo(SessionState.ENDING);
        this.endedAt = System.currentTimeMillis();

        if (currentPhaseIndex >= 0 && currentPhaseIndex < phases.size()) {
            phases.get(currentPhaseIndex).onEnd(this);
        }

        gameMode.onStop(this);
        sessionEventBus.dispatch(new MatchEndedEvent(id, winnerId, reason));

        scheduler.cancelSessionTasks(id);
        lifecycle.transitionTo(SessionState.FINISHED);
    }

    public void fail(String reason) {
        if (lifecycle.getState().isTerminal()) return;
        this.endedAt = System.currentTimeMillis();
        try {
            gameMode.onStop(this);
        } catch (Exception ignored) {}
        scheduler.cancelSessionTasks(id);
        lifecycle.transitionTo(SessionState.FAILED);
    }

    @Override
    public void tick() {
        if (lifecycle.getState() != SessionState.RUNNING) {
            return;
        }

        // 1. Tick current game phase
        if (currentPhaseIndex >= 0 && currentPhaseIndex < phases.size()) {
            GamePhase phase = phases.get(currentPhaseIndex);
            phase.onTick(this, phaseTicksRemaining);

            if (!phase.isIndefinite()) {
                phaseTicksRemaining--;
                if (phaseTicksRemaining <= 0) {
                    nextPhase();
                }
            }
        }

        // 2. Tick game mode logic
        gameMode.onTick(this);
    }

    @Override
    public void cleanup() {
        scheduler.cancelSessionTasks(id);
        clearPhases();
        playerManager.clear();
        teamManager.clear();
        gameState.clear();
        sessionEventBus.clear();
    }
}
