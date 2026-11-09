package com.avelc.hungrrr.core.phase;

import com.avelc.hungrrr.core.game.Game;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class PhaseManager {
    private final Game game;
    private final List<GamePhase> phases = new ArrayList<>();
    private int currentPhaseIndex = -1;
    private int ticksRemainingInPhase = 0;
    private Consumer<GamePhase> onPhaseChangeListener;
    private Runnable onAllPhasesCompleted;

    public PhaseManager(Game game) {
        this.game = game;
    }

    public void addPhase(GamePhase phase) {
        phases.add(phase);
    }

    public void clearPhases() {
        phases.clear();
        currentPhaseIndex = -1;
        ticksRemainingInPhase = 0;
    }

    public void setOnPhaseChangeListener(Consumer<GamePhase> listener) {
        this.onPhaseChangeListener = listener;
    }

    public void setOnAllPhasesCompleted(Runnable runnable) {
        this.onAllPhasesCompleted = runnable;
    }

    public void start() {
        if (phases.isEmpty()) {
            return;
        }
        currentPhaseIndex = 0;
        initCurrentPhase();
    }

    private void initCurrentPhase() {
        if (currentPhaseIndex >= 0 && currentPhaseIndex < phases.size()) {
            GamePhase phase = phases.get(currentPhaseIndex);
            ticksRemainingInPhase = phase.getDurationTicks();
            phase.onStart(game);
            if (onPhaseChangeListener != null) {
                onPhaseChangeListener.accept(phase);
            }
        }
    }

    public void tick() {
        if (currentPhaseIndex < 0 || currentPhaseIndex >= phases.size()) {
            return;
        }

        GamePhase currentPhase = phases.get(currentPhaseIndex);
        currentPhase.onTick(game, ticksRemainingInPhase);

        if (!currentPhase.isIndefinite()) {
            ticksRemainingInPhase--;
            if (ticksRemainingInPhase <= 0) {
                advanceToNextPhase();
            }
        }
    }

    public void advanceToNextPhase() {
        if (currentPhaseIndex >= 0 && currentPhaseIndex < phases.size()) {
            phases.get(currentPhaseIndex).onEnd(game);
        }

        currentPhaseIndex++;
        if (currentPhaseIndex < phases.size()) {
            initCurrentPhase();
        } else {
            if (onAllPhasesCompleted != null) {
                onAllPhasesCompleted.run();
            }
        }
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

    public int getTotalPhases() {
        return phases.size();
    }

    public int getTicksRemainingInPhase() {
        return ticksRemainingInPhase;
    }
}
