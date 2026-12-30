package com.marafis.voltwise.seed;

import com.marafis.voltwise.seed.domain.AnomalyLabel;
import com.marafis.voltwise.seed.domain.AnomalyType;
import com.marafis.voltwise.seed.domain.MeterInterval;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

public class AnomalyInjector {

    private static final int STUCK_INTERVALS = 8;
    private static final int MISSING_INTERVALS = 4;

    public static AnomalyInjectionResult inject(
            List<MeterInterval> readings,
            long seed) {

        if (readings == null) {
            throw new IllegalArgumentException("readings must not be null");
        }

        var groups = new LinkedHashMap<String, List<IndexedInterval>>();
        for (int i = 0; i < readings.size(); i++) {
            var reading = readings.get(i);
            if (reading == null) {
                throw new IllegalArgumentException("readings must not contain null");
            }
            groups.computeIfAbsent(reading.householdId(), ignored -> new ArrayList<>())
                    .add(new IndexedInterval(i, reading));
        }

        var random = new SplittableRandom(seed);
        var replacements = new HashMap<Integer, MeterInterval>();
        var removed = new HashSet<Integer>();
        var labels = new ArrayList<AnomalyLabel>(groups.size() * 3);

        for (var entry : groups.entrySet()) {
            var series = entry.getValue();
            series.sort(Comparator.comparing(indexed -> indexed.interval().start()));
            var placements = choosePlacements(series.size(), random);

            int stuckStart = placements.get(AnomalyType.STUCK_METER);
            double stuckValue = series.get(stuckStart).interval().kwh();
            for (int i = stuckStart; i < stuckStart + STUCK_INTERVALS; i++) {
                var indexed = series.get(i);
                replacements.put(indexed.originalIndex(), new MeterInterval(
                        indexed.interval().householdId(),
                        indexed.interval().start(),
                        stuckValue
                ));
            }
            labels.add(new AnomalyLabel(
                    entry.getKey(),
                    series.get(stuckStart).interval().start(),
                    AnomalyType.STUCK_METER
            ));

            int missingStart = placements.get(AnomalyType.MISSING_INTERVALS);
            for (int i = missingStart; i < missingStart + MISSING_INTERVALS; i++) {
                removed.add(series.get(i).originalIndex());
            }
            labels.add(new AnomalyLabel(
                    entry.getKey(),
                    series.get(missingStart).interval().start(),
                    AnomalyType.MISSING_INTERVALS
            ));

            int spikeIndex = placements.get(AnomalyType.SPIKE);
            var spike = series.get(spikeIndex);
            replacements.put(spike.originalIndex(), new MeterInterval(
                    spike.interval().householdId(),
                    spike.interval().start(),
                    spike.interval().kwh() * 8
            ));
            labels.add(new AnomalyLabel(
                    entry.getKey(),
                    spike.interval().start(),
                    AnomalyType.SPIKE
            ));
        }

        var modifiedReadings = new ArrayList<MeterInterval>(
                readings.size() - removed.size());
        for (int i = 0; i < readings.size(); i++) {
            if (!removed.contains(i)) {
                modifiedReadings.add(replacements.getOrDefault(i, readings.get(i)));
            }
        }

        return new AnomalyInjectionResult(modifiedReadings, labels);
    }

    private static Map<AnomalyType, Integer> choosePlacements(
            int seriesSize,
            SplittableRandom random) {

        if (seriesSize < STUCK_INTERVALS + MISSING_INTERVALS + 3) {
            throw new IllegalArgumentException(
                    "each household needs at least 15 readings to inject non-overlapping anomalies");
        }

        var occupied = new boolean[seriesSize];
        var placements = new HashMap<AnomalyType, Integer>();
        var types = new ArrayList<>(List.of(
                AnomalyType.STUCK_METER,
                AnomalyType.MISSING_INTERVALS,
                AnomalyType.SPIKE
        ));
        shuffle(types, random);

        if (!place(types, 0, occupied, placements, random)) {
            throw new IllegalStateException("could not place non-overlapping anomalies");
        }
        return placements;
    }

    private static boolean place(
            List<AnomalyType> types,
            int typeIndex,
            boolean[] occupied,
            Map<AnomalyType, Integer> placements,
            SplittableRandom random) {

        if (typeIndex == types.size()) {
            return true;
        }

        var type = types.get(typeIndex);
        int length = length(type);
        var candidates = new ArrayList<Integer>();
        for (int start = 1; start + length <= occupied.length - 1; start++) {
            if (isAvailable(occupied, start, length)) {
                candidates.add(start);
            }
        }
        shuffle(candidates, random);

        for (int start : candidates) {
            setOccupied(occupied, start, length, true);
            placements.put(type, start);
            if (place(types, typeIndex + 1, occupied, placements, random)) {
                return true;
            }
            placements.remove(type);
            setOccupied(occupied, start, length, false);
        }
        return false;
    }

    private static int length(AnomalyType type) {
        return switch (type) {
            case SPIKE -> 1;
            case STUCK_METER -> STUCK_INTERVALS;
            case MISSING_INTERVALS -> MISSING_INTERVALS;
        };
    }

    private static boolean isAvailable(boolean[] occupied, int start, int length) {
        for (int i = start; i < start + length; i++) {
            if (occupied[i]) {
                return false;
            }
        }
        return true;
    }

    private static void setOccupied(
            boolean[] occupied,
            int start,
            int length,
            boolean value) {

        for (int i = start; i < start + length; i++) {
            occupied[i] = value;
        }
    }

    private static <T> void shuffle(List<T> values, SplittableRandom random) {
        for (int i = values.size() - 1; i > 0; i--) {
            int swapIndex = random.nextInt(i + 1);
            var value = values.get(i);
            values.set(i, values.get(swapIndex));
            values.set(swapIndex, value);
        }
    }

    private record IndexedInterval(int originalIndex, MeterInterval interval) {
    }
}
