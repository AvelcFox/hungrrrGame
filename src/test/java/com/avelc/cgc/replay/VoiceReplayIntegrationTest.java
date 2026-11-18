package com.avelc.cgc.replay;

import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.events.world.BlockChangeEvent;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.modules.replay.ReplayModule;
import com.avelc.cgc.modules.replay.recording.RecordingSession;
import com.avelc.cgc.modules.replay.visual.VisualPlaybackSession;
import com.avelc.cgc.modules.replay.voice.*;
import com.avelc.cgc.shared.models.GameColor;
import com.avelc.cgc.shared.models.Vector3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CGC Replay — Simple Voice Chat Integration and Audio Playback Suite")
public class VoiceReplayIntegrationTest {

    @Test
    @DisplayName("Voice Recording: Multiple Simultaneous Speakers, Separate Tracks and Whispering")
    public void testMultipleSimultaneousSpeakersAndSeparateTracks(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("replays").toString());
        config.setVoiceRecordingEnabled(true);
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("voice-mode", "Voice Mode", "", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        String sessionId = "voice-session-1";
        GameSession session = core.createSession(sessionId, "voice-mode", null);

        UUID aliceUuid = UUID.randomUUID();
        UUID bobUuid = UUID.randomUUID();

        GameParticipant alice = new GameParticipant(aliceUuid, "Alice");
        GameParticipant bob = new GameParticipant(bobUuid, "Bob");
        session.getPlayerManager().registerParticipant(alice);
        session.getPlayerManager().registerParticipant(bob);

        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        VoiceRecordingEngine voiceEngine = replayModule.getVoiceRecordingEngine();
        assertNotNull(voiceEngine);
        assertTrue(voiceEngine.isRecording(sessionId));

        // 1. Simultaneous speaking: Alice talks normally, Bob whispers
        byte[] aliceOpus1 = new byte[]{0x4F, 0x50, 0x55, 0x53, 0x01, 0x02};
        byte[] aliceOpus2 = new byte[]{0x4F, 0x50, 0x55, 0x53, 0x03, 0x04};

        byte[] bobOpusWhisper1 = new byte[]{0x57, 0x48, 0x49, 0x53, 0x01};
        byte[] bobOpusWhisper2 = new byte[]{0x57, 0x48, 0x49, 0x53, 0x02};

        long baseTime = System.currentTimeMillis();

        // Alice frame 1 at t=100ms, normal
        voiceEngine.recordFrame(sessionId, aliceUuid, "Alice", false, aliceOpus1, 1, baseTime + 100);
        // Bob frame 1 at t=100ms, whispering
        voiceEngine.recordFrame(sessionId, bobUuid, "Bob", true, bobOpusWhisper1, 1, baseTime + 100);

        // Alice frame 2 at t=120ms
        voiceEngine.recordFrame(sessionId, aliceUuid, "Alice", false, aliceOpus2, 2, baseTime + 120);
        // Bob frame 2 at t=120ms, whispering
        voiceEngine.recordFrame(sessionId, bobUuid, "Bob", true, bobOpusWhisper2, 2, baseTime + 120);

        session.end(null, "Done");
        recording.finish();
        replayModule.stopRecording(sessionId);

        // 2. Verify Storage & Manifest
        VoiceStorage voiceStorage = replayModule.getVoiceStorage();
        assertTrue(voiceStorage.exists(sessionId), "Voice tracks must be persisted in storage");

        Optional<VoiceManifest> manifestOpt = voiceStorage.loadManifest(sessionId);
        assertTrue(manifestOpt.isPresent());
        VoiceManifest manifest = manifestOpt.get();
        assertEquals(sessionId, manifest.getSessionId());
        assertEquals("Opus", manifest.getCodec());
        assertEquals(48000, manifest.getSampleRate());
        assertEquals(2, manifest.getTracks().size(), "Must contain 2 distinct player tracks");

        // 3. Verify Tracks
        Optional<VoiceTimeline> timelineOpt = voiceStorage.loadVoice(sessionId);
        assertTrue(timelineOpt.isPresent());
        VoiceTimeline timeline = timelineOpt.get();

        VoiceTrack aliceTrack = timeline.getTrack(aliceUuid).orElseThrow();
        assertEquals("Alice", aliceTrack.getPlayerName());
        assertEquals(2, aliceTrack.getFrameCount());
        assertFalse(aliceTrack.getFrames().get(0).isWhispering());
        assertArrayEquals(aliceOpus1, aliceTrack.getFrames().get(0).getOpusData());

        VoiceTrack bobTrack = timeline.getTrack(bobUuid).orElseThrow();
        assertEquals("Bob", bobTrack.getPlayerName());
        assertEquals(2, bobTrack.getFrameCount());
        assertTrue(bobTrack.getFrames().get(0).isWhispering(), "Bob's whispering state must be preserved");
        assertArrayEquals(bobOpusWhisper1, bobTrack.getFrames().get(0).getOpusData());

        core.shutdown();
    }

