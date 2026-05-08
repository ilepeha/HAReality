# Security Runbook

Back to [Documentation Index](./index.md)

## Scope

This runbook covers baseline operational security actions for `dev`, `stage`, and `prod` environments.

## Key Rotation Procedure

1. Create a new restricted key in your cloud provider for the target environment.
2. Apply restrictions before rollout:
   - Android package restriction
   - Signing certificate restriction
   - API allowlist restriction (Maps SDK / ARCore as needed)
3. Add the new key through secure CI/environment secrets:
   - `HERITAGE_ARCORE_API_KEY_<ENV>`
   - `HERITAGE_MAPS_API_KEY_<ENV>`
4. Validate with:
   - `./gradlew :app:validateProdSecrets` (for `prod`)
   - environment-specific assemble command for smoke checks
5. Deploy `dev` -> `stage` -> `prod`.
6. Monitor crash rate/map readiness after deploy.
7. Revoke old key only after post-deploy validation passes.

## Security Incident Checklist

- Contain
  - disable affected key immediately
  - freeze production rollout
- Assess
  - identify blast radius (`dev`/`stage`/`prod`)
  - identify exposed surfaces (repo, CI logs, local machine, ticketing attachments)
- Recover
  - rotate key
  - redeploy impacted environments
  - verify map/AR smoke tests
- Postmortem
  - record timeline, root cause, and corrective actions
  - add automation guardrail if leak path was avoidable

## Least-Privilege Checklist

- Separate keys per environment.
- Separate keys per API when practical.
- Restrict keys to required APIs only.
- Restrict keys by Android app identity.
- Deny wildcard network/API scopes where possible.
- Avoid storing secrets in source-controlled files.

## Verification Commands

```bash
./gradlew :app:validateProdSecrets
bash ./scripts/check-placeholders.sh
./gradlew :app:assembleDevDebug
./gradlew :app:assembleStageRelease
./gradlew :app:assembleProdRelease
```
