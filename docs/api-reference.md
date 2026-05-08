# API Reference

Back to [Documentation Index](./index.md)

## Scope

This repository does not expose a public HTTP API surface. The primary APIs are internal Kotlin interfaces, repositories, and module boundaries.

## Core Internal Interfaces

| Interface / Entry | Module | Purpose |
|---|---|---|
| `ArEngine` | `core/ar` | AR session boundary used by feature layers |
| `ArReadinessChecker` | `core/ar` | Readiness checks for AR/geospatial prerequisites |
| `ContentRepository` | `data/content` | Access to authored targets/scenes/assets |
| `DomainContentRepository` | `core/model` + adapter in `data/content` | Domain-safe content access boundary |
| `UserPreferencesRepository` | `data/content` | User settings/session preference flow |
| `ViewpointProvider` | `data/location` | Device viewpoint (location/heading) for geospatial use |
| `SyncEntrypoint` | `sync` | Schedules prefetch downloads through WorkManager |

## Build-Time Configuration API

`app/build.gradle.kts` exposes build-time key injection via properties:

- `HERITAGE_ARCORE_API_KEY` -> manifest `com.google.android.ar.API_KEY`
- `HERITAGE_MAPS_API_KEY` -> manifest `com.google.android.geo.API_KEY`

## Navigation API Surface

Route definitions are centralized in `core/navigation` and consumed in `app/navigation/AppNavGraph.kt`.

## To Be Confirmed

- If a backend API exists in another repository, it is out of scope of this codebase and should be documented separately.
