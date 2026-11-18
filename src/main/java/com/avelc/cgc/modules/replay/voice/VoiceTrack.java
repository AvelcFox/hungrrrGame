package com.avelc.cgc.modules.replay.voice;

import com.avelc.cgc.shared.utilities.Preconditions;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class VoiceTrack implements Serializable {
    private static final long serialVersionUID = 1L;

    private final UUID playerUuid;
    private final String playerName;
    private final List<VoiceFrame> frames = new CopyOnWriteArrayList<>();

    private volatile boolean muted = false;
    private volatile float volume = 1.0f; // 0.0 to 2.0

    public VoiceTrack(UUID playerUuid, String playerName) {
        this.playerUuid = Preconditions.checkNotNull(playerUuid, "playerUuid cannot be null");
        this.playerName = playerName != null ? playerName : playerUuid.toString();
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public String getPlayerName() {
        return playerName;
    }

    public synchronized void addFrame(VoiceFrame frame) {
        if (frame != null) {
            frames.add(frame);
        }
    }

    public synchronized void sortFrames() {
        Collections.sort(frames);
    }

    public List<VoiceFrame> getFrames() {
        return Collections.unmodifiableList(frames);
    }

    public int getFrameCount() {
        return frames.size();
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public float getVolume() {
        return volume;
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0.0f, Math.min(2.0f, volume));
    }

    public long getDurationMs() {
        if (frames.isEmpty()) return 0;
        VoiceFrame last = frames.get(frames.size() - 1);
        return last.getTimestampMs() + last.getDurationMs();
    }

    public long getTotalBytes() {
        long sum = 0;
        for (VoiceFrame f : frames) {
            sum += f.getOpusData().length;
        }
        return sum;
    }

    public List<VoiceFrame> getFramesInRange(long startMs, long endMs) {
        List<VoiceFrame> inRange = new ArrayList<>();
        for (VoiceFrame f : frames) {
            long t = f.getTimestampMs();
            if (t >= startMs && t < endMs) {
                inRange.add(f);
            }
        }
        return inRange;
    }

    public Optional<VoiceFrame> getFrameAt(long timestampMs) {
        for (VoiceFrame f : frames) {
            long start = f.getTimestampMs();
            long end = start + f.getDurationMs();
            if (timestampMs >= start && timestampMs < end) {
                return Optional.of(f);
            }
        }
        return Optional.empty();
    }

    public int countDroppedFrames() {
        if (frames.size() < 2) return 0;
        int dropped = 0;
        long lastSeq = frames.get(0).getSequenceNumber();
        for (int i = 1; i < frames.size(); i++) {
            long currentSeq = frames.get(i).getSequenceNumber();
            if (currentSeq > lastSeq + 1) {
                dropped += (int) (currentSeq - lastSeq - 1);
            }
            lastSeq = currentSeq;
        }
        return dropped;
    }
}
