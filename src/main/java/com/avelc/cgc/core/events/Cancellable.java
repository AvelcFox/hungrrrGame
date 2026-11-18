package com.avelc.cgc.core.events;

public interface Cancellable {
    boolean isCancelled();
    void setCancelled(boolean cancelled);
}
