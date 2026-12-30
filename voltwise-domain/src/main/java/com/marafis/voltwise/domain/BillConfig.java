package com.marafis.voltwise.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record BillConfig(
        BigDecimal fixedFeePerDay, BigDecimal energyTaxPerKwh, BigDecimal vatRate) {

    public BillConfig {
        Objects.requireNonNull(fixedFeePerDay, "fixedFeePerDay");
        Objects.requireNonNull(energyTaxPerKwh, "energyTaxPerKwh");
        Objects.requireNonNull(vatRate, "vatRate");
        if (fixedFeePerDay.signum() < 0 || energyTaxPerKwh.signum() < 0 || vatRate.signum() < 0) {
            throw new IllegalArgumentException("Bill rates must not be negative");
        }
    }

    /** Synthetic demo rates only; these are not representations of actual Dutch tariffs or taxes. */
    public static BillConfig demoDefaults() {
        return new BillConfig(new BigDecimal("0.25"), new BigDecimal("0.10"), new BigDecimal("0.21"));
    }
}
