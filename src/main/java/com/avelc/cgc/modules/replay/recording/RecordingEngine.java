package com.avelc.cgc.modules.replay.recording;

import com.avelc.cgc.core.events.EventSubscription;
import com.avelc.cgc.core.events.standard.MatchEndedEvent;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.modules.replay.serialization.ReplaySerializer;
import com.avelc.cgc.modules.replay.storage.ReplayStorage;
import com.avelc.cgc.shared.contracts.Cleanable;
import com.avelc.cgc.shared.contracts.Tickable;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class RecordingEngine implements Tickable, Cleanable {
    private final ReplayStorage storage;
    private final ReplaySerializer serializer;
    private final RecordingConfig config;
    private final Map<String, RecordingSession> activeRecordings = new ConcurrentHashMap<>();
    private final Map<String, EventSubscription> sessionEndListeners = new ConcurrentHashMap<>();

    public RecordingEngine(ReplayStorage storage, ReplaySerializer serializer, RecordingConfig config) {
        this.storage = Preconditions.checkNotNull(storage, "storage cannot be null");
        this.serializer = Preconditions.checkNotNull(serializer, "serializer cannot be null");
        this.config = config != null ? config : new RecordingConfig();
    }

    public synchronized RecordingSession startRecording(GameSession session) {
        Preconditions.checkNotNull(session, "session cannot be null");
        String sessionId = session.getId();

        RecordingSession existing = activeRecordings.get(sessionId);
        if (existing != null && !existing.isFinished()) {
            return existing;
        }

        RecordingSession recSession = new RecordingSession(session, storage, serializer, config);
        activeRecordings.put(sessionId, recSession);

        // Auto-stop when match ends
        EventSubscription sub = session.getEventBus().subscribe(MatchEndedEvent.class, e -> {
            stopRecording(sessionId);
        });
        sessionEndListeners.put(sessionId, sub);

        return recSession;
    }

    public synchronized void stopRecording(String sessionId) {
        if (sessionId == null) return;
        EventSubscription sub = sessionEndListeners.remove(sessionId);
        if (sub != null) {
            sub.unsubscribe();
        }

        RecordingSession recSession = activeRecordings.remove(sessionId);
        if (recSession != null && !recSession.isFinished()) {
            recSession.finish();
        }
    }

    public Optional<RecordingSession> getRecording(String sessionId) {
        if (sessionId == null) return Optional.empty();
        return Optional.ofNullable(activeRecordings.get(sessionId));
    }

    @Override
    public void tick() {
        for (RecordingSession session : activeRecordings.values()) {
            if (!session.isFinished()) {
                session.tick();
            }
        }
    }

    @Override
    public void cleanup() {
        for (String id : activeRecordings.keySet()) {
            stopRecording(id);
        }
        activeRecordings.clear();
        sessionEndListeners.clear();
    }
}
