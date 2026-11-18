package com.avelc.cgc.core.lifecycle;

public class IllegalStateTransitionException extends IllegalStateException {
    private final SessionState from;
    private final SessionState to;

    public IllegalStateTransitionException(SessionState from, SessionState to) {
        super(String.format("Illegal session state transition from %s to %s", from, to));
        this.from = from;
        this.to = to;
    }

    public SessionState getFrom() {
        return from;
    }

    public SessionState getTo() {
        return to;
    }
}
