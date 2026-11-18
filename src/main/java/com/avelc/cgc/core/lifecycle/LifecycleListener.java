package com.avelc.cgc.core.lifecycle;

@FunctionalInterface
public interface LifecycleListener {
    void onStateChanged(SessionState oldState, SessionState newState);
}
