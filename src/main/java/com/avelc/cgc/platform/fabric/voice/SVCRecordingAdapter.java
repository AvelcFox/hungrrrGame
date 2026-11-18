package com.avelc.cgc.platform.fabric.voice;

import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.modules.replay.ReplayModule;
import com.avelc.cgc.modules.replay.voice.VoiceRecordingEngine;
import com.avelc.cgc.platform.fabric.CGCFabricAdapter;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class SVCRecordingAdapter {
    private static final SVCRecordingAdapter INSTANCE = new SVCRecordingAdapter();

    public static SVCRecordingAdapter getInstance() {
        return INSTANCE;
    }

    private VoicechatServerApi voicechatServerApi;
    private final ConcurrentHashMap<UUID, AtomicLong> playerSequenceTrackers = new ConcurrentHashMap<>();

    private SVCRecordingAdapter() {}

    public void setVoicechatServerApi(VoicechatServerApi api) {
        this.voicechatServerApi = api;
    }

    public VoicechatServerApi getVoicechatServerApi() {
        return voicechatServerApi;
    }

    public boolean isVoiceChatAvailable() {
        return voicechatServerApi != null;
    }

    public void handleMicrophonePacket(MicrophonePacketEvent event) {
        if (event == null || event.getSenderConnection() == null || event.getSenderConnection().getPlayer() == null) {
            return;
        }

        UUID playerUuid = event.getSenderConnection().getPlayer().getUuid();
        var cgcAdapter = CGCFabricAdapter.getInstance();
        if (cgcAdapter == null || cgcAdapter.getCore() == null) {
            return;
        }

        // 1. Locate active CGC match session containing this participant
        GameSession activeSession = null;
        String playerName = "Player";

        for (GameSession session : cgcAdapter.getCore().getSessionManager().getAllSessions()) {
            if (session.getState().isInProgress()) {
                Optional<GameParticipant> p = session.getPlayerManager().getParticipant(playerUuid);
                if (p.isPresent()) {
                    activeSession = session;
                    playerName = p.get().getName();
                    break;
                }
            }
        }

        // If player is not in an active in-progress match, strictly ignore packet (privacy & security)
        if (activeSession == null) {
            return;
        }

        ReplayModule replayModule = cgcAdapter.getReplayModule();
        if (replayModule == null) return;

        VoiceRecordingEngine voiceEngine = replayModule.getVoiceRecordingEngine();
        if (voiceEngine == null || !voiceEngine.isEnabled() || !voiceEngine.isRecording(activeSession.getId())) {
            return;
        }

        byte[] opusData = event.getPacket().getOpusEncodedData();
        if (opusData == null || opusData.length == 0) {
            return;
        }

        boolean whispering = event.getPacket().isWhispering();
        long seq = playerSequenceTrackers.computeIfAbsent(playerUuid, k -> new AtomicLong(0)).incrementAndGet();
        long now = System.currentTimeMillis();

        voiceEngine.recordFrame(activeSession.getId(), playerUuid, playerName, whispering, opusData, seq, now);
    }

    public void notifyParticipantsVoiceRecording(GameSession session, MinecraftServer server) {
        if (session == null || server == null) return;
        var core = CGCFabricAdapter.getInstance() != null ? CGCFabricAdapter.getInstance().getCore() : null;
        if (core != null && !core.getCoreConfig().isVoiceNotifyPlayers()) {
            return;
        }

        Text msg = Text.literal("§6§l[CGC Voice] §eВнимание: в данном матче ведётся запись голосового чата для реплея.");
        for (GameParticipant p : session.getPlayerManager().getAllParticipants()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(p.getId());
            if (player != null) {
                player.sendMessage(msg, false);
            }
        }
    }

    public void resetPlayerSequence(UUID playerUuid) {
        if (playerUuid != null) {
            playerSequenceTrackers.remove(playerUuid);
        }
    }
}
