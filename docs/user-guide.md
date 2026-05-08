# User Guide

Back to [Documentation Index](./index.md)

## What Users Can Do

- Sign in locally and access personalized history/saved/chat state.
- Explore catalogue content and story details without AR.
- Use Camera/AR tab with mode switching:
  - QR mode (deterministic QR rules)
  - AR mode (authored targets and AR handoff)
  - Object mode (suggestion-only labels requiring user confirmation)
- Open nearby places map and location-aware surfaces.
- Use settings for theme/language/audio/offline/diagnostics preferences.

## AR Experience Basics

- AR content is authored and deterministic.
- Unsupported AR devices still provide non-AR catalogue/story flows.
- Geospatial experiences require additional readiness (API key, location, network, VPS/site conditions).

## Suggested User Flow

1. Register/sign in.
2. Open Home and browse target content.
3. Open Story details for a target.
4. Open Camera/AR mode and test QR/AR/Object workflows.
5. Open nearby map and discover location-based points.
6. Review history/saved/chat from account area.

## Common User Issues

- No map tiles: Maps API key not configured in build.
- Geospatial not available: ARCore key/permissions/network/runtime not ready.
- AR unavailable: device may be unsupported or ARCore runtime not installed.

See [Troubleshooting](./troubleshooting.md) for fix steps.
