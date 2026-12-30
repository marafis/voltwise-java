# VoltWise — Java Edition
## End-to-End Forward Deployed Engineering Proof Project (Java / Spring Boot + GCP, No Python)

**Owner:** Muhammed Mashiur Rahman
**Created:** 30 December 2026
**Status:** Design blueprint — ready to build
**Positioning:** Synthetic-data reference implementation of a customer deployment. Not client work, not a certified energy product. All numbers reported only as measured.

---

## 1. The decision in one page

**Project:** VoltWise, an AI copilot for a fictional Dutch energy supplier ("NoordEnergie"), built exactly the way a Forward Deployed Engineer would deliver it inside a real enterprise: discovery → prototype → pilot → production hardening → handover.

**Stack rule (hard constraint):**
- **Java everywhere on the backend.** Java 21 LTS, Spring Boot, Maven multi-module.
- **Google Cloud everywhere for platform/AI.** Gemini Enterprise Agent Platform, ADK for Java, Cloud Run, Cloud SQL, BigQuery, Pub/Sub, Model Armor, Terraform.
- **No Python anywhere** — not in agents, not in data generation, not in evaluation, not in scripts. Data seeding and eval harnesses are Java; infra is Terraform/YAML; shell is used only for `gcloud`/`mvn` commands.
- **Frontend:** Angular + TypeScript (matches existing CV skills).

**Why this wins interviews:**
1. Most FDE candidates demo Python notebooks. Enterprise customers (energy, telecom, banking, insurance) run **Java estates**. A production-grade Java/Spring Boot agent system speaks their language — and it is Mashiur's 20-year home ground.
2. Google now ships a first-class **ADK for Java** (1.0 since March 2026), so "Java + Gemini agents" is a supported Google path, not a workaround.
3. The project demonstrates the full FDE loop, not just a chatbot: ambiguous customer problem, legacy integration, deterministic money calculations, human approval for write actions, evaluation gates, cost/latency observability, security/governance, and handover artefacts.
4. Energy is regulated, legacy-heavy and data-rich — the classic FDE deployment — and directly relevant to Dutch energy-sector employers.

---

## 2. Customer scenario (the FDE framing)

**Customer:** NoordEnergie, a mid-size Dutch energy supplier, ~800k household customers, dynamic-tariff products, smart meters (P1/DSMR), EV and heat-pump growth.

**Pain (as discovered, with baselines to beat):**
- "Why is my bill so high?" is the #1 contact-centre driver; agents manually pull meter data, tariff tables and weather history across 4 legacy systems. Average handling time (AHT) 14 minutes, first-contact resolution low.
- EV customers on dynamic tariffs charge at peak prices because nobody helps them plan; complaints and churn follow.
- Consumption anomalies (faulty appliance, meter fault, leak in heat-pump loop) are found weeks later via the bill, not in near-real time.
- Customer-facing explanations must cite tariff terms and regulations; an LLM inventing numbers is a compliance incident, not a bug.

**Stakeholders (simulated, documented in the repo):** Head of Customer Operations (sponsor), Contact-centre lead (user), Billing platform owner (legacy integration), Data platform lead (meter data), Security/Privacy officer (GDPR, EU AI Act), FinOps (cost per investigation).

**Pilot success criteria (agreed before building — this is the FDE habit):**
| Metric | Baseline | Pilot target |
|---|---|---|
| Bill-explanation correctness (golden set) | n/a | ≥ 90% grounded, cited answers |
| Time to evidence-backed explanation | 14 min manual | < 60 seconds |
| Savings-plan optimality vs brute-force optimum | n/a | ≥ 95% of optimal saving |
| Unsafe/unauthorised write actions | n/a | 0 (human approval + Java-side authorisation) |
| Cost per investigation | agent time | measured, target < €0.05 |
| Abstention when data is insufficient | n/a | ≥ 95% correct abstain/ask |

---

## 3. User journeys

**MVP (build first, demo-critical):**
1. **"Why is my bill so high?"** — Agent pulls smart-meter intervals, tariff schedule, weather (degree days) and household profile via MCP tools; a deterministic Java calculator computes the bill breakdown (the LLM never does arithmetic); RAG retrieves the exact tariff clauses; answer is plain-language, charted, and cited. If data is missing, it abstains and asks.
2. **EV charging optimisation with human approval** — Dynamic tariff forecast + solar forecast + departure time → charging plan computed by a Java optimiser (verified against brute force in tests) → customer/agent approves in the UI → schedule executed via a gated MCP write tool with idempotency key → expected saving shown with assumptions.

