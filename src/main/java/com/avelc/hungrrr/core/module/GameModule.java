package com.avelc.hungrrr.core.module;

import com.avelc.hungrrr.core.game.Game;
import com.avelc.hungrrr.core.phase.GamePhase;
import net.minecraft.server.MinecraftServer;

public interface GameModule {
    String getId();

    String getName();

    boolean isEnabled();

    void setEnabled(boolean enabled);

    default void onServerStart(MinecraftServer server) {}

    default void onServerStop(MinecraftServer server) {}

    default void onGameStart(Game game) {}

    default void onGamePhaseChange(Game game, GamePhase newPhase) {}

    default void onGameStop(Game game) {}

    default void onTick(MinecraftServer server) {}
}
