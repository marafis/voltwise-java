package com.marafis.voltwise.seed;

import com.marafis.voltwise.seed.domain.AnomalyLabel;
import com.marafis.voltwise.seed.domain.HouseholdProfile;
import com.marafis.voltwise.seed.domain.MeterInterval;
import com.marafis.voltwise.seed.domain.TariffInterval;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Synthetic data generator entry point (Story 1.3).
 *
 * <p>Deterministic by design: same seed in, same dataset out, including labelled anomalies — that
 * ground truth is what makes anomaly precision/recall measurable later.
 */
public final class SeedMain {

    private static final int HOUSEHOLD_COUNT = 20;
    private static final int DAYS = 30;
    private static final LocalDate START_DATE = LocalDate.of(2026, 11, 1);
    private static final long DEFAULT_SEED = 42L;
    private static final Path DEFAULT_OUTPUT_DIR = Path.of("data", "seed");

    private SeedMain() {}

    public static void main(String[] args) throws IOException {
        if (args.length > 2) {
            throw new IllegalArgumentException(
                    "Usage: SeedMain [outputDir] [seed]");
        }

        Path outputDir = args.length > 0
                ? Path.of(args[0])
                : DEFAULT_OUTPUT_DIR;
        long seed = args.length > 1
                ? Long.parseLong(args[1])
                : DEFAULT_SEED;

        var households = HouseholdGenerator.generate(seed, HOUSEHOLD_COUNT);
        var readings = new ArrayList<MeterInterval>(HOUSEHOLD_COUNT * DAYS * 96);
        var labels = new ArrayList<AnomalyLabel>(HOUSEHOLD_COUNT * 3);

        for (int i = 0; i < households.size(); i++) {
            HouseholdProfile household = households.get(i);
            long householdSeed = seed + i;
            var clean = MeterReadingGenerator.generate(
                    household, householdSeed, START_DATE, DAYS);

            var injection = AnomalyInjector.inject(clean, householdSeed);
            readings.addAll(injection.readings());
            labels.addAll(injection.labels());
        }

        var tariffs = TariffGenerator.generate(seed, START_DATE, DAYS);
        Files.createDirectories(outputDir);
        writeHouseholds(outputDir.resolve("households.csv"), households);
        writeReadings(outputDir.resolve("meter_readings.csv"), readings);
        writeTariffs(outputDir.resolve("tariffs.csv"), tariffs);
        writeLabels(outputDir.resolve("anomaly_labels.csv"), labels);

        System.out.printf(
                Locale.ROOT,
                "Generated %d households, %d readings, %d tariffs, and %d anomaly labels in %s%n",
                households.size(), readings.size(), tariffs.size(), labels.size(), outputDir);
    }

    private static void writeHouseholds(
            Path file,
            List<HouseholdProfile> households) throws IOException {

        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            writer.write("household_id,has_ev,has_heat_pump,has_solar,base_load_kw");
            writer.newLine();
            for (var household : households) {
                writer.write(String.format(
                        Locale.ROOT,
                        "%s,%b,%b,%b,%.6f",
                        household.id(),
                        household.hasEv(),
                        household.hasHeatPump(),
                        household.hasSolar(),
                        household.baseLoadKw()));
                writer.newLine();
            }
        }
    }

    private static void writeReadings(
            Path file,
            List<MeterInterval> readings) throws IOException {

        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            writer.write("household_id,start,kwh");
            writer.newLine();
            for (var reading : readings) {
                writer.write(String.format(
                        Locale.ROOT,
                        "%s,%s,%.6f",
                        reading.householdId(),
                        reading.start(),
                        reading.kwh()));
                writer.newLine();
            }
        }
    }

    private static void writeTariffs(
            Path file,
            List<TariffInterval> tariffs) throws IOException {

        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            writer.write("start,eur_per_kwh");
            writer.newLine();
            for (var tariff : tariffs) {
                writer.write(String.format(
                        Locale.ROOT,
                        "%s,%s",
                        tariff.start(),
                        tariff.eurPerKwh().toPlainString()));
                writer.newLine();
            }
        }
    }

    private static void writeLabels(
            Path file,
            List<AnomalyLabel> labels) throws IOException {

        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            writer.write("household_id,start,type");
            writer.newLine();
            for (var label : labels) {
                writer.write(String.format(
                        Locale.ROOT,
                        "%s,%s,%s",
                        label.householdId(),
                        label.start(),
                        label.type()));
                writer.newLine();
            }
        }
    }
}
