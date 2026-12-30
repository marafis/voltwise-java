# ADR-0004: Google Cloud Identity Platform as identity provider

Status: Accepted (2026-12-31). Supersedes the production-IdP direction
noted in ADR-0003.

## Context

Story 2.2 uses a local HS256 secret to issue and validate JWTs for the
MCP tools. That is a learning setup only: no real user authentication,
no key rotation, and a shared secret that must never reach production.
The Angular console (Week 4) needs real user login issuing JWTs that
Spring Security validates in voltwise-api and voltwise-tools-mcp.

Keycloak was considered first. It is a capable open-source IdP, but
self-hosting it means operating another stateful system (deployment,
database, patching, realm configuration) for a project whose stack
decision is Java + GCP ecosystem and whose cost rule is near-zero.

## Decision

Use Google Cloud Identity Platform as the identity provider.

- Angular signs in via the Firebase Auth SDK (Authorization Code
  equivalent flow handled by the SDK); access token kept in memory,
  attached by an HTTP interceptor.
- voltwise-api and voltwise-tools-mcp act as OAuth2 resource servers,
  validating tokens against the Identity Platform issuer JWKS via
  Spring Security. The local HS256 secret is removed at that point.
- The household ACL claim (e.g. household: HH-001) is set as a custom
  claim on the user; ToolGuard scope/household checks and audit
  logging from Story 2.2 remain unchanged.
- Keycloak is reconsidered only if a self-hosted or on-premises
  identity requirement appears.

## Consequences

- No identity infrastructure to operate; same GCP project and billing.
- Email/social sign-in is free up to 50,000 monthly active users,
  far above demo scale.
- Vendor coupling to Google for identity; acceptable given the GCP
  stack decision, and the resource-server validation code is standard
  OIDC/JWKS, so swapping issuers later is configuration, not rewrite.
- Federating an enterprise client's own IdP via OIDC/SAML is a paid
  tier beyond 50 monthly active users; revisit pricing before any
  client deployment.
- Local development uses the Auth emulator or test users; no
  production credentials on developer machines.