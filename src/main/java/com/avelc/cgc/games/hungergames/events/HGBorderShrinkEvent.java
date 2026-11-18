package com.avelc.cgc.games.hungergames.events;

import com.avelc.cgc.core.events.GameEvent;

public class HGBorderShrinkEvent extends GameEvent {
    private final double targetSize;
    private final int shrinkDurationSeconds;

    public HGBorderShrinkEvent(String sessionId, double targetSize, int shrinkDurationSeconds) {
        super(sessionId);
        this.targetSize = targetSize;
        this.shrinkDurationSeconds = shrinkDurationSeconds;
    }

    public double getTargetSize() {
        return targetSize;
    }

    public int getShrinkDurationSeconds() {
        return shrinkDurationSeconds;
    }
}
