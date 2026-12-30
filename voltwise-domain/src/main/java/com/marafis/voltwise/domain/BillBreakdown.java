package com.marafis.voltwise.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record BillBreakdown(
        BigDecimal energy,
        BigDecimal fixed,
        BigDecimal tax,
        BigDecimal vat,
        BigDecimal total) {

    public BillBreakdown {
        Objects.requireNonNull(energy, "energy");
        Objects.requireNonNull(fixed, "fixed");
        Objects.requireNonNull(tax, "tax");
        Objects.requireNonNull(vat, "vat");
        Objects.requireNonNull(total, "total");
    }
}
