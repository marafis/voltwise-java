package com.marafis.voltwise.legacysimulators;

import java.math.BigDecimal;
import java.time.Instant;

public record Reading(String householdId, Instant start, BigDecimal kwh) {}
