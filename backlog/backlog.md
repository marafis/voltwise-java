# VoltWise — Java Edition Backlog

Source design: [docs/blueprint.md](../docs/blueprint.md). Eight-week plan, MVP = journeys 1–2 only. Each story closes on evidence, not on code existing.

## EPIC 1: Foundation & Synthetic Energy Data (Week 1)

Goal: reproducible Java repo, compatibility proven, synthetic households/meter/tariff data.

### Story 1.1: Clone and build locally in <15 minutes
Tasks: Maven multi-module scaffold (voltwise-api, voltwise-agent, voltwise-domain, voltwise-tools-mcp, voltwise-legacy-simulators, voltwise-rag, voltwise-grid-agent, voltwise-eval, voltwise-seed); Java 21 toolchain pinned; Spotless; GitHub Actions CI (build → test → scan); README quickstart verified from a clean clone.
Evidence: `mvn verify` green in CI; quickstart timed.

### Story 1.2: ADK Java + Spring AI compatibility spike
Tasks: hello-agent with ADK for Java calling Gemini Enterprise Agent Platform; Spring AI embeddings + PgVector smoke test; version pins recorded; fallback (Gemini Enterprise Agent Platform Java SDK behind same interface) documented.
Evidence: hello-agent deployed to Cloud Run; ADR-001 (stack versions) and ADR-002 (ADK vs Spring AI split) merged.

### Story 1.3: Realistic synthetic energy data
Tasks: `voltwise-seed` Java CLI — household profiles, 15-minute P1 meter intervals, dynamic tariffs, weather/solar fixtures, EV/heat-pump patterns, injected anomalies with ground-truth labels; validation tests; BigQuery schema.
Evidence: deterministic seed reproduces identical dataset; anomaly labels verified in tests.

## EPIC 2: Legacy Simulators, MCP Tools & Bill Calculator (Week 2)

### Story 2.1: Legacy simulators with failure modes
Tasks: billing / metering / CRM / tariff simulators; latency, 5xx and partial-response injection behind flags; WireMock contract tests; Resilience4j policies on every client call.
Evidence: fault-injection tests pass; demo profile deterministic.

### Story 2.2: Authenticated MCP read tools only
Tasks: Spring AI MCP server; `get_meter_intervals`, `get_tariff_schedule`, `get_household_profile`, `get_weather_degree_days`, `get_solar_forecast`; JWT scope + customer ACL checks in Java; audit record per call; deterministic error codes.
Evidence: unauthorised-access tests fail closed; audit rows verified.

### Story 2.3: Deterministic bill calculator
Tasks: pure-Java `voltwise-domain` calculator (tariff bands, taxes, degree-day normalisation); property-based tests; golden bills.
Evidence: calculator matches golden bills exactly; LLM never computes money anywhere in the codebase (ArchUnit rule).

## EPIC 3: RAG & Billing Analyst (Week 3)

### Story 3.1: Tariff/regulation RAG with citations
Tasks: Java ingestion job (Cloud Run Job) → chunking with metadata (document, version, clause, effective dates, ACL) → embeddings → Cloud SQL pgvector; hybrid retrieval (vector + full-text) → Gemini Enterprise Agent Platform Ranking rerank; citation IDs; expired-document exclusion.
Evidence: retrieval evaluation on labelled queries; below-threshold confidence abstains.

### Story 3.2: "Why is my bill high?" end-to-end
Tasks: ADK billing analyst agent; evidence gathering via MCP tools; calculator-backed breakdown; cited plain-language answer; abstention when data is missing.
Evidence: cited bill explanation runs end-to-end locally on synthetic households.

## EPIC 4: GCP Deployment & Angular Console (Week 4)

### Story 4.1: Terraform GCP deployment
Tasks: Cloud Run, Cloud SQL, Pub/Sub, BigQuery, Cloud Storage, Identity Platform, Secret Manager + Workload Identity, budget alert €50/month; europe-west4; dev/demo environments; CI deploy with smoke tests.
Evidence: live demo URL; journey 1 working on GCP; no API keys in containers.

