package com.marafis.voltwise.legacysimulators;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeedDataTest {

    @TempDir
    Path seedDir;

    @Test
    void loadsSeedDataAndSupportsLookups() throws IOException {
        Files.writeString(seedDir.resolve("households.csv"), """
                household_id,has_ev,has_heat_pump,has_solar,base_load_kw
                HH-001,true,false,true,0.25
                HH-002,false,true,false,0.30
                """);
        Files.writeString(seedDir.resolve("meter_readings.csv"), """
                household_id,start,kwh
                HH-001,2026-11-01T00:00:00Z,0.10
                HH-001,2026-11-01T00:15:00Z,0.12
                HH-002,2026-11-01T00:00:00Z,0.20
                HH-002,2026-11-01T00:15:00Z,0.22
                """);
        Files.writeString(seedDir.resolve("tariffs.csv"), """
                start,eur_per_kwh
                2026-11-01T00:00:00Z,0.20
                """);

        SeedData seedData = new SeedData(seedDir);

        assertTrue(seedData.household("HH-001").isPresent());
        assertTrue(seedData.household("HH-002").isPresent());
        assertEquals("HH-001", seedData.household("HH-001").orElseThrow().householdId());
        assertEquals(2, seedData.readings("HH-001").size());
        assertEquals(4, seedData.readings("HH-001").size() + seedData.readings("HH-002").size());
        assertEquals(1, seedData.tariffs().size());
        assertEquals(Instant.parse("2026-11-01T00:00:00Z"), seedData.readings("HH-001").getFirst().start());
        assertTrue(seedData.readings("HH-UNKNOWN").isEmpty());
        assertFalse(seedData.household("HH-UNKNOWN").isPresent());
    }
}
