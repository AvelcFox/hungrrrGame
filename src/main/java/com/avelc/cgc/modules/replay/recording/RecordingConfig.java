package com.avelc.cgc.modules.replay.recording;

public class RecordingConfig {
    private final int snapshotIntervalTicks;
    private final int maxQueueSize;
    private final boolean recordMovements;

    public RecordingConfig() {
        this(100, 10000, true);
    }

    public RecordingConfig(int snapshotIntervalTicks, int maxQueueSize, boolean recordMovements) {
        this.snapshotIntervalTicks = Math.max(1, snapshotIntervalTicks);
        this.maxQueueSize = Math.max(100, maxQueueSize);
        this.recordMovements = recordMovements;
    }

    public int getSnapshotIntervalTicks() {
        return snapshotIntervalTicks;
    }

    public int getMaxQueueSize() {
        return maxQueueSize;
    }

    public boolean isRecordMovements() {
        return recordMovements;
    }
}
