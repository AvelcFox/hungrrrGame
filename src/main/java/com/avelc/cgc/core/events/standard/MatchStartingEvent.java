package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.Cancellable;
import com.avelc.cgc.core.events.GameEvent;

public class MatchStartingEvent extends GameEvent implements Cancellable {
    private boolean cancelled = false;
    private final int countdownSeconds;

    public MatchStartingEvent(String sessionId, int countdownSeconds) {
        super(sessionId);
        this.countdownSeconds = countdownSeconds;
    }

    public int getCountdownSeconds() {
        return countdownSeconds;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}
