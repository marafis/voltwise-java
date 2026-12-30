# ADR-0001: Stack and pinned versions

Date: 2026-12-30
Status: Accepted

## Decision

- Java 21 LTS (enterprise estate language; virtual threads available)
- Spring Boot 4.2.1, Spring AI 2.1.1 (the matching pair; Spring AI 2.1.x targets Boot 4.2.x)
- Google ADK for Java 2.0.1 (`com.google.adk:google-adk`, plus `-spring-ai` and `-a2a` when their stories land)
- Maven multi-module, wrapper committed; versions pinned in the parent POM only
- GCP europe-west4 for platform/AI (Gemini Enterprise Agent Platform, Cloud Run, Cloud SQL, BigQuery, Pub/Sub, Model Armor, Terraform) — introduced story by story, not in the scaffold
- No Python anywhere: agents, data generation, evaluation and scripts are Java/Terraform/YAML

## Why not the blueprint's original numbers

The blueprint (30 Dec 2026) said Spring Boot 3.5+ / ADK 1.0. By the time the scaffold was
created, Boot 4.2.1 + Spring AI 2.1.1 and ADK Java 2.0.1 were current. Starting a portfolio
project on an already-superseded line would be the wrong signal; the compatibility spike
(Story 1.2) verifies this exact combination before real agents are written.

## Consequences

- Boot 4 starter names apply (`spring-boot-starter-webmvc`, technology test starters).
- Version bumps are one-line parent-POM changes, proven by CI.
