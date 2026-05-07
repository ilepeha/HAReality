# Current Application Evidence Pack

## Purpose

This document provides a **verifiable evidence package** for academic writing about the current application build, without inventing unsupported claims.  
It is designed for thesis chapters, appendices, and defense materials.

---

## 1. Repository / Code Appendix Location

### Local project root
- `/Users/ilepeha/History in reality`

### Core build and project metadata files
- `/Users/ilepeha/History in reality/settings.gradle.kts`
- `/Users/ilepeha/History in reality/build.gradle.kts`
- `/Users/ilepeha/History in reality/gradle/libs.versions.toml`
- `/Users/ilepeha/History in reality/gradle/wrapper/gradle-wrapper.properties`
- `/Users/ilepeha/History in reality/README.md`
- `/Users/ilepeha/History in reality/PROJECT_CONCEPT.md`

### Suggested thesis citation text
“All technical claims in this thesis are based on the project snapshot located at `/Users/ilepeha/History in reality` and its Gradle module graph defined in `settings.gradle.kts`.”

> If available, add your remote Git URL and final commit hash/tag here before submission.

---

## 2. Core Modules (Evidence-Based Inventory)

The following modules can be cited as the architectural baseline:

- `:app` — application shell, manifest, navigation host.
- `:core:common`
- `:core:model`
- `:core:designsystem`
- `:core:ar`
- `:core:media`
- `:core:navigation`
- `:core:testing`
- `:core:ui`
- `:data:content`
- `:data:assets`
- `:data:location`
- `:domain:recognition`
- `:domain:story`
- `:feature:home`
- `:feature:scanner`
- `:feature:arviewer`
- `:feature:story`
- `:feature:settings`
- `:feature:discover`
- `:sync`
- `:benchmark`

Primary source:
- `/Users/ilepeha/History in reality/settings.gradle.kts`

---

## 3. Architecture Diagram Evidence

Use these files to support architecture diagrams in your thesis:

### Navigation and app composition
- `/Users/ilepeha/History in reality/app/src/main/java/com/heritage/app/navigation/AppNavGraph.kt`
- `/Users/ilepeha/History in reality/core/navigation/src/main/java/com/heritage/core/navigation/HeritageRoutes.kt`

### AR architecture boundaries
- `/Users/ilepeha/History in reality/core/ar/src/main/java/com/heritage/core/ar/ArEngine.kt`
- `/Users/ilepeha/History in reality/core/ar/src/main/java/com/heritage/core/ar/ArCoreEngine.kt`
- `/Users/ilepeha/History in reality/core/ar/src/main/java/com/heritage/core/ar/InAppArServices.kt`

### Feature-level runtime orchestration
- `/Users/ilepeha/History in reality/feature/home/src/main/java/com/heritage/feature/home/CameraArExperienceScreen.kt`
- `/Users/ilepeha/History in reality/feature/arviewer/src/main/java/com/heritage/feature/arviewer/InAppArScreen.kt`
- `/Users/ilepeha/History in reality/feature/scanner/src/main/java/com/heritage/feature/scanner/ScannerEntrypoint.kt`

---

## 4. Database Diagram / Persistence Evidence

### Room database definition
- `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/db/ContentDatabase.kt`
- `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/db/ContentDao.kt`
- `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/db/TargetEntity.kt`
- `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/db/SceneEntity.kt`

### Schema snapshots (migration evidence)
- `/Users/ilepeha/History in reality/data/content/schemas/com.heritage.data.content.db.ContentDatabase/1.json`
- `/Users/ilepeha/History in reality/data/content/schemas/com.heritage.data.content.db.ContentDatabase/2.json`
- `/Users/ilepeha/History in reality/data/content/schemas/com.heritage.data.content.db.ContentDatabase/3.json`
- `/Users/ilepeha/History in reality/data/content/schemas/com.heritage.data.content.db.ContentDatabase/4.json`

### DataStore-backed persistence evidence
- `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/UserPreferencesStore.kt`
- `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/scanner/LocalScanHistoryService.kt`
- `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/scanner/ScannerResultHistoryBridge.kt`

---

## 5. Navigation Map Evidence

For route mapping and flow diagrams:

- Route declarations:
  - `/Users/ilepeha/History in reality/core/navigation/src/main/java/com/heritage/core/navigation/HeritageRoutes.kt`
