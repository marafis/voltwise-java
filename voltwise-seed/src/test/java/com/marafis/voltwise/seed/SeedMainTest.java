package com.marafis.voltwise.seed;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class SeedMainTest {

    @TempDir
    Path outputDir;

    @Test
    void writesAllCsvDatasetsWithExpectedRows() throws IOException {
        SeedMain.main(new String[]{outputDir.toString(), "42"});

        assertLineCount("households.csv", 21);
        assertLineCount("meter_readings.csv", 57_521);
        assertLineCount("tariffs.csv", 721);
        assertLineCount("anomaly_labels.csv", 61);
    }

    @Test
    void writesDecimalValuesWithPeriodSeparators() throws IOException {
        Locale originalLocale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("nl-NL"));
            SeedMain.main(new String[]{outputDir.toString(), "42"});
        } finally {
            Locale.setDefault(originalLocale);
        }

        var householdCsv = Files.readString(outputDir.resolve("households.csv"));
        assertThat(householdCsv)
                .containsPattern("(?m)^HH-001,(true|false),(true|false),(true|false),\\d+\\.\\d{6}$");
    }

    private void assertLineCount(String fileName, long expectedLines)
            throws IOException {
        var file = outputDir.resolve(fileName);
        assertThat(file).exists();
        try (var lines = Files.lines(file)) {
            assertThat(lines.count()).isEqualTo(expectedLines);
        }
    }
}
