# Getting Started

Back to [Documentation Index](./index.md)

## What This Project Is

`History in AReality` is a multi-module Android application focused on deterministic AR heritage experiences.

## Prerequisites

| Requirement | Version / Notes |
|---|---|
| Android Studio | Latest stable |
| JDK | 17 |
| Android SDK | Platform 36.1, Build Tools 36 |
| Device | Physical ARCore-capable Android device for full AR/geospatial testing |

## First Run (Fast Path)

1. Open the project in Android Studio.
2. Ensure `local.properties` contains your SDK path (`sdk.dir=...`).
3. Build:

```bash
./gradlew :app:assembleDebug
```

4. Optional for geospatial testing:

```bash
./gradlew :app:assembleDebug -PHERITAGE_ARCORE_API_KEY=your_api_key
```

5. Optional for map tiles:

```bash
./gradlew :app:assembleDebug -PHERITAGE_MAPS_API_KEY=your_maps_key
```

## First Verification

- Open the app and navigate through sign-in and home surfaces.
- Open **Readiness** from the home area before geospatial testing.
- Confirm Camera/AR mode works on a supported physical device.

See:
- [Installation Guide](./installation.md)
- [Environment Variables](./environment-variables.md)
- [Testing Guide](./testing-guide.md)
