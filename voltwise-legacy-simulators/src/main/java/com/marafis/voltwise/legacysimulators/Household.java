package com.marafis.voltwise.legacysimulators;

import java.math.BigDecimal;

public record Household(
        String householdId,
        boolean hasEv,
        boolean hasHeatPump,
        boolean hasSolar,
        BigDecimal baseLoadKw) {}
