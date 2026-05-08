# Security Notes

Back to [Documentation Index](./index.md)

## Secrets Management

- API keys are injected at build time and resolved from Gradle properties, local secret files, or environment variables.
- `local.properties` and `secrets.properties` are git-ignored.
- Never commit real API keys to tracked files.

## API Key Scope

- Restrict Google API keys to Android app package/signing certificate.
- Use separate keys for ARCore and Maps if required by your Google Cloud setup.

## Client Behavior

- AI provider keys are not intended to be embedded directly in production Android client builds.
- AI enrichment is constrained by policy and does not drive recognition or privileged actions.

## Local Data

- Session and preference data are local and scoped by signed-in email identity.
- Data handling model is local-first based on repository-visible components (Room/DataStore).

## To Be Confirmed

- Full privacy policy and retention requirements for analytics/chat history.
- SAST/DAST or dependency scanning policy in CI (not explicitly configured in current workflow file).

## Operational Artifacts

- Security runbook: [Security Runbook](./security-runbook.md)
- Environment rollout/rollback baseline: [Environment Operations](./environment-operations.md)
