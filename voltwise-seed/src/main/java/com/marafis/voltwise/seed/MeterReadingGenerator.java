package com.marafis.voltwise.seed;

import com.marafis.voltwise.seed.domain.HouseholdProfile;
import com.marafis.voltwise.seed.domain.MeterInterval;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

public class MeterReadingGenerator {

    private static final ZoneId ZONE = ZoneId.of("Europe/Amsterdam");

    // Typical home EV charging power; 7.4 kW is also common.
    private static final double EV_CHARGING_KW = 3.7;
    private static final double HEAT_PUMP_KW = 1.2;
    private static final double SOLAR_PEAK_KW = 1.5;

    public static List<MeterInterval> generate(
            HouseholdProfile profile,
            long seed,
            LocalDate startDate,
            int days) {

        if (days <= 0) {
            throw new IllegalArgumentException("days must be positive");
        }

        if (profile == null || startDate == null) {
            throw new IllegalArgumentException(
                    "profile and startDate must not be null");
        }

        var random = new SplittableRandom(seed);
        var intervals = new ArrayList<MeterInterval>(days * 96);

        var firstDay = startDate.atStartOfDay(ZONE);

        for (int d = 0; d < days; d++) {
            boolean evChargingTonight =
                    profile.hasEv() && random.nextDouble() < 0.60;

            for (int slot = 0; slot < 96; slot++) {
                var local = firstDay
                        .plusDays(d)
                        .plusMinutes(slot * 15L);

                int hour = local.getHour();
                int minute = local.getMinute();

                double kw = profile.baseLoadKw() * shapeFor(hour);

                // EV charging: 23:00–05:00, selected once per day.
                if (evChargingTonight && (hour >= 23 || hour < 5)) {
                    kw += EV_CHARGING_KW;
                }

                // November heating season.
                if (profile.hasHeatPump() && hour >= 5 && hour < 23) {
                    kw += HEAT_PUMP_KW;
                }

                // Solar generation: 10:00–15:00, peak at 13:00.
                if (profile.hasSolar() && hour >= 10 && hour < 15) {
                    double decimalHour = hour + minute / 60.0;

                    double solarFactor = decimalHour <= 13
                            ? (decimalHour - 10) / 3.0
                            : (15 - decimalHour) / 2.0;

                    kw -= SOLAR_PEAK_KW * Math.max(0, solarFactor);
                }

                // Import-only metering: surplus solar export is floored at zero.
                // Export/feed-in accounting is intentionally deferred.
                kw = Math.max(0, kw);

                double noise = 0.85 + random.nextDouble() * 0.30;
                kw *= noise;

                double kwh = kw * 0.25;

                intervals.add(new MeterInterval(
                        profile.id(),
                        local.toInstant(),
                        kwh
                ));
            }
        }

        return intervals;
    }

    static double shapeFor(int hour) {
        if (hour < 6) {
            return 0.55; // Night
        }
        if (hour < 9) {
            return 1.15; // Morning
        }
        if (hour < 17) {
            return 0.85; // Day
        }
        if (hour < 22) {
            return 1.45; // Evening
        }
        return 0.75; // Late
    }
}