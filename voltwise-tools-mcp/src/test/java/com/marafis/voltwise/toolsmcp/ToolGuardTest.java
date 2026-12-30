package com.marafis.voltwise.toolsmcp;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ToolGuardTest {

    private final AuditLog auditLog = new AuditLog();
    private final ToolGuard toolGuard = new ToolGuard(auditLog);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deniesWhenUnauthenticatedAndAuditsDenial() {
        SecurityContextHolder.clearContext();

        assertDenied("HH-001", "UNAUTHENTICATED");

        assertAudit("anonymous", "HH-001", "UNAUTHENTICATED");
    }

    @Test
    void deniesWhenReadScopeIsMissingAndAuditsDenial() {
        authenticate("caller-1", null, "HH-001");

        assertDenied("HH-001", "FORBIDDEN_SCOPE");

        assertAudit("caller-1", "HH-001", "FORBIDDEN_SCOPE");
    }

    @Test
    void deniesWhenHouseholdDoesNotMatchAndAuditsDenial() {
        authenticate("caller-1", "tools:read", "HH-002");

        assertDenied("HH-001", "FORBIDDEN_HOUSEHOLD");

        assertAudit("caller-1", "HH-001", "FORBIDDEN_HOUSEHOLD");
    }

    @Test
    void allowsMatchingHouseholdWithReadScopeAndAuditsAllowedCall() {
        authenticate("caller-1", "profile:read tools:read", "HH-001");

        toolGuard.requireAccess("HH-001", "get_household_profile");

        assertAudit("caller-1", "HH-001", "allowed");
    }

    @Test
    void recordsAllowedAndDeniedToolCalls() {
        authenticate("caller-1", "tools:read", "HH-001");
        toolGuard.requireAccess("HH-001", "get_household_profile");
        assertDenied("HH-002", "FORBIDDEN_HOUSEHOLD");

        assertThat(auditLog.entries())
                .extracting(AuditLog.AuditEntry::outcome)
                .containsExactly("allowed", "FORBIDDEN_HOUSEHOLD");
    }

    private void assertDenied(String household, String expectedCode) {
        assertThatThrownBy(() -> toolGuard.requireAccess(household, "get_household_profile"))
                .isInstanceOf(ToolException.class)
                .satisfies(exception -> {
                    ToolException toolException = (ToolException) exception;
                    assertThat(toolException.code()).isEqualTo(expectedCode);
                    assertThat(toolException.getMessage()).startsWith(expectedCode);
                });
    }

    private void assertAudit(String subject, String household, String outcome) {
        assertThat(auditLog.entries())
                .singleElement()
                .satisfies(entry -> {
                    assertThat(entry.timestamp()).isNotNull();
                    assertThat(entry.subject()).isEqualTo(subject);
                    assertThat(entry.tool()).isEqualTo("get_household_profile");
                    assertThat(entry.household()).isEqualTo(household);
                    assertThat(entry.outcome()).isEqualTo(outcome);
                });
    }

    private static void authenticate(String subject, String scope, String household) {
        Jwt.Builder builder = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject(subject)
                .claim("household", household)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60));
        List<SimpleGrantedAuthority> authorities = List.of();
        if (scope != null) {
            builder.claim("scope", scope);
            authorities = List.of(new SimpleGrantedAuthority("SCOPE_tools:read"));
        }
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(builder.build(), authorities));
    }
}
