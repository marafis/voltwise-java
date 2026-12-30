package com.marafis.voltwise.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record BillInput(
        List<MeterReading> readings,
        List<TariffInterval> tariffs,
        LocalDate periodStart,
        LocalDate periodEnd) {

    public BillInput {
        readings = List.copyOf(Objects.requireNonNull(readings, "readings"));
        tariffs = List.copyOf(Objects.requireNonNull(tariffs, "tariffs"));
        Objects.requireNonNull(periodStart, "periodStart");
        Objects.requireNonNull(periodEnd, "periodEnd");
        if (periodEnd.isBefore(periodStart)) {
            throw new IllegalArgumentException("periodEnd must not be before periodStart");
        }
    }
}
