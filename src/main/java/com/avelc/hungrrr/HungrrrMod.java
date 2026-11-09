package com.avelc.hungrrr;

import com.avelc.hungrrr.command.HungerGamesCommand;
import com.avelc.hungrrr.config.ConfigManager;
import com.avelc.hungrrr.config.HungerGamesConfig;
import com.avelc.hungrrr.core.game.GameManager;
import com.avelc.hungrrr.core.module.ModuleManager;
import com.avelc.hungrrr.game.hg.HungerGamesGame;
import com.avelc.hungrrr.modules.polymer.PolymerModule;
import com.avelc.hungrrr.modules.replay.ServerReplayModule;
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

public class HungrrrMod implements ModInitializer {
    public static final String MOD_ID = "hungrrr";
    public static final Logger LOGGER = LoggerFactory.getLogger("Hungrrr");

    private ModuleManager moduleManager;
    private GameManager gameManager;

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Hungrrr MiniGame Framework & Hunger Games mod...");

        // Load configs
        ConfigManager.loadConfig();
        HungerGamesConfig config = ConfigManager.getConfig();

        // Initialize Module Architecture
        moduleManager = new ModuleManager();

        ServerReplayModule replayModule = new ServerReplayModule();
        replayModule.setEnabled(config.serverReplayModuleEnabled);
        moduleManager.registerModule(replayModule);

        PolymerModule polymerModule = new PolymerModule();
        polymerModule.setEnabled(config.polymerModuleEnabled); // Disabled by default as requested
        moduleManager.registerModule(polymerModule);

        // Initialize Core Game Manager
        gameManager = new GameManager(moduleManager);

        // Register Brigadier Commands
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            HungerGamesCommand.register(dispatcher);
        });

        // Server Lifecycle Hooks
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            HungerGamesGame hgGame = new HungerGamesGame(server, moduleManager);
            gameManager.registerGame(hgGame);
            gameManager.setActiveGame(hgGame);

            moduleManager.onServerStart(server);
            LOGGER.info("Hungrrr Core and Hunger Games initialized for server.");
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (gameManager.getActiveGame() != null && gameManager.getActiveGame().isRunning()) {
                gameManager.getActiveGame().stop();
            }
            moduleManager.onServerStop(server);
        });

        // Server Tick Hook
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            gameManager.tick(server);
        });

        // Player Connect / Disconnect Hooks
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            gameManager.handlePlayerJoin(handler.getPlayer());
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            gameManager.handlePlayerDisconnect(handler.getPlayer());
        });

        // Damage & PvP Hook
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity victim && source.getAttacker() instanceof ServerPlayerEntity attacker) {
                boolean blockDamage = gameManager.handlePlayerAttack(attacker, victim);
                if (blockDamage) {
                    attacker.sendMessage(Text.literal("🛡 PvP отключено на этапе мирного развития!").formatted(Formatting.RED), true);
                    return false;
                }
            }
            return true;
        });

        // Player Death Hook
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayerEntity player) {
                gameManager.handlePlayerDeath(player);
            }
        });

        // Compass Tracker & Item Use Hook
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player instanceof ServerPlayerEntity serverPlayer) {
                boolean handled = gameManager.handlePlayerUseItem(serverPlayer, player.getStackInHand(hand), hand);
                if (handled) {
                    return TypedActionResult.success(player.getStackInHand(hand));
                }
            }
            return TypedActionResult.pass(player.getStackInHand(hand));
        });

        LOGGER.info("Hungrrr initialized successfully!");
    }
}
