package com.avelc.cgc.replay;

import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.events.standard.PlayerDiedEvent;
import com.avelc.cgc.core.events.standard.PlayerJoinedEvent;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.modules.replay.ReplayModule;
import com.avelc.cgc.modules.replay.api.PlaybackState;
import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.modules.replay.model.RecordedEvent;
import com.avelc.cgc.modules.replay.model.RecordedSnapshot;
import com.avelc.cgc.modules.replay.recording.RecordingConfig;
import com.avelc.cgc.modules.replay.recording.RecordingSession;
import com.avelc.cgc.modules.replay.serialization.BinaryReplaySerializer;
import com.avelc.cgc.modules.replay.storage.FileReplayStorage;
import com.avelc.cgc.shared.models.GameColor;
import com.avelc.cgc.shared.models.Vector3d;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class ReplayModuleTest {

    @TempDir
    Path tempDir;

    private BinaryReplaySerializer serializer;
    private FileReplayStorage storage;

    @BeforeEach
    public void setup() {
        serializer = new BinaryReplaySerializer();
        storage = new FileReplayStorage(tempDir.resolve("replays"));
    }

    @Test
    public void testEventSerializationAndChecksum() throws IOException {
        List<RecordedEvent> events = new ArrayList<>();
        events.add(new RecordedEvent("e1", "s1", 100, 1, "PlayerJoinedEvent", "payload1".getBytes()));
        events.add(new RecordedEvent("e2", "s1", 200, 2, "PlayerDiedEvent", "payload2".getBytes()));

        byte[] serialized = serializer.serializeEvents(events);
        assertNotNull(serialized);
        assertTrue(serialized.length > 0);

        List<RecordedEvent> deserialized = serializer.deserializeEvents(serialized);
        assertEquals(2, deserialized.size());
        assertEquals("e1", deserialized.get(0).getEventId());
        assertEquals("PlayerJoinedEvent", deserialized.get(0).getEventType());
        assertEquals("e2", deserialized.get(1).getEventId());
        assertEquals("PlayerDiedEvent", deserialized.get(1).getEventType());
    }

    @Test
    public void testCorruptedDataRejection() throws IOException {
        List<RecordedEvent> events = List.of(
                new RecordedEvent("e1", "s1", 100, 1, "TestEvent", "payload".getBytes())
        );
        byte[] serialized = serializer.serializeEvents(events);

        // Corrupt a byte in the payload
        serialized[serialized.length - 12] ^= 0xFF;

        assertThrows(IOException.class, () -> serializer.deserializeEvents(serialized));
    }

    @Test
    public void testRecordingAndPlaybackWithSeeking() throws Exception {
        var core = CGCBootstrap.create(new CoreConfig());
        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        // Register dummy game
        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("test", "Test", "desc", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        GameSession session = core.createSession("test-match-1", "test", null);

        // Setup participants & teams
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        GameParticipant part1 = new GameParticipant(p1, "Alice");
        GameParticipant part2 = new GameParticipant(p2, "Bob");
        session.getPlayerManager().registerParticipant(part1);
        session.getPlayerManager().registerParticipant(part2);

        GameTeam team = new GameTeam("red", "Red Team", GameColor.RED);
        team.addMember(p1);
        team.addMember(p2);
        session.getTeamManager().registerTeam(team);

        // Start recording
        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        // Simulate match progress & events
        part1.setState(ParticipantState.ALIVE);
        part1.setPosition(new Vector3d(10, 64, 10));
        part2.setState(ParticipantState.ALIVE);
        part2.setPosition(new Vector3d(20, 64, 20));

        session.getEventBus().dispatch(new PlayerJoinedEvent(session.getId(), p1, "Alice"));
        session.getEventBus().dispatch(new PlayerJoinedEvent(session.getId(), p2, "Bob"));

        // Take snapshot 1
        recording.takeSnapshot();

        // Player 2 dies
        part2.setState(ParticipantState.DEAD);
        part1.getStats().incrementKills();
        part2.getStats().incrementDeaths();
        session.getEventBus().dispatch(new PlayerDiedEvent(session.getId(), p2, p1, "Alice killed Bob"));

        // Take snapshot 2
        recording.takeSnapshot();

        // End match
        session.end(team.getId(), "Victory");
        recording.finish();

        // Verify replay files were written
        assertTrue(replayModule.listReplayIds().contains("test-match-1"));

        // Load replay
        ReplayController controller = replayModule.loadReplay("test-match-1");
        assertNotNull(controller);
        assertEquals(PlaybackState.IDLE, controller.getState());

        controller.play();
        assertEquals(PlaybackState.PLAYING, controller.getState());

        // Test seeking backward to beginning (where Bob was still alive)
        controller.seek(0);
        assertEquals(0, controller.getCurrentTime());

        // Test seeking forward to end (where Bob is dead and Alice has 1 kill)
        controller.seek(controller.getDuration());
        assertEquals(controller.getDuration(), controller.getCurrentTime());

        GameParticipant loadedP1 = controller.getContext().getPlayerManager().getParticipant(p1).orElse(null);
        assertNotNull(loadedP1);
        assertEquals(1, loadedP1.getStats().getKills());

        GameParticipant loadedP2 = controller.getContext().getPlayerManager().getParticipant(p2).orElse(null);
        assertNotNull(loadedP2);
        assertEquals(ParticipantState.DEAD, loadedP2.getState());

        controller.pause();
        assertEquals(PlaybackState.PAUSED, controller.getState());

        controller.stop();
        assertEquals(PlaybackState.STOPPED, controller.getState());

        core.shutdown();
    }
}
