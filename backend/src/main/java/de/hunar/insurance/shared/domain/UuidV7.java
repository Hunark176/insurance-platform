package de.hunar.insurance.shared.domain;

import java.security.SecureRandom;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Creates time-ordered UUIDs (version 7, RFC 9562).
 *
 * <p>The first 48 bits are the Unix time in milliseconds, followed by the fraction of the
 * millisecond; the rest is random. New identifiers therefore sort after older ones, which keeps
 * database indexes compact and "ordered by id" meaning "ordered by creation". Within one JVM the
 * values are strictly increasing.</p>
 */
public final class UuidV7 {
    private static final SecureRandom RANDOM = new SecureRandom();
    /** Milliseconds shifted left by 12 bits plus a 12-bit fraction or counter. */
    private static final AtomicLong LAST_TIMESTAMP = new AtomicLong();

    private UuidV7() {
    }

    public static UUID next() {
        java.time.Instant now = java.time.Instant.now();
        long fraction = (now.getNano() % 1_000_000L) * 4096 / 1_000_000L;
        long candidate = (now.toEpochMilli() << 12) | fraction;
        long timestamp = LAST_TIMESTAMP.updateAndGet(last -> Math.max(last + 1, candidate));

        long mostSignificant = ((timestamp >>> 12) << 16) | 0x7000L | (timestamp & 0xFFFL);
        long leastSignificant = (RANDOM.nextLong() >>> 2) | 0x8000000000000000L;
        return new UUID(mostSignificant, leastSignificant);
    }
}
