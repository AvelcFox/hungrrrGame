package com.avelc.cgc.replay;

import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.events.world.BlockChangeEvent;
import com.avelc.cgc.core.events.world.EntityMoveEvent;
import com.avelc.cgc.core.events.world.EntitySpawnEvent;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.modules.replay.ReplayModule;
import com.avelc.cgc.modules.replay.api.PlaybackState;
import com.avelc.cgc.modules.replay.recording.RecordingSession;
import com.avelc.cgc.modules.replay.visual.VisualActor;
import com.avelc.cgc.modules.replay.visual.VisualPlaybackSession;
import com.avelc.cgc.modules.replay.visual.VisualReplayListener;
import com.avelc.cgc.shared.models.GameColor;
import com.avelc.cgc.shared.models.Vector3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CGC Replay — Production Load and Stress Test Suite")
public class ReplayLoadAndStressTest {

    @Test
    @DisplayName("Stress Test: 16 Concurrent Recording Matches")
    public void testConcurrentRecordingStress(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("stress_replays").toString());
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("stress-mode", "Stress Mode", "", 1, 100),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        int matchCount = 16;
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<?>> futures = new ArrayList<>();
        long startMs = System.currentTimeMillis();

        for (int i = 0; i < matchCount; i++) {
            final int matchId = i;
            futures.add(pool.submit(() -> {
                String sessionId = "stress-session-" + matchId;
                GameSession session = core.createSession(sessionId, "stress-mode", null);

                UUID uid = UUID.randomUUID();
                GameParticipant p = new GameParticipant(uid, "Player_" + matchId);
                p.setPosition(new Vector3d(matchId * 10, 64, matchId * 10));
                session.getPlayerManager().registerParticipant(p);

                GameTeam team = new GameTeam("team_" + matchId, "Team " + matchId, GameColor.BLUE);
                team.addMember(uid);
                session.getTeamManager().registerTeam(team);

                RecordingSession recording = replayModule.startRecording(session);
                session.start();

                // Dispatch bursts of events
                for (int e = 0; e < 250; e++) {
                    session.getEventBus().dispatch(new EntityMoveEvent(
                            sessionId, matchId,
                            new Vector3d(matchId * 10 + (e * 0.1), 64, matchId * 10 + (e * 0.1)),
                            45f, 0f, 45f, true, false, false
                    ));
                    if (e % 25 == 0) {
                        session.getEventBus().dispatch(new BlockChangeEvent(
                                sessionId, matchId, 64, e, "minecraft:stone", "minecraft:air"
                        ));
                    }
                }

                recording.takeSnapshot();
                session.end(team.getId(), "Victory");
                recording.finish();
                return null;
            }));
        }

        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        long durationMs = System.currentTimeMillis() - startMs;
        System.out.printf("[Stress Test] 16 concurrent matches recorded in %d ms (%d total events processed)%n",
                durationMs, matchCount * 260);

        List<String> replayIds = replayModule.listReplayIds();
        assertEquals(matchCount, replayIds.size(), "All 16 concurrent replays must be persisted");

        core.shutdown();
    }

    @Test
    @DisplayName("High Density Stress: 10,000 Block Changes and 100 Entities")
    public void testHighDensityBlockAndEntityStream(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("density_replays").toString());
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("density-mode", "Density Mode", "", 1, 100),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        GameSession session = core.createSession("density-session", "density-mode", null);
        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        long startMem = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        long startTime = System.nanoTime();

        // 1. Spawn 100 entities
        for (int i = 1; i <= 100; i++) {
            session.getEventBus().dispatch(new EntitySpawnEvent(
                    session.getId(), i, UUID.randomUUID(), "Entity_" + i, "zombie",
                    new Vector3d(i, 64, i), 0f, 0f
            ));
        }

        // 2. Stream 10,000 block changes
        int totalBlocks = 10_000;
        for (int b = 0; b < totalBlocks; b++) {
            session.getEventBus().dispatch(new BlockChangeEvent(
                    session.getId(), b % 100, 64 + (b / 1000), b / 100,
                    "minecraft:obsidian", "minecraft:air"
            ));
        }

        recording.takeSnapshot();
        session.end(null, "Test End");
        recording.finish();

        long elapsedMs = (System.nanoTime() - startTime) / 1_000_000;
        long endMem = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        long memDeltaMb = Math.max(0, (endMem - startMem) / (1024 * 1024));

        System.out.printf("[High Density] Recorded 10,000 blocks and 100 entities in %d ms (Mem delta: ~%d MB)%n",
                elapsedMs, memDeltaMb);

        assertTrue(elapsedMs < 10_000, "10,000 block recordings must complete under 10 seconds");

        // Verify storage size
        Path eventsFile = tempDir.resolve("density_replays").resolve("density-session").resolve("events.dat");
        assertTrue(Files.exists(eventsFile));
        long fileSizeKb = Files.size(eventsFile) / 1024;
        System.out.printf("[High Density] events.dat size: %d KB%n", fileSizeKb);
        assertTrue(fileSizeKb > 0);

        core.shutdown();
    }

    @Test
    @DisplayName("Rapid Timeline Seeking Benchmark (100 Seeks)")
    public void testRapidSeekingBenchmark(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("seek_replays").toString());
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("seek-mode", "Seek Mode", "", 1, 100),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        GameSession session = core.createSession("seek-session", "seek-mode", null);
        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        // Produce a 50-step timeline with snapshots
        for (int step = 0; step < 50; step++) {
            session.getEventBus().dispatch(new BlockChangeEvent(
                    session.getId(), step, 64, step, "minecraft:stone", "minecraft:air"
            ));
            if (step % 5 == 0) {
                recording.takeSnapshot();
            }
        }
        session.end(null, "Done");
        recording.finish();

        VisualPlaybackSession visualSession = replayModule.startVisualPlayback("seek-session");
        assertNotNull(visualSession);

        AtomicInteger resets = new AtomicInteger(0);
        visualSession.addListener(new VisualReplayListener() {
            @Override public void onActorSpawn(VisualActor actor) {}
            @Override public void onActorMove(VisualActor actor) {}
            @Override public void onActorDespawn(int entityId) {}
            @Override public void onBlockChange(int x, int y, int z, String blockId) {}
            @Override public void onAnimation(int entityId, int animationId) {}
            @Override public void onWorldReset(Map<String, String> blocks, Collection<VisualActor> actors) {
                resets.incrementAndGet();
            }
            @Override public void onTimeUpdate(long timestampMs) {}
            @Override public void onStateChange(PlaybackState state) {}
        });

        long startSeek = System.nanoTime();
        int seekCount = 100;
        Random rnd = new Random(42);

        for (int i = 0; i < seekCount; i++) {
            long targetMs = rnd.nextInt(5000);
            visualSession.seekTo(targetMs);
        }

        long seekDurationNs = System.nanoTime() - startSeek;
        double avgSeekMs = (seekDurationNs / (double) seekCount) / 1_000_000.0;
        System.out.printf("[Rapid Seeking] Executed 100 seeks. Total: %.2f ms, Avg per seek: %.3f ms%n",
                seekDurationNs / 1_000_000.0, avgSeekMs);

        assertTrue(avgSeekMs < 15.0, "Average seek time must be under 15ms (found: " + avgSeekMs + " ms)");
        assertTrue(resets.get() >= seekCount, "World reset callback must be triggered on seeks");

        replayModule.stopVisualPlayback("seek-session");
        core.shutdown();
    }
}
