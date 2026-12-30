# VoltWise — Java Edition

A Java 21 / Spring Boot multi-agent energy copilot on Google Cloud, built the way a Forward Deployed Engineer would deliver it inside a real enterprise: discovery → prototype → pilot → production hardening → handover.

**Status:** Week 1 base scaffold and deterministic synthetic-data seed are in place (Story 1.3). Next: ADK Java + Spring AI compatibility spike (Story 1.2).

## Build

Prerequisites: JDK 21. Maven comes from the wrapper.

```bash
./mvnw verify        # Windows: mvnw.cmd verify
```

## Synthetic seed data

`voltwise-seed` generates 20 households, 30 days of meter readings, hourly tariffs, and labelled anomalies. Run `SeedMain` with optional arguments `[outputDir] [seed]`; defaults are `data/seed` and `42`. The output directory contains `households.csv`, `meter_readings.csv`, `tariffs.csv`, and `anomaly_labels.csv`. BigQuery table schemas are in [bigquery-schema.sql](docs/bigquery-schema.sql).

## Module map

Modules arrive with their story, not upfront — see [ADR-0002](docs/adr/0002-module-structure.md).

| Module | What it is |
|---|---|
| `voltwise-domain` | Pure Java domain + deterministic calculators. No Spring, no ADK, no I/O. |
| `voltwise-agent` | ADK for Java agents. Depends on domain only. |
| `voltwise-api` | Spring Boot BFF deployable (REST + SSE, security, approvals). |
| `voltwise-seed` | Synthetic data generator CLI. Plain Java, deterministic. |
| Later | `voltwise-tools-mcp`, `voltwise-legacy-simulators` (Week 2), `voltwise-rag` (Week 3), `voltwise-ui`, `infra/terraform` (Week 4), `voltwise-eval` (Week 6), `voltwise-grid-agent` (Week 7) |

**Honest positioning:** Synthetic-data reference implementation for a fictional Dutch energy supplier ("NoordEnergie"). Not client work, not a certified energy product. All metrics are reported only as measured, with dated evaluation reports including failures.

## Stack rule

- **Java everywhere on the backend** — Java 21 LTS, Spring Boot, Maven multi-module.
- **Google Cloud for platform/AI** — Gemini Enterprise Agent Platform, ADK for Java, Spring AI, Cloud Run, Cloud SQL (PostgreSQL + pgvector), BigQuery, Pub/Sub, Model Armor, Terraform. Region: europe-west4.
- **No Python anywhere** — not in agents, data generation, evaluation, or scripts.
- **Frontend** — Angular + TypeScript.

## Demo journeys

MVP:

1. **"Why is my bill so high?"** — Smart-meter intervals, tariff schedule, weather and household profile gathered via MCP tools; a deterministic Java calculator computes the breakdown (the LLM never does arithmetic); RAG retrieves the exact tariff clauses; the answer is plain-language, charted and cited. Missing data → the system abstains and asks.
2. **EV charging optimisation with human approval** — Dynamic tariff + solar forecast + departure time → Java optimiser (verified against brute force) → human approves in the UI → schedule executed via a gated MCP write tool with idempotency key.

V1: anomaly diagnosis with A2A delegation to a grid-operator agent, heat-pump vs gas advice, complaint drafting with human approval and full audit trail.

## Design principles

1. **LLM reasons, Java calculates.** Every euro figure comes from deterministic, unit-tested Java code.
2. **Authorisation lives in Java, not in the prompt.** Tool layer enforces customer ACL, role scopes and approval state.
3. **Writes are gated.** State-changing tools require recorded human approval + idempotency key.
4. **Ports and adapters.** Model, vector store and legacy systems sit behind Java interfaces.
5. **Fail closed, abstain visibly.** Low confidence or verifier rejection → escalate instead of guessing.

## Documents

- [Blueprint](docs/blueprint.md) — full design: customer scenario, architecture, stack, evaluation, security, 8-week delivery plan.
- [Backlog](backlog/backlog.md) — epics, stories and tasks with acceptance evidence.

## Evaluation promise

120-case golden set (bill explanation, charging optimisation, anomaly, abstention, adversarial) run by a Java harness in CI. The build fails if groundedness, numeric correctness or safety cases regress. Cost per investigation, latency and failure analysis are published per release.

## Cost guardrail

€50/month budget alert, Cloud Run scale-to-zero, Flash-class default model, per-request token budget enforced in Java.
