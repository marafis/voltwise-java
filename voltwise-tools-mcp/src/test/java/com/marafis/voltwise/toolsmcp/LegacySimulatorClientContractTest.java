package com.marafis.voltwise.toolsmcp;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.HttpClientErrorException;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "VOLTWISE_JWT_SECRET=12345678901234567890123456789012")
class LegacySimulatorClientContractTest {

    private static final String HOUSEHOLD_PATH = "/crm/households/HH-001";
    private static final WireMockServer wireMock = new WireMockServer(options().dynamicPort());

    @Autowired
    private LegacySimulatorClient simulatorClient;

    @BeforeAll
    static void startWireMock() {
        wireMock.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMock.stop();
    }

    @DynamicPropertySource
    static void simulatorProperties(DynamicPropertyRegistry registry) {
        registry.add("voltwise.simulators.base-url", wireMock::baseUrl);
    }

    @BeforeEach
    void resetWireMock() {
        wireMock.resetAll();
    }

    @Test
    void returnsProfileFromCrmResponse() {
        wireMock.stubFor(get(urlEqualTo(HOUSEHOLD_PATH))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(profileJson())));

        HouseholdProfile profile = simulatorClient.householdProfile("HH-001");

        assertThat(profile.householdId()).isEqualTo("HH-001");
        assertThat(profile.hasEv()).isTrue();
        wireMock.verify(1, getRequestedFor(urlEqualTo(HOUSEHOLD_PATH)));
    }

    @Test
    void retriesServerErrorsAndReturnsLaterSuccess() {
        wireMock.stubFor(get(urlEqualTo(HOUSEHOLD_PATH))
                .inScenario("legacy-retry")
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("second"));
        wireMock.stubFor(get(urlEqualTo(HOUSEHOLD_PATH))
                .inScenario("legacy-retry")
                .whenScenarioStateIs("second")
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("third"));
        wireMock.stubFor(get(urlEqualTo(HOUSEHOLD_PATH))
                .inScenario("legacy-retry")
                .whenScenarioStateIs("third")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(profileJson())));

        HouseholdProfile profile = simulatorClient.householdProfile("HH-001");

        assertThat(profile.householdId()).isEqualTo("HH-001");
        wireMock.verify(3, getRequestedFor(urlEqualTo(HOUSEHOLD_PATH)));
    }

    @Test
    void doesNotRetryNotFound() {
        wireMock.stubFor(get(urlEqualTo(HOUSEHOLD_PATH))
                .willReturn(aResponse().withStatus(404)));

        assertThatThrownBy(() -> simulatorClient.householdProfile("HH-001"))
                .isInstanceOf(HttpClientErrorException.NotFound.class);

        wireMock.verify(1, getRequestedFor(urlEqualTo(HOUSEHOLD_PATH)));
    }

    @Test
    void mapsExhaustedServerRetriesToStableToolError() {
        wireMock.stubFor(get(urlEqualTo(HOUSEHOLD_PATH))
                .willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(() -> simulatorClient.householdProfile("HH-001"))
                .isInstanceOf(ToolException.class)
                .satisfies(exception ->
                        assertThat(((ToolException) exception).code()).isEqualTo("LEGACY_UNAVAILABLE"));

        wireMock.verify(3, getRequestedFor(urlEqualTo(HOUSEHOLD_PATH)));
    }

    private static String profileJson() {
        return """
                {
                  "householdId": "HH-001",
                  "hasEv": true,
                  "hasHeatPump": false,
                  "hasSolar": true,
                  "baseLoadKw": 0.25
                }
                """;
    }
}
