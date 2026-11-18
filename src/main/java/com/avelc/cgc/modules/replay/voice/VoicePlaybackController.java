package com.avelc.cgc.modules.replay.voice;

import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class VoicePlaybackController {
    private final VoiceTimeline timeline;
    private final List<VoiceAudioSink> sinks = new CopyOnWriteArrayList<>();

    private volatile long currentTimestampMs = 0;
    private volatile long lastAdvanceTimestampMs = 0;
    private volatile boolean playing = false;

    public VoicePlaybackController(VoiceTimeline timeline) {
        this.timeline = Preconditions.checkNotNull(timeline, "timeline cannot be null");
    }

    public VoiceTimeline getTimeline() {
        return timeline;
    }

    public void addSink(VoiceAudioSink sink) {
        if (sink != null) {
            sinks.add(sink);
        }
    }

    public void removeSink(VoiceAudioSink sink) {
        sinks.remove(sink);
    }

    public void setTrackMuted(UUID playerUuid, boolean muted) {
        timeline.getTrack(playerUuid).ifPresent(t -> t.setMuted(muted));
    }

    public boolean isTrackMuted(UUID playerUuid) {
        return timeline.getTrack(playerUuid).map(VoiceTrack::isMuted).orElse(false);
    }

    public void setTrackVolume(UUID playerUuid, float volume) {
        timeline.getTrack(playerUuid).ifPresent(t -> t.setVolume(volume));
    }

    public float getTrackVolume(UUID playerUuid) {
        return timeline.getTrack(playerUuid).map(VoiceTrack::getVolume).orElse(1.0f);
    }

    public Set<UUID> getActiveSpeakers(long timestampMs) {
        return timeline.getActiveSpeakersAt(timestampMs, 100);
    }

    public synchronized void seekTo(long targetTimestampMs) {
        this.currentTimestampMs = Math.max(0, targetTimestampMs);
        this.lastAdvanceTimestampMs = this.currentTimestampMs;
    }

    public synchronized void advanceTo(long targetTimestampMs) {
        long prev = this.lastAdvanceTimestampMs;
        this.currentTimestampMs = Math.max(0, targetTimestampMs);
        this.lastAdvanceTimestampMs = this.currentTimestampMs;

        if (this.currentTimestampMs > prev) {
            Map<UUID, List<VoiceFrame>> framesMap = timeline.getFramesInRange(prev, this.currentTimestampMs);
            for (Map.Entry<UUID, List<VoiceFrame>> entry : framesMap.entrySet()) {
                UUID uuid = entry.getKey();
                Optional<VoiceTrack> trackOpt = timeline.getTrack(uuid);
                if (trackOpt.isEmpty() || trackOpt.get().isMuted()) continue;

                VoiceTrack track = trackOpt.get();
                float volume = track.getVolume();
                String name = track.getPlayerName();

                for (VoiceFrame frame : entry.getValue()) {
                    for (VoiceAudioSink sink : sinks) {
                        try {
                            sink.playVoiceFrame(uuid, name, frame.isWhispering(), volume, frame.getOpusData());
                        } catch (Exception ignored) {}
                    }
                }
            }
        }
    }

    public long getCurrentTime() {
        return currentTimestampMs;
    }

    public boolean isPlaying() {
        return playing;
    }

    public void play() {
        this.playing = true;
    }

    public void pause() {
        this.playing = false;
    }

    public void stop() {
        this.playing = false;
        this.currentTimestampMs = 0;
        this.lastAdvanceTimestampMs = 0;
    }
}
