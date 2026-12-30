package com.marafis.voltwise.toolsmcp;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
public class MeterIntervalTools {

    private static final String TOOL_NAME = "get_meter_intervals";
    private static final int MAX_INTERVALS = 672;

    private final LegacySimulatorClient simulatorClient;
    private final ToolGuard toolGuard;
    private final AuditLog auditLog;

    public MeterIntervalTools(LegacySimulatorClient simulatorClient, ToolGuard toolGuard, AuditLog auditLog) {
        this.simulatorClient = simulatorClient;
        this.toolGuard = toolGuard;
        this.auditLog = auditLog;
    }

    @McpTool(name = TOOL_NAME, description = "Get bounded electricity meter intervals for one household")
    public MeterIntervals getMeterIntervals(
            @McpToolParam(description = "Household identifier", required = true) String householdId,
            @McpToolParam(description = "First date to include (YYYY-MM-DD)", required = true) LocalDate from,
            @McpToolParam(description = "Last date to include (YYYY-MM-DD)", required = true) LocalDate to) {
        toolGuard.requireAccess(householdId, TOOL_NAME);
        ToolDateRange range = checkedRange(from, to, householdId, TOOL_NAME);
        List<MeterInterval> intervals = simulatorClient.meterIntervals(householdId).stream()
                .filter(interval -> range.contains(interval.start()))
                .limit(MAX_INTERVALS)
                .toList();
        BigDecimal totalKwh = intervals.stream()
                .map(MeterInterval::kwh)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new MeterIntervals(intervals, intervals.size(), totalKwh);
    }

    private ToolDateRange checkedRange(LocalDate from, LocalDate to, String householdId, String tool) {
        try {
            return new ToolDateRange(from, to);
        } catch (ToolException exception) {
            auditLog.recordCurrentCaller(tool, householdId, exception.code());
            throw exception;
        }
    }

    public record MeterIntervals(List<MeterInterval> intervals, int count, BigDecimal totalKwh) {}
}
