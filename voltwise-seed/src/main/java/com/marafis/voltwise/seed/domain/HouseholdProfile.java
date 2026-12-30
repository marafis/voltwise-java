package com.marafis.voltwise.seed.domain;

public record HouseholdProfile(String id,
                               boolean hasEv,
                               boolean hasHeatPump,
                               boolean hasSolar,
                               double baseLoadKw) {
}
