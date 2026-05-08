# Regression Governance

Back to [Documentation Index](./index.md)

## Goal

Keep critical regressions from shipping while controlling flaky test cost.

## Release-Blocking Critical Suite

The following categories are release-blocking and should remain green before merge to main branches:

- Auth/session isolation tests.
- Deterministic recognition and fallback decision tests.
- Room migration compatibility tests.
- Core navigation smoke tests.

## Ownership Model

- **Feature/module owner**: owns failures in their module tests.
- **Release owner**: validates that release-blocking categories are green for release candidates.
- **QA owner**: tracks recurring flaky tests and coordinates stabilization.

## Flaky Test Triage Process

1. Detect: classify a failure as flaky only after rerun evidence.
2. Label: mark issue/PR with `flaky-test`.
3. Contain: quarantine only when blocking delivery and create a follow-up ticket immediately.
4. Fix SLA:
   - Critical-suite flaky test: fix within 2 working days.
   - Non-critical flaky test: fix within 5 working days.
5. Restore: re-enable quarantined tests after root-cause fix and at least 3 stable CI runs.

## Quarantine Rules

- Quarantine is temporary, never permanent.
- Quarantined tests must not stay in release-blocking categories.
- Every quarantine must include:
  - owner
  - issue link
  - exit criteria

## CI Expectations

- PR pipeline: fast confidence checks (unit + smoke + coverage report generation).
- Nightly pipeline: broader connected regression scope.
- Coverage reports are informational first; tighten to hard gates when flaky rate is controlled.

## Metrics To Track

- Flaky test rate (<2% target).
- Number of quarantined tests.
- Mean time to resolve flaky failures.
- Escaped defects per release.

## Escalation

- If a release-blocking test remains unstable beyond SLA, escalate to release owner and module owner for immediate prioritization.
