package com.avelc.cgc.platform.fabric;

import com.avelc.cgc.core.api.CompetitiveGameCore;
import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.events.standard.*;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.games.hungergames.HungerGamesDescriptor;
import com.avelc.cgc.games.hungergames.HungerGamesLogic;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.games.hungergames.events.HGBorderShrinkEvent;
import com.avelc.cgc.games.hungergames.events.HGLeaderDiedEvent;
import com.avelc.cgc.games.hungergames.events.HGPlayerRespawnedEvent;
import com.avelc.cgc.games.hungergames.events.HGVictoryEvent;
import com.avelc.cgc.modules.replay.ReplayModule;
import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.shared.models.GameColor;
import com.avelc.cgc.shared.models.Vector3d;
import com.avelc.cgc.platform.fabric.playback.FabricVisualPlaybackBridge;
import com.avelc.cgc.platform.fabric.recording.WorldRecordingAdapter;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.GameMode;
import net.minecraft.world.border.WorldBorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.UUID;

public class CGCFabricAdapter {
    private static final Logger LOGGER = LoggerFactory.getLogger("CGC-Fabric");
    private static CGCFabricAdapter instance;

    private final CompetitiveGameCore core;
    private final ReplayModule replayModule;
    private MinecraftServer server;
    private GameSession activeMatchSession;
    private WorldRecordingAdapter worldRecordingAdapter;
    private final java.util.Map<String, FabricVisualPlaybackBridge> activeVisualBridges = new java.util.concurrent.ConcurrentHashMap<>();

    public CGCFabricAdapter() {
        CoreConfig config = new CoreConfig();
        this.core = CGCBootstrap.create(config);

        this.replayModule = new ReplayModule();
        this.core.getModuleManager().registerModule(replayModule);
        this.core.getModuleManager().initializeAll();
        this.core.getModuleManager().activateAll();

        this.core.registerGameMode(new HungerGamesDescriptor(), () -> new HungerGamesLogic(new HGConfig()));
        instance = this;
    }

    public static CGCFabricAdapter getInstance() {
        return instance;
    }

    public CompetitiveGameCore getCore() {
        return core;
    }

    public ReplayModule getReplayModule() {
        return replayModule;
    }

    public GameSession getActiveMatchSession() {
        return activeMatchSession;
    }

    public void onServerStart(MinecraftServer server) {
        this.server = server;
        LOGGER.info("CGC Platform Adapter started with Minecraft Server.");

        // Subscribe to Core events for Minecraft visual and audio synchronization
        core.getEventBus().subscribe(HGLeaderDiedEvent.class, e -> {
            broadcastToAll(Text.literal(String.format("§4§l⚡ УБИТ ЛИДЕР КОМАНДЫ %s (%s)!", e.getTeamId(), e.getLeaderName())));
            broadcastToAll(Text.literal("§cРеспавны для этой команды навсегда отключены!"));
            playSoundToAll(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 100.0f, 1.0f);
        });

        core.getEventBus().subscribe(HGPlayerRespawnedEvent.class, e -> {
            if (server == null) return;
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(e.getPlayerId());
            if (player != null) {
                Vector3d loc = e.getRespawnLocation();
                player.teleport(player.getServerWorld(), loc.getX(), loc.getY(), loc.getZ(), player.getYaw(), player.getPitch());
                player.changeGameMode(GameMode.SURVIVAL);
                player.sendMessage(Text.literal("§a✦ Вы возродились возле лидера команды!"), false);
            }
        });

        core.getEventBus().subscribe(HGBorderShrinkEvent.class, e -> {
            if (server == null) return;
            ServerWorld world = server.getOverworld();
            WorldBorder border = world.getWorldBorder();
            border.interpolateSize(border.getSize(), e.getTargetSize(), e.getShrinkDurationSeconds() * 1000L);
            broadcastToAll(Text.literal(String.format("§c§lСУДНАЯ НОЧЬ! Барьер сжимается до %.0f блоков!", e.getTargetSize())));
        });

        core.getEventBus().subscribe(HGVictoryEvent.class, e -> {
            if (e.isDraw()) {
                broadcastToAll(Text.literal("§7§lНИЧЬЯ! Все команды выбыли."));
            } else {
                broadcastToAll(Text.literal(String.format("\n§6§l🏆 ПОБЕДА КОМАНДЫ %s! ПОЗДРАВЛЯЕМ!\n", e.getWinningTeamName())));
                playSoundToAll(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            }
        });

        // Initialize default Hunger Games session
        this.activeMatchSession = core.createSession("cgc-hg-main", HungerGamesDescriptor.ID, null);

        this.worldRecordingAdapter = new WorldRecordingAdapter(activeMatchSession);
        this.worldRecordingAdapter.setServer(server);

        core.getEventBus().subscribe(MatchStartedEvent.class, e -> {
            com.avelc.cgc.platform.fabric.voice.SVCRecordingAdapter.getInstance().notifyParticipantsVoiceRecording(activeMatchSession, server);
        });

        if (!com.avelc.cgc.platform.fabric.voice.SVCRecordingAdapter.getInstance().isVoiceChatAvailable()) {
            LOGGER.warn("[CGC-Voice] Simple Voice Chat API is not detected or mod is absent. Replay module will operate without voice recording.");
        } else {
            LOGGER.info("[CGC-Voice] Simple Voice Chat integration is active.");
        }
    }

    public void onServerTick(MinecraftServer server) {
        this.server = server;
        core.tick();

        if (worldRecordingAdapter != null) {
            worldRecordingAdapter.tick();
        }

        // Update player positions in active session
        if (activeMatchSession != null && activeMatchSession.getState().isInProgress()) {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                activeMatchSession.getPlayerManager().getParticipant(p.getUuid()).ifPresent(part -> {
                    part.setPosition(new Vector3d(p.getX(), p.getY(), p.getZ()));
                });
            }
        }
    }

