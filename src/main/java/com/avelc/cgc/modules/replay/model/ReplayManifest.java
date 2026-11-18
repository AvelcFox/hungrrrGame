package com.avelc.cgc.modules.replay.model;

import java.io.Serializable;

public class ReplayManifest implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final int CURRENT_FORMAT_VERSION = 1;
    public static final String MAGIC_HEADER = "CGC_REPLAY_V1";

    private final String magic;
    private final int formatVersion;
    private final String sessionId;
    private final String gameModeId;
    private final int eventCount;
    private final int snapshotCount;
    private final long eventsChecksum;
    private final long snapshotsChecksum;

    public ReplayManifest(String sessionId, String gameModeId, int eventCount, int snapshotCount,
                          long eventsChecksum, long snapshotsChecksum) {
        this(MAGIC_HEADER, CURRENT_FORMAT_VERSION, sessionId, gameModeId, eventCount, snapshotCount,
                eventsChecksum, snapshotsChecksum);
    }

    public ReplayManifest(String magic, int formatVersion, String sessionId, String gameModeId,
                          int eventCount, int snapshotCount, long eventsChecksum, long snapshotsChecksum) {
        this.magic = magic;
        this.formatVersion = formatVersion;
        this.sessionId = sessionId;
        this.gameModeId = gameModeId;
        this.eventCount = eventCount;
        this.snapshotCount = snapshotCount;
        this.eventsChecksum = eventsChecksum;
        this.snapshotsChecksum = snapshotsChecksum;
    }

    public String getMagic() {
        return magic;
    }

    public int getFormatVersion() {
        return formatVersion;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getGameModeId() {
        return gameModeId;
    }

    public int getEventCount() {
        return eventCount;
    }

    public int getSnapshotCount() {
        return snapshotCount;
    }

    public long getEventsChecksum() {
        return eventsChecksum;
    }

    public long getSnapshotsChecksum() {
        return snapshotsChecksum;
    }
}
