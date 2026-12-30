package com.marafis.voltwise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DegreeDayNormalizerTest {

    private final DegreeDayNormalizer normalizer = new DegreeDayNormalizer();

    @Test
    void normalizesConsumptionToReferenceDegreeDays() {
        BigDecimal normalized =
                normalizer.normalize(
                        new BigDecimal("300"), new BigDecimal("400"), new BigDecimal("300"));

        assertThat(normalized).isEqualByComparingTo("225");
    }

    @Test
    void rejectsZeroOrNegativeActualDegreeDays() {
        assertThatThrownBy(
                        () ->
                                normalizer.normalize(
                                        new BigDecimal("300"),
                                        BigDecimal.ZERO,
                                        new BigDecimal("300")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("actualDegreeDays");
        assertThatThrownBy(
                        () ->
                                normalizer.normalize(
                                        new BigDecimal("300"),
                                        new BigDecimal("-1"),
                                        new BigDecimal("300")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("actualDegreeDays");
    }
}
