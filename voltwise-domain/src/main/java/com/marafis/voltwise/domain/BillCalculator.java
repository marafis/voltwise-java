package com.marafis.voltwise.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class BillCalculator {

    private final BillConfig config;

    public BillCalculator(BillConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public BillBreakdown calculate(BillInput input) {
        Objects.requireNonNull(input, "input");
        Map<Instant, BigDecimal> hourlyRates = new HashMap<>();
        for (TariffInterval tariff : input.tariffs()) {
            BigDecimal previous =
                    hourlyRates.put(tariff.start().truncatedTo(ChronoUnit.HOURS), tariff.eurPerKwh());
            if (previous != null) {
                throw new IllegalArgumentException("Multiple tariff intervals start in the same hour");
            }
        }

        BigDecimal energy = BigDecimal.ZERO;
        BigDecimal totalKwh = BigDecimal.ZERO;
        for (MeterReading reading : input.readings()) {
            var readingDate = reading.intervalStart().atZone(ZoneOffset.UTC).toLocalDate();
            if (readingDate.isBefore(input.periodStart()) || readingDate.isAfter(input.periodEnd())) {
                continue;
            }
            BigDecimal hourlyRate =
                    hourlyRates.get(reading.intervalStart().truncatedTo(ChronoUnit.HOURS));
            if (hourlyRate == null) {
                throw new IllegalArgumentException(
                        "No tariff available for reading at " + reading.intervalStart());
            }
            energy = energy.add(reading.consumptionKwh().multiply(hourlyRate));
            totalKwh = totalKwh.add(reading.consumptionKwh());
        }

        BigDecimal roundedEnergy = roundLine(energy);
        long billableDays = ChronoUnit.DAYS.between(input.periodStart(), input.periodEnd()) + 1;
        BigDecimal roundedFixed =
                roundLine(config.fixedFeePerDay().multiply(BigDecimal.valueOf(billableDays)));
        BigDecimal roundedTax =
                roundLine(totalKwh.multiply(config.energyTaxPerKwh()));
        BigDecimal subtotal = roundedEnergy.add(roundedFixed).add(roundedTax);
        BigDecimal roundedVat = roundLine(subtotal.multiply(config.vatRate()));

        // Sum displayed (rounded) lines so the itemized amounts always reconcile exactly to total.
        BigDecimal total = roundedEnergy.add(roundedFixed).add(roundedTax).add(roundedVat);
        return new BillBreakdown(roundedEnergy, roundedFixed, roundedTax, roundedVat, total);
    }

    private static BigDecimal roundLine(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
