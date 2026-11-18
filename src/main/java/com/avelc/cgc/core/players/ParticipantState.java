package com.avelc.cgc.core.players;

public enum ParticipantState {
    WAITING,
    ALIVE,
    DEAD,
    RESPAWNING,
    SPECTATING,
    ELIMINATED,
    DISCONNECTED;

    public boolean isAliveOrRespawning() {
        return this == ALIVE || this == RESPAWNING;
    }

    public boolean isPermanentlyOut() {
        return this == ELIMINATED;
    }
}
