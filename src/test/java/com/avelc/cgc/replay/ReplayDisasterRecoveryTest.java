package com.avelc.cgc.replay;

import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.events.world.BlockChangeEvent;
import com.avelc.cgc.core.events.world.EntityMoveEvent;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.modules.replay.ReplayModule;
import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.modules.replay.export.mcpr.McprExporter;
import com.avelc.cgc.modules.replay.model.ReplayMetadata;
import com.avelc.cgc.modules.replay.recording.RecordingSession;
import com.avelc.cgc.modules.replay.storage.FileReplayStorage;
import com.avelc.cgc.modules.replay.visual.VisualPlaybackSession;
import com.avelc.cgc.shared.models.GameColor;
import com.avelc.cgc.shared.models.Vector3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CGC Replay — Disaster Recovery and Fault Tolerance Audit")
public class ReplayDisasterRecoveryTest {

    @Test
    @DisplayName("Disaster: Mid-Recording Process Kill (Un-finalized Session Recovery)")
    public void testMidRecordingKillRecovery(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("crash_replays").toString());
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("crash-test", "Crash Test", "", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        GameSession session = core.createSession("crashed-session", "crash-test", null);
        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        session.getEventBus().dispatch(new BlockChangeEvent(session.getId(), 0, 64, 0, "minecraft:stone", "minecraft:air"));

        // SIMULATE HARD SIGKILL / SUDDEN POWER LOSS:
        // We simulate an unfinalized session directory where events/temp files were written
        // but manifest.json was never written because the process died abruptly.
        Path crashDir = tempDir.resolve("crash_replays").resolve("crashed-session");
        Files.createDirectories(crashDir);
        Files.write(crashDir.resolve("events.dat"), new byte[]{1, 2, 3, 4}); // partial bytes

        // Restart server with fresh Core on the storage directory
        var restartedCore = CGCBootstrap.create(config);
        ReplayModule restartedReplayModule = new ReplayModule();
        restartedCore.getModuleManager().registerModule(restartedReplayModule);
        restartedCore.getModuleManager().initializeAll();
        restartedCore.getModuleManager().activateAll();

        // Storage should gracefully recognize that "crashed-session" has no manifest and is incomplete
        FileReplayStorage storage = new FileReplayStorage(tempDir.resolve("crash_replays"));
        assertFalse(storage.exists("crashed-session"), "Unfinalized crashed session without manifest must not be reported as a valid complete replay");

        // Attempting to load crashed replay should fail gracefully without crashing
        assertThrows(Exception.class, () -> restartedReplayModule.loadReplay("crashed-session"));

        restartedCore.shutdown();
    }

    @Test
    @DisplayName("Disaster: Corrupted Binary Events (Bit Flip & CRC32 Failure)")
    public void testCorruptedBinaryEventsDetection(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("corrupt_replays").toString());
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("corrupt-test", "Corrupt Test", "", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        GameSession session = core.createSession("corrupt-session", "corrupt-test", null);
        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        for (int i = 0; i < 20; i++) {
            session.getEventBus().dispatch(new BlockChangeEvent(session.getId(), i, 64, i, "minecraft:stone", "minecraft:air"));
        }
        recording.takeSnapshot();
        session.end(null, "Done");
        recording.finish();

        Path eventsFile = tempDir.resolve("corrupt_replays").resolve("corrupt-session").resolve("events.dat");
        assertTrue(Files.exists(eventsFile));
        byte[] originalBytes = Files.readAllBytes(eventsFile);

        // Introduce bit flip inside event payload (offset 25)
        byte[] corruptBytes = originalBytes.clone();
        corruptBytes[25] ^= 0xFF;
        Files.write(eventsFile, corruptBytes, StandardOpenOption.TRUNCATE_EXISTING);

        // Attempting to load replay must detect CRC mismatch and throw IOException/StorageException
        Exception ex = assertThrows(Exception.class, () -> replayModule.loadReplay("corrupt-session"));
        assertTrue(ex.getMessage().contains("CRC32 mismatch") || ex.getCause().getMessage().contains("CRC32 mismatch"),
                "Exception must explicitly indicate CRC32 corruption");

        core.shutdown();
    }

    @Test
    @DisplayName("Disaster: Corrupted .mcpr Package Detection")
    public void testCorruptedMcprRejection(@TempDir Path tempDir) throws Exception {
        // 1. Truncated .mcpr file (empty or incomplete)
        Path truncatedFile = tempDir.resolve("truncated.mcpr");
        Files.write(truncatedFile, new byte[]{0x50, 0x4B, 0x03, 0x04}); // partial ZIP header
        assertFalse(McprExporter.validateMcpr(truncatedFile), "Truncated .mcpr must be rejected");

        // 2. Corrupted CRC32 in .mcpr
        Path corruptCrcFile = tempDir.resolve("corrupt_crc.mcpr");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(corruptCrcFile))) {
            zos.putNextEntry(new ZipEntry("metaData.json"));
            zos.write("{\"fileFormat\":\"MCPR\",\"fileFormatVersion\":14,\"protocol\":767}".getBytes());
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry("recording.tmcpr"));
            zos.write(new byte[]{0, 0, 0, 10, 0, 0, 0, 1, 0});
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry("recording.tmcpr.crc32"));
            zos.write("99999999".getBytes()); // Invalid CRC
            zos.closeEntry();
        }

        assertFalse(McprExporter.validateMcpr(corruptCrcFile),
                "Mismatched CRC32 inside .mcpr must be rejected by validator");
    }

    @Test
    @DisplayName("Lifecycle Recovery: Persistent Replay Loading After Server Restart")
    public void testCleanServerRestartReplayPersistence(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("persist_replays").toString());

        // --- Run 1: Record 2 matches ---
        var core1 = CGCBootstrap.create(config);
        ReplayModule replayModule1 = new ReplayModule();
        core1.getModuleManager().registerModule(replayModule1);
        core1.getModuleManager().initializeAll();
        core1.getModuleManager().activateAll();

        core1.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("persist-mode", "Persist Mode", "", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        GameSession s1 = core1.createSession("match-alpha", "persist-mode", null);
        RecordingSession r1 = replayModule1.startRecording(s1);
        s1.start();
        s1.end(null, "Victory");
        r1.finish();

        GameSession s2 = core1.createSession("match-beta", "persist-mode", null);
        RecordingSession r2 = replayModule1.startRecording(s2);
        s2.start();
        s2.end(null, "Victory");
        r2.finish();

        core1.shutdown();

        // --- Run 2: Boot new Core instance ---
        var core2 = CGCBootstrap.create(config);
        ReplayModule replayModule2 = new ReplayModule();
        core2.getModuleManager().registerModule(replayModule2);
        core2.getModuleManager().initializeAll();
        core2.getModuleManager().activateAll();

        List<String> loadedReplays = replayModule2.listReplayIds();
        assertEquals(2, loadedReplays.size());
        assertTrue(loadedReplays.contains("match-alpha"));
        assertTrue(loadedReplays.contains("match-beta"));

        // Verify controllers work immediately after restart
        ReplayController controllerAlpha = replayModule2.loadReplay("match-alpha");
        assertNotNull(controllerAlpha);

        VisualPlaybackSession visualBeta = replayModule2.startVisualPlayback("match-beta");
        assertNotNull(visualBeta);
        replayModule2.stopVisualPlayback("match-beta");

        core2.shutdown();
    }
}
