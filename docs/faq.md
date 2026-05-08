# FAQ

Back to [Documentation Index](./index.md)

## Is this app backend-driven?

Not in this repository. The visible implementation is Android client-first with local Room/DataStore and optional remote asset download flows.

## Does this project expose REST/GraphQL APIs?

No public HTTP API endpoints are present in this codebase. See [API Reference](./api-reference.md) for internal module APIs.

## Why do map tiles not appear?

Maps tile rendering requires a configured Maps SDK key (`HERITAGE_MAPS_API_KEY` / `MAPS_API_KEY`) at build time.

## Why does geospatial readiness fail?

Most common causes:
- ARCore key not configured
- Fine location not granted
- Network unavailable
- ARCore runtime not installed/updated

## Can non-AR devices still use the app?

Yes. Non-AR catalogue and story details remain available.

## Is there CI?

Yes. GitHub Actions runs unit tests and debug assembly on push/PR, and emulator instrumentation smoke on PR.

## Is release publishing automated here?

Not fully visible in repository files. See [Deployment Guide](./deployment-guide.md) for current state and gaps.
