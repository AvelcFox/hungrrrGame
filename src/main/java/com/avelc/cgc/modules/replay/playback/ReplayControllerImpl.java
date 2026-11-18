package com.avelc.cgc.modules.replay.playback;

import com.avelc.cgc.modules.replay.api.PlaybackState;
import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.shared.contracts.Tickable;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class ReplayControllerImpl implements ReplayController, Tickable {
    private final PlaybackContext context;
    private volatile PlaybackState state = PlaybackState.IDLE;
    private volatile double speed = 1.0;
    private final List<Consumer<Long>> timeListeners = new CopyOnWriteArrayList<>();

    public ReplayControllerImpl(PlaybackContext context) {
        this.context = Preconditions.checkNotNull(context, "context cannot be null");
    }

    @Override
    public synchronized void play() {
        this.state = PlaybackState.PLAYING;
    }

    @Override
    public synchronized void pause() {
        this.state = PlaybackState.PAUSED;
    }

    @Override
    public synchronized void resume() {
        if (this.state == PlaybackState.PAUSED || this.state == PlaybackState.IDLE) {
            this.state = PlaybackState.PLAYING;
        }
    }

    @Override
    public synchronized void seek(long timestampMs) {
        context.seekTo(timestampMs);
        notifyTimeListeners();
    }

    @Override
    public synchronized void setSpeed(double multiplier) {
        this.speed = Math.max(0.1, Math.min(10.0, multiplier));
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    @Override
    public long getCurrentTime() {
        return context.getCurrentTimestampMs();
    }

    @Override
    public long getDuration() {
        return context.getDurationMs();
    }

    @Override
    public PlaybackState getState() {
        return state;
    }

    @Override
    public synchronized void stop() {
        this.state = PlaybackState.STOPPED;
    }

    @Override
    public PlaybackContext getContext() {
        return context;
    }

    @Override
    public void addTimeUpdateListener(Consumer<Long> listener) {
        if (listener != null) {
            timeListeners.add(listener);
        }
    }

    private void notifyTimeListeners() {
        long time = context.getCurrentTimestampMs();
        for (Consumer<Long> listener : timeListeners) {
            try {
                listener.accept(time);
            } catch (Exception ignored) {}
        }
    }

    @Override
    public synchronized void tick() {
        if (state != PlaybackState.PLAYING) return;

        long deltaMs = (long) (50.0 * speed); // 50ms per tick at 1.0x
        long newTime = context.getCurrentTimestampMs() + deltaMs;

        if (newTime >= context.getDurationMs()) {
            context.advanceTo(context.getDurationMs());
            this.state = PlaybackState.STOPPED;
        } else {
            context.advanceTo(newTime);
        }
        notifyTimeListeners();
    }
}
