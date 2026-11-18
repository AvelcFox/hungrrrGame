package com.avelc.cgc.modules.replay.voice;

import com.avelc.cgc.shared.utilities.Preconditions;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class VoiceTimeline implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String sessionId;
    private final Map<UUID, VoiceTrack> tracks = new ConcurrentHashMap<>();

    public VoiceTimeline(String sessionId) {
        this.sessionId = Preconditions.checkNotNull(sessionId, "sessionId cannot be null");
    }

    public String getSessionId() {
        return sessionId;
    }

    public VoiceTrack getOrCreateTrack(UUID playerUuid, String playerName) {
        Preconditions.checkNotNull(playerUuid, "playerUuid cannot be null");
        return tracks.computeIfAbsent(playerUuid, k -> new VoiceTrack(playerUuid, playerName));
    }

    public Optional<VoiceTrack> getTrack(UUID playerUuid) {
        return Optional.ofNullable(tracks.get(playerUuid));
    }

    public Collection<VoiceTrack> getAllTracks() {
        return Collections.unmodifiableCollection(tracks.values());
    }

    public Map<UUID, VoiceTrack> getTracksMap() {
        return Collections.unmodifiableMap(tracks);
    }

    public long getTotalDurationMs() {
        long max = 0;
        for (VoiceTrack track : tracks.values()) {
            max = Math.max(max, track.getDurationMs());
        }
        return max;
    }

    public Set<UUID> getActiveSpeakersAt(long timestampMs, long windowMs) {
        Set<UUID> speakers = new HashSet<>();
        long start = Math.max(0, timestampMs - windowMs);
        long end = timestampMs + windowMs;
        for (VoiceTrack track : tracks.values()) {
            if (!track.isMuted() && !track.getFramesInRange(start, end).isEmpty()) {
                speakers.add(track.getPlayerUuid());
            }
        }
        return speakers;
    }

    public Map<UUID, List<VoiceFrame>> getFramesInRange(long startMs, long endMs) {
        Map<UUID, List<VoiceFrame>> result = new HashMap<>();
        for (VoiceTrack track : tracks.values()) {
            if (!track.isMuted()) {
                List<VoiceFrame> frames = track.getFramesInRange(startMs, endMs);
                if (!frames.isEmpty()) {
                    result.put(track.getPlayerUuid(), frames);
                }
            }
        }
        return result;
    }

    public int getTotalDroppedFrames() {
        int total = 0;
        for (VoiceTrack track : tracks.values()) {
            total += track.countDroppedFrames();
        }
        return total;
    }
}
