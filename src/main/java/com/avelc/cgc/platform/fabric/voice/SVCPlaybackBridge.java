package com.avelc.cgc.platform.fabric.voice;

import com.avelc.cgc.modules.replay.voice.VoiceAudioSink;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SVCPlaybackBridge implements VoiceAudioSink {
    private final Map<UUID, ServerPlayerEntity> observers = new ConcurrentHashMap<>();
    private final Map<UUID, StaticAudioChannel> observerChannels = new ConcurrentHashMap<>();

    public SVCPlaybackBridge() {}

    public void addObserver(ServerPlayerEntity player) {
        if (player == null) return;
        observers.put(player.getUuid(), player);
    }

    public void removeObserver(UUID playerUuid) {
        observers.remove(playerUuid);
        StaticAudioChannel ch = observerChannels.remove(playerUuid);
        if (ch != null) {
            try {
                ch.flush();
            } catch (Exception ignored) {}
        }
    }

    @Override
    public void playVoiceFrame(UUID playerUuid, String playerName, boolean whispering, float volume, byte[] opusData) {
        VoicechatServerApi api = SVCRecordingAdapter.getInstance().getVoicechatServerApi();
        if (api == null || opusData == null || opusData.length == 0 || observers.isEmpty()) {
            return;
        }

        for (ServerPlayerEntity observer : observers.values()) {
            try {
                VoicechatConnection conn = api.getConnectionOf(observer.getUuid());
                if (conn != null && conn.isConnected()) {
                    StaticAudioChannel channel = observerChannels.computeIfAbsent(observer.getUuid(), k -> {
                        return api.createStaticAudioChannel(UUID.randomUUID(), api.fromServerLevel(observer.getServerWorld()), conn);
                    });
                    if (channel != null && !channel.isClosed()) {
                        channel.send(opusData);
                    }
                }
            } catch (Exception ignored) {}
        }
    }

    public void cleanup() {
        for (StaticAudioChannel ch : observerChannels.values()) {
            try {
                ch.flush();
            } catch (Exception ignored) {}
        }
        observerChannels.clear();
        observers.clear();
    }
}