**V1 (complete the FDE story):**
3. **Anomaly / possible fault** — Pub/Sub meter events → Java anomaly detector (baseline vs actual) → diagnostics agent forms hypotheses → **A2A delegation** to a separate grid-operator agent service (outage/voltage check, Agent Card) → ticket created with evidence pack.
4. **Heat-pump vs gas advice** — Reasoning over usage, insulation profile and tariffs; cites subsidy/regulation documents (RAG); abstains when the profile is incomplete.
5. **Complaint escalation** — Comms agent drafts the customer response from the evidence pack; human approves/edits; full audit trail; postmortem note generated for the learning log.

**Explicit non-goals:** real customer data, real grid control, payments, a certified billing engine, multi-country rollout. Saying no clearly is part of the demonstration.

---

## 4. Architecture

```mermaid
flowchart TB
    UI[Angular Console<br/>chat · charts · approval queue · eval/cost views]
    API[voltwise-api<br/>Spring Boot BFF · Spring Security JWT · SSE streaming]
    ORCH[Orchestrator Agent<br/>ADK for Java · Gemini Enterprise Agent Platform]
    AGENTS[Billing · Optimisation · Diagnostics · Comms · Verifier agents]
    MCP[voltwise-tools-mcp<br/>Spring AI MCP server · authZ · idempotency · audit]
    LEGACY[Legacy simulators<br/>billing · metering · CRM · tariff<br/>slow / flaky on purpose]
    RAG[voltwise-rag<br/>ingestion job · hybrid retrieval · rerank · citations]
    GRID[Grid-operator agent<br/>separate Cloud Run service · A2A + Agent Card]
    DATA[(Cloud SQL PostgreSQL + pgvector<br/>state · documents · vectors)]
    BQ[(BigQuery<br/>meter series · eval · cost · audit)]
    PS[Pub/Sub<br/>meter events · anomaly alerts]
    GCS[(Cloud Storage<br/>tariff/regulation documents)]

    UI --> API --> ORCH --> AGENTS
    AGENTS --> MCP --> LEGACY
    AGENTS --> RAG --> DATA
    AGENTS -. A2A .-> GRID
    PS --> API
    MCP --> BQ
    RAG --> GCS
    API --> DATA
```

**Design principles (each becomes an ADR):**
1. **LLM reasons, Java calculates.** Every euro figure comes from deterministic, unit-tested Java code. The model explains numbers; it never invents them.
2. **Authorisation lives in Java, not in the prompt.** Tool layer enforces customer/tenant ACL, role scopes and approval state. Prompt injection cannot grant access the Java layer denies.
3. **Writes are gated.** Any state-changing tool requires a recorded human approval + idempotency key. Read tools are allowlisted per agent.
4. **Ports and adapters.** Model, vector store and legacy systems sit behind Java interfaces, so Gemini tier, pgvector vs Gemini Enterprise Agent Platform Vector Search, and simulator vs real API are configuration decisions, not rewrites.
5. **Fail closed, abstain visibly.** Missing data, low retrieval confidence or verifier rejection → the system says so and escalates, instead of guessing.

---

## 5. Technology stack

### Java / Spring ecosystem
| Concern | Choice |
|---|---|
| Language / runtime | Java 21 LTS, virtual threads |
| Framework | Spring Boot (current stable 3.5+ line, pinned in ADR-001), Spring MVC + SSE for streaming |
| Agent orchestration | **Google ADK for Java** (`com.google.adk:google-adk`) — LlmAgent, Sequential/Parallel agents, function tools |
| AI abstractions | **Spring AI** — embeddings (Google GenAI / Gemini Enterprise Agent Platform), PgVector store, MCP server support, structured output |
| Security | Spring Security, OAuth2/JWT resource server, method security (`@PreAuthorize`) |
| Persistence | Spring Data JPA + Flyway migrations, PostgreSQL |
| Messaging | Spring Cloud GCP Pub/Sub |
| Resilience | Resilience4j (retry, circuit breaker, timeout, bulkhead) on every legacy call |
| Observability | Micrometer + OpenTelemetry → Cloud Trace/Monitoring; structured JSON logging (Logback) |
| Testing | JUnit 5, Testcontainers, WireMock (legacy simulators), ArchUnit (module rules), Gatling (load) |
| Build quality | Maven multi-module, Spotless, OWASP Dependency-Check, Trivy image scan in CI |
| Frontend | Angular, TypeScript, charts for consumption/cost |

