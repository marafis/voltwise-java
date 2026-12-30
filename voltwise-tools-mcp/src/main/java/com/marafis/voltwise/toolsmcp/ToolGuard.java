package com.marafis.voltwise.toolsmcp;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Component
public class ToolGuard {

    private static final String REQUIRED_SCOPE = "tools:read";
    private final AuditLog auditLog;

    public ToolGuard(AuditLog auditLog) {
        this.auditLog = auditLog;
    }

    public void requireAccess(String householdId, String tool) {
        Jwt jwt = requireReadScope(tool, householdId);
        if (!Objects.equals(householdId, jwt.getClaimAsString("household"))) {
            throw denial(jwt.getSubject(), tool, householdId, "FORBIDDEN_HOUSEHOLD", "Household access is not allowed");
        }
        auditLog.record(jwt.getSubject(), tool, householdId, "allowed");
    }

    public void requireScope(String tool) {
        Jwt jwt = requireReadScope(tool, null);
        auditLog.record(jwt.getSubject(), tool, null, "allowed");
    }

    private Jwt requireReadScope(String tool, String householdId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw denial("anonymous", tool, householdId, "UNAUTHENTICATED", "Authentication is required");
        }
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            throw denial("anonymous", tool, householdId, "UNAUTHENTICATED", "JWT authentication is required");
        }

        Jwt jwt = jwtAuthentication.getToken();
        String subject = jwt.getSubject();
        if (subject == null || subject.isBlank()) {
            throw denial("unknown", tool, householdId, "UNAUTHENTICATED", "Token subject is required");
        }
        if (!hasReadScope(jwt)) {
            throw denial(subject, tool, householdId, "FORBIDDEN_SCOPE", "Required scope tools:read is missing");
        }
        return jwt;
    }

    private boolean hasReadScope(Jwt jwt) {
        Object scope = jwt.getClaims().get("scope");
        if (scope instanceof String scopeString) {
            return List.of(scopeString.split("\\s+")).contains(REQUIRED_SCOPE);
        }
        return scope instanceof Collection<?> scopes && scopes.contains(REQUIRED_SCOPE);
    }

    private ToolException denial(String subject, String tool, String household, String code, String message) {
        auditLog.record(subject, tool, household, code);
        return new ToolException(code, message, null);
    }
}
