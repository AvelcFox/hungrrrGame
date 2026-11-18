package com.avelc.cgc.modules.replay.voice;

import com.avelc.cgc.modules.replay.serialization.CRC32Util;
import com.avelc.cgc.shared.contracts.Cleanable;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class VoiceRecordingEngine implements Cleanable {

    public static class ActiveSessionRecording {
        private final String sessionId;
        private final long startEpochMs;
        private final VoiceTimeline timeline;
        private final AtomicBoolean active = new AtomicBoolean(true);

        public ActiveSessionRecording(String sessionId, long startEpochMs) {
            this.sessionId = sessionId;
            this.startEpochMs = startEpochMs > 0 ? startEpochMs : System.currentTimeMillis();
            this.timeline = new VoiceTimeline(sessionId);
        }

        public String getSessionId() {
            return sessionId;
        }

        public long getStartEpochMs() {
            return startEpochMs;
        }

        public VoiceTimeline getTimeline() {
            return timeline;
        }

        public boolean isActive() {
            return active.get();
        }

        public void close() {
            active.set(false);
        }
    }

    private final VoiceStorage storage;
    private final Map<String, ActiveSessionRecording> activeRecordings = new ConcurrentHashMap<>();
    private volatile boolean enabled = true;

    public VoiceRecordingEngine(VoiceStorage storage) {
        this.storage = Preconditions.checkNotNull(storage, "storage cannot be null");
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public ActiveSessionRecording startRecording(String sessionId, long startEpochMs) {
        Preconditions.checkNotNull(sessionId, "sessionId cannot be null");
        ActiveSessionRecording rec = new ActiveSessionRecording(sessionId, startEpochMs);
        activeRecordings.put(sessionId, rec);
        return rec;
    }

    public Optional<ActiveSessionRecording> getActiveRecording(String sessionId) {
        if (sessionId == null) return Optional.empty();
        return Optional.ofNullable(activeRecordings.get(sessionId));
    }

    public boolean isRecording(String sessionId) {
        ActiveSessionRecording rec = activeRecordings.get(sessionId);
        return rec != null && rec.isActive();
    }

    public void recordFrame(String sessionId, UUID playerUuid, String playerName, boolean whispering,
                            byte[] opusData, long sequenceNumber, long clientTimestampMs) {
        if (!enabled || sessionId == null || playerUuid == null || opusData == null || opusData.length == 0) {
            return;
        }

        ActiveSessionRecording rec = activeRecordings.get(sessionId);
        if (rec == null || !rec.isActive()) {
            return; // Discard packets outside active match session
        }

        long now = System.currentTimeMillis();
        long relativeMs;
        if (clientTimestampMs > 0 && Math.abs(now - clientTimestampMs) < 3000) {
            // Jitter / latency compensation using client time anchored to match start
            relativeMs = Math.max(0, clientTimestampMs - rec.getStartEpochMs());
        } else {
            relativeMs = Math.max(0, now - rec.getStartEpochMs());
        }

        VoiceTrack track = rec.getTimeline().getOrCreateTrack(playerUuid, playerName);
        VoiceFrame frame = new VoiceFrame(relativeMs, sequenceNumber, whispering, opusData);
        track.addFrame(frame);
    }

    public Optional<VoiceManifest> stopRecording(String sessionId) {
        if (sessionId == null) return Optional.empty();
        ActiveSessionRecording rec = activeRecordings.remove(sessionId);
        if (rec == null) return Optional.empty();

        rec.close();
        VoiceTimeline timeline = rec.getTimeline();
        long durationMs = timeline.getTotalDurationMs();

        VoiceManifest manifest = new VoiceManifest(sessionId, rec.getStartEpochMs(), durationMs);

        for (VoiceTrack track : timeline.getAllTracks()) {
            track.sortFrames();
            long crc = 0;
            for (VoiceFrame f : track.getFrames()) {
                crc ^= CRC32Util.compute(f.getOpusData());
            }

            VoiceManifest.VoiceTrackInfo info = new VoiceManifest.VoiceTrackInfo(
                    track.getPlayerUuid().toString(),
                    track.getPlayerName(),
                    track.getFrameCount(),
                    track.getDurationMs(),
                    crc,
                    track.getTotalBytes(),
                    track.countDroppedFrames()
            );
            manifest.addTrack(info);
        }

        try {
            storage.saveVoice(sessionId, timeline, manifest);
        } catch (IOException e) {
            System.err.printf("[VoiceRecordingEngine] Failed to save voice tracks for %s: %s%n",
                    sessionId, e.getMessage());
        }

        return Optional.of(manifest);
    }

    public VoiceStorage getStorage() {
        return storage;
    }

    @Override
    public void cleanup() {
        for (String sessionId : new ArrayList<>(activeRecordings.keySet())) {
            stopRecording(sessionId);
        }
        activeRecordings.clear();
    }
}
