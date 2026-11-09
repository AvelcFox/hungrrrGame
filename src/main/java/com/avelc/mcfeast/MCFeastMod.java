package com.avelc.mcfeast;

import com.avelc.mcfeast.command.HungerGamesCommand;
import com.avelc.mcfeast.config.ConfigManager;
import com.avelc.mcfeast.config.HungerGamesConfig;
import com.avelc.mcfeast.core.game.GameManager;
import com.avelc.mcfeast.core.module.ModuleManager;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
import com.avelc.mcfeast.modules.polymer.PolymerModule;
import com.avelc.mcfeast.modules.replay.ServerReplayModule;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.TypedActionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MCFeastMod implements ModInitializer {
    public static final String MOD_ID = "mcfeast";
    public static final Logger LOGGER = LoggerFactory.getLogger("MCFeast");

    private ModuleManager moduleManager;
    private GameManager gameManager;

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing MCFeast MiniGame Engine & Hunger Games...");

        ConfigManager.loadConfig();
        HungerGamesConfig config = ConfigManager.getConfig();

        moduleManager = new ModuleManager();

        ServerReplayModule replayModule = new ServerReplayModule();
        replayModule.setEnabled(config.serverReplayModuleEnabled);
        moduleManager.registerModule(replayModule);

        PolymerModule polymerModule = new PolymerModule();
        polymerModule.setEnabled(config.polymerModuleEnabled); // Disabled by default
        moduleManager.registerModule(polymerModule);

        gameManager = new GameManager(moduleManager);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            HungerGamesCommand.register(dispatcher);
        });

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            HungerGamesGame hgGame = new HungerGamesGame(server, moduleManager);
            gameManager.registerGame(hgGame);
            gameManager.setActiveGame(hgGame);

            moduleManager.onServerStart(server);
            LOGGER.info("MCFeast Core and Hunger Games initialized for server.");
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (gameManager.getActiveGame() != null && gameManager.getActiveGame().isRunning()) {
                gameManager.getActiveGame().stop();
            }
            moduleManager.onServerStop(server);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            gameManager.tick(server);
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            gameManager.handlePlayerJoin(handler.getPlayer());
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            gameManager.handlePlayerDisconnect(handler.getPlayer());
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity victim) {
                // Protect Lobby world: no PvP or damage allowed in Lobby
                if (gameManager.getActiveGame() instanceof HungerGamesGame hg) {
                    if (hg.getArenaManager().isLobbyWorld(victim.getServerWorld())) {
                        return false;
                    }
                }

                if (source.getAttacker() instanceof ServerPlayerEntity attacker) {
                    boolean blockDamage = gameManager.handlePlayerAttack(attacker, victim);
                    if (blockDamage) {
                        attacker.sendMessage(Text.literal("🛡 PvP отключено на этапе мирного развития!").formatted(Formatting.RED), true);
                        return false;
                    }
                }
            }
            return true;
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayerEntity player) {
                gameManager.handlePlayerDeath(player);
            }
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player instanceof ServerPlayerEntity serverPlayer) {
                boolean handled = gameManager.handlePlayerUseItem(serverPlayer, player.getStackInHand(hand), hand);
                if (handled) {
                    return TypedActionResult.success(player.getStackInHand(hand));
                }
            }
            return TypedActionResult.pass(player.getStackInHand(hand));
        });

        LOGGER.info("MCFeast initialized successfully!");
    }
}
