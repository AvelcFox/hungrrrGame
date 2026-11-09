package com.avelc.mcfeast.core.game;

import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public interface Game {
    String getId();

    String getDisplayName();

    GameState getState();

    MinecraftServer getServer();

    void start();

    void stop();

    void tick();

    boolean isRunning();

    boolean isPvpEnabled();

    boolean isNetherAllowed();

    boolean isRespawnAllowed();

    boolean onPlayerDamage(ServerPlayerEntity attacker, ServerPlayerEntity victim);

    void onPlayerDeath(ServerPlayerEntity player);

    void onPlayerDisconnect(ServerPlayerEntity player);

    void onPlayerJoin(ServerPlayerEntity player);

    boolean onPlayerUseItem(ServerPlayerEntity player, ItemStack stack, Hand hand);

    boolean onPlayerPortal(ServerPlayerEntity player);
}