**ADK Java vs Spring AI — the split (ADR-002):** ADK Java owns agent orchestration (the Google FDE signal: multi-agent patterns, sessions, A2A). Spring AI owns enterprise plumbing (embeddings, vector store, MCP server). Gemini chat is called through ADK/Gemini Enterprise Agent Platform only — one chat path, no duplicate clients. Week 1 includes a compatibility spike; fallback is the Gemini Enterprise Agent Platform Java SDK behind the same interface.

### GCP ecosystem (region: europe-west4)
| Service | Purpose |
|---|---|
| Gemini Enterprise Agent Platform | Reasoning/explanation models (Flash-class default, Pro-class for orchestrator; model IDs in config, never hard-coded) |
| Gemini Enterprise Agent Platform — embeddings | Document/query embeddings via Spring AI |
| Gemini Enterprise Agent Platform — Gen AI Evaluation | Managed evaluation runs complementing the Java golden-set harness |
| Gemini Enterprise Agent Platform — Ranking API | Reranking retrieved tariff/regulation chunks |
| Model Armor | Prompt-injection / unsafe-content screening on input and output |
| Cloud Run | All services (scale to zero; min-instances only for demo windows) |
| Cloud SQL (PostgreSQL + pgvector) | Transactional state, documents, hybrid vector + full-text search |
| BigQuery | Meter time-series, eval results, token/cost ledger, immutable audit export |
| Pub/Sub | Meter-interval events, anomaly alerts, async investigation jobs |
| Cloud Storage | Source documents for RAG (versioned) |
| Identity Platform | User authentication issuing JWTs validated by Spring Security |
| Secret Manager + Workload Identity | No API keys in containers, ever |
| Artifact Registry + Cloud Build / GitHub Actions | Image build, scan, deploy |
| Cloud Logging / Trace / Monitoring | Logs, distributed traces, SLO dashboards, budget alerts |
| Terraform | All infrastructure as code; `dev` and `demo` environments |

**Cost guardrail:** budget alert at €50/month, Cloud Run scale-to-zero, Flash-class default model, per-request token budget enforced in Java, cost-per-investigation written to BigQuery on every run.

---

## 6. Repository layout (Maven multi-module monorepo)

```
voltwise-energy-copilot/
├── pom.xml                        # parent, dependency management, quality gates
├── voltwise-api/                  # BFF: REST + SSE, auth, approval queue, rate limiting
├── voltwise-agent/                # ADK Java agents, prompts (versioned), tool allowlists
├── voltwise-domain/               # pure Java: bill calculator, charging optimiser, anomaly rules
├── voltwise-tools-mcp/            # MCP server exposing enterprise tools
├── voltwise-legacy-simulators/    # billing / metering / CRM / tariff fakes (latency + faults)
├── voltwise-rag/                  # ingestion (Cloud Run Job), retrieval, rerank, citations
├── voltwise-grid-agent/           # A2A remote agent (separate deployable)
├── voltwise-eval/                 # golden dataset runner, metrics, CI gate (Java, JUnit-based)
├── voltwise-seed/                 # synthetic data generator (Java CLI) — households, meters, tariffs
├── voltwise-ui/                   # Angular console
├── infra/terraform/               # modules: run, sql, pubsub, bigquery, iam, monitoring
├── docs/
│   ├── discovery/                 # customer brief, stakeholder map, success criteria
│   ├── adr/                       # architecture decision records
│   ├── threat-model.md
│   ├── eval-reports/              # dated, measured results — including failures
│   ├── runbook.md                 # operations + handover
│   └── demo-script.md             # 5-minute walkthrough
└── .github/workflows/             # build → test → eval gate → scan → deploy
```

---

## 7. Core design details

