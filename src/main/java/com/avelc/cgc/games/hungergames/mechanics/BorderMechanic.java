package com.avelc.cgc.games.hungergames.mechanics;

import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.shared.utilities.Preconditions;

public class BorderMechanic {
    private final HGConfig config;
    private volatile double currentSize;
    private volatile boolean shrinking = false;

    public BorderMechanic(HGConfig config) {
        this.config = Preconditions.checkNotNull(config, "config cannot be null");
        this.currentSize = config.getStartBorderSize();
    }

    public double getCurrentSize() {
        return currentSize;
    }

    public void setCurrentSize(double size) {
        this.currentSize = size;
    }

    public boolean isShrinking() {
        return shrinking;
    }

    public void startShrink(double targetSize, int durationSeconds) {
        this.shrinking = true;
        this.currentSize = targetSize;
    }

    public void reset() {
        this.currentSize = config.getStartBorderSize();
        this.shrinking = false;
    }
}
