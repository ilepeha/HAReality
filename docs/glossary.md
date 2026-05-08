# Glossary

Back to [Documentation Index](./index.md)

| Term | Meaning In This Project |
|---|---|
| ARCore | Google AR runtime used for in-app AR features |
| Geospatial | AR placement flow based on authored coordinates + device location/heading + VPS/accuracy checks |
| VPS | Visual Positioning Service, used by ARCore geospatial capabilities |
| Deterministic recognition | Recognition based on authored rules, not open-ended target guessing |
| Augmented Images | ARCore image-database based recognition for curated images |
| Room | Local SQLite abstraction used for authored content metadata |
| DataStore | Local preference/session storage |
| WorkManager | Background work scheduler used for asset prefetch/download tasks |
| ContentRepository | Main data-access boundary for targets/scenes/assets |
| ArReadinessChecker | Component that reports runtime/device/API-key readiness before AR testing |
| `HERITAGE_ARCORE_API_KEY` | Build-time Gradle property for ARCore API key injection |
| `HERITAGE_MAPS_API_KEY` | Build-time Gradle property for Maps API key injection |
