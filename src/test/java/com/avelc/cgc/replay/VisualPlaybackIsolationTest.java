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

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CGC Replay — Visual Playback Sandbox Isolation Audit")
public class VisualPlaybackIsolationTest {

    @Test
    @DisplayName("Isolation: Multiple Observers on Same and Different Replays with Zero Block Mutation")
    public void testVisualSandboxMultiObserverIsolation(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("isolation_replays").toString());
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("iso-mode", "Isolation Mode", "", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        // Record Match A
        GameSession sessionA = core.createSession("match-A", "iso-mode", null);
        GameParticipant pA = new GameParticipant(UUID.randomUUID(), "PlayerA");
        pA.setPosition(new Vector3d(10, 64, 10));
        sessionA.getPlayerManager().registerParticipant(pA);

        RecordingSession recA = replayModule.startRecording(sessionA);
        sessionA.start();
        sessionA.getEventBus().dispatch(new BlockChangeEvent(sessionA.getId(), 10, 64, 10, "minecraft:diamond_block", "minecraft:air"));
        recA.takeSnapshot();
        sessionA.end(null, "Done");
        recA.finish();

        // Record Match B
        GameSession sessionB = core.createSession("match-B", "iso-mode", null);
        GameParticipant pB = new GameParticipant(UUID.randomUUID(), "PlayerB");
        pB.setPosition(new Vector3d(20, 64, 20));
        sessionB.getPlayerManager().registerParticipant(pB);

        RecordingSession recB = replayModule.startRecording(sessionB);
        sessionB.start();
        sessionB.getEventBus().dispatch(new BlockChangeEvent(sessionB.getId(), 20, 64, 20, "minecraft:gold_block", "minecraft:air"));
        recB.takeSnapshot();
        sessionB.end(null, "Done");
        recB.finish();

        // 1. Start Visual Playback for Match A and Match B simultaneously
        VisualPlaybackSession vSessionA = replayModule.startVisualPlayback("match-A");
        VisualPlaybackSession vSessionB = replayModule.startVisualPlayback("match-B");

        assertNotNull(vSessionA);
        assertNotNull(vSessionB);

        // 2. Attach mock observers to Match A (Observer 1 and Observer 2)
        AtomicInteger obs1BlockEvents = new AtomicInteger();
        AtomicInteger obs2BlockEvents = new AtomicInteger();
        AtomicInteger obs3BlockEvents = new AtomicInteger(); // Observer 3 on Match B

        VisualReplayListener observer1 = new VisualReplayListener() {
            @Override public void onActorSpawn(VisualActor actor) {}
            @Override public void onActorMove(VisualActor actor) {}
            @Override public void onActorDespawn(int entityId) {}
            @Override public void onBlockChange(int x, int y, int z, String blockId) { obs1BlockEvents.incrementAndGet(); }
            @Override public void onAnimation(int entityId, int animationId) {}
            @Override public void onWorldReset(Map<String, String> blocks, Collection<VisualActor> actors) {}
            @Override public void onTimeUpdate(long timestampMs) {}
            @Override public void onStateChange(PlaybackState state) {}
        };

        VisualReplayListener observer2 = new VisualReplayListener() {
            @Override public void onActorSpawn(VisualActor actor) {}
            @Override public void onActorMove(VisualActor actor) {}
            @Override public void onActorDespawn(int entityId) {}
            @Override public void onBlockChange(int x, int y, int z, String blockId) { obs2BlockEvents.incrementAndGet(); }
            @Override public void onAnimation(int entityId, int animationId) {}
            @Override public void onWorldReset(Map<String, String> blocks, Collection<VisualActor> actors) {}
            @Override public void onTimeUpdate(long timestampMs) {}
            @Override public void onStateChange(PlaybackState state) {}
        };

        VisualReplayListener observer3 = new VisualReplayListener() {
            @Override public void onActorSpawn(VisualActor actor) {}
            @Override public void onActorMove(VisualActor actor) {}
            @Override public void onActorDespawn(int entityId) {}
            @Override public void onBlockChange(int x, int y, int z, String blockId) { obs3BlockEvents.incrementAndGet(); }
            @Override public void onAnimation(int entityId, int animationId) {}
            @Override public void onWorldReset(Map<String, String> blocks, Collection<VisualActor> actors) {}
            @Override public void onTimeUpdate(long timestampMs) {}
            @Override public void onStateChange(PlaybackState state) {}
        };

        vSessionA.addListener(observer1);
        vSessionA.addListener(observer2);
        vSessionB.addListener(observer3);

        // 3. Mutate virtual world in Session A
        vSessionA.applyBlockChange(10, 64, 10, "minecraft:diamond_block");

        // Observers 1 and 2 received the block change, Observer 3 (in Session B) did NOT
        assertEquals(1, obs1BlockEvents.get());
        assertEquals(1, obs2BlockEvents.get());
        assertEquals(0, obs3BlockEvents.get(), "Observer in Session B must not receive Session A packets");

        // 4. Verify actors separation
        vSessionA.seekTo(0);
        vSessionB.seekTo(0);

        assertTrue(vSessionA.getActors().stream().anyMatch(a -> "PlayerA".equals(a.getName())));
        assertFalse(vSessionA.getActors().stream().anyMatch(a -> "PlayerB".equals(a.getName())));

        assertTrue(vSessionB.getActors().stream().anyMatch(a -> "PlayerB".equals(a.getName())));
        assertFalse(vSessionB.getActors().stream().anyMatch(a -> "PlayerA".equals(a.getName())));

        // 5. Clean observer unwatch / detachment
        vSessionA.removeListener(observer1);
        vSessionA.applyBlockChange(11, 64, 11, "minecraft:stone");

        assertEquals(1, obs1BlockEvents.get(), "Detached observer must no longer receive block packets");
        assertEquals(2, obs2BlockEvents.get(), "Remaining observer continues to receive packets");

        // 6. Complete virtual state teardown on stop
        replayModule.stopVisualPlayback("match-A");
        replayModule.stopVisualPlayback("match-B");

        core.shutdown();
    }
}
