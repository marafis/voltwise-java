package com.marafis.voltwise.toolsmcp;

import org.springframework.core.ParameterizedTypeReference;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class LegacySimulatorClient {

    private final RestClient restClient;

    public LegacySimulatorClient(RestClient simulatorRestClient) {
        this.restClient = simulatorRestClient;
    }

    @Retry(name = "legacy")
    @CircuitBreaker(name = "legacy", fallbackMethod = "householdProfileFallback")
    public HouseholdProfile householdProfile(String householdId) {
        HouseholdProfile profile = restClient.get()
                .uri("/crm/households/{id}", householdId)
                .retrieve()
                .body(HouseholdProfile.class);
        if (profile == null) {
            throw new IllegalStateException("Legacy simulator returned an empty household profile");
        }
        return profile;
    }

    @Retry(name = "legacy")
    @CircuitBreaker(name = "legacy", fallbackMethod = "legacyDataFallback")
    public List<MeterInterval> meterIntervals(String householdId) {
        List<MeterInterval> intervals = restClient.get()
                .uri("/metering/households/{id}/readings", householdId)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
        if (intervals == null) {
            throw new IllegalStateException("Legacy simulator returned empty meter intervals");
        }
        return intervals;
    }

    @Retry(name = "legacy")
    @CircuitBreaker(name = "legacy", fallbackMethod = "legacyDataFallback")
    public List<TariffInterval> tariffIntervals() {
        List<TariffInterval> intervals = restClient.get()
                .uri("/tariff")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
        if (intervals == null) {
            throw new IllegalStateException("Legacy simulator returned empty tariff schedule");
        }
        return intervals;
    }

    private HouseholdProfile householdProfileFallback(String householdId, Throwable cause) {
        if (cause instanceof HttpClientErrorException clientError) {
            throw clientError;
        }
        throw new ToolException("LEGACY_UNAVAILABLE", "Legacy simulator is unavailable", cause);
    }

    private List<?> legacyDataFallback(String identifier, Throwable cause) {
        if (cause instanceof HttpClientErrorException clientError) {
            throw clientError;
        }
        throw new ToolException("LEGACY_UNAVAILABLE", "Legacy simulator is unavailable", cause);
    }

    private List<?> legacyDataFallback(Throwable cause) {
        if (cause instanceof HttpClientErrorException clientError) {
            throw clientError;
        }
        throw new ToolException("LEGACY_UNAVAILABLE", "Legacy simulator is unavailable", cause);
    }
}