    @Test
    @DisplayName("Voice Loss Detection: Sequence Gap Analysis and Dropped Packet Counting")
    public void testPacketLossDetectionAndSequenceIntegrity(@TempDir Path tempDir) throws Exception {
        VoiceStorage storage = new VoiceStorage(tempDir.resolve("voice_test"));
        VoiceRecordingEngine engine = new VoiceRecordingEngine(storage);

        String session = "packet-loss-session";
        long start = System.currentTimeMillis();
        engine.startRecording(session, start);

        UUID user = UUID.randomUUID();
        byte[] opus = new byte[]{1, 2, 3, 4};

        // Simulate packets with sequence numbers: 1, 2, 5 (missing 3, 4 -> 2 dropped)
        engine.recordFrame(session, user, "LossyUser", false, opus, 1, start + 20);
        engine.recordFrame(session, user, "LossyUser", false, opus, 2, start + 40);
        engine.recordFrame(session, user, "LossyUser", false, opus, 5, start + 100);

        Optional<VoiceManifest> manifestOpt = engine.stopRecording(session);
        assertTrue(manifestOpt.isPresent());
        VoiceManifest.VoiceTrackInfo trackInfo = manifestOpt.get().getTracks().get(user.toString());
        assertNotNull(trackInfo);
        assertEquals(3, trackInfo.getFrameCount());
        assertEquals(2, trackInfo.getDroppedFrames(), "Dropped frame count must accurately report missing sequence packets");
    }

    @Test
    @DisplayName("Voice Playback: Seeking, Muting, Volume Control and Audio Sink Playback")
    public void testPlaybackControlAndAudioSink(@TempDir Path tempDir) throws Exception {
        String sessionId = "playback-session";
        VoiceTimeline timeline = new VoiceTimeline(sessionId);

        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();

        VoiceTrack track1 = timeline.getOrCreateTrack(p1, "PlayerOne");
        VoiceTrack track2 = timeline.getOrCreateTrack(p2, "PlayerTwo");

        track1.addFrame(new VoiceFrame(100, 1, false, new byte[]{10, 11}, 20));
        track1.addFrame(new VoiceFrame(200, 2, false, new byte[]{12, 13}, 20));
        track1.addFrame(new VoiceFrame(500, 3, false, new byte[]{14, 15}, 20));

        track2.addFrame(new VoiceFrame(150, 1, true, new byte[]{20, 21}, 20));
        track2.addFrame(new VoiceFrame(500, 2, true, new byte[]{22, 23}, 20));

        VoicePlaybackController controller = new VoicePlaybackController(timeline);

        List<String> playedEvents = new CopyOnWriteArrayList<>();
        VoiceAudioSink sink = (playerUuid, playerName, whispering, volume, opusData) -> {
            playedEvents.add(String.format(Locale.ROOT, "%s [vol=%.1f, whisper=%s, len=%d]",
                    playerName, volume, whispering, opusData.length));
        };
        controller.addSink(sink);

        // 1. Advance through 0 to 180 ms -> should play p1 frame 1 (at 100) and p2 frame 1 (at 150)
        controller.advanceTo(180);
        assertEquals(2, playedEvents.size());
        assertTrue(playedEvents.stream().anyMatch(s -> s.contains("PlayerOne")));
        assertTrue(playedEvents.stream().anyMatch(s -> s.contains("PlayerTwo [vol=1.0, whisper=true")));

        // 2. Mute track 1 and advance to 250 -> p1 frame 2 (at 200) should be suppressed
        playedEvents.clear();
        controller.setTrackMuted(p1, true);
        assertTrue(controller.isTrackMuted(p1));
        controller.advanceTo(250);
        assertEquals(0, playedEvents.size(), "Muted track must not emit frames");

        // 3. Unmute track 1, set track 2 volume to 1.5, advance to 600
        controller.setTrackMuted(p1, false);
        controller.setTrackVolume(p2, 1.5f);
        assertEquals(1.5f, controller.getTrackVolume(p2), 0.01);

        playedEvents.clear();
        controller.advanceTo(600);
        assertEquals(2, playedEvents.size(), "Both tracks at t=500 should be emitted");
        assertTrue(playedEvents.stream().anyMatch(s -> s.contains("PlayerTwo [vol=1.5, whisper=true")));

        // 4. Test Seeking: Seek back to 100 ms
        controller.seekTo(100);
        assertEquals(100, controller.getCurrentTime());

        // Verify active speaker detection
        Set<UUID> speakers = controller.getActiveSpeakers(500);
        assertTrue(speakers.contains(p1));
        assertTrue(speakers.contains(p2));
    }

