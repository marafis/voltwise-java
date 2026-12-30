package com.marafis.voltwise.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * One smart-meter interval reading.
 *
 * <p>Domain rule: money and energy quantities are {@link BigDecimal}, never {@code double}, and
 * never computed by an LLM. Deterministic Java calculates; the model only explains.
 */
public record MeterReading(String householdId, Instant intervalStart, BigDecimal consumptionKwh) {

    public MeterReading {
        Objects.requireNonNull(householdId, "householdId");
        Objects.requireNonNull(intervalStart, "intervalStart");
        Objects.requireNonNull(consumptionKwh, "consumptionKwh");
        if (householdId.isBlank()) {
            throw new IllegalArgumentException("householdId must not be blank");
        }
        if (consumptionKwh.signum() < 0) {
            throw new IllegalArgumentException("consumptionKwh must not be negative");
        }
    }
}
