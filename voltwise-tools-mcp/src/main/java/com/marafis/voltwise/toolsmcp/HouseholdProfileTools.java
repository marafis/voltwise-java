package com.marafis.voltwise.toolsmcp;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class HouseholdProfileTools {

    private final LegacySimulatorClient simulatorClient;
    private final ToolGuard toolGuard;

    public HouseholdProfileTools(LegacySimulatorClient simulatorClient, ToolGuard toolGuard) {
        this.simulatorClient = simulatorClient;
        this.toolGuard = toolGuard;
    }

    @McpTool(
            name = "get_household_profile",
            description = "Get a household profile from the legacy CRM system")
    public HouseholdProfile getHouseholdProfile(
            @McpToolParam(description = "Household identifier, for example HH-001", required = true)
                    String householdId) {
        toolGuard.requireAccess(householdId, "get_household_profile");
        return simulatorClient.householdProfile(householdId);
    }
}
