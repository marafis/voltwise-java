# ADR-0003: MCP tool authentication for local learning

Date: 2026-12-30
Status: Accepted

## Decision

The MCP tools server validates bearer JWTs signed with HS256 using the
`VOLTWISE_JWT_SECRET` environment variable. The secret is required and must be at
least 32 characters; there is no built-in development or production secret. Tool
authorization additionally requires the `tools:read` scope and an exact match
between the token's `household` claim and the requested household.

Every tool authorization attempt is recorded in an in-memory audit log and as
a structured application log line. The in-memory log is for local learning and
testing, not durable audit storage.

## Context and consequences

This symmetric-key validation arrangement is a local learning mechanism for
demonstrating that authorization is enforced in Java rather than delegated to
an LLM prompt. It is not a production identity architecture. Production
deployments must replace it with a real identity provider and validate
tokens using that provider's JWKS and issuer/audience policy. Audit persistence
is deferred to the observability work.