- Route registration and callbacks:
  - `/Users/ilepeha/History in reality/app/src/main/java/com/heritage/app/navigation/AppNavGraph.kt`

Recommended academic output:
- One route table (`route`, `arguments`, `destination`, `business purpose`).
- One navigation flow diagram (Auth → Home → Feature branches).

---

## 6. Sample Code Excerpts Safe to Cite

The following areas are suitable for short thesis excerpts:

1. **Navigation and route orchestration**
   - `AppNavGraph.kt`
2. **AR abstraction and placement contracts**
   - `ArEngine.kt`
   - `InAppArServices.kt`
3. **Object mode state machine and analyzer flow**
   - `CameraArExperienceScreen.kt`
4. **History persistence bridge for QR/AR/Object results**
   - `ScannerResultHistoryBridge.kt`
   - `LocalScanHistoryService.kt`
5. **Room model entities and schema intent**
   - `ContentDatabase.kt`
   - `TargetEntity.kt`
   - `SceneEntity.kt`
6. **Security-relevant account validation and hashing**
   - `UserPreferencesStore.kt`

Citation best practice:
- Keep excerpts short (10–40 lines).
- Prefer interfaces, contracts, and key decision branches.
- Always include file path + class/function name in figure caption or footnote.

---

## 7. Build and Installation Evidence

### Build/CI artifacts present in repository
- `/Users/ilepeha/History in reality/gradlew`
- `/Users/ilepeha/History in reality/gradlew.bat`
- `/Users/ilepeha/History in reality/.github/workflows/android-ci.yml`
- `/Users/ilepeha/History in reality/benchmark/build.gradle.kts`

### Evidence to capture manually for thesis appendix

1. **Build proof**
   - Screenshot of successful `:app:assembleDebug` execution.
2. **Test proof**
   - Screenshot of at least one successful test command.
3. **Install proof**
   - Screenshot of app installed and launched on device/emulator.
4. **Runtime proof**
   - Screen recordings (or screenshots) of:
     - QR flow,
     - AR external launch flow,
     - Object mode detection and save flow.
5. **Version proof**
   - Branch + commit hash screenshot (if Git repository is linked).

---

## 8. Screenshot Checklist (Recommended Figure Set)

- `Figure S1` — Authentication screen.
- `Figure S2` — Home screen with entry points.
- `Figure S3` — Camera screen in QR mode.
- `Figure S4` — Camera screen in AR mode with catalog.
- `Figure S5` — External AR launch handoff (Scene Viewer).
- `Figure S6` — Object mode with recognized result.
- `Figure S7` — Interaction history screen.
- `Figure S8` — Story detail screen.
- `Figure S9` — Nearby map screen.
- `Figure S10` — Account/Security settings screen.

Optional:
- `Figure S11` — In-app AR experimental screen.

---

## 9. Diagram Checklist

Include at minimum:

1. Component diagram (modules and dependencies).
2. Navigation map (screen-level flow).
3. Sequence diagram:
   - QR detect → resolve target → open content.
   - Object detect → classify/fallback → save history.
4. ER diagram (Room entities and logical relations).
5. Data-flow diagram (camera input → analyzer → ViewModel → storage).

---

## 10. Academic Integrity and Evidence Boundaries

This evidence pack intentionally excludes unsupported production metrics such as:
- DAU/MAU,
- request volume in production,
- production P95/P99 latency,
- crash-free percentage from live telemetry,

because these are not currently available as auditable artifacts in the project repository.

For thesis rigor:
- report only reproducible measurements,
- clearly mark assumptions and future work,
- attach source paths for every technical statement.

---

## 11. Ready-to-Fill Evidence Index Template

```text
EVID-01  Repository snapshot / archive       -> <URL or local archive path>
EVID-02  Build success screenshot            -> <file name>
EVID-03  Test execution screenshot           -> <file name>
EVID-04  Component diagram                   -> <file name>
EVID-05  Navigation map                      -> <file name>
EVID-06  Database ER diagram                 -> <file name>
EVID-07  QR flow demo                        -> <video/file name>
EVID-08  External AR launch demo             -> <video/file name>
EVID-09  Object mode demo                    -> <video/file name>
EVID-10  Security/validation code excerpt    -> <path + section>
EVID-11  Commit hash / release tag proof     -> <file name>
```

