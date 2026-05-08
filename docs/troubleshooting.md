# Troubleshooting Guide

Back to [Documentation Index](./index.md)

## Build Fails Due To Missing SDK

Symptoms:
- Gradle cannot find Android SDK.

Fix:
- Set `sdk.dir` in `local.properties`:

```properties
sdk.dir=/absolute/path/to/Android/sdk
```

## Maps Tile Area Shows Setup Hint

Symptoms:
- Home/Nearby map panel shows a setup message instead of map tiles.

Likely cause:
- `HERITAGE_MAPS_API_KEY` / `MAPS_API_KEY` is not configured.

Fix:
- Build with `-PHERITAGE_MAPS_API_KEY=...` or add `MAPS_API_KEY` in local secret files.

## Geospatial Readiness Reports API Key Missing

Symptoms:
- Device Readiness reports Geospatial API key not configured.

Likely cause:
- `HERITAGE_ARCORE_API_KEY` / `ARCORE_API_KEY` not set.

Fix:
- Build with `-PHERITAGE_ARCORE_API_KEY=...` or set `ARCORE_API_KEY` locally.

## AR Features Not Available

Symptoms:
- AR flows unavailable or degraded.

Checks:
- Device supports ARCore.
- Google Play Services for AR installed/updated.
- Camera permission granted.
- For geospatial: fine location permission and internet available.

## Geospatial Test Fails Outdoors

Checks:
- Fine location granted.
- ARCore key configured.
- Internet available.
- VPS availability and tracking quality at site are sufficient.

## Connected Tests Flaky On CI

Notes:
- CI emulator smoke currently runs for PRs only and only selected modules.
- Re-run failing connected tests locally on a stable emulator/device and compare.
