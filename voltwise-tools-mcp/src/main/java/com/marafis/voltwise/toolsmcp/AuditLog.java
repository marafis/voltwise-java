package com.marafis.voltwise.toolsmcp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

@Component
public class AuditLog {

    private static final Logger logger = LoggerFactory.getLogger(AuditLog.class);
    private final ConcurrentLinkedQueue<AuditEntry> entries = new ConcurrentLinkedQueue<>();

    public AuditEntry record(String subject, String tool, String household, String outcome) {
        AuditEntry entry = new AuditEntry(Instant.now(), subject, tool, household, outcome);
        entries.add(entry);
        logger.info(
                "tool_audit timestamp={} subject={} tool={} household={} outcome={}",
                entry.timestamp(),
                entry.subject(),
                entry.tool(),
                entry.household(),
                entry.outcome());
        return entry;
    }

    public List<AuditEntry> entries() {
        return List.copyOf(entries);
    }

    public AuditEntry recordCurrentCaller(String tool, String household, String outcome) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String subject = authentication instanceof JwtAuthenticationToken jwtAuthentication
                ? jwtAuthentication.getToken().getSubject()
                : "anonymous";
        return record(subject == null ? "unknown" : subject, tool, household, outcome);
    }

    public record AuditEntry(Instant timestamp, String subject, String tool, String household, String outcome) {}
}
