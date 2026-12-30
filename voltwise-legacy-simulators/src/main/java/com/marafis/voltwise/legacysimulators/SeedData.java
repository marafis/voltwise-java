package com.marafis.voltwise.legacysimulators;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public class SeedData {

    private final Map<String, Household> households;
    private final Map<String, List<Reading>> readings;
    private final List<Tariff> tariffs;

    public SeedData(Path dir) {
        households = load(dir, "households.csv", SeedData::parseHousehold).stream()
                .collect(Collectors.toUnmodifiableMap(Household::householdId, Function.identity()));
        readings = load(dir, "meter_readings.csv", SeedData::parseReading).stream()
                .collect(Collectors.groupingBy(
                        Reading::householdId,
                        Collectors.collectingAndThen(Collectors.toList(), List::copyOf)));
        tariffs = List.copyOf(load(dir, "tariffs.csv", SeedData::parseTariff));
    }

    public Optional<Household> household(String id) {
        return Optional.ofNullable(households.get(id));
    }

    public List<Reading> readings(String id) {
        return readings.getOrDefault(id, List.of());
    }

    public List<Tariff> tariffs() {
        return tariffs;
    }

    private static <T> List<T> load(Path dir, String filename, Function<String[], T> parser) {
        Path file = dir.resolve(filename);
        if (!Files.isRegularFile(file)) {
            throw new IllegalStateException("Required seed CSV not found: " + file.toAbsolutePath());
        }
        try {
            List<String> lines = Files.readAllLines(file);
            if (lines.isEmpty()) {
                throw new IllegalStateException("Seed CSV is empty: " + file.toAbsolutePath());
            }
            return lines.stream()
                    .skip(1)
                    .filter(line -> !line.isBlank())
                    .map(line -> parser.apply(line.split(",", -1)))
                    .toList();
        } catch (IOException e) {
            throw new IllegalStateException("Could not read seed CSV: " + file.toAbsolutePath(), e);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Invalid seed CSV: " + file.toAbsolutePath(), e);
        }
    }

    private static Household parseHousehold(String[] values) {
        requireColumns(values, 5);
        return new Household(
                values[0],
                Boolean.parseBoolean(values[1]),
                Boolean.parseBoolean(values[2]),
                Boolean.parseBoolean(values[3]),
                new BigDecimal(values[4]));
    }

    private static Reading parseReading(String[] values) {
        requireColumns(values, 3);
        return new Reading(values[0], Instant.parse(values[1]), new BigDecimal(values[2]));
    }

    private static Tariff parseTariff(String[] values) {
        requireColumns(values, 2);
        return new Tariff(Instant.parse(values[0]), new BigDecimal(values[1]));
    }

    private static void requireColumns(String[] values, int expected) {
        if (values.length != expected) {
            throw new IllegalArgumentException(
                    "Expected " + expected + " CSV columns but found " + values.length);
        }
    }
}
