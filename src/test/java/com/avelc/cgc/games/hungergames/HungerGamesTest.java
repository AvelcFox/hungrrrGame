package com.avelc.cgc.games.hungergames;

import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.lifecycle.SessionState;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.core.teams.TeamState;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.games.hungergames.events.HGLeaderDiedEvent;
import com.avelc.cgc.games.hungergames.events.HGPlayerRespawnedEvent;
import com.avelc.cgc.games.hungergames.events.HGVictoryEvent;
import com.avelc.cgc.modules.replay.ReplayModule;
import com.avelc.cgc.modules.replay.api.PlaybackState;
import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.shared.models.GameColor;
import com.avelc.cgc.shared.models.Vector3d;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

public class HungerGamesTest {

    @Test
    public void testHungerGamesFullMatchFlowAndLeaderMechanic(@TempDir Path tempDir) throws Exception {
        CoreConfig coreConfig = new CoreConfig();
        coreConfig.setReplayStoragePath(tempDir.resolve("replays").toString());
        var core = CGCBootstrap.create(coreConfig);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        HGConfig hgConfig = new HGConfig();
        hgConfig.setDebugMode(true); // Fast phase durations for testing

        HungerGamesLogic logic = new HungerGamesLogic(hgConfig);
        core.registerGameMode(new HungerGamesDescriptor(), () -> logic);

        GameSession session = core.createSession("hg-match-test", HungerGamesDescriptor.ID, hgConfig.getNode());
        assertEquals(SessionState.WAITING, session.getState());

        // Setup Team Red (Leader: Alice, Member: Charlie)
        UUID aliceId = UUID.randomUUID();
        UUID charlieId = UUID.randomUUID();
        GameParticipant alice = new GameParticipant(aliceId, "Alice");
        GameParticipant charlie = new GameParticipant(charlieId, "Charlie");
        alice.setPosition(new Vector3d(100, 64, 100));
        charlie.setPosition(new Vector3d(102, 64, 100));
        session.getPlayerManager().registerParticipant(alice);
        session.getPlayerManager().registerParticipant(charlie);

        GameTeam redTeam = new GameTeam("red", "Red Foxes", GameColor.RED);
        redTeam.addMember(aliceId);
        redTeam.addMember(charlieId);
        redTeam.setLeaderId(aliceId);
        session.getTeamManager().registerTeam(redTeam);

        // Setup Team Blue (Leader: Bob, Member: Dave)
        UUID bobId = UUID.randomUUID();
        UUID daveId = UUID.randomUUID();
        GameParticipant bob = new GameParticipant(bobId, "Bob");
        GameParticipant dave = new GameParticipant(daveId, "Dave");
        bob.setPosition(new Vector3d(-100, 64, -100));
        dave.setPosition(new Vector3d(-102, 64, -100));
        session.getPlayerManager().registerParticipant(bob);
        session.getPlayerManager().registerParticipant(dave);

        GameTeam blueTeam = new GameTeam("blue", "Blue Dragons", GameColor.BLUE);
        blueTeam.addMember(bobId);
        blueTeam.addMember(daveId);
        blueTeam.setLeaderId(bobId);
        session.getTeamManager().registerTeam(blueTeam);

        // Track events
        List<String> eventLog = new ArrayList<>();
        session.getEventBus().subscribe(HGLeaderDiedEvent.class, e -> eventLog.add("LEADER_DIED:" + e.getLeaderName()));
        session.getEventBus().subscribe(HGPlayerRespawnedEvent.class, e -> eventLog.add("RESPAWNED:" + e.getPlayerId()));
        session.getEventBus().subscribe(HGVictoryEvent.class, e -> eventLog.add("VICTORY:" + e.getWinningTeamName()));

        // Start match (auto-records via ReplayModule)
        session.start();
        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals("Подготовка", session.getCurrentPhase().getName());

        // 1. Test Compass Mechanic
        Vector3d charlieCompass = logic.getCompassMechanic().getTargetLocation(charlieId);
        assertEquals(alice.getPosition(), charlieCompass);

        // 2. Test Teammate Death & 5s Respawn (Charlie dies)
        logic.onPlayerDeath(session, charlie, bob);
        assertEquals(ParticipantState.RESPAWNING, charlie.getState());
        assertEquals(1, bob.getStats().getKills());
        assertEquals(1, charlie.getStats().getDeaths());

        // Advance ticks for respawn delay (5 seconds * 20 = 100 ticks)
        for (int i = 0; i < 100; i++) {
            session.tick();
        }
        assertEquals(ParticipantState.ALIVE, charlie.getState());
        assertTrue(eventLog.contains("RESPAWNED:" + charlieId));

        // 3. Test Leader Death (Alice dies)
        logic.onPlayerDeath(session, alice, bob);
        assertNull(redTeam.getLeaderId());
        assertEquals(ParticipantState.SPECTATING, alice.getState());
        assertTrue(eventLog.contains("LEADER_DIED:Alice"));

        // Charlie's compass should now point to center (0, 64, 0) since leader is dead
        Vector3d compassAfterLeaderDeath = logic.getCompassMechanic().getTargetLocation(charlieId);
        assertEquals(new Vector3d(0, 64, 0), compassAfterLeaderDeath);

        // 4. Charlie dies after leader death -> permanent elimination!
        logic.onPlayerDeath(session, charlie, dave);
        assertEquals(ParticipantState.SPECTATING, charlie.getState());
        assertEquals(TeamState.ELIMINATED, redTeam.getState());

        // 5. Blue Team is the only surviving team -> VICTORY!
        assertTrue(eventLog.stream().anyMatch(msg -> msg.startsWith("VICTORY:Blue Dragons")));
        assertEquals(SessionState.FINISHED, session.getState());

        // 6. Verify Replay is saved and valid
        assertTrue(replayModule.listReplayIds().contains("hg-match-test"));

        ReplayController controller = replayModule.loadReplay("hg-match-test");
        assertNotNull(controller);
        assertEquals("hg-match-test", controller.getContext().getManifest().getSessionId());

        // Replay seeking to end shows Blue Dragons won
        controller.seek(controller.getDuration());
        assertEquals(PlaybackState.IDLE, controller.getState());

        core.shutdown();
    }
}
