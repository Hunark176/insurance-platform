package de.hunar.insurance.product;

import de.hunar.insurance.product.domain.Product;
import de.hunar.insurance.shared.domain.ClaimType;
import de.hunar.insurance.shared.domain.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductClaimTypesTest {
    private static Product product(Set<ClaimType> claimTypes) {
        return new Product("P-1", "Product", new BigDecimal("1000.00"), new BigDecimal("10.00"), null, claimTypes);
    }

    @Test
    void coversOnlyTheGivenClaimTypes() {
        Product product = product(EnumSet.of(ClaimType.AUTO, ClaimType.HOME));

        assertThat(product.coversClaimType(ClaimType.AUTO)).isTrue();
        assertThat(product.coversClaimType(ClaimType.HOME)).isTrue();
        assertThat(product.coversClaimType(ClaimType.LIABILITY)).isFalse();
        assertThat(product.coversClaimType(ClaimType.LIFE)).isFalse();
    }

    @Test
    void requiresAtLeastOneClaimType() {
        assertThatThrownBy(() -> product(Set.of()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("claimTypes");
        assertThatThrownBy(() -> product(null))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("claimTypes");
    }

    @Test
    void acceptsAnImmutableSetOfClaimTypes() {
        Product product = product(Set.of(ClaimType.AUTO, ClaimType.HOME));

        assertThat(product.getClaimTypes()).containsExactlyInAnyOrder(ClaimType.AUTO, ClaimType.HOME);
    }

    @Test
    void rejectsANullClaimTypeInsideTheSet() {
        Set<ClaimType> withNull = new java.util.HashSet<>();
        withNull.add(ClaimType.AUTO);
        withNull.add(null);

        assertThatThrownBy(() -> product(withNull)).isInstanceOf(DomainException.class);
    }

    @Test
    void doesNotShareTheCallersSet() {
        Set<ClaimType> given = EnumSet.of(ClaimType.AUTO);
        Product product = product(given);

        given.add(ClaimType.LIFE);

        assertThat(product.coversClaimType(ClaimType.LIFE)).isFalse();
    }

    @Test
    void theConvenienceConstructorCoversAllClaimTypes() {
        Product product = new Product("P-2", "Product", new BigDecimal("1000.00"), new BigDecimal("10.00"));

        assertThat(product.getClaimTypes()).containsExactlyInAnyOrder(ClaimType.values());
    }
}
