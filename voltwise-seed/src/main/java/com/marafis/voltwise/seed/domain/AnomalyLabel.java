package com.marafis.voltwise.seed.domain;

import java.time.Instant;

public record AnomalyLabel(
        String householdId,
        Instant start,
        AnomalyType type) {
}
