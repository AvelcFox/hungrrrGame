package com.avelc.cgc.core.lifecycle;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class StateTransitionValidator {
    private static final Map<SessionState, Set<SessionState>> VALID_TRANSITIONS = new EnumMap<>(SessionState.class);

    static {
        VALID_TRANSITIONS.put(SessionState.CREATED, EnumSet.of(SessionState.INITIALIZING, SessionState.FAILED));
        VALID_TRANSITIONS.put(SessionState.INITIALIZING, EnumSet.of(SessionState.WAITING, SessionState.FAILED));
        VALID_TRANSITIONS.put(SessionState.WAITING, EnumSet.of(SessionState.STARTING, SessionState.FAILED));
        VALID_TRANSITIONS.put(SessionState.STARTING, EnumSet.of(SessionState.RUNNING, SessionState.FAILED));
        VALID_TRANSITIONS.put(SessionState.RUNNING, EnumSet.of(SessionState.PAUSED, SessionState.ENDING, SessionState.FAILED));
        VALID_TRANSITIONS.put(SessionState.PAUSED, EnumSet.of(SessionState.RUNNING, SessionState.ENDING, SessionState.FAILED));
        VALID_TRANSITIONS.put(SessionState.ENDING, EnumSet.of(SessionState.FINISHED, SessionState.FAILED));
        VALID_TRANSITIONS.put(SessionState.FINISHED, EnumSet.noneOf(SessionState.class));
        VALID_TRANSITIONS.put(SessionState.FAILED, EnumSet.noneOf(SessionState.class));
    }

    private StateTransitionValidator() {}

    public static boolean isValid(SessionState current, SessionState next) {
        if (current == null || next == null) return false;
        Set<SessionState> allowed = VALID_TRANSITIONS.get(current);
        return allowed != null && allowed.contains(next);
    }

    public static void validate(SessionState current, SessionState next) {
        if (!isValid(current, next)) {
            throw new IllegalStateTransitionException(current, next);
        }
    }
}
