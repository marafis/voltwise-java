package com.marafis.voltwise.toolsmcp;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ReadToolsTest {

    private static final String BASE_URL = "http://localhost:8080";
    private final AuditLog auditLog = new AuditLog();
    private MockRestServiceServer server;
    private LegacySimulatorClient simulatorClient;
    private ToolGuard toolGuard;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        simulatorClient = new LegacySimulatorClient(builder.build());
        toolGuard = new ToolGuard(auditLog);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void meterIntervalsAreFilteredAndSummarizedForBoundedDateRange() {
        authenticate("HH-001");
        server.expect(requestTo(BASE_URL + "/metering/households/HH-001/readings"))
                .andExpect(method(GET))
                .andRespond(withSuccess("""
                        [
                          {"householdId":"HH-001","start":"2026-11-01T00:00:00Z","kwh":0.10},
                          {"householdId":"HH-001","start":"2026-11-01T00:15:00Z","kwh":0.20},
                          {"householdId":"HH-001","start":"2026-11-08T00:00:00Z","kwh":0.30}
                        ]
                        """, MediaType.APPLICATION_JSON));
        MeterIntervalTools tools = new MeterIntervalTools(simulatorClient, toolGuard, auditLog);

        MeterIntervalTools.MeterIntervals result = tools.getMeterIntervals(
                "HH-001", LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-01"));

        assertThat(result.count()).isEqualTo(2);
        assertThat(result.intervals()).hasSize(2);
        assertThat(result.totalKwh()).isEqualByComparingTo("0.30");
        server.verify();
    }

    @Test
    void meterIntervalsRejectRangesOverSevenDaysBeforeCallingSimulator() {
        authenticate("HH-001");
        MeterIntervalTools tools = new MeterIntervalTools(simulatorClient, toolGuard, auditLog);

        assertThatThrownBy(() -> tools.getMeterIntervals(
                        "HH-001", LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-08")))
                .isInstanceOf(ToolException.class)
                .satisfies(exception ->
                        assertThat(((ToolException) exception).code()).isEqualTo("RANGE_TOO_LARGE"));

        server.verify();
        assertThat(auditLog.entries())
                .extracting(AuditLog.AuditEntry::outcome)
                .contains("RANGE_TOO_LARGE");
    }

    @Test
    void tariffScheduleRequiresScopeAndRejectsRangesOverSevenDays() {
        authenticate("HH-001");
        TariffScheduleTools tools = new TariffScheduleTools(simulatorClient, toolGuard, auditLog);

        assertThatThrownBy(() -> tools.getTariffSchedule(
                        LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-08")))
                .isInstanceOf(ToolException.class)
                .satisfies(exception ->
                        assertThat(((ToolException) exception).code()).isEqualTo("RANGE_TOO_LARGE"));

        server.verify();
        assertThat(auditLog.entries())
                .extracting(AuditLog.AuditEntry::tool)
                .contains("get_tariff_schedule");
    }

    @Test
    void tariffScheduleReturnsOnlyIntervalsInRequestedRange() {
        authenticate("HH-001");
        server.expect(requestTo(BASE_URL + "/tariff"))
                .andExpect(method(GET))
                .andRespond(withSuccess("""
                        [
                          {"start":"2026-11-01T00:00:00Z","eurPerKwh":0.20},
                          {"start":"2026-11-02T00:00:00Z","eurPerKwh":0.25},
                          {"start":"2026-11-03T00:00:00Z","eurPerKwh":0.30}
                        ]
                        """, MediaType.APPLICATION_JSON));
        TariffScheduleTools tools = new TariffScheduleTools(simulatorClient, toolGuard, auditLog);

        TariffScheduleTools.TariffSchedule result = tools.getTariffSchedule(
                LocalDate.parse("2026-11-02"), LocalDate.parse("2026-11-02"));

        assertThat(result.count()).isEqualTo(1);
        assertThat(result.intervals().getFirst().eurPerKwh()).isEqualByComparingTo("0.25");
        server.verify();
    }

    @Test
    void weatherDegreeDaysAreDeterministicForSameDates() {
        authenticate("HH-001");
        WeatherTools tools = new WeatherTools(toolGuard, auditLog);
        LocalDate from = LocalDate.parse("2026-11-01");
        LocalDate to = LocalDate.parse("2026-11-03");

        WeatherTools.WeatherDegreeDays first = tools.getWeatherDegreeDays(from, to);
        WeatherTools.WeatherDegreeDays second = tools.getWeatherDegreeDays(from, to);

        assertThat(first).isEqualTo(second);
        assertThat(first.synthetic()).isTrue();
        assertThat(first.days()).hasSize(3);
    }

    @Test
    void solarForecastReturnsZeroForHouseholdWithoutSolar() {
        authenticate("HH-001");
        server.expect(requestTo(BASE_URL + "/crm/households/HH-001"))
                .andExpect(method(GET))
                .andRespond(withSuccess("""
                        {
                          "householdId": "HH-001",
                          "hasEv": true,
                          "hasHeatPump": false,
                          "hasSolar": false,
                          "baseLoadKw": 0.25
                        }
                        """, MediaType.APPLICATION_JSON));
        SolarForecastTools tools = new SolarForecastTools(simulatorClient, toolGuard);

        SolarForecastTools.SolarForecast result = tools.getSolarForecast(
                "HH-001", LocalDate.parse("2026-11-01"));

        assertThat(result.hours()).hasSize(24).allSatisfy(hour -> assertThat(hour.kwh()).isZero());
        assertThat(result.note()).contains("no solar");
        server.verify();
    }

    @Test
    void solarForecastPeaksAtThirteenForSolarHousehold() {
        authenticate("HH-001");
        server.expect(requestTo(BASE_URL + "/crm/households/HH-001"))
                .andRespond(withSuccess("""
                        {
                          "householdId": "HH-001",
                          "hasEv": true,
                          "hasHeatPump": false,
                          "hasSolar": true,
                          "baseLoadKw": 0.25
                        }
                        """, MediaType.APPLICATION_JSON));
        SolarForecastTools tools = new SolarForecastTools(simulatorClient, toolGuard);

        SolarForecastTools.SolarForecast result = tools.getSolarForecast(
                "HH-001", LocalDate.parse("2026-06-21"));

        assertThat(result.hours()).hasSize(24);
        assertThat(result.hours().get(13).kwh())
                .isGreaterThan(result.hours().get(12).kwh())
                .isGreaterThan(result.hours().get(14).kwh());
        server.verify();
    }

    @Test
    void householdAclDenialPreventsMeteringCall() {
        authenticate("HH-002");
        MeterIntervalTools tools = new MeterIntervalTools(simulatorClient, toolGuard, auditLog);

        assertThatThrownBy(() -> tools.getMeterIntervals(
                        "HH-001", LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-01")))
                .isInstanceOf(ToolException.class)
                .satisfies(exception ->
                        assertThat(((ToolException) exception).code()).isEqualTo("FORBIDDEN_HOUSEHOLD"));

        server.verify();
        assertThat(auditLog.entries())
                .singleElement()
                .satisfies(entry -> assertThat(entry.outcome()).isEqualTo("FORBIDDEN_HOUSEHOLD"));
    }

    private static void authenticate(String household) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject("test-caller")
                .claim("scope", "tools:read")
                .claim("household", household)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                jwt, List.of(new SimpleGrantedAuthority("SCOPE_tools:read"))));
    }
}
