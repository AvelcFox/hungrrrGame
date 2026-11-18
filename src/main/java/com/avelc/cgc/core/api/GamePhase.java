package com.avelc.cgc.core.api;

public interface GamePhase {
    String getName();
    int getDurationTicks();
    boolean isIndefinite();

    default void onStart(com.avelc.cgc.core.sessions.GameSession session) {}
    default void onTick(com.avelc.cgc.core.sessions.GameSession session, int ticksRemaining) {}
    default void onEnd(com.avelc.cgc.core.sessions.GameSession session) {}
}
