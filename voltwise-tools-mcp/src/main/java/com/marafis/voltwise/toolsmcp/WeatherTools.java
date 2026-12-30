package com.marafis.voltwise.toolsmcp;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class WeatherTools {

    private static final String TOOL_NAME = "get_weather_degree_days";

    private final ToolGuard toolGuard;
    private final AuditLog auditLog;

    public WeatherTools(ToolGuard toolGuard, AuditLog auditLog) {
        this.toolGuard = toolGuard;
        this.auditLog = auditLog;
    }

    @McpTool(
            name = TOOL_NAME,
            description = "Get deterministic synthetic daily average temperatures and heating degree days")
    public WeatherDegreeDays getWeatherDegreeDays(
            @McpToolParam(description = "First date to include (YYYY-MM-DD)", required = true) LocalDate from,
            @McpToolParam(description = "Last date to include (YYYY-MM-DD)", required = true) LocalDate to) {
        toolGuard.requireScope(TOOL_NAME);
        ToolDateRange range;
        try {
            range = new ToolDateRange(from, to);
        } catch (ToolException exception) {
            auditLog.recordCurrentCaller(TOOL_NAME, null, exception.code());
            throw exception;
        }

        List<DailyDegreeDay> days = new ArrayList<>();
        for (LocalDate date = range.from(); !date.isAfter(range.to()); date = date.plusDays(1)) {
            // Synthetic seasonal curve: repeatable by date, not a weather-provider observation.
            double seasonal = Math.sin(2 * Math.PI * (date.getDayOfYear() - 100) / 365.0);
            double averageTemperature = 10 + 10 * seasonal;
            double degreeDays = Math.max(0, 18 - averageTemperature);
            days.add(new DailyDegreeDay(date, averageTemperature, degreeDays));
        }
        return new WeatherDegreeDays(List.copyOf(days), true);
    }

    public record DailyDegreeDay(LocalDate date, double averageTemperatureC, double heatingDegreeDays) {}

    public record WeatherDegreeDays(List<DailyDegreeDay> days, boolean synthetic) {}
}
