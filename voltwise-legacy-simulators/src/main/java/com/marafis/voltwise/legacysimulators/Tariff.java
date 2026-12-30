package com.marafis.voltwise.legacysimulators;

import java.math.BigDecimal;
import java.time.Instant;

public record Tariff(Instant start, BigDecimal eurPerKwh) {}
