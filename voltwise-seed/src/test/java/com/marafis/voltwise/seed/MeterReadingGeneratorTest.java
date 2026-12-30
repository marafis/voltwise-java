package com.marafis.voltwise.seed;

import com.marafis.voltwise.seed.domain.HouseholdProfile;
import com.marafis.voltwise.seed.domain.MeterInterval;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class MeterReadingGeneratorTest {

    private static final ZoneId ZONE =
            ZoneId.of("Europe/Amsterdam");

    private static final LocalDate START =
            LocalDate.of(2026, 11, 1);

    private static final long SEED = 42L;

    private HouseholdProfile profile(
            boolean ev,
            boolean heatPump,
            boolean solar) {

        return new HouseholdProfile(
                "household-1",
                ev,
                heatPump,
                solar,
                0.5
        );
    }

    @Test
    void generates2880NonNegativeDeterministicReadings() {
        var profile = profile(false, false, false);

        List<MeterInterval> first =
                MeterReadingGenerator.generate(profile, SEED, START, 30);

        List<MeterInterval> second =
                MeterReadingGenerator.generate(profile, SEED, START, 30);

        assertThat(first).hasSize(2880);

        assertThat(first)
                .allSatisfy(interval ->
                        assertThat(interval.kwh())
                                .isGreaterThanOrEqualTo(0.0));

        assertThat(first).isEqualTo(second);
    }

    @Test
    void eveningAverageIsHigherThanNightAverage() {
        var readings = MeterReadingGenerator.generate(
                profile(false, false, false), SEED, START, 30);

        assertThat(average(readings, 17, 22))
                .isGreaterThan(average(readings, 0, 6));
    }

    @Test
    void evHouseholdUsesMoreEnergyThanHouseholdWithoutEv() {
        var withoutEv = MeterReadingGenerator.generate(
                profile(false, false, false), SEED, START, 30);

        var withEv = MeterReadingGenerator.generate(
                profile(true, false, false), SEED, START, 30);

        assertThat(total(withEv)).isGreaterThan(total(withoutEv));
    }

    @Test
    void solarHouseholdHasLowerMiddayAverage() {
        var withoutSolar = MeterReadingGenerator.generate(
                profile(false, false, false), SEED, START, 30);

        var withSolar = MeterReadingGenerator.generate(
                profile(false, false, true), SEED, START, 30);

        assertThat(average(withSolar, 10, 15))
                .isLessThan(average(withoutSolar, 10, 15));
    }

    @Test
    void rejectsNonPositiveDays() {
        assertThatThrownBy(() ->
                MeterReadingGenerator.generate(
                        profile(false, false, false), SEED, START, 0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                MeterReadingGenerator.generate(
                        profile(false, false, false), SEED, START, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private double total(List<MeterInterval> readings) {
        return readings.stream()
                .mapToDouble(MeterInterval::kwh)
                .sum();
    }

    private double average(
            List<MeterInterval> readings,
            int fromHour,
            int toHour) {

        return readings.stream()
                .filter(interval -> {
                    int hour = interval.start()
                            .atZone(ZONE)
                            .getHour();

                    return hour >= fromHour && hour < toHour;
                })
                .mapToDouble(MeterInterval::kwh)
                .average()
                .orElseThrow();
    }
}