    @Test
    @DisplayName("Dual Sync: Synchronized Visual Playback and Voice Timeline Navigation")
    public void testVisualPlaybackAndVoiceSynchronization(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("sync_replays").toString());
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("sync-mode", "Sync Mode", "", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        String sessionId = "sync-session";
        GameSession session = core.createSession(sessionId, "sync-mode", null);

        UUID uid = UUID.randomUUID();
        GameParticipant p = new GameParticipant(uid, "SyncPlayer");
        p.setPosition(new Vector3d(10, 64, 10));
        session.getPlayerManager().registerParticipant(p);

        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        // Dispatch visual block change
        session.getEventBus().dispatch(new BlockChangeEvent(sessionId, 10, 64, 10, "minecraft:stone", "minecraft:air"));

        // Record voice frame
        VoiceRecordingEngine voiceEngine = replayModule.getVoiceRecordingEngine();
        voiceEngine.recordFrame(sessionId, uid, "SyncPlayer", false, new byte[]{1, 2, 3}, 1, System.currentTimeMillis() + 50);

        recording.takeSnapshot();
        session.end(null, "Done");
        recording.finish();
        replayModule.stopRecording(sessionId);

        // Start Visual Playback (automatically loads voice controller)
        VisualPlaybackSession visualSession = replayModule.startVisualPlayback(sessionId);
        assertNotNull(visualSession);
        assertNotNull(visualSession.getVoiceController(), "VoicePlaybackController must be linked to VisualPlaybackSession");

        AtomicInteger voiceFramesPlayed = new AtomicInteger(0);
        visualSession.getVoiceController().addSink((id, name, whisper, vol, data) -> {
            voiceFramesPlayed.incrementAndGet();
        });

        // Seek visual session to 0 -> should reset voice controller to 0
        visualSession.seekTo(0);
        assertEquals(0, visualSession.getVoiceController().getCurrentTime());

        // Advance visual session to 100 ms -> should advance voice controller and play voice frame
        visualSession.advanceTo(100);
        assertEquals(100, visualSession.getVoiceController().getCurrentTime());
        assertEquals(1, voiceFramesPlayed.get(), "Synchronized visual advance must trigger voice frame playback");

        replayModule.stopVisualPlayback(sessionId);
        core.shutdown();
    }

    @Test
    @DisplayName("Disaster Recovery: Server Restart with Voice Replay Persistence")
    public void testVoicePersistenceAcrossServerRestart(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("restart_voice").toString());

        // Run 1: Record session with voice
        var core1 = CGCBootstrap.create(config);
        ReplayModule replayModule1 = new ReplayModule();
        core1.getModuleManager().registerModule(replayModule1);
        core1.getModuleManager().initializeAll();
        core1.getModuleManager().activateAll();

        core1.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("restart-mode", "Restart Mode", "", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        GameSession s1 = core1.createSession("restart-match", "restart-mode", null);
        UUID speaker = UUID.randomUUID();
        s1.getPlayerManager().registerParticipant(new GameParticipant(speaker, "RestartSpeaker"));

        RecordingSession r1 = replayModule1.startRecording(s1);
        s1.start();

        replayModule1.getVoiceRecordingEngine().recordFrame("restart-match", speaker, "RestartSpeaker", false,
                new byte[]{100, 101, 102}, 1, System.currentTimeMillis() + 50);

        s1.end(null, "Done");
        r1.finish();
        replayModule1.stopRecording("restart-match");
        core1.shutdown();

        // Run 2: Boot fresh Core instance
        var core2 = CGCBootstrap.create(config);
        ReplayModule replayModule2 = new ReplayModule();
        core2.getModuleManager().registerModule(replayModule2);
        core2.getModuleManager().initializeAll();
        core2.getModuleManager().activateAll();

        assertTrue(replayModule2.getVoiceStorage().exists("restart-match"));
        Optional<VoicePlaybackController> controllerOpt = replayModule2.loadVoicePlayback("restart-match");
        assertTrue(controllerOpt.isPresent());

        VoiceTrack track = controllerOpt.get().getTimeline().getTrack(speaker).orElseThrow();
        assertEquals("RestartSpeaker", track.getPlayerName());
        assertEquals(1, track.getFrameCount());
        assertArrayEquals(new byte[]{100, 101, 102}, track.getFrames().get(0).getOpusData());

        core2.shutdown();
    }

    @Test
    @DisplayName("Graceful Degradation: Voice Recording Disabled or SVC Absent")
    public void testGracefulDegradationWithoutVoice(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("no_voice").toString());
        config.setVoiceRecordingEnabled(false); // Voice explicitly disabled
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("degrade-mode", "Degrade Mode", "", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        GameSession session = core.createSession("no-voice-match", "degrade-mode", null);
        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        // Engine should ignore packets when disabled
        UUID uid = UUID.randomUUID();
        replayModule.getVoiceRecordingEngine().recordFrame("no-voice-match", uid, "Nobody", false,
                new byte[]{1, 2}, 1, System.currentTimeMillis());

        session.end(null, "Done");
        recording.finish();
        replayModule.stopRecording("no-voice-match");

        // Verify standard replay works
        assertTrue(replayModule.listReplayIds().contains("no-voice-match"));
        assertNotNull(replayModule.loadReplay("no-voice-match"));

        // Voice tracks must not exist
        assertFalse(replayModule.getVoiceStorage().exists("no-voice-match"));
        assertTrue(replayModule.loadVoicePlayback("no-voice-match").isEmpty());

        core.shutdown();
    }
}
