package com.avelc.cgc.modules.replay.recording;

import com.avelc.cgc.core.events.EventSubscription;
import com.avelc.cgc.core.events.GameEvent;
import com.avelc.cgc.core.events.standard.MatchEndedEvent;
import com.avelc.cgc.core.events.standard.MatchStartedEvent;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.state.GameStateSnapshot;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.modules.replay.model.RecordedEvent;
import com.avelc.cgc.modules.replay.model.RecordedSnapshot;
import com.avelc.cgc.modules.replay.model.ReplayManifest;
import com.avelc.cgc.modules.replay.model.ReplayMetadata;
import com.avelc.cgc.modules.replay.serialization.CRC32Util;
import com.avelc.cgc.modules.replay.serialization.ReplaySerializer;
import com.avelc.cgc.modules.replay.storage.ReplayStorage;
import com.avelc.cgc.shared.utilities.IdGenerator;
import com.avelc.cgc.shared.utilities.Preconditions;
import com.google.gson.Gson;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public class RecordingSession {
    private static final Gson GSON = new Gson();

    private final GameSession session;
    private final ReplayStorage storage;
    private final ReplaySerializer serializer;
    private final RecordingConfig config;

    private final List<RecordedEvent> recordedEvents = new CopyOnWriteArrayList<>();
    private final List<RecordedSnapshot> recordedSnapshots = new CopyOnWriteArrayList<>();
    private final EventSubscription subscription;
    private final AtomicBoolean finished = new AtomicBoolean(false);

    private volatile long matchStartEpochMs;
    private volatile long matchEndEpochMs;
    private volatile String winnerId;
    private int ticksSinceLastSnapshot = 0;

    public RecordingSession(GameSession session, ReplayStorage storage,
                            ReplaySerializer serializer, RecordingConfig config) {
        this.session = Preconditions.checkNotNull(session, "session cannot be null");
        this.storage = Preconditions.checkNotNull(storage, "storage cannot be null");
        this.serializer = Preconditions.checkNotNull(serializer, "serializer cannot be null");
        this.config = config != null ? config : new RecordingConfig();
        this.matchStartEpochMs = System.currentTimeMillis();

        // Subscribe to all session events
        this.subscription = session.getEventBus().subscribeAll(this::handleEvent);

        // Take initial snapshot
        takeSnapshot();
    }

    private void handleEvent(GameEvent event) {
        if (finished.get() || !event.isRecordable()) return;

        if (event instanceof MatchStartedEvent) {
            this.matchStartEpochMs = event.getTimestamp();
        } else if (event instanceof MatchEndedEvent ended) {
            this.matchEndEpochMs = event.getTimestamp();
            this.winnerId = ended.getWinnerId();
        }

        long relativeMs = Math.max(0, event.getTimestamp() - matchStartEpochMs);
        byte[] payloadBytes = serializeEventPayload(event);

        RecordedEvent recorded = new RecordedEvent(
                event.getEventId(),
                session.getId(),
                relativeMs,
                event.getSequenceNumber(),
                event.getTypeName(),
                payloadBytes
        );
        recordedEvents.add(recorded);
    }

    private byte[] serializeEventPayload(GameEvent event) {
        try {
            return GSON.toJson(event).getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            try {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
                    oos.writeObject(event);
                }
                return baos.toByteArray();
            } catch (Exception ignored) {
                return new byte[0];
            }
        }
    }

    public synchronized void tick() {
        if (finished.get()) return;

        ticksSinceLastSnapshot++;
        if (ticksSinceLastSnapshot >= config.getSnapshotIntervalTicks()) {
            ticksSinceLastSnapshot = 0;
            takeSnapshot();
        }
    }

    public synchronized void takeSnapshot() {
        if (finished.get()) return;

        long relativeMs = Math.max(0, System.currentTimeMillis() - matchStartEpochMs);
        String currentPhaseName = session.getCurrentPhase() != null ? session.getCurrentPhase().getName() : "None";
        int ticksRemaining = session.getPhaseTicksRemaining();

        GameStateSnapshot snap = session.getGameState().captureSnapshot(
                session.getLifecycle(),
                session.getPlayerManager(),
                session.getTeamManager(),
                currentPhaseName,
                ticksRemaining
        );

        RecordedSnapshot recorded = new RecordedSnapshot(
                session.getId(),
                relativeMs,
                IdGenerator.nextSequenceNumber(),
                snap
        );
        recordedSnapshots.add(recorded);
    }

    public synchronized void finish() {
        if (!finished.compareAndSet(false, true)) {
            return;
        }

        // Unsubscribe
        if (subscription != null) {
            subscription.unsubscribe();
        }

        if (matchEndEpochMs <= 0) {
            matchEndEpochMs = System.currentTimeMillis();
        }

        // Take final snapshot
        takeSnapshot();

        try {
            // Sort events and snapshots strictly by timestamp and sequence
            List<RecordedEvent> sortedEvents = new ArrayList<>(recordedEvents);
            Collections.sort(sortedEvents);

            List<RecordedSnapshot> sortedSnapshots = new ArrayList<>(recordedSnapshots);
            Collections.sort(sortedSnapshots);

            byte[] eventsData = serializer.serializeEvents(sortedEvents);
            byte[] snapshotsData = serializer.serializeSnapshots(sortedSnapshots);

            long eventsChecksum = CRC32Util.compute(eventsData);
            long snapshotsChecksum = CRC32Util.compute(snapshotsData);

            ReplayManifest manifest = new ReplayManifest(
                    session.getId(),
                    session.getGameModeId(),
                    sortedEvents.size(),
                    sortedSnapshots.size(),
                    eventsChecksum,
                    snapshotsChecksum
            );

            List<String> participantNames = new ArrayList<>();
            for (GameParticipant p : session.getPlayerManager().getAllParticipants()) {
                participantNames.add(p.getName());
            }

            List<String> teamIds = new ArrayList<>();
            for (GameTeam t : session.getTeamManager().getAllTeams()) {
                teamIds.add(t.getId());
            }

            ReplayMetadata metadata = new ReplayMetadata(
                    session.getId(),
                    session.getGameModeId(),
                    matchStartEpochMs,
                    matchEndEpochMs,
                    winnerId,
                    participantNames,
                    teamIds,
                    Collections.emptyMap()
            );

            storage.saveReplay(session.getId(), manifest, metadata, eventsData, snapshotsData);
        } catch (Exception e) {
            System.err.printf("[RecordingSession] Failed to persist replay for session %s: %s%n",
                    session.getId(), e.getMessage());
        }
    }

    public boolean isFinished() {
        return finished.get();
    }

    public int getRecordedEventCount() {
        return recordedEvents.size();
    }

    public int getRecordedSnapshotCount() {
        return recordedSnapshots.size();
    }
}
