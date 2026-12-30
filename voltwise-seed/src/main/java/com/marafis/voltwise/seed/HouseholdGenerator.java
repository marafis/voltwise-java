package com.marafis.voltwise.seed;

import com.marafis.voltwise.seed.domain.HouseholdProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

public class HouseholdGenerator {
    public static List<HouseholdProfile> generate(long seed, int count) {
        var random = new SplittableRandom(seed);
        var households = new ArrayList<HouseholdProfile>(count);
        for (int i = 1; i <= count; i++) {
            String id = String.format("HH-%03d", i);
            boolean hasEv = random.nextDouble() < 0.4;
            boolean hasHeatPump = random.nextDouble() < 0.3;
            boolean hasSolar = random.nextDouble() < 0.35;
            double baseLoadKw = 0.15 + random.nextDouble() * (0.45 - 0.15);
            households.add(new HouseholdProfile(id, hasEv, hasHeatPump, hasSolar, baseLoadKw));
        }
        return households;
    }
}
