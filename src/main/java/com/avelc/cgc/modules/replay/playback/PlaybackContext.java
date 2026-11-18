package com.avelc.cgc.modules.replay.playback;

import com.avelc.cgc.core.players.PlayerManager;
import com.avelc.cgc.core.state.GameState;
import com.avelc.cgc.core.teams.TeamManager;
import com.avelc.cgc.modules.replay.model.RecordedEvent;
import com.avelc.cgc.modules.replay.model.RecordedSnapshot;
import com.avelc.cgc.modules.replay.model.ReplayManifest;
import com.avelc.cgc.modules.replay.model.ReplayMetadata;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;

public class PlaybackContext {
    private final ReplayManifest manifest;
    private final ReplayMetadata metadata;
    private final List<RecordedEvent> events;
    private final List<RecordedSnapshot> snapshots;

    private final PlayerManager playerManager = new PlayerManager();
    private final TeamManager teamManager = new TeamManager();
    private final GameState gameState;

    private volatile long currentTimestampMs = 0;
    private int nextEventIndex = 0;

    public PlaybackContext(ReplayManifest manifest, ReplayMetadata metadata,
                           List<RecordedEvent> events, List<RecordedSnapshot> snapshots) {
        this.manifest = Preconditions.checkNotNull(manifest, "manifest cannot be null");
        this.metadata = Preconditions.checkNotNull(metadata, "metadata cannot be null");
        this.events = events != null ? new ArrayList<>(events) : new ArrayList<>();
        this.snapshots = snapshots != null ? new ArrayList<>(snapshots) : new ArrayList<>();
        Collections.sort(this.events);
        Collections.sort(this.snapshots);

        this.gameState = new GameState("replay-" + manifest.getSessionId());

        // Restore from first snapshot if available
        if (!this.snapshots.isEmpty()) {
            restoreSnapshot(this.snapshots.get(0));
        }
    }

    public ReplayManifest getManifest() {
        return manifest;
    }

    public ReplayMetadata getMetadata() {
        return metadata;
    }

    public List<RecordedEvent> getEvents() {
        return Collections.unmodifiableList(events);
    }

    public List<RecordedSnapshot> getSnapshots() {
        return Collections.unmodifiableList(snapshots);
    }

    public PlayerManager getPlayerManager() {
        return playerManager;
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }

    public GameState getGameState() {
        return gameState;
    }

    public long getCurrentTimestampMs() {
        return currentTimestampMs;
    }

    public long getDurationMs() {
        return metadata.getDurationMs();
    }

    public synchronized void advanceTo(long targetTimestampMs) {
        targetTimestampMs = Math.max(0, Math.min(targetTimestampMs, getDurationMs()));

        if (targetTimestampMs < currentTimestampMs) {
            seekTo(targetTimestampMs);
            return;
        }

        while (nextEventIndex < events.size()) {
            RecordedEvent event = events.get(nextEventIndex);
            if (event.getTimestampMs() <= targetTimestampMs) {
                applyEvent(event);
                nextEventIndex++;
            } else {
                break;
            }
        }
        this.currentTimestampMs = targetTimestampMs;
    }

    public synchronized void seekTo(long targetTimestampMs) {
        targetTimestampMs = Math.max(0, Math.min(targetTimestampMs, getDurationMs()));

        // 1. Find nearest preceding snapshot
        RecordedSnapshot bestSnapshot = null;
        for (RecordedSnapshot snap : snapshots) {
            if (snap.getTimestampMs() <= targetTimestampMs) {
                bestSnapshot = snap;
            } else {
                break;
            }
        }

        // 2. Restore state from snapshot
        if (bestSnapshot != null) {
            restoreSnapshot(bestSnapshot);
            this.currentTimestampMs = bestSnapshot.getTimestampMs();
        } else {
            playerManager.clear();
            teamManager.clear();
            gameState.clear();
            this.currentTimestampMs = 0;
        }

        // 3. Find event index from current timestamp
        nextEventIndex = 0;
        while (nextEventIndex < events.size() && events.get(nextEventIndex).getTimestampMs() < this.currentTimestampMs) {
            nextEventIndex++;
        }

        // 4. Replay events up to targetTimestampMs
        while (nextEventIndex < events.size()) {
            RecordedEvent event = events.get(nextEventIndex);
            if (event.getTimestampMs() <= targetTimestampMs) {
                applyEvent(event);
                nextEventIndex++;
            } else {
                break;
            }
        }

        this.currentTimestampMs = targetTimestampMs;
    }

    public void restoreSnapshot(RecordedSnapshot snapshot) {
        if (snapshot == null || snapshot.getSnapshot() == null) return;
        gameState.restoreFromSnapshot(snapshot.getSnapshot(), playerManager, teamManager);
    }

    public void applyEvent(RecordedEvent event) {
        // Events update properties or trigger listeners
        gameState.setProperty("last_event_type", event.getEventType());
        gameState.setProperty("last_event_time", event.getTimestampMs());
    }
}
