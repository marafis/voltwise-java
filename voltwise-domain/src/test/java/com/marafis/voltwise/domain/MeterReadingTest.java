package com.marafis.voltwise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class MeterReadingTest {

    @Test
    void acceptsValidReading() {
        var reading =
                new MeterReading("hh-001", Instant.parse("2027-01-04T00:00:00Z"), new BigDecimal("0.42"));
        assertThat(reading.consumptionKwh()).isEqualByComparingTo("0.42");
    }

    @Test
    void rejectsNegativeConsumption() {
        assertThatThrownBy(
                        () ->
                                new MeterReading(
                                        "hh-001",
                                        Instant.parse("2027-01-04T00:00:00Z"),
                                        new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
