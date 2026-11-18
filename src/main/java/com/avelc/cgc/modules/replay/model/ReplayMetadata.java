package com.avelc.cgc.modules.replay.model;

import java.io.Serializable;
import java.util.*;

public class ReplayMetadata implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String sessionId;
    private final String gameModeId;
    private final long startedAtEpochMs;
    private final long endedAtEpochMs;
    private final long durationMs;
    private final String winnerId;
    private final List<String> participantNames;
    private final List<String> teamIds;
    private final Map<String, String> properties;

    public ReplayMetadata(String sessionId, String gameModeId, long startedAtEpochMs, long endedAtEpochMs,
                          String winnerId, List<String> participantNames, List<String> teamIds,
                          Map<String, String> properties) {
        this.sessionId = sessionId;
        this.gameModeId = gameModeId;
        this.startedAtEpochMs = startedAtEpochMs;
        this.endedAtEpochMs = endedAtEpochMs;
        this.durationMs = Math.max(0, endedAtEpochMs - startedAtEpochMs);
        this.winnerId = winnerId;
        this.participantNames = participantNames != null ? new ArrayList<>(participantNames) : Collections.emptyList();
        this.teamIds = teamIds != null ? new ArrayList<>(teamIds) : Collections.emptyList();
        this.properties = properties != null ? new HashMap<>(properties) : Collections.emptyMap();
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getGameModeId() {
        return gameModeId;
    }

    public long getStartedAtEpochMs() {
        return startedAtEpochMs;
    }

    public long getEndedAtEpochMs() {
        return endedAtEpochMs;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String getWinnerId() {
        return winnerId;
    }

    public List<String> getParticipantNames() {
        return Collections.unmodifiableList(participantNames);
    }

    public List<String> getTeamIds() {
        return Collections.unmodifiableList(teamIds);
    }

    public Map<String, String> getProperties() {
        return Collections.unmodifiableMap(properties);
    }
}
