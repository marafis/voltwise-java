package com.marafis.voltwise.toolsmcp;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

record ToolDateRange(LocalDate from, LocalDate to) {

    ToolDateRange {
        if (from == null || to == null || to.isBefore(from)) {
            throw new ToolException("INVALID_RANGE", "A valid inclusive date range is required");
        }
        if (ChronoUnit.DAYS.between(from, to) >= 7) {
            throw new ToolException("RANGE_TOO_LARGE", "Date range must not exceed 7 days");
        }
    }

    Instant startInclusive() {
        return from.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    Instant endExclusive() {
        return to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    boolean contains(Instant instant) {
        return !instant.isBefore(startInclusive()) && instant.isBefore(endExclusive());
    }
}
