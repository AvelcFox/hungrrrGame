package com.avelc.cgc.core.lifecycle;

public enum SessionState {
    CREATED,
    INITIALIZING,
    WAITING,
    STARTING,
    RUNNING,
    PAUSED,
    ENDING,
    FINISHED,
    FAILED;

    public boolean isTerminal() {
        return this == FINISHED || this == FAILED;
    }

    public boolean isInProgress() {
        return this == STARTING || this == RUNNING || this == PAUSED || this == ENDING;
    }
}
