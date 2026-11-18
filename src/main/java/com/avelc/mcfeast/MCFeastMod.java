package com.avelc.mcfeast;

import com.avelc.cgc.platform.fabric.CGCCommand;
import com.avelc.cgc.platform.fabric.CGCFabricAdapter;
import com.avelc.mcfeast.command.HungerGamesCommand;
import com.avelc.mcfeast.config.ConfigManager;
import com.avelc.mcfeast.config.HungerGamesConfig;
import com.avelc.mcfeast.core.arena.SpawnPoint;
import com.avelc.mcfeast.core.game.GameManager;
import com.avelc.mcfeast.core.module.ModuleManager;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
import com.avelc.mcfeast.lobby.LobbyGuiManager;
import com.avelc.mcfeast.modules.polymer.PolymerModule;
import com.avelc.mcfeast.modules.replay.ServerReplayModule;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;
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
        moduleManager.registerModule(new ServerReplayModule());
        moduleManager.registerModule(new PolymerModule());

        gameManager = new GameManager(moduleManager);

        // Initialize Competitive Game Core (CGC) Platform Adapter
        CGCFabricAdapter cgcAdapter = new CGCFabricAdapter();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            HungerGamesCommand.register(dispatcher);
            CGCCommand.register(dispatcher);
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            cgcAdapter.onServerStart(server);
            HungerGamesGame hg = new HungerGamesGame(server, moduleManager);
            gameManager.registerGame(hg);
            gameManager.setActiveGame(hg);

            moduleManager.onServerStart(server);
            LOGGER.info("MCFeast Core, Competitive Game Core (CGC) and Hunger Games initialized for server.");
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            cgcAdapter.onServerStop(server);
            if (gameManager.getActiveGame() != null && gameManager.getActiveGame().isRunning()) {
                gameManager.getActiveGame().stop();
            }
            moduleManager.onServerStop(server);
        });

        // Smart Lobby upkeep & Game Tick (FurGame architecture)
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            cgcAdapter.onServerTick(server);
            gameManager.tick(server);

            if (gameManager.getActiveGame() instanceof HungerGamesGame hg) {
                // 1. Maintain eternal clear midday in Lobby
                ServerWorld lobby = hg.getArenaManager().getLobbyWorld();
                if (lobby != null) {
                    lobby.setTimeOfDay(6000);
                    if (lobby.isRaining() || lobby.isThundering()) {
                        lobby.setWeather(0, 0, false, false);
                    }
                }

                // 2. Tab list update every second
                if (server.getTicks() % 20 == 0) {
                    int online = server.getPlayerManager().getCurrentPlayerCount();
                    String phaseName = hg.isRunning() && hg.getPhaseManager().getCurrentPhase() != null
                            ? hg.getPhaseManager().getCurrentPhase().getName()
                            : "Ожидание старта";

                    Text header = Text.literal("§6§l★ MCFEAST · HUNGER GAMES ★\n§7Турнирный сервер Minecraft 1.21.1\n");
                    Text footer = Text.literal(String.format("\n§8Игроков: §e%d §8| §fЭтап: §a%s §8| §bTPS: §f20.0", online, phaseName));
                    hg.getHudManager().updateTabList(header, footer);
                }

                // 3. Upkeep each player in the lobby
                for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                    if (hg.getArenaManager().isLobbyWorld(p.getServerWorld())) {
                        // Void-fall protection
                        if (p.getY() < 35.0 || p.getY() < -10.0) {
                            SpawnPoint lobbySpawn = hg.getConfig().lobbySpawn != null
                                    ? hg.getConfig().lobbySpawn
                                    : new SpawnPoint(0.5, 65.0, 0.5, 0f, 0f, "mcfeast:lobby");
                            p.fallDistance = 0f;
                            p.setVelocity(0, 0, 0);
                            lobbySpawn.teleport(p);
                            p.sendMessage(Text.literal("§e[Lobby] Вы упали в пустоту и были возвращены на спавн!"), true);
                        }

                        // Saturation and health upkeep
                        if (p.getHungerManager().getFoodLevel() < 20) {
                            p.getHungerManager().setFoodLevel(20);
                            p.getHungerManager().setSaturationLevel(20.0f);
                        }
                        if (p.getHealth() < p.getMaxHealth()) {
                            p.setHealth(p.getMaxHealth());
                        }
                        if (p.isOnFire()) {
                            p.setFireTicks(0);
                        }

                        // Adventure mode lock in lobby for non-creative/non-spectator players
                        if (!p.isCreative() && !p.isSpectator() && p.interactionManager.getGameMode() != GameMode.ADVENTURE) {
                            p.changeGameMode(GameMode.ADVENTURE);
                        }
                    } else if (!hg.isRunning() && !p.isCreative() && !p.hasPermissionLevel(2)) {
                        // Eject back to lobby if game not running
                        SpawnPoint lobbySpawn = hg.getConfig().lobbySpawn != null
                                ? hg.getConfig().lobbySpawn
                                : new SpawnPoint(0.5, 65.0, 0.5, 0f, 0f, "mcfeast:lobby");
                        lobbySpawn.teleport(p);
                    }
                }

                // 4. Eject from Nether if Nether entrance is closed
                if (hg.isRunning() && !hg.isNetherAllowed()) {
                    for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                        if (p.getServerWorld().getRegistryKey() == World.NETHER && !p.isSpectator() && !p.isCreative()) {
                            ServerWorld overworld = hg.getArenaManager().getGameWorld();
                            if (overworld != null) {
                                p.teleport(overworld, hg.getConfig().centerX, 100.0, hg.getConfig().centerZ, 0f, 0f);
                                p.sendMessage(Text.literal("⛔ Вход в Ад закрыт! Вы возвращены на арену.").formatted(Formatting.RED, Formatting.BOLD), true);
                                p.playSoundToPlayer(SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.PLAYERS, 1.0f, 0.8f);
                            }
                        }
                    }
                }
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            cgcAdapter.handlePlayerJoin(player);
            gameManager.handlePlayerJoin(player);
            if (gameManager.getActiveGame() instanceof HungerGamesGame hg && !hg.isRunning()) {
                LobbyGuiManager.giveLobbyItems(player);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            cgcAdapter.handlePlayerDisconnect(handler.getPlayer());
            gameManager.handlePlayerDisconnect(handler.getPlayer());
        });

        // Respawn handling: if match is not running, ensure safe spawn in Lobby
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (gameManager.getActiveGame() instanceof HungerGamesGame hg) {
                if (!hg.isRunning()) {
                    SpawnPoint lobbySpawn = hg.getConfig().lobbySpawn != null
                            ? hg.getConfig().lobbySpawn
                            : new SpawnPoint(0.5, 65.0, 0.5, 0f, 0f, "mcfeast:lobby");
                    lobbySpawn.teleport(newPlayer);
                    if (!newPlayer.isCreative()) {
                        newPlayer.changeGameMode(GameMode.ADVENTURE);
                    }
                    LobbyGuiManager.giveLobbyItems(newPlayer);
                }
            }
        });

        // Prevent block breaking in Lobby for non-creative players
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayerEntity spe) {
                if (gameManager.getActiveGame() instanceof HungerGamesGame hg) {
                    if (hg.getArenaManager().isLobbyWorld(spe.getServerWorld()) && !player.isCreative()) {
                        return false;
                    }
                }
                if (cgcAdapter.getWorldRecordingAdapter() != null) {
                    cgcAdapter.getWorldRecordingAdapter().recordBlockChange(pos.getX(), pos.getY(), pos.getZ(), "minecraft:air", state.getBlock().toString());
                }
            }
            return true;
        });

        // Prevent block placement / right-click building in Lobby for non-creative players
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (player instanceof ServerPlayerEntity spe) {
                if (gameManager.getActiveGame() instanceof HungerGamesGame hg) {
                    if (hg.getArenaManager().isLobbyWorld(spe.getServerWorld()) && !player.isCreative()) {
                        return ActionResult.FAIL;
                    }
                }
                if (cgcAdapter.getWorldRecordingAdapter() != null) {
                    ItemStack stack = player.getStackInHand(hand);
                    if (!stack.isEmpty() && stack.getItem() instanceof net.minecraft.item.BlockItem bi) {
                        net.minecraft.util.math.BlockPos target = hitResult.getBlockPos().offset(hitResult.getSide());
                        cgcAdapter.getWorldRecordingAdapter().recordBlockChange(target.getX(), target.getY(), target.getZ(), bi.getBlock().toString(), "minecraft:air");
                    }
                }
            }
            return ActionResult.PASS;
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity victim) {
                if (cgcAdapter.getWorldRecordingAdapter() != null) {
                    cgcAdapter.getWorldRecordingAdapter().recordEntityAnimation(victim.getId(), com.avelc.cgc.core.events.world.EntityAnimationEvent.TAKE_DAMAGE);
                }
                // Protect Lobby world: complete damage immunity in Lobby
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
                ServerPlayerEntity killer = damageSource.getAttacker() instanceof ServerPlayerEntity k ? k : null;
                cgcAdapter.handlePlayerDeath(player, killer);
                gameManager.handlePlayerDeath(player);
            }
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player instanceof ServerPlayerEntity serverPlayer) {
                ItemStack stack = player.getStackInHand(hand);
                if (LobbyGuiManager.isLobbyItem(stack)) {
                    LobbyGuiManager.handleItemUse(serverPlayer, stack);
                    return TypedActionResult.success(stack);
                }
                if (com.avelc.mcfeast.game.hg.spectator.SpectatorManager.isSpectatorItem(stack)) {
                    com.avelc.mcfeast.game.hg.spectator.SpectatorManager.handleItemUse(serverPlayer, stack);
                    return TypedActionResult.success(stack);
                }
                boolean handled = gameManager.handlePlayerUseItem(serverPlayer, stack, hand);
                if (handled) {
                    return TypedActionResult.success(stack);
                }
            }
            return TypedActionResult.pass(player.getStackInHand(hand));
        });

        LOGGER.info("MCFeast initialized successfully!");
    }
}
