package com.marafis.voltwise.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record TariffInterval(Instant start, BigDecimal eurPerKwh) {

    public TariffInterval {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(eurPerKwh, "eurPerKwh");
        if (eurPerKwh.signum() < 0) {
            throw new IllegalArgumentException("eurPerKwh must not be negative");
        }
    }
}
