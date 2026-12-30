package com.marafis.voltwise.toolsmcp;

import java.math.BigDecimal;
import java.time.Instant;

public record MeterInterval(String householdId, Instant start, BigDecimal kwh) {}
