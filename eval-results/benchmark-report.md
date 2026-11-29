# AutoHeal Evaluation Report

- **Model:** `gemini-2.5-flash` (Google AI Studio Free Tier — 20 req/day quota)
- **Corpus:** `eval-corpus/bugs.json` — 15 deterministic Java 21 / Spring Boot bugs across 7 categories (`Bramhaaa/autoheal-demo-service`, `eval/*` branches, separate from the 4 Playground scenarios)
- **Evaluated Before Free-Tier Quota Cap:** 13 / 15 bugs on `Full (RAG + 3 attempts + distiller)` (`eval-validation-14` and `eval-logic-15`, plus ablations 2–4, hit `HTTP 429 GenerateRequestsPerDayPerProjectPerModel-FreeTier: limit=20` and will be re-run with a Tier-1 key)
- **Generated At:** `2026-11-29T12:46:00Z`

## Summary Metrics (`Full` Pipeline — 13 Executed Cases)

| Metric | Measured Value | Target (`PRD §7`) |
| --- | ---: | ---: |
| **Fix Rate @1 Attempt** | **76.9%** (`10 / 13`) | Report actual |
| **Fix Rate @3 Attempts** | **84.6%** (`11 / 13`) | Report actual |
| **Median Time to Verified Patch** | **27.8 s** | < 60 s |
| **p90 Time to Verified Patch** | **47.6 s** | Report actual |
| **Mean Cost per Run** | **$0.0020** | < $0.05 |

## Ablation Status

| Configuration | Evaluated | Fix Rate @1 | Fix Rate @Max | Median Time (s) | Mean Cost (USD) |
| --- | ---: | ---: | ---: | ---: | ---: |
| Full (RAG + 3 attempts + distiller) | 13 / 15 | 76.9% | 84.6% | 27.8 | $0.0020 |
| No RAG (3 attempts + distiller) | Pending quota | — | — | — | — |
| Single-shot (RAG + 1 attempt) | Pending quota | — | — | — | — |
| Raw logs (RAG + 3 attempts, no distiller) | Pending quota | — | — | — | — |

## Per-Category Breakdown (13 Executed Cases)

| Category | Verified | Evaluated | Corpus Total | Fix Rate |
| --- | ---: | ---: | ---: | ---: |
| `NPE` | 3 | 3 | 3 | 100.0% |
| `BOUNDARY` | 3 | 3 | 3 | 100.0% |
| `CONCURRENCY` | 1 | 2 | 2 | 50.0% |
| `JPA_SQL` | 2 | 2 | 2 | 100.0% |
| `SERIALIZATION` | 1 | 2 | 2 | 50.0% |
| `VALIDATION` | 1 | 1 | 2 | 100.0% |
| `LOGIC` | 0 | 0 | 1 | Pending quota |

## Failure Taxonomy (Non-Quota Failures)

| Failure Reason | Count | Bug ID(s) |
| --- | ---: | --- |
| `TEST_FAILURE` | 1 | `eval-concurrency-07` (3 attempts, 62.1s) |
| `COMPILE_ERROR` | 1 | `eval-serialization-11` (3 attempts, 47.6s) |

## Per-Bug Run Log (`gemini-2.5-flash`, `Full` Pipeline)

| # | Bug ID | Category | Outcome | Attempts | Duration | Cost (USD) |
| ---: | --- | --- | --- | ---: | ---: | ---: |
| 1 | `eval-npe-01` | `NPE` | `VERIFIED` | 1 | 27.3 s | $0.001095 |
| 2 | `eval-npe-02` | `NPE` | `VERIFIED` | 1 | 27.1 s | $0.001058 |
| 3 | `eval-npe-03` | `NPE` | `VERIFIED` | 1 | 30.6 s | $0.002106 |
| 4 | `eval-boundary-04` | `BOUNDARY` | `VERIFIED` | 1 | 27.9 s | $0.001064 |
| 5 | `eval-boundary-05` | `BOUNDARY` | `VERIFIED` | 1 | 26.6 s | $0.001058 |
| 6 | `eval-boundary-06` | `BOUNDARY` | `VERIFIED` | 1 | 35.7 s | $0.001106 |
| 7 | `eval-concurrency-07` | `CONCURRENCY` | `TEST_FAILURE` | 3 | 62.1 s | $0.003148 |
| 8 | `eval-concurrency-08` | `CONCURRENCY` | `VERIFIED` | 2 | 42.0 s | $0.002543 |
| 9 | `eval-jpa-09` | `JPA_SQL` | `VERIFIED` | 1 | 27.8 s | $0.002264 |
| 10 | `eval-jpa-10` | `JPA_SQL` | `VERIFIED` | 1 | 26.1 s | $0.001061 |
| 11 | `eval-serialization-11` | `SERIALIZATION` | `COMPILE_ERROR` | 3 | 47.6 s | $0.004804 |
| 12 | `eval-serialization-12` | `SERIALIZATION` | `VERIFIED` | 1 | 26.1 s | $0.001087 |
| 13 | `eval-validation-13` | `VALIDATION` | `VERIFIED` | 1 | 31.0 s | $0.002216 |
| 14 | `eval-validation-14` | `VALIDATION` | `QUOTA_EXCEEDED` | — | — | — |
| 15 | `eval-logic-15` | `LOGIC` | `QUOTA_EXCEEDED` | — | — | — |
