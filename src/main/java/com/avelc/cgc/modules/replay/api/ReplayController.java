package com.avelc.cgc.modules.replay.api;

import com.avelc.cgc.modules.replay.playback.PlaybackContext;

import java.util.function.Consumer;

public interface ReplayController {
    void play();
    void pause();
    void resume();
    void seek(long timestampMs);
    void setSpeed(double multiplier);
    double getSpeed();
    long getCurrentTime();
    long getDuration();
    PlaybackState getState();
    void stop();

    PlaybackContext getContext();
    void addTimeUpdateListener(Consumer<Long> listener);
}