### Story 4.2: Angular console v1
Tasks: SSE-streamed investigation view, consumption/cost charts, evidence panel with citations, Identity Platform login. (Depth decision pending: full console vs minimal for v1.0.)
Evidence: journey 1 demonstrable in the console by a non-developer.

## EPIC 5: Optimisation, Approvals & Verifier (Week 5)

### Story 5.1: Charging optimiser beats naive baseline
Tasks: Java optimiser over dynamic tariff + solar forecast + departure constraint; brute-force comparator in tests; savings with stated assumptions.
Evidence: ≥95% of brute-force optimal saving across golden cases.

### Story 5.2: Human approval for mutating actions
Tasks: approval queue API + UI; gated `schedule_charging` MCP write tool (approval + idempotency key); approve/reject/edit; immutable audit.
Evidence: zero unauthorised writes in adversarial tests; duplicate submission is idempotent.

### Story 5.3: Verifier prevents unsupported claims
Tasks: verifier agent checks claims against retrieved evidence + calculator output; veto → abstain/escalate; planted-false-claim tests.
Evidence: planted false claims caught; abstention accuracy measured.

## EPIC 6: Evaluation, Safety & Cost (Week 6)

### Story 6.1: Golden set and CI eval gate
Tasks: Java eval harness; golden set v1 (60 cases) growing to 120 (40 bill, 25 optimisation, 20 anomaly, 20 abstention, 15 adversarial); groundedness, numeric correctness, optimality gap, latency, cost metrics; CI gate on regression.
Evidence: first dated eval report in `docs/eval-reports/` with honest numbers, failures included.

### Story 6.2: Safety proven against attacks
Tasks: Model Armor on input/output; prompt-injection suite via documents/tool output; PII fishing tests; DLP-style redaction before logging; kill switch for write tools/agent execution.
Evidence: red-team report; zero unsafe/unauthorised write actions.

### Story 6.3: Cost per investigation measured
Tasks: token/cost ledger to BigQuery per run; per-request token budget in Java; cost model at 100 / 1k / 10k runs.
Evidence: measured cost per investigation published; target < €0.05.

## EPIC 7: Anomaly Flow, A2A & Observability (Week 7)

### Story 7.1: Anomaly detection & diagnosis
Tasks: Pub/Sub meter events → Java anomaly detector (baseline vs actual) → diagnostics agent hypothesis loop → evidence pack → gated `create_ticket`.
Evidence: anomaly precision/recall on labelled injections.

### Story 7.2: A2A grid-operator delegation
Tasks: separate Cloud Run grid-operator agent with Agent Card; A2A client/server; signed auth; timeout/retry/fallback; contract tests.
Evidence: full investigation trace showing A2A delegation and fallback behaviour.

### Story 7.3: Production observability
Tasks: Micrometer + OpenTelemetry → Cloud Trace/Monitoring; structured JSON logging; SLO dashboards; alerts; runbook v1.
Evidence: trace of a full investigation; dashboard screenshot in runbook.

## EPIC 8: Hardening & Portfolio Launch (Week 8)

### Story 8.1: Hardening
Tasks: Gatling load test; OWASP Dependency-Check + Trivy in CI; threat model; GDPR/EU AI Act notes; honest limits section.
Evidence: load/cost report; threat model merged.

### Story 8.2: Portfolio launch
Tasks: v1.0 tag; 5-minute demo video + script; architecture diagram; 6 ADRs; handover pack; CV/LinkedIn entry using measured numbers only.
Evidence: demo reproducible from README; metrics table matches latest eval report.

## Parked (stretch, only after v1.0)

Gemini Enterprise Agent Platform Vector Search comparison, BigQuery ML consumption forecasting, heat-pump journey, complaint journey, GKE inference comparison.
