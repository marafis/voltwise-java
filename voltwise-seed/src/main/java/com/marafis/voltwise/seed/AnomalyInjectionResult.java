package com.marafis.voltwise.seed;

import com.marafis.voltwise.seed.domain.AnomalyLabel;
import com.marafis.voltwise.seed.domain.MeterInterval;

import java.util.List;

public record AnomalyInjectionResult(
        List<MeterInterval> readings,
        List<AnomalyLabel> labels) {

    public AnomalyInjectionResult {
        readings = List.copyOf(readings);
        labels = List.copyOf(labels);
    }
}
