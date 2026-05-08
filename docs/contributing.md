# Contributing Guide

Back to [Documentation Index](./index.md)

## Contribution Principles

- Keep behavior deterministic for recognition and target selection.
- Preserve module boundaries (`feature` -> `domain` -> `data/core`).
- Keep AR SDK-specific code behind `:core:ar`.
- Add or update tests with behavioral changes.

## Development Checklist

1. Pull latest branch.
2. Build:
   - `./gradlew :app:assembleDebug`
3. Run relevant unit tests:
   - `./gradlew testDebugUnitTest`
4. Run module-specific or connected tests for changed areas.
5. Update documentation when behavior/setup changes.

## Documentation Expectations

- Use English.
- Keep docs code-verified and avoid assumptions.
- Add `To Be Confirmed` only for missing repository-visible details.

## Pull Request Checklist

- [ ] Build passes locally
- [ ] Relevant tests pass
- [ ] No secrets committed
- [ ] README/docs updated if needed
- [ ] New behavior has test coverage or explicit test-gap note

## To Be Confirmed

- Formal code-review conventions (required approvals, branch naming, semantic commit style) are not explicitly defined in repository files.
