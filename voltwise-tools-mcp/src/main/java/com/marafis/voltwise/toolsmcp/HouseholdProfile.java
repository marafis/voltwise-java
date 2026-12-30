package com.marafis.voltwise.toolsmcp;

import java.math.BigDecimal;

public record HouseholdProfile(
        String householdId,
        boolean hasEv,
        boolean hasHeatPump,
        boolean hasSolar,
        BigDecimal baseLoadKw) {}