    public void onServerStop(MinecraftServer server) {
        if (activeMatchSession != null && activeMatchSession.getState().isInProgress()) {
            activeMatchSession.end(null, "Server stopping");
        }
        core.shutdown();
        this.server = null;
    }

    public void handlePlayerJoin(ServerPlayerEntity player) {
        if (activeMatchSession == null) return;
        UUID uuid = player.getUuid();
        Optional<GameParticipant> opt = activeMatchSession.getPlayerManager().getParticipant(uuid);
        if (opt.isEmpty()) {
            GameParticipant part = new GameParticipant(uuid, player.getName().getString());
            part.setPosition(new Vector3d(player.getX(), player.getY(), player.getZ()));
            activeMatchSession.getPlayerManager().registerParticipant(part);
        } else {
            opt.get().setConnected(true);
        }
    }

    public void handlePlayerDisconnect(ServerPlayerEntity player) {
        if (activeMatchSession == null) return;
        activeMatchSession.getPlayerManager().getParticipant(player.getUuid()).ifPresent(p -> {
            p.setConnected(false);
            if (activeMatchSession.getGameMode() instanceof HungerGamesLogic hg) {
                hg.onPlayerLeave(activeMatchSession, p);
            }
        });
    }

    public void handlePlayerDeath(ServerPlayerEntity victim, ServerPlayerEntity killer) {
        if (activeMatchSession == null || !activeMatchSession.getState().isInProgress()) return;

        GameParticipant vPart = activeMatchSession.getPlayerManager().getParticipant(victim.getUuid()).orElse(null);
        GameParticipant kPart = killer != null ? activeMatchSession.getPlayerManager().getParticipant(killer.getUuid()).orElse(null) : null;

        if (vPart != null && activeMatchSession.getGameMode() instanceof HungerGamesLogic hg) {
            hg.onPlayerDeath(activeMatchSession, vPart, kPart);
        }
    }

    public boolean handleCompassClick(ServerPlayerEntity player) {
        if (activeMatchSession == null || !activeMatchSession.getState().isInProgress()) return false;
        if (activeMatchSession.getGameMode() instanceof HungerGamesLogic hg) {
            Vector3d target = hg.getCompassMechanic().getTargetLocation(player.getUuid());
            player.sendMessage(Text.literal(String.format("§aКомпас наведен на: X: %.0f, Z: %.0f", target.getX(), target.getZ())), false);
            return true;
        }
        return false;
    }

    public boolean isNetherAllowed() {
        if (activeMatchSession == null) return true;
        Boolean allowed = activeMatchSession.getGameState().getProperty("nether_allowed", Boolean.class);
        return allowed == null || allowed;
    }

    public boolean isPvpAllowed() {
        if (activeMatchSession == null || !activeMatchSession.getState().isInProgress()) return false;
        Boolean pvp = activeMatchSession.getGameState().getProperty("pvp_enabled", Boolean.class);
        return pvp != null && pvp;
    }

    public void broadcastToAll(Text text) {
        if (server != null) {
            server.getPlayerManager().broadcast(text, false);
        }
    }

    public WorldRecordingAdapter getWorldRecordingAdapter() {
        return worldRecordingAdapter;
    }

    public java.nio.file.Path exportReplayToMcpr(String replayId, String targetFileName) throws java.io.IOException {
        java.nio.file.Path targetDir = java.nio.file.Paths.get("replays", "export");
        java.nio.file.Files.createDirectories(targetDir);
        String name = (targetFileName != null && !targetFileName.isBlank()) ? targetFileName : (replayId + ".mcpr");
        if (!name.endsWith(".mcpr")) name += ".mcpr";
        java.nio.file.Path targetPath = targetDir.resolve(name);
        return replayModule.exportToMcpr(replayId, targetPath);
    }

    public synchronized void startWatching(String replayId, ServerPlayerEntity player) throws java.io.IOException {
        FabricVisualPlaybackBridge bridge = activeVisualBridges.get(replayId);
        if (bridge == null) {
            var vSession = replayModule.startVisualPlayback(replayId);
            bridge = new FabricVisualPlaybackBridge(vSession, replayId);
            activeVisualBridges.put(replayId, bridge);
            vSession.getController().play();
        }
        bridge.addObserver(player);
    }

    public synchronized void stopWatching(ServerPlayerEntity player) {
        if (player == null) return;
        UUID uuid = player.getUuid();
        for (var entry : activeVisualBridges.entrySet()) {
            FabricVisualPlaybackBridge bridge = entry.getValue();
            bridge.removeObserver(uuid);
            if (!bridge.hasObservers()) {
                bridge.close();
                replayModule.stopVisualPlayback(entry.getKey());
                activeVisualBridges.remove(entry.getKey());
            }
        }
    }

    public void playSoundToAll(net.minecraft.sound.SoundEvent sound, float volume, float pitch) {
        if (server == null) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            p.playSoundToPlayer(sound, SoundCategory.MASTER, volume, pitch);
        }
    }
}
