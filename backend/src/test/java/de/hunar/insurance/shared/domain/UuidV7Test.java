package de.hunar.insurance.shared.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UuidV7Test {

    @Test
    void createsVersion7IdsContainingTheCurrentTime() {
        long before = Instant.now().toEpochMilli();

        UUID id = UuidV7.next();

        assertThat(id.version()).isEqualTo(7);
        assertThat(id.variant()).isEqualTo(2);
        assertThat(id.getMostSignificantBits() >>> 16).isBetween(before, Instant.now().toEpochMilli() + 1);
    }

    @Test
    void laterIdsSortAfterEarlierOnes() {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) {
            ids.add(UuidV7.next().toString());
        }

        assertThat(ids).isSorted().doesNotHaveDuplicates();
    }
}
