package com.avelc.hungrrr.modules.replay;

import com.avelc.hungrrr.core.game.Game;
import com.avelc.hungrrr.core.module.GameModule;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ServerReplayModule implements GameModule {
    private static final Logger LOGGER = LoggerFactory.getLogger("Hungrrr-ServerReplay");
    private boolean enabled = true;
    private boolean modPresent = false;
    private MinecraftServer server;

    @Override
    public String getId() {
        return "server_replay";
    }

    @Override
    public String getName() {
        return "ServerReplay Integration";
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isModPresent() {
        return modPresent;
    }

    @Override
    public void onServerStart(MinecraftServer server) {
        this.server = server;
        this.modPresent = FabricLoader.getInstance().isModLoaded("server-replay")
                || FabricLoader.getInstance().isModLoaded("serverreplay");

        if (this.modPresent) {
            LOGGER.info("ServerReplay mod detected on server! Replay automation active.");
        } else {
            LOGGER.info("ServerReplay mod not found in mods folder. Replay commands will run if available via server command dispatcher.");
        }
    }

    @Override
    public void onGameStart(Game game) {
        if (!enabled) return;

        MinecraftServer srv = game.getServer();
        if (srv == null) return;

        LOGGER.info("Starting match recording via ServerReplay...");
        executeServerCommand(srv, "replay start players @a");

        srv.getPlayerManager().broadcast(
                Text.literal("[Replay] Запись матча началась!").formatted(Formatting.DARK_PURPLE, Formatting.ITALIC),
                false
        );
    }

    @Override
    public void onGameStop(Game game) {
        if (!enabled) return;

        MinecraftServer srv = game.getServer();
        if (srv == null) return;

        LOGGER.info("Stopping match recording via ServerReplay and saving...");
        executeServerCommand(srv, "replay stop players @a true");

        srv.getPlayerManager().broadcast(
                Text.literal("[Replay] Запись матча сохранена.").formatted(Formatting.DARK_PURPLE, Formatting.ITALIC),
                false
        );
    }

    private void executeServerCommand(MinecraftServer srv, String command) {
        try {
            ServerCommandSource source = srv.getCommandSource();
            srv.getCommandManager().executeWithPrefix(source, command);
        } catch (Exception e) {
            LOGGER.warn("Failed to execute ServerReplay command '{}': {}", command, e.getMessage());
        }
    }
}
