package com.avelc.cgc.modules.replay.playback;

import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.modules.replay.model.RecordedEvent;
import com.avelc.cgc.modules.replay.model.RecordedSnapshot;
import com.avelc.cgc.modules.replay.model.ReplayManifest;
import com.avelc.cgc.modules.replay.model.ReplayMetadata;
import com.avelc.cgc.modules.replay.serialization.ReplaySerializer;
import com.avelc.cgc.modules.replay.storage.ReplayStorage;
import com.avelc.cgc.modules.replay.storage.StorageException;
import com.avelc.cgc.shared.contracts.Cleanable;
import com.avelc.cgc.shared.contracts.Tickable;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class PlaybackEngine implements Tickable, Cleanable {
    private final ReplayStorage storage;
    private final ReplaySerializer serializer;
    private final List<ReplayControllerImpl> activeControllers = new CopyOnWriteArrayList<>();

    public PlaybackEngine(ReplayStorage storage, ReplaySerializer serializer) {
        this.storage = Preconditions.checkNotNull(storage, "storage cannot be null");
        this.serializer = Preconditions.checkNotNull(serializer, "serializer cannot be null");
    }

    public ReplayController loadReplay(String replayId) throws IOException {
        Preconditions.checkNotNull(replayId, "replayId cannot be null");

        Optional<ReplayManifest> manifestOpt = storage.loadManifest(replayId);
        if (manifestOpt.isEmpty()) {
            throw new StorageException("Replay not found or missing manifest: " + replayId);
        }
        ReplayManifest manifest = manifestOpt.get();

        Optional<ReplayMetadata> metadataOpt = storage.loadMetadata(replayId);
        if (metadataOpt.isEmpty()) {
            throw new StorageException("Replay missing metadata: " + replayId);
        }
        ReplayMetadata metadata = metadataOpt.get();

        byte[] eventsBytes = storage.loadEvents(replayId);
        List<RecordedEvent> events = serializer.deserializeEvents(eventsBytes);

        byte[] snapshotsBytes = storage.loadSnapshots(replayId);
        List<RecordedSnapshot> snapshots = serializer.deserializeSnapshots(snapshotsBytes);

        PlaybackContext context = new PlaybackContext(manifest, metadata, events, snapshots);
        ReplayControllerImpl controller = new ReplayControllerImpl(context);
        activeControllers.add(controller);
        return controller;
    }

    public List<ReplayControllerImpl> getActiveControllers() {
        return Collections.unmodifiableList(activeControllers);
    }

    @Override
    public void tick() {
        for (ReplayControllerImpl controller : activeControllers) {
            controller.tick();
        }
    }

    @Override
    public void cleanup() {
        for (ReplayControllerImpl controller : activeControllers) {
            controller.stop();
        }
        activeControllers.clear();
    }
}
