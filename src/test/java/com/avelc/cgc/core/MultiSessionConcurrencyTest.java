package com.avelc.cgc.core;

import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.lifecycle.SessionState;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.games.hungergames.HungerGamesDescriptor;
import com.avelc.cgc.games.hungergames.HungerGamesLogic;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.shared.models.GameColor;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MultiSessionConcurrencyTest {

    @Test
    public void testConcurrentIndependentSessions() {
        var core = CGCBootstrap.create(new CoreConfig());

        core.registerGameMode(new HungerGamesDescriptor(), () -> new HungerGamesLogic(new HGConfig()));

        GameSession session1 = core.createSession("session-arena-1", HungerGamesDescriptor.ID, null);
        GameSession session2 = core.createSession("session-arena-2", HungerGamesDescriptor.ID, null);

        assertNotEquals(session1.getId(), session2.getId());

        // Session 1 setup
        UUID p1 = UUID.randomUUID();
        session1.getPlayerManager().registerParticipant(new GameParticipant(p1, "Player1"));
        GameTeam t1 = new GameTeam("red", "Red", GameColor.RED);
        t1.addMember(p1);
        session1.getTeamManager().registerTeam(t1);

        // Session 2 setup
        UUID p2 = UUID.randomUUID();
        session2.getPlayerManager().registerParticipant(new GameParticipant(p2, "Player2"));
        GameTeam t2 = new GameTeam("blue", "Blue", GameColor.BLUE);
        t2.addMember(p2);
        session2.getTeamManager().registerTeam(t2);

        // Verify player 1 is ONLY in session 1
        assertTrue(session1.getPlayerManager().getParticipant(p1).isPresent());
        assertFalse(session2.getPlayerManager().getParticipant(p1).isPresent());

        // Verify player 2 is ONLY in session 2
        assertFalse(session1.getPlayerManager().getParticipant(p2).isPresent());
        assertTrue(session2.getPlayerManager().getParticipant(p2).isPresent());

        // Start session 1, keep session 2 waiting
        session1.start();
        assertEquals(SessionState.RUNNING, session1.getState());
        assertEquals(SessionState.WAITING, session2.getState());

        // Ticking core ticks session 1 without forcing session 2 into RUNNING
        core.tick();
        assertEquals(SessionState.RUNNING, session1.getState());
        assertEquals(SessionState.WAITING, session2.getState());

        // Terminate session 1, verify session 2 remains untouched
        core.getSessionManager().terminateSession(session1.getId(), "Done");
        assertTrue(session1.getState().isTerminal());
        assertEquals(SessionState.WAITING, session2.getState());

        core.shutdown();
    }
}
