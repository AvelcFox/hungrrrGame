package com.avelc.cgc.modules.replay.serialization;

import com.avelc.cgc.modules.replay.model.RecordedEvent;
import com.avelc.cgc.modules.replay.model.RecordedSnapshot;

import java.io.IOException;
import java.util.List;

public interface ReplaySerializer {
    byte[] serializeEvents(List<RecordedEvent> events) throws IOException;
    List<RecordedEvent> deserializeEvents(byte[] data) throws IOException;

    byte[] serializeSnapshots(List<RecordedSnapshot> snapshots) throws IOException;
    List<RecordedSnapshot> deserializeSnapshots(byte[] data) throws IOException;
}
