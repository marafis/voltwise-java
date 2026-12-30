package com.marafis.voltwise.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Objects;

public final class DegreeDayNormalizer {

    public BigDecimal normalize(
            BigDecimal actualKwh, BigDecimal actualDegreeDays, BigDecimal referenceDegreeDays) {
        Objects.requireNonNull(actualKwh, "actualKwh");
        Objects.requireNonNull(actualDegreeDays, "actualDegreeDays");
        Objects.requireNonNull(referenceDegreeDays, "referenceDegreeDays");
        if (actualDegreeDays.signum() <= 0) {
            throw new IllegalArgumentException("actualDegreeDays must be greater than zero");
        }
        if (actualKwh.signum() < 0) {
            throw new IllegalArgumentException("actualKwh must not be negative");
        }
        if (referenceDegreeDays.signum() < 0) {
            throw new IllegalArgumentException("referenceDegreeDays must not be negative");
        }
        return actualKwh.multiply(referenceDegreeDays).divide(actualDegreeDays, MathContext.DECIMAL128);
    }
}
