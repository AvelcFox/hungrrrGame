package com.avelc.cgc.core.sessions;

import com.avelc.cgc.core.api.GameMode;
import com.avelc.cgc.core.configuration.ConfigNode;
import com.avelc.cgc.core.events.EventBus;
import com.avelc.cgc.core.scheduler.TaskScheduler;
import com.avelc.cgc.shared.contracts.Cleanable;
import com.avelc.cgc.shared.utilities.IdGenerator;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager implements Cleanable {
    private final EventBus globalEventBus;
    private final TaskScheduler scheduler;
    private final Map<String, GameSession> sessions = new ConcurrentHashMap<>();

    public SessionManager(EventBus globalEventBus, TaskScheduler scheduler) {
        this.globalEventBus = Preconditions.checkNotNull(globalEventBus, "globalEventBus cannot be null");
        this.scheduler = Preconditions.checkNotNull(scheduler, "scheduler cannot be null");
    }

    public GameSession createSession(String gameModeId, GameMode gameMode, ConfigNode config) {
        return createSession(IdGenerator.generateSessionId(gameModeId), gameModeId, gameMode, config);
    }

    public GameSession createSession(String customId, String gameModeId, GameMode gameMode, ConfigNode config) {
        Preconditions.checkNotNull(customId, "customId cannot be null");
        Preconditions.checkNotNull(gameModeId, "gameModeId cannot be null");
        Preconditions.checkNotNull(gameMode, "gameMode cannot be null");

        GameSession session = new GameSession(customId, gameModeId, gameMode, globalEventBus, scheduler, config);
        sessions.put(customId, session);
        session.initialize();
        return session;
    }

    public Optional<GameSession> getSession(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(sessions.get(id));
    }

    public Collection<GameSession> getAllSessions() {
        return Collections.unmodifiableCollection(sessions.values());
    }

    public boolean terminateSession(String id, String reason) {
        GameSession session = sessions.remove(id);
        if (session != null) {
            session.end(null, reason);
            session.cleanup();
            return true;
        }
        return false;
    }

    public void tickAllSessions() {
        for (GameSession session : sessions.values()) {
            if (session.getState().isInProgress()) {
                try {
                    session.tick();
                } catch (Throwable t) {
                    System.err.printf("[SessionManager] Exception in session %s tick: %s%n", session.getId(), t.getMessage());
                }
            }
        }
    }

    @Override
    public void cleanup() {
        for (GameSession session : sessions.values()) {
            try {
                session.end(null, "Server shutdown");
                session.cleanup();
            } catch (Exception ignored) {}
        }
        sessions.clear();
    }
}
