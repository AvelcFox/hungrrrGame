package com.avelc.cgc.core.lifecycle;

import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class SessionLifecycle {
    private volatile SessionState currentState;
    private final List<LifecycleListener> listeners = new CopyOnWriteArrayList<>();
    private final Object stateLock = new Object();

    public SessionLifecycle() {
        this.currentState = SessionState.CREATED;
    }

    public SessionState getState() {
        return currentState;
    }

    public void addListener(LifecycleListener listener) {
        listeners.add(Preconditions.checkNotNull(listener, "listener cannot be null"));
    }

    public void removeListener(LifecycleListener listener) {
        listeners.remove(listener);
    }

    public synchronized void transitionTo(SessionState newState) {
        Preconditions.checkNotNull(newState, "newState cannot be null");
        synchronized (stateLock) {
            SessionState oldState = this.currentState;
            if (oldState == newState) {
                return;
            }
            StateTransitionValidator.validate(oldState, newState);
            this.currentState = newState;
            notifyListeners(oldState, newState);
        }
    }

    public synchronized boolean tryTransitionTo(SessionState newState) {
        if (newState == null) return false;
        synchronized (stateLock) {
            SessionState oldState = this.currentState;
            if (oldState == newState) return true;
            if (!StateTransitionValidator.isValid(oldState, newState)) {
                return false;
            }
            this.currentState = newState;
            notifyListeners(oldState, newState);
            return true;
        }
    }

    private void notifyListeners(SessionState oldState, SessionState newState) {
        for (LifecycleListener listener : listeners) {
            try {
                listener.onStateChanged(oldState, newState);
            } catch (Exception e) {
                System.err.printf("[SessionLifecycle] Error in lifecycle listener: %s%n", e.getMessage());
            }
        }
    }
}
