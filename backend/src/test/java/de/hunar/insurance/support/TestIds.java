package de.hunar.insurance.support;

import java.util.UUID;

/** Readable, deterministic identifiers for tests: {@code id(7)} ends in {@code ...000000000007}. */
public final class TestIds {
    private TestIds() {
    }

    public static UUID id(long number) {
        return new UUID(0x0000000000007000L, 0x8000000000000000L | number);
    }
}
