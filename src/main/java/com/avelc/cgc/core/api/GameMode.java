package com.avelc.cgc.core.api;

import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.sessions.GameSession;

public interface GameMode {
    void onSessionCreated(GameSession session);
    void onPrepare(GameSession session);
    void onStart(GameSession session);
    void onTick(GameSession session);
    void onStop(GameSession session);

    default void onPlayerJoin(GameSession session, GameParticipant player) {}
    default void onPlayerLeave(GameSession session, GameParticipant player) {}
    default void onPlayerDeath(GameSession session, GameParticipant victim, GameParticipant killer) {}
    default void onPlayerRespawn(GameSession session, GameParticipant player) {}
}
