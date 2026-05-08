# Production Cleanup Audit

Back to [Documentation Index](./index.md)

## Scope

This audit classifies placeholder, mock, and temporary runtime behaviors discovered in production-source modules and defines the replacement disposition used in this cleanup pass.

## Severity Matrix

| Severity | Definition | Release Policy |
|---|---|---|
| P0 | Fake/stub runtime path that can mislead users | Must be replaced before production |
| P1 | Placeholder/demo dataset shown as live capability | Must be relabeled or constrained |
| P2 | Operational or UX debt with production impact | Must be hardened in same release train |
| P3 | Non-blocking wording/metadata debt | Track for next polish pass |

## Findings And Disposition

| Area | Finding | Severity | Disposition |
|---|---|---:|---|
| AI provider | Fake deterministic provider bound in runtime DI | P0 | Replace DI with remote provider + guarded fallback |
| AI telemetry | No-op sink in runtime path | P0 | Replace with observability-backed sink |
| Auth/session | Device-local auth as only authority | P0 | Add remote-auth contract + explicit local fallback mode |
| Seed catalog | Curated dataset could look like live backend | P1 | Keep dataset, relabel as curated/offline bootstrap |
| Nearby map | Region-bound static landmarks presented as global nearby | P1 | Restrict logic and add clear curated-source messaging |
| AR catalog | Sample/demo AR entry and pending-model placeholders | P1 | Remove demo sample entries and harden copy |
| Search suggestions | Hardcoded person/place suggestions | P2 | Generate suggestions from authored targets + feature intents |
| Config gates | Missing explicit production backend config checks | P2 | Add backend config validators and docs |
| CI rollout | Deploy/rollback placeholders not executable | P2 | Add enforceable gates and concrete command abstraction points |
| Placeholder drift | No guard against TODO/FIXME/HACK in production paths | P2 | Add CI placeholder scanner gate |

## Accepted Launch Constraint

Curated seed content remains as launch bootstrap data by product decision, but must be explicitly framed as curated/offline baseline rather than implied live synchronized content.

## Verification Requirements

- No fake providers are bound in production DI.
- No demo/sample content remains in shipped AR catalog paths.
- Nearby/map labeling clearly identifies curated data behavior.
- CI fails on new TODO/FIXME/HACK markers in production packages.
- Backend/auth platform-agnostic contracts are present and implementation-ready.
