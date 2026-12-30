package com.marafis.voltwise.toolsmcp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HouseholdProfileToolsTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getHouseholdProfileFetchesTheCrmProfileFromSimulator() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject("test-caller")
                .claim("scope", "tools:read")
                .claim("household", "HH-001")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                jwt, List.of(new SimpleGrantedAuthority("SCOPE_tools:read"))));
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8080");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://localhost:8080/crm/households/HH-001"))
                .andExpect(method(GET))
                .andRespond(withSuccess("""
                        {
                          "householdId": "HH-001",
                          "hasEv": true,
                          "hasHeatPump": false,
                          "hasSolar": true,
                          "baseLoadKw": 0.25
                        }
                        """, org.springframework.http.MediaType.APPLICATION_JSON));
        LegacySimulatorClient client = new LegacySimulatorClient(builder.build());
        HouseholdProfileTools tools = new HouseholdProfileTools(client, new ToolGuard(new AuditLog()));

        HouseholdProfile profile = tools.getHouseholdProfile("HH-001");

        assertThat(profile.householdId()).isEqualTo("HH-001");
        assertThat(profile.hasEv()).isTrue();
        assertThat(profile.baseLoadKw()).isEqualTo(new BigDecimal("0.25"));
        server.verify();
    }
}
