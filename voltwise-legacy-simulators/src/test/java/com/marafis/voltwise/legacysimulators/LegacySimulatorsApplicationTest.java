package com.marafis.voltwise.legacysimulators;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "voltwise.seed.dir=src/test/resources/seed-fixture")
@AutoConfigureMockMvc
class LegacySimulatorsApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void readingsReturnsSeededFixtureData() throws Exception {
        mockMvc.perform(get("/metering/households/HH-001/readings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(20));
    }

    @Test
    void unknownHouseholdReturnsNotFound() throws Exception {
        mockMvc.perform(get("/metering/households/HH-UNKNOWN/readings"))
                .andExpect(status().isNotFound());
    }

    @Test
    void errorFaultReturnsInternalServerError() throws Exception {
        mockMvc.perform(get("/crm/households/HH-001").header("X-Fault", "error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("simulated legacy failure"));
    }

    @Test
    void partialFaultReturnsFewerReadings() throws Exception {
        mockMvc.perform(get("/metering/households/HH-001/readings").header("X-Fault", "partial"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void latencyFaultEventuallyReturnsSuccess() throws Exception {
        mockMvc.perform(get("/crm/households/HH-001").header("X-Fault", "latency"))
                .andExpect(status().isOk());
    }
}
