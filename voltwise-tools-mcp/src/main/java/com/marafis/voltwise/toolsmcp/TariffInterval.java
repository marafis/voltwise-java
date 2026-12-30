package com.marafis.voltwise.toolsmcp;

import java.math.BigDecimal;
import java.time.Instant;

public record TariffInterval(Instant start, BigDecimal eurPerKwh) {}
