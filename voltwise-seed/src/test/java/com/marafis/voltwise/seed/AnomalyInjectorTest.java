package com.marafis.voltwise.seed;

import com.marafis.voltwise.seed.domain.AnomalyType;
import com.marafis.voltwise.seed.domain.AnomalyLabel;
import com.marafis.voltwise.seed.domain.MeterInterval;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class AnomalyInjectorTest {

    private static final long SEED = 42L;
    private static final Instant START = Instant.parse("2026-11-01T00:00:00Z");
    private static final long INTERVAL_SECONDS = 15 * 60L;

    @Test
    void injectsThreeLabeledAnomaliesWithoutChangingInput() {
        var clean = readings("household-1", 96);
        var original = List.copyOf(clean);

        var result = AnomalyInjector.inject(clean, SEED);

        assertThat(clean).isEqualTo(original);
        assertThat(result.readings()).hasSize(clean.size() - 4);
        assertThat(result.labels()).hasSize(3);
        assertThat(result.labels())
                .extracting(label -> label.type())
                .containsExactlyInAnyOrder(
                        AnomalyType.SPIKE,
                        AnomalyType.STUCK_METER,
                        AnomalyType.MISSING_INTERVALS
                );

        var cleanByStart = indexByStart(clean);
        var modifiedByStart = indexByStart(result.readings());
        assertAnomalyWindowsAreSafe(clean, result.labels());
        var labelsByType = result.labels().stream()
                .collect(Collectors.toMap(label -> label.type(), Function.identity()));

        var spikeLabel = labelsByType.get(AnomalyType.SPIKE);
        assertThat(modifiedByStart.get(spikeLabel.start()).kwh())
                .isGreaterThan(cleanByStart.get(spikeLabel.start()).kwh());

        var stuckLabel = labelsByType.get(AnomalyType.STUCK_METER);
        double stuckValue = modifiedByStart.get(stuckLabel.start()).kwh();
        for (int i = 0; i < 8; i++) {
            Instant timestamp = stuckLabel.start().plusSeconds(i * INTERVAL_SECONDS);
            assertThat(modifiedByStart.get(timestamp)).isNotNull();
            assertThat(modifiedByStart.get(timestamp).kwh()).isEqualTo(stuckValue);
        }

        var missingLabel = labelsByType.get(AnomalyType.MISSING_INTERVALS);
        for (int i = 0; i < 4; i++) {
            Instant timestamp = missingLabel.start().plusSeconds(i * INTERVAL_SECONDS);
            assertThat(modifiedByStart).doesNotContainKey(timestamp);
        }
    }

    @Test
    void injectsThreeNonOverlappingAnomaliesPerHouseholdDeterministically() {
        var clean = new ArrayList<MeterInterval>();
        clean.addAll(readings("household-1", 96));
        clean.addAll(readings("household-2", 96));

        var first = AnomalyInjector.inject(clean, SEED);
        var second = AnomalyInjector.inject(clean, SEED);

        assertThat(first).isEqualTo(second);
        assertThat(first.labels()).hasSize(6);
        assertThat(first.readings()).hasSize(clean.size() - 8);
        assertThat(first.labels())
                .extracting(label -> label.householdId())
                .containsExactlyInAnyOrder(
                        "household-1", "household-1", "household-1",
                        "household-2", "household-2", "household-2"
                );
    }

    private List<MeterInterval> readings(String householdId, int count) {
        var result = new ArrayList<MeterInterval>(count);
        for (int i = 0; i < count; i++) {
            result.add(new MeterInterval(
                    householdId,
                    START.plusSeconds(i * INTERVAL_SECONDS),
                    0.25 + i * 0.01
            ));
        }
        return result;
    }

    private Map<Instant, MeterInterval> indexByStart(List<MeterInterval> readings) {
        return readings.stream().collect(Collectors.toMap(
                MeterInterval::start,
                Function.identity()
        ));
    }

    private void assertAnomalyWindowsAreSafe(
            List<MeterInterval> clean,
            List<AnomalyLabel> labels) {

        var indexByStart = new HashMap<Instant, Integer>();
        for (int i = 0; i < clean.size(); i++) {
            indexByStart.put(clean.get(i).start(), i);
        }

        var occupied = new HashSet<Integer>();
        for (var label : labels) {
            int startIndex = indexByStart.get(label.start());
            int length = switch (label.type()) {
                case SPIKE -> 1;
                case STUCK_METER -> 8;
                case MISSING_INTERVALS -> 4;
            };
            assertThat(startIndex).isGreaterThan(0);
            assertThat(startIndex + length).isLessThanOrEqualTo(clean.size() - 1);
            for (int i = startIndex; i < startIndex + length; i++) {
                assertThat(occupied.add(i)).isTrue();
            }
        }
    }
}