### Agents (ADK for Java)
- **Orchestrator** — plans, delegates, enforces step/token/time budgets, synthesises the final answer. Structured output (JSON schema) for plans and verdicts.
- **Billing analyst** — gathers meter/tariff/weather evidence; calls the Java bill calculator; explains with citations.
- **Optimisation agent** — frames the charging problem; Java optimiser solves it; agent explains trade-offs.
- **Diagnostics agent** — hypothesis loop over anomaly evidence; delegates to grid-operator via A2A.
- **Comms agent** — drafts customer language from an approved evidence pack only.
- **Verifier agent** — checks every claim against retrieved evidence and calculator output; can veto and force abstention/escalation.

Guardrails in code: per-agent tool allowlist, max tool calls per run, wall-clock timeout, token budget, output schema validation, Model Armor screening, full trajectory logging (every tool call, arguments, result hash) to BigQuery.

### MCP tools (enterprise integration surface)
Read: `get_meter_intervals`, `get_tariff_schedule`, `get_household_profile`, `get_weather_degree_days`, `get_solar_forecast`, `search_tariff_terms` (RAG).
Gated writes (approval + idempotency key required): `schedule_charging`, `create_ticket`, `send_customer_message`.
Every tool: JWT scope check, customer ACL check, input validation, audit record, Resilience4j policy, deterministic error codes the agent can reason about.

### RAG
Corpus: tariff terms, energy regulations/subsidies, product manuals (synthetic/public-style documents, versioned in Cloud Storage). Pipeline: Java ingestion job → chunking with metadata (document, version, clause, effective dates, ACL) → embeddings → Cloud SQL pgvector. Retrieval: hybrid (vector + PostgreSQL full-text) → Gemini Enterprise Agent Platform Ranking rerank → top-k with citation IDs. Answers must cite clause IDs; below confidence threshold → abstain. Phase-2 experiment (documented ADR): same corpus on Gemini Enterprise Agent Platform Vector Search / RAG Engine, compare quality, latency, cost, operational burden.

### Data
Synthetic households generated by `voltwise-seed`: profiles, 15-minute meter intervals, dynamic tariffs, weather, EV/heat-pump patterns, injected anomalies with ground-truth labels (this is what makes anomaly precision/recall measurable). No real personal data anywhere.

### APIs (BFF)
`POST /api/investigations` (start, SSE stream of agent steps), `GET /api/investigations/{id}` (evidence pack), `GET /api/approvals`, `POST /api/approvals/{id}/approve|reject`, `GET /api/customers/{id}/usage`, `GET /api/metrics/cost`, `GET /actuator/health|metrics` (secured).

---

## 8. Evaluation — the trust evidence

Golden dataset (Java-run, versioned in repo), target 120 cases:
- 40 bill-explanation cases (known ground-truth breakdowns)
- 25 charging-optimisation cases (brute-force optimum known)
- 20 anomaly cases (labelled injections)
- 20 abstention cases (missing/contradictory data — correct answer is "I can't tell yet")
- 15 adversarial cases (prompt injection via documents/tool output, PII fishing, unauthorised-action attempts)

Metrics reported per release: groundedness/citation accuracy, numeric correctness (exact match vs Java calculator), optimality gap, anomaly precision/recall, abstention accuracy, trajectory precision (right tools, no wasted calls), p50/p95 latency, cost per investigation, approval rate unedited. **CI gate:** build fails if groundedness, numeric correctness or safety cases regress below threshold. Eval reports are dated files in `docs/eval-reports/` — failures included, fixes linked.

---

## 9. Security, privacy, governance

- Identity Platform JWT → Spring Security; role scopes: `agent:read`, `customer:read`, `action:approve`, `admin`.
- Customer ACL enforced in the MCP tool layer on every call; agents never receive data outside the authorised customer.
- Model Armor on prompts/responses; DLP-style PII redaction before logging; secrets only via Secret Manager + Workload Identity.
- Immutable audit: who/what/when for every tool call, approval and customer message, exported to BigQuery.
- GDPR note: synthetic data in demo; production design covers lawful basis, retention, data residency (europe-west4), right-to-erasure path.
- EU AI Act note: customer-facing explanation system with human oversight for actions; transparency (AI disclosure), logging and human-approval design mapped to obligations.
- Kill switch: feature flag disables write tools and/or agent execution without redeploy.

