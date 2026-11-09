package com.avelc.hungrrr.core.phase;

import com.avelc.hungrrr.core.game.Game;

public class TimedPhase implements GamePhase {
    private final String name;
    private final int durationTicks;

    public TimedPhase(String name, int durationTicks) {
        this.name = name;
        this.durationTicks = durationTicks;
    }

    public TimedPhase(String name, int seconds, boolean isSeconds) {
        this(name, seconds * 20);
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public int getDurationTicks() {
        return durationTicks;
    }

    @Override
    public boolean isIndefinite() {
        return durationTicks <= 0;
    }

    @Override
    public void onStart(Game game) {
    }

    @Override
    public void onTick(Game game, int ticksRemaining) {
    }

    @Override
    public void onEnd(Game game) {
    }
}
