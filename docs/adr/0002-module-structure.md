# ADR-0002: Module structure and dependency rules

Date: 2026-12-30
Status: Accepted

## Principle

Modules are created when their story starts, not all upfront. Empty shells are fake progress.
The scaffold creates only the Week 1 base; each later module arrives with its first real code
and tests.

## Target map (8-week plan)

| Module | Type | Depends on | Arrives |
|---|---|---|---|
| `voltwise-domain` | Pure Java library | nothing | Week 1 |
| `voltwise-agent` | ADK library | domain | Week 1 (spike), real agents Week 3 |
| `voltwise-api` | Spring Boot deployable (BFF) | agent, domain | Week 1 |
| `voltwise-seed` | Plain Java CLI | domain | Week 1 |
| `voltwise-legacy-simulators` | Spring Boot deployable | domain | Week 2 |
| `voltwise-tools-mcp` | Spring Boot MCP server | domain | Week 2 |
| `voltwise-rag` | Library + ingestion job | domain | Week 3 |
| `voltwise-grid-agent` | Spring Boot + ADK A2A deployable | domain | Week 7 |
| `voltwise-eval` | Java eval harness | domain, agent | Week 6 |
| `voltwise-ui` | Angular console | api (HTTP) | Week 4 |
| `infra/terraform` | Terraform | — | Week 4 |

## Dependency rules (enforced by review now, ArchUnit later)

1. `voltwise-domain` depends on nothing: no Spring, no ADK, no I/O. Deterministic
   calculators and domain types live here and are unit-tested without a container.
2. Agents depend on domain, never on the API or simulators. Tools are reached through
   MCP at runtime, not compile-time imports.
3. Only deployables (`api`, `tools-mcp`, `legacy-simulators`, `grid-agent`) get the
   Spring Boot plugin and a `main`. Libraries never do.
4. Authorisation lives in the tool layer (`voltwise-tools-mcp`), never in prompts.
5. Versions live in the parent POM only. A module POM that declares a version is a defect.

## Ownership

Mashiur implements the features himself; Muse scaffolds, reviews, and unblocks. Each story
closes on evidence (tests, eval numbers, live demo), not on code existing.
