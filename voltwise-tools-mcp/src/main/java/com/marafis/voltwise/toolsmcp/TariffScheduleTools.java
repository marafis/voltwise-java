package com.marafis.voltwise.toolsmcp;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class TariffScheduleTools {

    private static final String TOOL_NAME = "get_tariff_schedule";

    private final LegacySimulatorClient simulatorClient;
    private final ToolGuard toolGuard;
    private final AuditLog auditLog;

    public TariffScheduleTools(LegacySimulatorClient simulatorClient, ToolGuard toolGuard, AuditLog auditLog) {
        this.simulatorClient = simulatorClient;
        this.toolGuard = toolGuard;
        this.auditLog = auditLog;
    }

    @McpTool(name = TOOL_NAME, description = "Get a bounded date range of electricity tariffs")
    public TariffSchedule getTariffSchedule(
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
        List<TariffInterval> intervals = simulatorClient.tariffIntervals().stream()
                .filter(interval -> range.contains(interval.start()))
                .toList();
        return new TariffSchedule(intervals, intervals.size());
    }

    public record TariffSchedule(List<TariffInterval> intervals, int count) {}
}
