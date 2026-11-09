package com.avelc.mcfeast.core.game;

import com.avelc.mcfeast.core.module.ModuleManager;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

import java.util.*;

public class GameManager {
    private static GameManager instance;
    private final ModuleManager moduleManager;
    private final Map<String, Game> games = new LinkedHashMap<>();
    private Game activeGame;

    public GameManager(ModuleManager moduleManager) {
        this.moduleManager = moduleManager;
        instance = this;
    }

    public static GameManager getInstance() {
        return instance;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public void registerGame(Game game) {
        games.put(game.getId().toLowerCase(Locale.ROOT), game);
        if (activeGame == null) {
            activeGame = game;
        }
    }

    public Game getGame(String id) {
        return games.get(id.toLowerCase(Locale.ROOT));
    }

    public Game getActiveGame() {
        return activeGame;
    }

    public void setActiveGame(Game game) {
        this.activeGame = game;
    }

    public void tick(MinecraftServer server) {
        if (activeGame != null && activeGame.isRunning()) {
            activeGame.tick();
        }
        moduleManager.onTick(server);
    }

    public boolean handlePlayerAttack(ServerPlayerEntity attacker, ServerPlayerEntity victim) {
        if (activeGame != null && activeGame.isRunning()) {
            return activeGame.onPlayerDamage(attacker, victim);
        }
        return false;
    }

    public void handlePlayerDeath(ServerPlayerEntity player) {
        if (activeGame != null && activeGame.isRunning()) {
            activeGame.onPlayerDeath(player);
        }
    }

    public void handlePlayerJoin(ServerPlayerEntity player) {
        if (activeGame != null) {
            activeGame.onPlayerJoin(player);
        }
    }

    public void handlePlayerDisconnect(ServerPlayerEntity player) {
        if (activeGame != null) {
            activeGame.onPlayerDisconnect(player);
        }
    }

    public boolean handlePlayerUseItem(ServerPlayerEntity player, ItemStack stack, Hand hand) {
        if (activeGame != null && activeGame.isRunning()) {
            return activeGame.onPlayerUseItem(player, stack, hand);
        }
        return false;
    }

    public boolean handlePlayerPortal(ServerPlayerEntity player) {
        if (activeGame != null && activeGame.isRunning()) {
            return activeGame.onPlayerPortal(player);
        }
        return false;
    }
}
