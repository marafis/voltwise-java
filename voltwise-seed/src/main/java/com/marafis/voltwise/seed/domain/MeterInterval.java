package com.marafis.voltwise.seed.domain;

import java.time.Instant;

public record MeterInterval(String householdId, Instant start, double kwh) {
}
