package com.marafis.voltwise.toolsmcp;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class SolarForecastTools {

    private static final String TOOL_NAME = "get_solar_forecast";

    private final LegacySimulatorClient simulatorClient;
    private final ToolGuard toolGuard;

    public SolarForecastTools(LegacySimulatorClient simulatorClient, ToolGuard toolGuard) {
        this.simulatorClient = simulatorClient;
        this.toolGuard = toolGuard;
    }

    @McpTool(name = TOOL_NAME, description = "Get a deterministic synthetic hourly solar generation forecast")
    public SolarForecast getSolarForecast(
            @McpToolParam(description = "Household identifier", required = true) String householdId,
            @McpToolParam(description = "Forecast date (YYYY-MM-DD)", required = true) LocalDate date) {
        toolGuard.requireAccess(householdId, TOOL_NAME);
        HouseholdProfile profile = simulatorClient.householdProfile(householdId);
        if (!profile.hasSolar()) {
            return new SolarForecast(householdId, date, true, "Household has no solar panels",
                    zeroForecast());
        }

        // Synthetic seasonal scaling peaks in summer and remains deterministic for a given date.
        double seasonal = 0.3 + 0.7 * Math.max(
                0, Math.sin(2 * Math.PI * (date.getDayOfYear() - 80) / 365.0));
        List<HourlySolar> hours = new ArrayList<>(24);
        for (int hour = 0; hour < 24; hour++) {
            double daylightFactor = Math.max(0, 1 - Math.abs(hour - 13) / 7.0);
            hours.add(new HourlySolar(hour, 4.5 * seasonal * daylightFactor));
        }
        return new SolarForecast(householdId, date, true, "Synthetic forecast", List.copyOf(hours));
    }

    private static List<HourlySolar> zeroForecast() {
        List<HourlySolar> hours = new ArrayList<>(24);
        for (int hour = 0; hour < 24; hour++) {
            hours.add(new HourlySolar(hour, 0));
        }
        return List.copyOf(hours);
    }

    public record HourlySolar(int hour, double kwh) {}

    public record SolarForecast(
            String householdId, LocalDate date, boolean synthetic, String note, List<HourlySolar> hours) {}
}
