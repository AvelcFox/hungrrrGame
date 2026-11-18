package com.avelc.cgc.core;

import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.events.EventBus;
import com.avelc.cgc.core.events.EventPriority;
import com.avelc.cgc.core.events.standard.MatchCreatedEvent;
import com.avelc.cgc.core.events.standard.PlayerDiedEvent;
import com.avelc.cgc.core.lifecycle.IllegalStateTransitionException;
import com.avelc.cgc.core.lifecycle.SessionLifecycle;
import com.avelc.cgc.core.lifecycle.SessionState;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.players.PlayerManager;
import com.avelc.cgc.core.scheduler.TaskHandle;
import com.avelc.cgc.core.scheduler.TaskScheduler;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.core.teams.TeamManager;
import com.avelc.cgc.shared.models.GameColor;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class CoreSubsystemsTest {

    @Test
    public void testLifecycleTransitions() {
        SessionLifecycle lifecycle = new SessionLifecycle();
        assertEquals(SessionState.CREATED, lifecycle.getState());

        lifecycle.transitionTo(SessionState.INITIALIZING);
        assertEquals(SessionState.INITIALIZING, lifecycle.getState());

        lifecycle.transitionTo(SessionState.WAITING);
        assertEquals(SessionState.WAITING, lifecycle.getState());

        lifecycle.transitionTo(SessionState.STARTING);
        assertEquals(SessionState.STARTING, lifecycle.getState());

        lifecycle.transitionTo(SessionState.RUNNING);
        assertEquals(SessionState.RUNNING, lifecycle.getState());

        lifecycle.transitionTo(SessionState.PAUSED);
        assertEquals(SessionState.PAUSED, lifecycle.getState());

        lifecycle.transitionTo(SessionState.RUNNING);
        assertEquals(SessionState.RUNNING, lifecycle.getState());

        lifecycle.transitionTo(SessionState.ENDING);
        assertEquals(SessionState.ENDING, lifecycle.getState());

        lifecycle.transitionTo(SessionState.FINISHED);
        assertEquals(SessionState.FINISHED, lifecycle.getState());

        // Finished is terminal, cannot transition back
        assertThrows(IllegalStateTransitionException.class, () -> lifecycle.transitionTo(SessionState.RUNNING));
    }

    @Test
    public void testEventBusPrioritiesAndErrorIsolation() {
        EventBus bus = new EventBus();
        List<String> order = new ArrayList<>();

        // Register in reverse priority order
        bus.subscribe(MatchCreatedEvent.class, EventPriority.HIGHEST, e -> order.add("HIGHEST"));
        bus.subscribe(MatchCreatedEvent.class, EventPriority.LOWEST, e -> order.add("LOWEST"));
        bus.subscribe(MatchCreatedEvent.class, EventPriority.NORMAL, e -> {
            order.add("NORMAL");
            throw new RuntimeException("Simulated error in handler");
        });
        bus.subscribe(MatchCreatedEvent.class, EventPriority.MONITOR, e -> order.add("MONITOR"));

        MatchCreatedEvent event = new MatchCreatedEvent("test-session", "test-game");
        assertDoesNotThrow(() -> bus.dispatch(event));

        assertEquals(List.of("LOWEST", "NORMAL", "HIGHEST", "MONITOR"), order);
    }

    @Test
    public void testTaskSchedulerDelayedAndPeriodic() {
        TaskScheduler scheduler = new TaskScheduler();
        AtomicInteger counter = new AtomicInteger(0);

        scheduler.runLater("sess-1", counter::incrementAndGet, 2);
        scheduler.runPeriodic("sess-1", counter::incrementAndGet, 1, 1);

        assertEquals(0, counter.get());

        // Tick 1: periodic runs (+1)
        scheduler.tick();
        assertEquals(1, counter.get());

        // Tick 2: delayed runs (+1) and periodic runs (+1) -> 3
        scheduler.tick();
        assertEquals(3, counter.get());

        // Cancel session tasks
        scheduler.cancelSessionTasks("sess-1");
        scheduler.tick();
        assertEquals(3, counter.get()); // no more increments
    }

    @Test
    public void testPlayerAndTeamManager() {
        PlayerManager pm = new PlayerManager();
        TeamManager tm = new TeamManager();

        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();

        GameParticipant part1 = new GameParticipant(p1, "Alice");
        GameParticipant part2 = new GameParticipant(p2, "Bob");

        pm.registerParticipant(part1);
        pm.registerParticipant(part2);

        GameTeam team = new GameTeam("red", "Red Foxes", GameColor.RED);
        tm.registerTeam(team);

        team.addMember(p1);
        team.addMember(p2);
        team.setLeaderId(p1);

        assertTrue(team.isLeader(p1));
        assertFalse(team.isLeader(p2));
        assertEquals(2, team.getMemberCount());

        part1.setState(ParticipantState.ALIVE);
        part2.setState(ParticipantState.DEAD);

        assertEquals(1, pm.getAliveCount());
        assertEquals(part1, pm.getAliveParticipants().get(0));
    }
}
