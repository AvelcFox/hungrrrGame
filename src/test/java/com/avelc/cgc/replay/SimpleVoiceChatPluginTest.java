package com.avelc.cgc.replay;

import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.modules.replay.ReplayModule;
import com.avelc.cgc.modules.replay.recording.RecordingSession;
import com.avelc.cgc.modules.replay.voice.VoiceTimeline;
import com.avelc.cgc.modules.replay.voice.VoiceTrack;
import com.avelc.cgc.platform.fabric.CGCFabricAdapter;
import com.avelc.cgc.platform.fabric.voice.SVCRecordingAdapter;
import com.avelc.cgc.platform.fabric.voice.SimpleVoiceChatPlugin;
import de.maxhenkel.voicechat.api.Player;
import de.maxhenkel.voicechat.api.ServerPlayer;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.events.Event;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CGC Replay — Simple Voice Chat Plugin & Adapter Integration Test")
public class SimpleVoiceChatPluginTest {

    @Test
    @DisplayName("Plugin Registration & MicrophonePacketEvent Interception to Voice Engine")
    public void testVoiceChatPluginEventHandling(@TempDir Path tempDir) throws Exception {
        // 1. Verify plugin ID
        SimpleVoiceChatPlugin plugin = new SimpleVoiceChatPlugin();
        assertEquals("cgc_replay", plugin.getPluginId());

        // 2. Setup mock EventRegistration
        Map<Class<?>, Consumer<?>> registeredListeners = new HashMap<>();
        EventRegistration mockRegistration = new EventRegistration() {
            @Override
            public <T extends Event> void registerEvent(Class<T> eventClass, Consumer<T> consumer, int priority) {
                registeredListeners.put(eventClass, consumer);
            }
            @Override
            public <T extends Event> void registerEvent(Class<T> eventClass, Consumer<T> consumer) {
                registeredListeners.put(eventClass, consumer);
            }
        };

        plugin.registerEvents(mockRegistration);
        assertTrue(registeredListeners.containsKey(MicrophonePacketEvent.class),
                "Plugin must register listener for MicrophonePacketEvent");

        // 3. Setup Fabric Adapter & Core
        CGCFabricAdapter adapter = CGCFabricAdapter.getInstance() != null ? CGCFabricAdapter.getInstance() : new CGCFabricAdapter();
        assertNotNull(adapter);
        var core = adapter.getCore();
        ReplayModule replayModule = adapter.getReplayModule();

        String sessionId = "svc-plugin-session";
        GameSession session = core.createSession(sessionId, com.avelc.cgc.games.hungergames.HungerGamesDescriptor.ID, null);

        UUID activePlayerUuid = UUID.randomUUID();
        UUID outsiderPlayerUuid = UUID.randomUUID();

        session.getPlayerManager().registerParticipant(new GameParticipant(activePlayerUuid, "ActiveWarrior"));

        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        // 4. Create mock MicrophonePacketEvent for Active Participant
        byte[] sampleOpus = new byte[]{0x4F, 0x50, 0x55, 0x53, 0x0A, 0x0B};
        MicrophonePacketEvent activeEvent = createMockMicrophoneEvent(activePlayerUuid, sampleOpus, true);

        @SuppressWarnings("unchecked")
        Consumer<MicrophonePacketEvent> listener = (Consumer<MicrophonePacketEvent>) registeredListeners.get(MicrophonePacketEvent.class);
        assertNotNull(listener);

        // Dispatch packet for active participant
        listener.accept(activeEvent);

        // Dispatch packet for outsider player (not in match) -> should be discarded
        MicrophonePacketEvent outsiderEvent = createMockMicrophoneEvent(outsiderPlayerUuid, sampleOpus, false);
        listener.accept(outsiderEvent);

        session.end(null, "Done");
        recording.finish();
        replayModule.stopRecording(sessionId);

        // 5. Verify that only Active Participant was recorded, and Outsider was completely ignored
        Optional<VoiceTimeline> timelineOpt = replayModule.getVoiceStorage().loadVoice(sessionId);
        assertTrue(timelineOpt.isPresent());
        VoiceTimeline timeline = timelineOpt.get();

        assertTrue(timeline.getTrack(activePlayerUuid).isPresent(), "Active participant track must be recorded");
        assertFalse(timeline.getTrack(outsiderPlayerUuid).isPresent(), "Outsider player packet must be discarded for privacy");

        VoiceTrack track = timeline.getTrack(activePlayerUuid).get();
        assertEquals(1, track.getFrameCount());
        assertTrue(track.getFrames().get(0).isWhispering());
        assertArrayEquals(sampleOpus, track.getFrames().get(0).getOpusData());
    }

    private MicrophonePacketEvent createMockMicrophoneEvent(UUID playerUuid, byte[] opusData, boolean whispering) {
        MicrophonePacket mockPacket = (MicrophonePacket) java.lang.reflect.Proxy.newProxyInstance(
                MicrophonePacket.class.getClassLoader(),
                new Class<?>[]{MicrophonePacket.class},
                (proxy, method, args) -> {
                    if ("isWhispering".equals(method.getName())) return whispering;
                    if ("getOpusEncodedData".equals(method.getName())) return opusData;
                    return null;
                }
        );

        ServerPlayer mockServerPlayer = (ServerPlayer) java.lang.reflect.Proxy.newProxyInstance(
                ServerPlayer.class.getClassLoader(),
                new Class<?>[]{ServerPlayer.class},
                (proxy, method, args) -> {
                    if ("getUuid".equals(method.getName())) return playerUuid;
                    return null;
                }
        );

        VoicechatConnection mockConnection = (VoicechatConnection) java.lang.reflect.Proxy.newProxyInstance(
                VoicechatConnection.class.getClassLoader(),
                new Class<?>[]{VoicechatConnection.class},
                (proxy, method, args) -> {
                    if ("getPlayer".equals(method.getName())) return mockServerPlayer;
                    if ("isConnected".equals(method.getName())) return true;
                    return null;
                }
        );

        return (MicrophonePacketEvent) java.lang.reflect.Proxy.newProxyInstance(
                MicrophonePacketEvent.class.getClassLoader(),
                new Class<?>[]{MicrophonePacketEvent.class},
                (proxy, method, args) -> {
                    if ("getPacket".equals(method.getName())) return mockPacket;
                    if ("getSenderConnection".equals(method.getName())) return mockConnection;
                    return null;
                }
        );
    }
}
