# Rollout And Rollback

Back to [Documentation Index](./index.md)

## Rollout Sequence

1. Deploy to `dev` using `Deploy Multi Environment` workflow.
2. Run smoke checks in `dev`.
3. Promote same release tag to `stage`.
4. Run regression + exploratory checks in `stage`.
5. Promote to `prod` after sign-off.

## Verification Gates

- Build/test gate from CI (`Android CI` + Kover verify).
- Environment readiness gate (`validateProdSecrets` for production path).
- Runtime smoke:
  - app start
  - nearby map readiness
  - in-app AR model load and placement fallback

## Rollback Trigger Conditions

- crash spike after deploy
- map readiness degradation
- in-app AR placement failure regression
- critical auth/navigation regression

## Rollback Procedure

1. Run `Rollback Environment` workflow with a known-good release tag.
2. Verify smoke checks in rolled-back environment.
3. Keep rollout blocked until root cause is documented.
4. Patch and re-release through `dev` -> `stage` -> `prod`.

## Observability Hooks

The app emits provider-agnostic events through `core/common/Observability.kt`:

- `map_readiness_state`
- `nearby_map_opened`
- `in_app_ar_model_load`
- `in_app_ar_placement`

Replace `LogcatObservabilitySink` with vendor-specific sinks when an observability platform is selected.
