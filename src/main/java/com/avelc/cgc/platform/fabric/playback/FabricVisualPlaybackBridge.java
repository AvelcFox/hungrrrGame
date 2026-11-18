package com.avelc.cgc.platform.fabric.playback;

import com.avelc.cgc.modules.replay.api.PlaybackState;
import com.avelc.cgc.modules.replay.visual.VisualActor;
import com.avelc.cgc.modules.replay.visual.VisualPlaybackSession;
import com.avelc.cgc.modules.replay.visual.VisualReplayListener;
import com.avelc.cgc.shared.utilities.Preconditions;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.OverlayMessageS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FabricVisualPlaybackBridge implements VisualReplayListener {
    private final VisualPlaybackSession session;
    private final String replayId;
    private final Map<UUID, ServerPlayerEntity> observers = new ConcurrentHashMap<>();

    public FabricVisualPlaybackBridge(VisualPlaybackSession session, String replayId) {
        this.session = Preconditions.checkNotNull(session, "session cannot be null");
        this.replayId = replayId;
        this.session.addListener(this);
    }

    public void addObserver(ServerPlayerEntity player) {
        if (player == null) return;
        observers.put(player.getUuid(), player);
        if (!player.isCreative()) {
            player.changeGameMode(GameMode.SPECTATOR);
        }
        player.sendMessage(Text.literal("§a▶ Вы подключились к визуальному просмотру реплея: §e" + replayId), false);
        player.sendMessage(Text.literal("§7Управление: /replay pause, /replay resume, /replay seek <ms>, /replay speed <x>, /replay stop"), false);
    }

    public void removeObserver(UUID playerUuid) {
        ServerPlayerEntity p = observers.remove(playerUuid);
        if (p != null) {
            p.sendMessage(Text.literal("§c⏹ Вы вышли из режима просмотра реплея."), false);
        }
    }

    public boolean hasObservers() {
        return !observers.isEmpty();
    }

    @Override
    public void onActorSpawn(VisualActor actor) {
        // Broadcast entity spawn info to observers
    }

    @Override
    public void onActorMove(VisualActor actor) {
        // Visual movement update
    }

    @Override
    public void onActorDespawn(int entityId) {
        // Entity removal update
    }

    @Override
    public void onBlockChange(int x, int y, int z, String blockId) {
        // Block update packet to observers
    }

    @Override
    public void onAnimation(int entityId, int animationId) {
        // Animation update
    }

    @Override
    public void onWorldReset(Map<String, String> blocks, Collection<VisualActor> actors) {
        Text resetMsg = Text.literal(String.format("§b[Replay] Мир сброшен: %d блоков, %d участников", blocks.size(), actors.size()));
        for (ServerPlayerEntity obs : observers.values()) {
            obs.sendMessage(resetMsg, false);
        }
    }

    @Override
    public void onTimeUpdate(long timestampMs) {
        long seconds = (timestampMs / 1000) % 60;
        long minutes = (timestampMs / 60000);
        double speed = session.getController().getSpeed();
        String stateStr = session.getController().getState() == PlaybackState.PLAYING ? "▶" : "⏸";

        Text actionbar = Text.literal(String.format("§6§lREPLAY §8[%s] §e%02d:%02d §8(§b%.1fx§8) §7ID: §f%s",
                stateStr, minutes, seconds, speed, replayId));

        for (ServerPlayerEntity obs : observers.values()) {
            obs.sendMessage(actionbar, true);
        }
    }

    @Override
    public void onStateChange(PlaybackState state) {
        Text msg = Text.literal("§e[Replay] Состояние: " + state);
        for (ServerPlayerEntity obs : observers.values()) {
            obs.sendMessage(msg, false);
        }
    }

    public void close() {
        session.removeListener(this);
        observers.clear();
    }
}
