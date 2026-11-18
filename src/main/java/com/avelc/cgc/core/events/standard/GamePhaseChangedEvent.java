package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

public class GamePhaseChangedEvent extends GameEvent {
    private final String oldPhase;
    private final String newPhase;
    private final int phaseIndex;
    private final int totalPhases;

    public GamePhaseChangedEvent(String sessionId, String oldPhase, String newPhase, int phaseIndex, int totalPhases) {
        super(sessionId);
        this.oldPhase = oldPhase;
        this.newPhase = newPhase;
        this.phaseIndex = phaseIndex;
        this.totalPhases = totalPhases;
    }

    public String getOldPhase() {
        return oldPhase;
    }

    public String getNewPhase() {
        return newPhase;
    }

    public int getPhaseIndex() {
        return phaseIndex;
    }

    public int getTotalPhases() {
        return totalPhases;
    }
}
