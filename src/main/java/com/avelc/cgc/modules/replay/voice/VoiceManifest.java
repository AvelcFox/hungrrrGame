package com.avelc.cgc.modules.replay.voice;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VoiceManifest implements Serializable {
    private static final long serialVersionUID = 1L;

    public static class VoiceTrackInfo implements Serializable {
        private static final long serialVersionUID = 1L;

        private final String uuid;
        private final String name;
        private final int frameCount;
        private final long durationMs;
        private final long crc32;
        private final long totalBytes;
        private final int droppedFrames;

        public VoiceTrackInfo(String uuid, String name, int frameCount, long durationMs, long crc32, long totalBytes, int droppedFrames) {
            this.uuid = uuid;
            this.name = name;
            this.frameCount = frameCount;
            this.durationMs = durationMs;
            this.crc32 = crc32;
            this.totalBytes = totalBytes;
            this.droppedFrames = droppedFrames;
        }

        public String getUuid() {
            return uuid;
        }

        public String getName() {
            return name;
        }

        public int getFrameCount() {
            return frameCount;
        }

        public long getDurationMs() {
            return durationMs;
        }

        public long getCrc32() {
            return crc32;
        }

        public long getTotalBytes() {
            return totalBytes;
        }

        public int getDroppedFrames() {
            return droppedFrames;
        }
    }

    private final String sessionId;
    private final String codec;
    private final int sampleRate;
    private final int channels;
    private final int frameDurationMs;
    private final long startedAtEpochMs;
    private final long durationMs;
    private final Map<String, VoiceTrackInfo> tracks = new HashMap<>();

    public VoiceManifest(String sessionId, long startedAtEpochMs, long durationMs) {
        this(sessionId, "Opus", 48000, 1, 20, startedAtEpochMs, durationMs);
    }

    public VoiceManifest(String sessionId, String codec, int sampleRate, int channels, int frameDurationMs,
                         long startedAtEpochMs, long durationMs) {
        this.sessionId = sessionId;
        this.codec = codec != null ? codec : "Opus";
        this.sampleRate = sampleRate;
        this.channels = channels;
        this.frameDurationMs = frameDurationMs;
        this.startedAtEpochMs = startedAtEpochMs;
        this.durationMs = durationMs;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getCodec() {
        return codec;
    }

    public int getSampleRate() {
        return sampleRate;
    }

    public int getChannels() {
        return channels;
    }

    public int getFrameDurationMs() {
        return frameDurationMs;
    }

    public long getStartedAtEpochMs() {
        return startedAtEpochMs;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void addTrack(VoiceTrackInfo info) {
        if (info != null) {
            tracks.put(info.getUuid(), info);
        }
    }

    public Map<String, VoiceTrackInfo> getTracks() {
        return Collections.unmodifiableMap(tracks);
    }
}
