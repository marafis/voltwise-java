package com.marafis.voltwise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class BillCalculatorTest {

    private final BillCalculator calculator = new BillCalculator(BillConfig.demoDefaults());

    @Test
    void calculatesEnergyForOneReadingAtItsHourlyTariff() {
        BillInput input =
                new BillInput(
                        List.of(
                                new MeterReading(
                                        "HH-001",
                                        Instant.parse("2026-11-01T10:15:00Z"),
                                        new BigDecimal("2"))),
                        List.of(
                                new TariffInterval(
                                        Instant.parse("2026-11-01T10:00:00Z"),
                                        new BigDecimal("0.30"))),
                        LocalDate.parse("2026-11-01"),
                        LocalDate.parse("2026-11-01"));

        BillBreakdown result = calculator.calculate(input);

        assertThat(result.energy()).isEqualByComparingTo("0.60");
    }

    @Test
    void calculatesFixedFeeTaxVatAndTotalForThirtyDays() {
        BillInput input =
                new BillInput(
                        List.of(
                                new MeterReading(
                                        "HH-001",
                                        Instant.parse("2026-11-01T10:15:00Z"),
                                        new BigDecimal("2"))),
                        List.of(
                                new TariffInterval(
                                        Instant.parse("2026-11-01T10:00:00Z"),
                                        new BigDecimal("0.30"))),
                        LocalDate.parse("2026-11-01"),
                        LocalDate.parse("2026-11-30"));

        BillBreakdown result = calculator.calculate(input);

        assertThat(result.energy()).isEqualByComparingTo("0.60");
        assertThat(result.fixed()).isEqualByComparingTo("7.50");
        assertThat(result.tax()).isEqualByComparingTo("0.20");
        assertThat(result.vat()).isEqualByComparingTo("1.74");
        assertThat(result.total()).isEqualByComparingTo("10.04");
    }

    @Test
    void failsWhenAReadingHasNoHourlyTariff() {
        BillInput input =
                new BillInput(
                        List.of(
                                new MeterReading(
                                        "HH-001",
                                        Instant.parse("2026-11-01T10:15:00Z"),
                                        new BigDecimal("2"))),
                        List.of(),
                        LocalDate.parse("2026-11-01"),
                        LocalDate.parse("2026-11-01"));

        assertThatThrownBy(() -> calculator.calculate(input))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("2026-11-01T10:15:00Z");
    }

    @Test
    void calculatesGoldenBillAcrossTwoTariffBands() {
        BillInput input =
                new BillInput(
                        List.of(
                                new MeterReading(
                                        "HH-001",
                                        Instant.parse("2026-11-01T02:15:00Z"),
                                        new BigDecimal("4")),
                                new MeterReading(
                                        "HH-001",
                                        Instant.parse("2026-11-01T18:15:00Z"),
                                        new BigDecimal("3"))),
                        List.of(
                                new TariffInterval(
                                        Instant.parse("2026-11-01T02:00:00Z"),
                                        new BigDecimal("0.18")),
                                new TariffInterval(
                                        Instant.parse("2026-11-01T18:00:00Z"),
                                        new BigDecimal("0.38"))),
                        LocalDate.parse("2026-11-01"),
                        LocalDate.parse("2026-11-01"));

        BillBreakdown result = calculator.calculate(input);

        assertThat(result.energy()).isEqualByComparingTo("1.86");
        assertThat(result.fixed()).isEqualByComparingTo("0.25");
        assertThat(result.tax()).isEqualByComparingTo("0.70");
        assertThat(result.vat()).isEqualByComparingTo("0.59");
        assertThat(result.total()).isEqualByComparingTo("3.40");
    }

    @Test
    void generatedCasesPreserveCalculatorProperties() {
        Random random = new Random(2303);
        LocalDate date = LocalDate.parse("2026-11-01");
        Instant firstHour = date.atStartOfDay().toInstant(java.time.ZoneOffset.UTC);

        IntStream.range(0, 100).forEach(
                ignored -> {
                    List<MeterReading> readings =
                            IntStream.range(0, 3)
                                    .mapToObj(
                                            hour ->
                                                    new MeterReading(
                                                            "HH-001",
                                                            firstHour.plusSeconds(hour * 3600L + 900L),
                                                            BigDecimal.valueOf(random.nextInt(1, 101))))
                                    .toList();
                    List<TariffInterval> tariffs =
                            IntStream.range(0, 3)
                                    .mapToObj(
                                            hour ->
                                                    new TariffInterval(
                                                            firstHour.plusSeconds(hour * 3600L),
                                                            BigDecimal.valueOf(random.nextInt(1, 101), 2)))
                                    .toList();
                    BillInput input = new BillInput(readings, tariffs, date, date);
                    BillBreakdown original = calculator.calculate(input);

                    MeterReading firstReading = readings.getFirst();
                    List<MeterReading> increasedReadings =
                            java.util.stream.Stream.concat(
                                            java.util.stream.Stream.of(
                                                    new MeterReading(
                                                            firstReading.householdId(),
                                                            firstReading.intervalStart(),
                                                            firstReading.consumptionKwh()
                                                                    .add(BigDecimal.ONE))),
                                            readings.stream().skip(1))
                                    .toList();
                    BillBreakdown increased =
                            calculator.calculate(
                                    new BillInput(increasedReadings, tariffs, date, date));
                    assertThat(increased.total()).isGreaterThanOrEqualTo(original.total());

                    List<TariffInterval> doubledTariffs =
                            tariffs.stream()
                                    .map(
                                            tariff ->
                                                    new TariffInterval(
                                                            tariff.start(),
                                                            tariff.eurPerKwh()
                                                                    .multiply(BigDecimal.valueOf(2))))
                                    .toList();
                    BillBreakdown doubled =
                            calculator.calculate(
                                    new BillInput(readings, doubledTariffs, date, date));
                    assertThat(doubled.energy())
                            .isEqualByComparingTo(original.energy().multiply(BigDecimal.valueOf(2)));

                    assertThat(original.total())
                            .isEqualByComparingTo(
                                    original.energy()
                                            .add(original.fixed())
                                            .add(original.tax())
                                            .add(original.vat()));
                });
    }
}
