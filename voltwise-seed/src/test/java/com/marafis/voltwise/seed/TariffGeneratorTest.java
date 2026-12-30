package com.marafis.voltwise.seed;

import com.marafis.voltwise.seed.domain.TariffInterval;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TariffGeneratorTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Amsterdam");
    private static final LocalDate START = LocalDate.of(2026, 11, 1);
    private static final long SEED = 42L;

    @Test
    void generates720DeterministicHourlyIntervals() {
        List<TariffInterval> first =
                TariffGenerator.generate(SEED, START, 30);
        List<TariffInterval> second =
                TariffGenerator.generate(SEED, START, 30);

        assertThat(first).hasSize(720);
        assertThat(first).isEqualTo(second);
        for (int i = 1; i < first.size(); i++) {
            assertThat(first.get(i).start())
                    .isEqualTo(first.get(i - 1).start().plusSeconds(3600));
        }
    }

    @Test
    void generatedPricesStayAboveFloorAndEveningExceedsNight() {
        var intervals = TariffGenerator.generate(SEED, START, 30);

        assertThat(intervals)
                .allSatisfy(interval ->
                        assertThat(interval.eurPerKwh())
                                .isGreaterThanOrEqualTo(new BigDecimal("0.0500")));

        assertThat(average(intervals, 17, 22))
                .isGreaterThan(average(intervals, 0, 7));
    }

    private BigDecimal average(
            List<TariffInterval> intervals,
            int fromHour,
            int toHour) {

        var matchingIntervals = intervals.stream()
                .filter(interval -> {
                    int hour = interval.start().atZone(ZONE).getHour();
                    return hour >= fromHour && hour < toHour;
                })
                .toList();

        return matchingIntervals.stream()
                .map(TariffInterval::eurPerKwh)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(matchingIntervals.size()), 8,
                        java.math.RoundingMode.HALF_UP);
    }
}
