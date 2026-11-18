package com.avelc.cgc.core.events;

public enum EventPriority {
    LOWEST(10),
    LOW(20),
    NORMAL(30),
    HIGH(40),
    HIGHEST(50),
    MONITOR(60);

    private final int slot;

    EventPriority(int slot) {
        this.slot = slot;
    }

    public int getSlot() {
        return slot;
    }
}
