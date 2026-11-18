package com.avelc.cgc.core.events;

@FunctionalInterface
public interface EventSubscription {
    void unsubscribe();
}
