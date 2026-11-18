package com.avelc.cgc.modules.replay.storage;

import com.avelc.cgc.modules.replay.model.ReplayManifest;
import com.avelc.cgc.modules.replay.model.ReplayMetadata;

import java.util.List;
import java.util.Optional;

public interface ReplayStorage {
    void saveReplay(String replayId, ReplayManifest manifest, ReplayMetadata metadata, byte[] eventsData, byte[] snapshotsData) throws StorageException;
    Optional<ReplayManifest> loadManifest(String replayId) throws StorageException;
    Optional<ReplayMetadata> loadMetadata(String replayId) throws StorageException;
    byte[] loadEvents(String replayId) throws StorageException;
    byte[] loadSnapshots(String replayId) throws StorageException;
    boolean exists(String replayId);
    List<String> listReplayIds();
    boolean deleteReplay(String replayId);
}
