package com.avelc.cgc.modules.replay.visual;

import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.state.GameStateSnapshot;
import com.avelc.cgc.modules.replay.api.PlaybackState;
import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.modules.replay.model.RecordedEvent;
import com.avelc.cgc.modules.replay.model.RecordedSnapshot;
import com.avelc.cgc.modules.replay.playback.PlaybackContext;
import com.avelc.cgc.shared.contracts.Cleanable;
import com.avelc.cgc.shared.contracts.Tickable;
import com.avelc.cgc.shared.models.Vector3d;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class VisualPlaybackSession implements Tickable, Cleanable {
    private final PlaybackContext context;
    private final ReplayController controller;
    private final Map<String, String> modifiedBlocks = new ConcurrentHashMap<>();
    private final Map<Integer, VisualActor> actors = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> uuidToEntityId = new ConcurrentHashMap<>();
    private final List<VisualReplayListener> listeners = new CopyOnWriteArrayList<>();
    private com.avelc.cgc.modules.replay.voice.VoicePlaybackController voiceController;

    private int nextEntityId = 2000;
    private volatile long currentTimestampMs = 0;

    public VisualPlaybackSession(PlaybackContext context, ReplayController controller) {
        this.context = Preconditions.checkNotNull(context, "context cannot be null");
        this.controller = Preconditions.checkNotNull(controller, "controller cannot be null");
        initActorsFromInitialSnapshot();
    }

    private void initActorsFromInitialSnapshot() {
        if (!context.getSnapshots().isEmpty()) {
            GameStateSnapshot initial = context.getSnapshots().get(0).getSnapshot();
            for (GameStateSnapshot.ParticipantSnapshot p : initial.getParticipants().values()) {
                int eid = nextEntityId++;
                uuidToEntityId.put(p.getId(), eid);
                VisualActor actor = new VisualActor(eid, p.getId(), p.getName(), p.getPosition());
                actors.put(eid, actor);
            }
        }
    }

    public void addListener(VisualReplayListener listener) {
        if (listener != null) {
            listeners.add(listener);
            // Initial world reset state
            listener.onWorldReset(new HashMap<>(modifiedBlocks), new ArrayList<>(actors.values()));
        }
    }

    public void removeListener(VisualReplayListener listener) {
        listeners.remove(listener);
    }

    public ReplayController getController() {
        return controller;
    }

    public PlaybackContext getContext() {
        return context;
    }

    public Map<String, String> getModifiedBlocks() {
        return Collections.unmodifiableMap(modifiedBlocks);
    }

    public com.avelc.cgc.modules.replay.voice.VoicePlaybackController getVoiceController() {
        return voiceController;
    }

    public void setVoiceController(com.avelc.cgc.modules.replay.voice.VoicePlaybackController voiceController) {
        this.voiceController = voiceController;
    }

    public Collection<VisualActor> getActors() {
        return Collections.unmodifiableCollection(actors.values());
    }

    public synchronized void seekTo(long targetTimestampMs) {
        this.currentTimestampMs = targetTimestampMs;
        context.seekTo(targetTimestampMs);

        // Reconstruct actors from current state of player manager
        actors.clear();
        uuidToEntityId.clear();
        nextEntityId = 2000;

        for (GameParticipant p : context.getPlayerManager().getAllParticipants()) {
            int eid = nextEntityId++;
            uuidToEntityId.put(p.getId(), eid);
            VisualActor actor = new VisualActor(eid, p.getId(), p.getName(), p.getPosition());
            actor.setAlive(p.getState() == ParticipantState.ALIVE);
            actors.put(eid, actor);
        }

        // Notify listeners of world reset
        for (VisualReplayListener l : listeners) {
            try {
                l.onWorldReset(new HashMap<>(modifiedBlocks), new ArrayList<>(actors.values()));
                l.onTimeUpdate(targetTimestampMs);
            } catch (Exception ignored) {}
        }

        if (voiceController != null) {
            voiceController.seekTo(targetTimestampMs);
        }
    }

    public synchronized void advanceTo(long targetTimestampMs) {
        this.currentTimestampMs = targetTimestampMs;
        context.advanceTo(targetTimestampMs);

        // Update actors from participant states
        for (GameParticipant p : context.getPlayerManager().getAllParticipants()) {
            Integer eid = uuidToEntityId.get(p.getId());
            if (eid == null) {
                eid = nextEntityId++;
                uuidToEntityId.put(p.getId(), eid);
                VisualActor actor = new VisualActor(eid, p.getId(), p.getName(), p.getPosition());
                actors.put(eid, actor);
                notifyActorSpawn(actor);
            } else {
                VisualActor actor = actors.get(eid);
                if (actor != null) {
                    actor.setPosition(p.getPosition());
                    actor.setAlive(p.getState() == ParticipantState.ALIVE);
                    notifyActorMove(actor);
                }
            }
        }

        for (VisualReplayListener l : listeners) {
            try {
                l.onTimeUpdate(targetTimestampMs);
            } catch (Exception ignored) {}
        }

        if (voiceController != null) {
            voiceController.advanceTo(targetTimestampMs);
        }
    }

    public void applyBlockChange(int x, int y, int z, String blockId) {
        String key = x + "," + y + "," + z;
        modifiedBlocks.put(key, blockId);
        for (VisualReplayListener l : listeners) {
            try {
                l.onBlockChange(x, y, z, blockId);
            } catch (Exception ignored) {}
        }
    }

    private void notifyActorSpawn(VisualActor actor) {
        for (VisualReplayListener l : listeners) {
            try {
                l.onActorSpawn(actor);
            } catch (Exception ignored) {}
        }
    }

    private void notifyActorMove(VisualActor actor) {
        for (VisualReplayListener l : listeners) {
            try {
                l.onActorMove(actor);
            } catch (Exception ignored) {}
        }
    }

    @Override
    public synchronized void tick() {
        if (controller.getState() == PlaybackState.PLAYING) {
            advanceTo(controller.getCurrentTime());
        }
    }

    @Override
    public void cleanup() {
        if (voiceController != null) {
            voiceController.stop();
        }
        actors.clear();
        modifiedBlocks.clear();
        uuidToEntityId.clear();
        listeners.clear();
    }
}
