package com.marafis.voltwise.seed.domain;

import java.math.BigDecimal;
import java.time.Instant;

public record TariffInterval(Instant start, BigDecimal eurPerKwh) {
}
