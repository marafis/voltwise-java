package com.marafis.voltwise.seed;

import com.marafis.voltwise.seed.domain.TariffInterval;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

public class TariffGenerator {

    private static final ZoneId ZONE = ZoneId.of("Europe/Amsterdam");
    private static final double MIN_EUR_PER_KWH = 0.05;

    public static List<TariffInterval> generate(
            long seed,
            LocalDate startDate,
            int days) {

        if (days <= 0) {
            throw new IllegalArgumentException("days must be positive");
        }

        if (startDate == null) {
            throw new IllegalArgumentException("startDate must not be null");
        }

        int intervalCount = Math.multiplyExact(days, 24);
        var random = new SplittableRandom(seed);
        var intervals = new ArrayList<TariffInterval>(intervalCount);
        var firstHour = startDate.atStartOfDay(ZONE);

        for (int hourIndex = 0; hourIndex < intervalCount; hourIndex++) {
            var start = firstHour.plusHours(hourIndex);
            double price = basePriceFor(start.getHour());
            double noise = 0.85 + random.nextDouble() * 0.30;
            // Real dynamic tariffs can approach zero or go negative; this model floors them at €0.05.
            price = Math.max(MIN_EUR_PER_KWH, price * noise);

            intervals.add(new TariffInterval(
                    start.toInstant(),
                    BigDecimal.valueOf(price).setScale(4, RoundingMode.HALF_UP)
            ));
        }

        return intervals;
    }

    private static double basePriceFor(int hour) {
        if (hour < 7) {
            return 0.18; // Night, 00:00-06:59
        }
        if (hour < 10) {
            return 0.30; // Morning, 07:00-09:59
        }
        if (hour < 17) {
            return 0.24; // Day, 10:00-16:59
        }
        if (hour < 22) {
            return 0.38; // Evening, 17:00-21:59
        }
        return 0.22; // Late, 22:00-23:59
    }
}
