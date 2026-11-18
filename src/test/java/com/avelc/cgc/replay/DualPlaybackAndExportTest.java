package com.avelc.cgc.replay;

import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.events.world.BlockChangeEvent;
import com.avelc.cgc.core.events.world.EntityAnimationEvent;
import com.avelc.cgc.core.events.world.EntityMoveEvent;
import com.avelc.cgc.core.events.world.EntitySpawnEvent;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.modules.replay.ReplayModule;
import com.avelc.cgc.modules.replay.api.PlaybackState;
import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.modules.replay.export.mcpr.McprExporter;
import com.avelc.cgc.modules.replay.recording.RecordingSession;
import com.avelc.cgc.modules.replay.visual.VisualActor;
import com.avelc.cgc.modules.replay.visual.VisualPlaybackSession;
import com.avelc.cgc.modules.replay.visual.VisualReplayListener;
import com.avelc.cgc.shared.models.GameColor;
import com.avelc.cgc.shared.models.Vector3d;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

public class DualPlaybackAndExportTest {

    @Test
    public void testDualPlaybackAndMcprExport(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("replays").toString());
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        // Register dummy game mode
        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("dual-test", "Dual Test", "", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        GameSession session = core.createSession("dual-match-1", "dual-test", null);

        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        GameParticipant alice = new GameParticipant(p1, "Alice");
        GameParticipant bob = new GameParticipant(p2, "Bob");
        alice.setPosition(new Vector3d(10, 64, 10));
        bob.setPosition(new Vector3d(20, 64, 20));
        session.getPlayerManager().registerParticipant(alice);
        session.getPlayerManager().registerParticipant(bob);

        GameTeam team = new GameTeam("red", "Red Team", GameColor.RED);
        team.addMember(p1);
        team.addMember(p2);
        session.getTeamManager().registerTeam(team);

        // Start Recording
        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        // 1. Record movements & block change
        session.getEventBus().dispatch(new EntitySpawnEvent(session.getId(), 101, p1, "Alice", "player", new Vector3d(10, 64, 10), 0f, 0f));
        session.getEventBus().dispatch(new EntityMoveEvent(session.getId(), 101, new Vector3d(12, 64, 15), 45f, 0f, 45f, true, false, true));
        session.getEventBus().dispatch(new BlockChangeEvent(session.getId(), 12, 64, 16, "minecraft:stone", "minecraft:air"));
        session.getEventBus().dispatch(new EntityAnimationEvent(session.getId(), 101, EntityAnimationEvent.SWING_MAIN_HAND));

        recording.takeSnapshot();

        // 2. End match
        session.end(team.getId(), "Victory");
        recording.finish();

        assertTrue(replayModule.listReplayIds().contains("dual-match-1"));

        // ==========================================
        // Test A: Analytical Playback
        // ==========================================
        ReplayController analyticalController = replayModule.loadReplay("dual-match-1");
        assertNotNull(analyticalController);
        assertEquals(PlaybackState.IDLE, analyticalController.getState());
        analyticalController.play();
        assertEquals(PlaybackState.PLAYING, analyticalController.getState());

        // ==========================================
        // Test B: Visual In-Game Playback Session
        // ==========================================
        VisualPlaybackSession visualSession = replayModule.startVisualPlayback("dual-match-1");
        assertNotNull(visualSession);

        AtomicBoolean resetCalled = new AtomicBoolean(false);
        AtomicInteger blockChangeCount = new AtomicInteger(0);

        visualSession.addListener(new VisualReplayListener() {
            @Override public void onActorSpawn(VisualActor actor) {}
            @Override public void onActorMove(VisualActor actor) {}
            @Override public void onActorDespawn(int entityId) {}
            @Override public void onBlockChange(int x, int y, int z, String blockId) {
                blockChangeCount.incrementAndGet();
            }
            @Override public void onAnimation(int entityId, int animationId) {}
            @Override public void onWorldReset(Map<String, String> blocks, Collection<VisualActor> actors) {
                resetCalled.set(true);
            }
            @Override public void onTimeUpdate(long timestampMs) {}
            @Override public void onStateChange(PlaybackState state) {}
        });

        // Test visual seeking
        visualSession.seekTo(0);
        assertTrue(resetCalled.get());
        assertEquals(2, visualSession.getActors().size());

        // Test block change in visual sandbox
        visualSession.applyBlockChange(12, 64, 16, "minecraft:stone");
        assertEquals("minecraft:stone", visualSession.getModifiedBlocks().get("12,64,16"));
        assertEquals(1, blockChangeCount.get());

        // ==========================================
        // Test C: ReplayMod .mcpr Export & Verification
        // ==========================================
        Path mcprFile = tempDir.resolve("exported_match.mcpr");
        Path resultPath = replayModule.exportToMcpr("dual-match-1", mcprFile);
        assertEquals(mcprFile, resultPath);
        assertTrue(Files.exists(mcprFile));
        assertTrue(Files.size(mcprFile) > 0);

        // Validate .mcpr with official ReplayMod validation logic
        boolean isValidMcpr = replayModule.validateMcpr(mcprFile);
        assertTrue(isValidMcpr, "Exported .mcpr must be 100% structurally valid for ReplayMod");

        // Inspect zip internals directly
        try (ZipFile zip = new ZipFile(mcprFile.toFile())) {
            assertNotNull(zip.getEntry("metaData.json"));
            assertNotNull(zip.getEntry("recording.tmcpr"));
            assertNotNull(zip.getEntry("recording.tmcpr.crc32"));
            assertNotNull(zip.getEntry("markers.json"));
            assertNotNull(zip.getEntry("mods.json"));

            // Check metaData.json content
            try (Reader reader = new InputStreamReader(zip.getInputStream(zip.getEntry("metaData.json")), StandardCharsets.UTF_8)) {
                String content = new String(zip.getInputStream(zip.getEntry("metaData.json")).readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(content.contains("\"fileFormat\": \"MCPR\""));
                assertTrue(content.contains("\"protocol\": 767"));
                assertTrue(content.contains("\"mcversion\": \"1.21.1\""));
                assertTrue(content.contains("\"fileFormatVersion\": 14"));
            }

            // Check markers.json content
            try (Reader reader = new InputStreamReader(zip.getInputStream(zip.getEntry("markers.json")), StandardCharsets.UTF_8)) {
                String markersContent = new String(zip.getInputStream(zip.getEntry("markers.json")).readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(markersContent.contains("Match Start"));
            }
        }

        replayModule.stopVisualPlayback("dual-match-1");
        core.shutdown();
    }
}
