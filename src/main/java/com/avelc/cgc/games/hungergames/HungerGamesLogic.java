package com.avelc.cgc.games.hungergames;

import com.avelc.cgc.core.api.GameMode;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.core.teams.TeamState;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.games.hungergames.events.HGVictoryEvent;
import com.avelc.cgc.games.hungergames.mechanics.BorderMechanic;
import com.avelc.cgc.games.hungergames.mechanics.CompassMechanic;
import com.avelc.cgc.games.hungergames.mechanics.LeaderMechanic;
import com.avelc.cgc.games.hungergames.phases.*;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.List;
import java.util.stream.Collectors;

public class HungerGamesLogic implements GameMode {
    private final HGConfig config;
    private GameSession session;
    private LeaderMechanic leaderMechanic;
    private CompassMechanic compassMechanic;
    private BorderMechanic borderMechanic;
    private boolean matchEnded = false;

    public HungerGamesLogic(HGConfig config) {
        this.config = config != null ? config : new HGConfig();
    }

    public HGConfig getConfig() {
        return config;
    }

    public LeaderMechanic getLeaderMechanic() {
        return leaderMechanic;
    }

    public CompassMechanic getCompassMechanic() {
        return compassMechanic;
    }

    public BorderMechanic getBorderMechanic() {
        return borderMechanic;
    }

    @Override
    public void onSessionCreated(GameSession session) {
        this.session = Preconditions.checkNotNull(session, "session cannot be null");
        this.leaderMechanic = new LeaderMechanic(session, config);
        this.compassMechanic = new CompassMechanic(session, config);
        this.borderMechanic = new BorderMechanic(config);
    }

    @Override
    public void onPrepare(GameSession session) {
        session.clearPhases();
        matchEnded = false;

        session.addPhase(new HGCountdownPhase(config));
        session.addPhase(new HGGracePhase(config));
        session.addPhase(new HGPvPPhase(config));
        session.addPhase(new HGNetherOpenPhase(config));
        session.addPhase(new HGPreSuddenDeathPhase(config));
        session.addPhase(new HGSuddenDeathPhase(config));
    }

    @Override
    public void onStart(GameSession session) {
        for (GameParticipant p : session.getPlayerManager().getAllParticipants()) {
            p.setState(ParticipantState.ALIVE);
        }
    }

    @Override
    public void onTick(GameSession session) {
        if (matchEnded) return;

        leaderMechanic.tick();

        // Check victory / draw condition
        checkWinCondition();
    }

    public synchronized void checkWinCondition() {
        if (matchEnded || session == null) return;

        // Collect teams that have at least one ALIVE or RESPAWNING member
        List<GameTeam> survivingTeams = session.getTeamManager().getAllTeams().stream()
                .filter(team -> {
                    if (team.getState() == TeamState.ELIMINATED) return false;
                    for (var memberId : team.getMembers()) {
                        var pOpt = session.getPlayerManager().getParticipant(memberId);
                        if (pOpt.isPresent()) {
                            var state = pOpt.get().getState();
                            if (state == ParticipantState.ALIVE || state == ParticipantState.RESPAWNING) {
                                return true;
                            }
                        }
                    }
                    return false;
                })
                .collect(Collectors.toList());

        // We only decide winner if match was actually populated (total registered teams >= 2)
        if (session.getTeamManager().getAllTeams().size() >= 2) {
            if (survivingTeams.size() == 1) {
                GameTeam winner = survivingTeams.get(0);
                triggerVictory(winner);
            } else if (survivingTeams.isEmpty()) {
                triggerDraw();
            }
        }
    }

    private void triggerVictory(GameTeam winningTeam) {
        matchEnded = true;
        session.getEventBus().dispatch(new HGVictoryEvent(session.getId(), winningTeam.getId(), winningTeam.getName(), false));
        session.end(winningTeam.getId(), "Victory of team " + winningTeam.getName());
    }

    private void triggerDraw() {
        matchEnded = true;
        session.getEventBus().dispatch(new HGVictoryEvent(session.getId(), null, "Draw", true));
        session.end(null, "Draw - all teams eliminated");
    }

    @Override
    public void onStop(GameSession session) {
        matchEnded = true;
        if (leaderMechanic != null) {
            leaderMechanic.cancelAllPendingRespawns();
        }
        if (borderMechanic != null) {
            borderMechanic.reset();
        }
    }

    @Override
    public void onPlayerJoin(GameSession session, GameParticipant player) {
        // Player joins match
    }

    @Override
    public void onPlayerLeave(GameSession session, GameParticipant player) {
        // Player disconnects
        if (player.getState() == ParticipantState.ALIVE) {
            leaderMechanic.handlePlayerDeath(player);
            checkWinCondition();
        }
    }

    @Override
    public void onPlayerDeath(GameSession session, GameParticipant victim, GameParticipant killer) {
        if (killer != null) {
            killer.getStats().incrementKills();
        }
        if (victim != null) {
            victim.getStats().incrementDeaths();
            leaderMechanic.handlePlayerDeath(victim);
            checkWinCondition();
        }
    }
}