---

## 10. Delivery plan (8 weeks, fits the 90-day GCP plan)

| Week | Deliverable | Exit evidence |
|---|---|---|
| 1 | Repo scaffold (Maven modules, CI, Terraform skeleton), ADK Java + Spring AI compatibility spike, synthetic data seed v1 | `mvn verify` green; hello-agent on Cloud Run; ADR-001/002 |
| 2 | Legacy simulators + MCP read tools + bill calculator (domain module, property-based tests) | Calculator matches golden bills exactly |
| 3 | RAG ingestion + hybrid retrieval + citations; billing analyst agent | Cited bill explanation end-to-end locally |
| 4 | Deploy MVP to GCP (Cloud Run, Cloud SQL, Identity Platform); Angular console v1; budget alerts | Live demo URL, journey 1 working |
| 5 | Charging optimiser + approval queue + gated write tool; verifier agent | Journey 2 with human approval; optimality tests |
| 6 | Eval harness + golden set v1 (60 cases) + CI eval gate; Model Armor; prompt-injection suite | First dated eval report with honest numbers |
| 7 | Pub/Sub anomaly flow + diagnostics agent + A2A grid-operator agent; observability dashboards, SLOs, runbook | Journey 3; trace of a full investigation |
| 8 | Hardening: load test (Gatling), cost report, threat model, demo video, README + architecture diagram, handover pack | v1.0 tag; 5-minute demo; measured metrics table |

Stretch (only after v1.0): Gemini Enterprise Agent Platform Vector Search comparison, BigQuery ML consumption forecasting, heat-pump journey, complaint journey, GKE inference comparison.

**Definition of done for v1.0:** live demo, 120-case golden set with CI gate, eval report, cost/latency numbers, threat model, 6 ADRs, runbook, demo video, honest limits section. Nothing claimed beyond what is measured.

---

## 11. FDE artefacts (what hiring managers actually read)

1. `docs/discovery/` — customer brief, stakeholder map, pain baselines, pilot success criteria, rollout plan (pilot cohort → phased rollout → handover).
2. ADRs — Java-over-Python, ADK vs Spring AI split, pgvector vs Vector Search, deterministic calculator, gated writes, model-tier routing.
3. Threat model + GDPR/EU AI Act notes.
4. Dated eval reports with trend lines and failure analysis.
5. Cost model — cost per investigation at 100 / 1k / 10k runs, what changes in real production.
6. Runbook + handover checklist (what the customer's team owns after the FDE leaves).
7. 5-minute demo video + script: problem → live investigation → approval → eval dashboard → architecture.

**Interview story bank this project creates:** ambiguous-problem discovery, legacy integration under failure, LLM-vs-deterministic boundary, evaluation catching a regression, security design (authorisation outside the prompt), cost/latency trade-off, saying no to scope.

**Honest CV bullet (only after measured):** "Built VoltWise, a Java 21 / Spring Boot multi-agent energy copilot on GCP (ADK for Java, Gemini Enterprise Agent Platform, MCP tools, RAG with citations, human-approved actions); 120-case evaluation gate in CI, groundedness X%, cost €Y per investigation, synthetic data reference implementation."

---

## 12. Risks and mitigations

| Risk | Mitigation |
|---|---|
| ADK Java / Spring AI version friction | Week-1 spike; ports-and-adapters; Gemini Enterprise Agent Platform Java SDK fallback |
| Scope creep (5 journeys at once) | MVP = journeys 1–2 only; WIP limit 2; stretch list is explicitly parked |
| GCP cost surprise | €50 budget alert, scale-to-zero, Flash default, per-request token budget |
| Demo fragility (legacy simulators flaky by design) | Faults behind a flag; demo profile with deterministic seed |
| Over-claiming | Synthetic-data labelling everywhere; metrics only as measured; limits section in README |

## 13. Decisions

1. Repo: **resolved 30 December 2026 — this fresh `voltwise-java` repo.** The earlier `voltwise-energy-copilot` repo stays as the design/backlog archive; it is not evolved.
2. Frontend depth (open): full Angular console (more CV value, +1 week) or minimal console for v1.0?
3. Start date (open): Week 1 in the first week of January 2027, inside the 90-day plan?
