package com.avelc.cgc.shared.utilities;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public final class IdGenerator {
    private static final AtomicLong SEQUENCE = new AtomicLong(0);

    private IdGenerator() {}

    public static String generateSessionId(String prefix) {
        String cleanPrefix = (prefix == null || prefix.isBlank()) ? "session" : prefix.toLowerCase();
        return cleanPrefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    public static long nextSequenceNumber() {
        return SEQUENCE.incrementAndGet();
    }
}
