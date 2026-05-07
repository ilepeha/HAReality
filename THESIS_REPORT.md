# History in AReality  
## Complete Technical Project Report (Thesis-Ready)

### Executive Summary

`History in AReality` is a multi-module Android application for deterministic cultural heritage exploration using QR scanning, authored AR experiences, nearby-map discovery, and story-driven content. The project is implemented as a **modular monolith** with clear boundaries between `feature`, `domain`, `data`, and `core` modules.  

The repository contains a production-oriented mobile client (no proprietary backend), local-first persistence (Room + DataStore), rule-based recognition logic, and CI-based build/test automation.

---

## 1. General Project Information

### Brief Summary
The application is designed to provide reliable, explainable heritage interactions through authored content and deterministic recognition rules instead of opaque generic recognition.

### 1.1 Application Name and Purpose

- **Application name:** `History in AReality`
- **Primary purpose:** Enable users to explore historical places/objects via:
  - authored QR recognition,
  - AR catalog and AR viewer flows,
  - story detail content,
  - nearby map exploration,
  - local interaction history and saved items.

### 1.2 Development Goals and Objectives

- Build deterministic target resolution pipelines (QR/image/geospatial rules).
- Keep a stable production AR route (external Scene Viewer) while iterating experimental in-app AR.
- Ensure local-first persistence and offline-capable behavior for key content flows.
- Keep architecture scalable via strict module boundaries.
- Maintain software quality through testable ViewModels/use cases and CI checks.

### 1.3 Technology Stack

| Layer | Technologies |
|---|---|
| Frontend (mobile UI) | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| Camera / Vision | CameraX, ML Kit Barcode, ML Kit Object Detection, ML Kit Image Labeling |
| AR / Maps | ARCore, Google Scene Viewer intents, Google Maps Compose |
| Domain | Kotlin use cases, deterministic rule-based matching |
| Data / Persistence | Room, DataStore Preferences, WorkManager, file cache |
| DI / Architecture | Hilt, KSP |
| Build / Tooling | Gradle Kotlin DSL, Version Catalog, AGP |
| CI | GitHub Actions |

### 1.4 Project Structure (Folder Tree + Purpose)

```text
.
├── app                  # Android app shell, NavHost, manifest, Hilt app/activity
├── benchmark            # Macrobenchmark module scaffold
├── core
│   ├── ar               # AR abstractions + ARCore integration services
│   ├── common           # Shared coroutine/injection utilities
│   ├── designsystem     # Compose theme and design primitives
│   ├── media            # Audio playback abstractions (Media3)
│   ├── model            # Shared data contracts across modules
│   ├── navigation       # Route constants and route builders
│   ├── testing          # Shared testing helpers/rules
│   └── ui               # Shared UI helpers/components
├── data
│   ├── assets           # CDN download/cache and Worker integration
│   ├── content          # Room DB, DataStore, repositories, seed, scanner services
│   └── location         # Viewpoint and geospatial candidate helpers
├── domain
│   ├── recognition      # Deterministic recognition use cases
│   └── story            # Story retrieval + AI enrichment policy/use cases
├── feature
│   ├── arviewer         # AR viewer and in-app AR UI
│   ├── discover         # Placeholder module
│   ├── home             # Auth, home, camera, search, map, account, settings, chat
│   ├── scanner          # Dedicated scanner flow
│   ├── settings         # Device readiness UI
│   └── story            # Story detail UI
├── gradle               # Wrapper + version catalog
├── scripts              # Utility scripts (AR image DB generation)
└── sync                 # Prefetch orchestration entrypoint
```

### 1.5 Versions of Key Dependencies

| Dependency | Version |
|---|---|
| Gradle Wrapper | 9.4.1 |
| Android Gradle Plugin | 9.2.1 |
| Kotlin | 2.3.20 |
| Compose BOM | 2026.04.01 |
| Hilt | 2.59.2 |
| Navigation Compose | 2.9.7 |
| Room | 2.8.4 |
| DataStore | 1.2.1 |
| WorkManager | 2.11.2 |
| ARCore | 1.53.0 |
| CameraX | 1.4.1 |
| ML Kit Barcode | 17.3.0 |
| ML Kit Image Labeling | 17.0.9 |
| ML Kit Object Detection | 17.0.2 |
| Maps Compose | 8.3.0 |
| Media3 | 1.10.0 |

---

## 2. Application Architecture

### Brief Summary
The system follows a **modular monolith** architecture with a Clean Architecture-like separation:

- `feature:*` = UI + ViewModels
- `domain:*` = business use cases
- `data:*` = persistence/integrations
- `core:*` = shared contracts/services

### 2.1 Overall Architecture Type

- **Type:** Modular Monolith
- **UI runtime model:** Single-activity Compose app with one `NavHost`
- **Dependency injection:** Hilt
- **State model:** Mostly `StateFlow`-based ViewModels
- **Backend style:** No proprietary backend API in repository (client + external services only)

### 2.2 Component Diagram (Mermaid UML)

```mermaid
graph TD
  App[:app] --> Home[:feature:home]
  App --> Scanner[:feature:scanner]
  App --> ArViewer[:feature:arviewer]
  App --> Story[:feature:story]
  App --> Settings[:feature:settings]

  Home --> DomainRec[:domain:recognition]
  Home --> DomainStory[:domain:story]
  Home --> DataContent[:data:content]
  Home --> DataAssets[:data:assets]

  Scanner --> DomainRec
  Scanner --> DataContent

  ArViewer --> CoreAR[:core:ar]
  ArViewer --> DomainRec
  ArViewer --> DomainStory
  ArViewer --> DataContent
  ArViewer --> DataLocation[:data:location]

  DomainRec --> DataContent
  DomainStory --> DataContent

  DataContent --> Room[(Room DB)]
  DataContent --> Prefs[(DataStore)]
  DataAssets --> Cache[(File cache)]
  DataAssets --> WorkMgr[WorkManager]
```

### 2.3 Sequence Diagram (Key Scenario: Camera Object Mode Save)

```mermaid
sequenceDiagram
  participant U as User
  participant UI as CameraArScreen
  participant AX as CameraX Analyzer
  participant ML as ML Kit
  participant VM as CameraArViewModel
  participant BR as ScannerResultHistoryBridge
  participant HS as LocalScanHistoryService

  U->>UI: Switch mode to Object
  UI->>AX: Start image analysis pipeline
  AX->>ML: Object detection + label fallback
  ML-->>AX: labels/confidence
  AX->>VM: onObjectDetectionsDetected(...)
  VM-->>UI: Updated detection state
  U->>UI: Press Save
  UI->>VM: saveDetectedObject()
  VM->>BR: map scanner result to history item
  BR->>HS: addScanHistoryItem(...)
```

### 2.4 Sequence Diagram (Key Scenario: AR Launch)

```mermaid
sequenceDiagram
  participant U as User
  participant C as CameraArScreen
  participant S as ArLaunchService
  participant I as Android Intent Resolver
  participant SV as Scene Viewer

  U->>C: Select AR item + tap View in AR
  C->>S: launchAr(context, item)
  S->>S: Validate HTTPS model URL and availability
  S->>I: ACTION_VIEW scene-viewer URL
  I->>SV: Open AR experience
  SV-->>S: success/failure
  S-->>C: ArLaunchResult
  C-->>U: UI feedback (success or reason)
```

### 2.5 ER Diagram (Database Model)

```mermaid
erDiagram
  TARGETS ||--o{ SCENES : has
  TARGETS ||--o{ RECOGNITION_RULES : matched_by
  SCENES ||--o{ BODY_BLOCKS : contains
  SCENES ||--o{ APP_ACTIONS : triggers
  SCENES }o--|| REENACTMENT_CONFIGS : uses
  TARGETS }o--o{ EXTERNAL_REFERENCES : cites
  TARGETS }o--o{ MEDIA_ASSETS : references
```

### 2.6 API Endpoints and Interfaces

There is **no first-party REST API** in this repository. The application integrates directly with platform and external services.

| Interface | Method / Protocol | Parameters | Response / Result |
|---|---|---|---|
| Target-scoped AI provider boundary | Kotlin domain interface / future backend proxy | Resolved target context, prompt template, predefined actions | Cached enrichment or safe fallback; no provider key embedded in the Android client |
| Scene Viewer launch | Android `ACTION_VIEW` intent | Scene URL / model URL | External AR viewer open success/failure |
| Scene Viewer URL builder | HTTPS URL generation | Encoded model URL | `https://arvr.google.com/scene-viewer/...` |
| Maps UI | Google Maps Compose SDK | places, optional selected marker ID | Embedded map with marker interactions |
| ML Kit barcode | On-device SDK API | `InputImage`, camera frame metadata | QR values |
| ML Kit object+labels | On-device SDK APIs | `InputImage` | Objects/labels + confidence |

### 2.7 Navigation Endpoints (Internal App Routes)

| Route | Args | Destination |
|---|---|---|
| `auth` | - | AuthScreen |
| `register` | - | RegistrationScreen |
| `home` | - | HomeScreen |
| `global-search` | - | GlobalSearchScreen |
| `ai-chat` | - | AiChatScreen |
| `camera-ar` | - | CameraArScreen |
| `arviewer?targetId={targetId}` | optional `targetId` | ArViewerScreen |
| `in-app-ar/{itemId}` | required `itemId` | InAppArScreen |
| `interaction-history` | - | InteractionHistoryScreen |
| `world-landmarks` | - | WorldLandmarksCatalogScreen |
| `nearby-map?selectedPlaceId={selectedPlaceId}` | optional `selectedPlaceId` | NearbyMapScreen |
| `app-settings` | - | AppSettingsScreen |
| `account-settings` | - | AccountSettingsScreen |
| `personal-information` | - | PersonalInformationScreen |
| `security` | - | SecurityScreen |
| `saved` | - | SavedScreen |
| `scanner` | - | ScannerScreen |
| `device-readiness` | - | DeviceReadinessScreen |
| `story/{targetId}` | required `targetId` | StoryDetailScreen |

---

## 3. Detailed Description of Functionality

### Brief Summary
Feature modules map to concrete user workflows. Recognition and persistence are centralized in domain/data layers, while UI logic remains screen-focused and testable through ViewModels.

### 3.1 Screen-Level Functional Matrix

| Screen / Module | Purpose & Business Logic | Main Files | Input / Output | Error Handling | External Integrations |
|---|---|---|---|---|---|
| Auth | Local sign-in and session restore | `AuthScreen.kt` | Input: email+password; Output: authenticated navigation | Validation errors, auth failure messages | DataStore-backed `UserPreferencesRepository` |
| Registration | Local account creation + verification code flow | `RegistrationScreen.kt` | Input: profile+credentials; Output: verified account session | Password/email/date checks, code validation | DatePickerDialog, DataStore auth logic |
| Home | Main hub for all feature entries | `HomeScreen.kt`, `HomeChrome.kt` | Input: preference/content state; Output: route callbacks | Handles empty lists/fallback UI | Maps teaser, local target list |
| Camera AR | Unified QR/AR/Object camera workflow | `CameraArExperienceScreen.kt` | Input: CameraX frames, mode actions; Output: story/ar/history actions | Camera permission denial, analyzer errors, unstable detections | CameraX, ML Kit, ArLaunchService, WebView |
| Scanner | Dedicated scanner route with manual input | `ScannerEntrypoint.kt` | Input: QR frame/manual text; Output: resolved target actions | Duplicate scan throttle, invalid payload messages | CameraX, ML Kit barcode, recognition use cases |
| AR Viewer | ARCore experience and overlay actions | `ArViewerScreen.kt`, `ArViewerViewModel.kt` | Input: target ID, AR session events; Output: navigation/effects | AR unsupported/install checks, tracking degraded states | ARCore, Custom Tabs, geo intents, audio |
| In-App AR | Experimental in-app placement | `InAppArScreen.kt`, `InAppArMvpContract.kt` | Input: item ID, plane/tracking events; Output: placement actions/history | Fallback placement and readiness diagnostics | ARCore session services |
| Story Detail | Render target narrative + optional AI enrichment | `StoryDetailScreen.kt` | Input: targetId; Output: story actions, AI Q&A | Not-found/offline messaging, blocked AI requests | LocalUriHandler, domain AI use case |
| Device Readiness | Runtime capability diagnostics | `DeviceReadinessScreen.kt` | Input: readiness check results; Output: readiness status + toggle debug | Missing key/network/permission checks clearly surfaced | ARCore availability, connectivity checks |
| Global Search | Unified target/feature search | `GlobalSearchScreen.kt` | Input: query; Output: matched routes | Empty/no-result states | Content repository |
| AI Chat | General assistant with local intent logic and target-scoped fallback | `ChatScreens.kt`, `chat/ChatAssistant.kt` | Input: chat prompt; Output: persisted chat messages + assistant responses | Local replies, target-scoped AI fallback messaging, source tagging | No direct provider key or LLM HTTP call in the Android client |
| Account Settings | Account hub and logout | `AccountScreens.kt` | Input: profile state; Output: navigation/logout | Missing profile placeholders | UserPreferencesRepository |
| Personal Information | Profile updates | `AccountScreens.kt` | Input: name/email/date; Output: saved profile | Input validation and conflict checks | DataStore account profile update |
| Security | Password change | `AccountScreens.kt` | Input: current/new password; Output: change result | Password policy + mismatch handling | PBKDF2 hashing path in data layer |
| Saved | Saved interactions list | `HistorySavedSettingsScreens.kt` | Input: saved item flow; Output: unsave action | Empty state | DataStore saved history |
| Interaction History | Combined scan timeline | `HistorySavedSettingsScreens.kt` | Input: scan flow + saved flow; Output: delete/save actions | Unknown timestamp fallback, empty state | ScanHistoryService + UserPreferencesRepository |
| App Settings | App-wide toggles | `HistorySavedSettingsScreens.kt` | Input: toggle events; Output: persisted preferences | State persistence consistency | DataStore preferences |
| Nearby Map | Interactive map + radius filter | `PlacesNearbyScreens.kt`, `NearbyMapViews.kt` | Input: optional selected place; Output: marker selection | API key absent fallback, location missing hints | Maps Compose, location manager |
| World Landmarks Catalog | Static curated landmark catalog UI | `WorldLandmarksCatalog.kt` | Input: static dataset; Output: visual list | Pure display mode | Local resources |
| Discover module | Placeholder module | `DiscoverEntrypoint.kt` | N/A | N/A | No runtime integrations |

### 3.2 Module-Level Technical Behavior

| Module | Functional Responsibility | Primary Inputs | Primary Outputs | Integration Points |
|---|---|---|---|---|
| `:app` | App shell and route orchestration | route events | composable destinations | feature modules, core navigation |
| `:feature:home` | Most user flows (auth/home/camera/search/map/account/chat/settings) | user actions + camera stream | UI state + route actions + persistence actions | CameraX, ML Kit, DataStore, Scene Viewer |
| `:feature:scanner` | Focused scanner feature | camera/manual QR payload | target resolve actions | domain recognition, scan history bridge |
| `:feature:arviewer` | AR runtime and overlays | target/item IDs, AR events | placement actions/effects/history | ARCore, data/location/story |
| `:feature:story` | Story rendering + AI enrichment UI | targetId | structured narrative UI | content repository, story domain |
| `:feature:settings` | Capability and readiness checks | device state | readiness report UI | ARCore readiness checker |
| `:domain:recognition` | Deterministic target resolution algorithms | QR/labels/geospatial signals | resolution result + confidence | content repository |
| `:domain:story` | Story retrieval and enrichment policies | target/scene IDs | story data + AI outputs | content repository + AI provider |
| `:data:content` | Repository, Room, DataStore, scanner/AR services | query/update operations | domain model objects and persisted state | Room, DataStore |
| `:data:assets` | Media cache/download worker | media metadata | cache states/files | HTTP CDN, WorkManager |
| `:data:location` | Viewpoint and candidate support | location sensor data | viewpoint models/candidates | Android location APIs |
| `:core:ar` | AR abstractions and concrete ARCore services | AR session signals | engine state/events | ARCore SDK |

---

## 4. Key Algorithms and Business Logic

### Brief Summary
The codebase emphasizes deterministic decision-making, confidence thresholds, explicit fallbacks, and bounded persistence behavior for robust user experience.

### 4.1 Algorithm: Visual Candidate Recognition (Pseudocode)

```text
function recognizeTargetFromCamera(labels):
  if labels is empty:
    return Unresolved("No visual labels")

  candidate = visionRecognitionProvider.recognize(labels)
  if candidate is null:
    return Unresolved("No candidate matched")

  if candidate.confidence >= strongThreshold:
    return Suggestion(candidate, "High-confidence visual match")
  else if candidate.confidence >= softThreshold:
    return Suggestion(candidate, "Moderate confidence")
  else:
    return Unresolved("Confidence too low")
```

### 4.2 Algorithm: Geospatial Candidate Scoring (Pseudocode)

```text
function resolveGeospatialCandidate(viewpoint):
  rules = repository.getRecognitionRulesByType(GeospatialSite)
  if rules empty: return Unavailable

  candidates = []
  for each rule in rules:
    if distance(viewpoint, rule.siteCenter) > rule.radius: continue
    headingDelta = computeHeadingDelta(viewpoint.heading, rule.headingCenter)
    conf = weighted(distanceScore, headingScore)
    conf = applyCapsWhenHeadingMissingOrOutsideTolerance(conf)
    candidates.add(rule, conf)

  if candidates empty: return Weak("No radius match")
  best = max(candidates.confidence)
  if best.confidence >= strongThreshold: return Resolved(best)
  return Weak("Manual pick recommended")
```

### 4.3 Algorithm: AR Launch Decision (Pseudocode)

```text
function launchAr(item):
  availability = getArAvailability(item)
  if !availability.canAttemptLaunch:
    return failure(reason)

  launchUrl =
    if item.androidSceneViewerUrl exists -> use it
    else if item.arModelUrl is public https -> build Scene Viewer URL
    else -> failure("missing/invalid URL")

  result = start ACTION_VIEW intent(launchUrl)
  if result failed:
    attempt intent:// fallback URL
  return success/failure with explicit reason
```

### 4.4 Complex Logic Areas

- **Auth and account scoping:** Per-email keyed DataStore entries (profile, password hash/salt/iterations, history, saved, chat).
- **Registration protection:** Attempt window + temporary block logic (`MAX_REGISTER_ATTEMPTS`, block TTL).
- **AI enrichment safety:** Requests are blocked for prompts attempting recognition override/unlock behavior.
- **History deduplication:** Recent duplicate scans suppressed by window (`DEDUPLICATION_WINDOW_MS`).
- **Asset caching security:** Path traversal-safe cache key canonicalization + checksum verification.

### 4.5 Performance Optimizations

- Camera analysis throttling and mode-aware pipeline control.
- Confidence/stability gating to reduce UI flicker from noisy frame predictions.
- Incremental HTTP download resume support when server provides HTTP 206.
- Local-first data access (Room + DataStore) to reduce network dependency.
- Bounded list sizes for persistent history/chat collections.

---

## 5. Database

### Brief Summary
Persistence uses a hybrid model:

- **Room** for authored relational content.
- **DataStore** for user/session/history state.
- **File cache** for downloaded media assets.

### 5.1 Room Database Schema

- **DB name:** `heritage_content.db`
- **Version:** `4`
- **Entities (tables):**
  - `targets`
  - `scenes`
  - `body_blocks`
  - `recognition_rules`
  - `media_assets`
  - `external_references`
  - `app_actions`
  - `reenactment_configs`

### 5.2 Relationships (Logical)

- `targets` -> `scenes` (via `targetId`)
- `scenes` -> `body_blocks` (via `sceneId`)
- `targets` -> `recognition_rules` (via `targetId`)
- `scenes` -> `reenactment_configs` (via `reenactmentConfigId`)
- `scenes` references actions/media; targets reference external links/media via packed IDs

### 5.3 Indexes

- Primary keys are defined for all tables.
- No additional explicit secondary indexes are exported in schema JSON snapshot (v4).

### 5.4 Migrations and Seed Data

| Migration | Behavior |
|---|---|
| `1 -> 2` | Adds quiz columns in `body_blocks`, `qrCodeValue`, and reenactment safety/audio columns |
| `2 -> 3` | No-op migration |
| `3 -> 4` | No-op migration |

- Seed bootstrap occurs in repository initialization (`ensureSeeded()` from `RoomContentRepository`) when table count is zero.

### 5.5 DataStore Schemas

| Store | Key Scope | Content |
|---|---|---|
| `heritage_preferences` | Global + per-account dynamic keys | Language, theme, notifications, analytics, account snapshot, password hash/salt/iterations, per-account interaction/saved/chat data |
| `scan_history_store` | Per-account key suffix | Serialized JSON `ScanHistoryItem` timeline |

### 5.6 Important SQL Queries

Key DAO operations:

- `SELECT * FROM targets ORDER BY displayName`
- `SELECT * FROM targets WHERE id = :targetId LIMIT 1`
- `SELECT * FROM scenes WHERE id = :sceneId LIMIT 1`
- `SELECT * FROM body_blocks WHERE sceneId = :sceneId ORDER BY sortOrder`
- `SELECT * FROM recognition_rules WHERE targetId = :targetId`
- `SELECT * FROM recognition_rules WHERE type = :type`
- `SELECT * FROM media_assets WHERE downloadPolicy IN (:policies)`
- `SELECT COUNT(*) FROM targets`

---

## 6. Infrastructure and Deployment

### Brief Summary
The repository is a mobile client project with Gradle-based build and GitHub Actions CI. There is no server/container deployment in this codebase.

### 6.1 Configuration

- `local.properties.example` defines local setup pattern and secrets placeholders.
- API keys resolved in priority order:
  1. Gradle property (`-P...`)
  2. `secrets.properties`
  3. `local.properties`
  4. environment variable
- Runtime manifest placeholders:
  - `ARCORE_API_KEY`
  - `MAPS_API_KEY`
- AI provider credentials are intentionally excluded from Android client build fields.

### 6.2 Build and Scripts

| Artifact | Purpose |
|---|---|
| `gradlew` / `gradlew.bat` | Standard Gradle wrapper build entrypoints |
| `scripts/generate_imgdb.sh` | Builds ARCore image database (`.imgdb`) via `arcoreimg` |
| Version catalog (`libs.versions.toml`) | Central dependency/version governance |

### 6.3 CI/CD

CI workflow file: `.github/workflows/android-ci.yml`

- **Job 1:** Unit tests + `:app:assembleDebug` on Ubuntu.
- **Job 2 (PR only):** `:feature:arviewer:connectedDebugAndroidTest` on macOS (non-blocking).

### 6.4 Deployment Status

- Docker/Kubernetes/Fastlane/Play-publish automation: **not present**.
- Delivery model: Android debug/release artifacts generated via Gradle.

---

## 7. Testing

### Brief Summary
Testing emphasizes unit coverage for domain/data and smoke-level UI instrumentation. Macrobenchmark infrastructure exists but lacks implemented benchmark scenarios.

### 7.1 Test Types

| Type | Current Status | Evidence |
|---|---|---|
| Unit tests | Implemented | `data/content`, `data/assets`, `domain/recognition`, `domain/story`, `feature/home`, `feature/settings`, `feature/arviewer`, `core/ar`, `app` |
| Integration/UI (androidTest) | Partial | navigation smoke + overlay compose tests |
| Macrobenchmark | Scaffold | benchmark module present without substantive benchmark classes |

### 7.2 Coverage Snapshot (Repository-Level)

- Unit test methods annotated with `@Test`: **48** (current repository state).
- Android instrumentation test methods: **3**.
- Strongest logical coverage: recognition use cases, auth rules, repository behaviors.
- Weaker coverage areas:
  - end-to-end AR runtime behavior on physical device matrix,
  - performance benchmark scenarios,
  - full workflow regression instrumentation.

### 7.3 Mock/Fake Data Strategy

- Seed fixtures via `SeedData`.
- Fake AI provider (`FakeAiEnrichmentProvider`) and in-memory cache for deterministic testing.
- Test utility module (`core/testing`) with coroutine dispatcher rule.

---

## 8. Security

### Brief Summary
The project contains solid baseline mobile security practices, especially transport hardening and password hashing, with remaining opportunities in route access enforcement and secret handling policy hardening for debug paths.

### 8.1 Authentication and Authorization

- Local account authentication in DataStore.
- Password hashing: `PBKDF2WithHmacSHA256`, random salt, iteration count.
- Verification code flow for registration activation.
- Account-scoped preference keys prevent cross-account local data leakage.

### 8.2 Vulnerability Protection

| Control | Status |
|---|---|
| `usesCleartextTraffic=false` | Implemented |
| `allowBackup=false` | Implemented |
| Release minification/proguard | Implemented |
| Cache path traversal prevention (`canonicalFile` check) | Implemented |
| Checksum validation for prefetch assets | Implemented |

### 8.3 Input/Data Validation

- Email regex normalization and validation.
- Strong password policy (upper/lower/digit/special, min length).
- Name and birth date validation with multiple date parsing formats.
- Registration attempt throttling and temporary blocking.

### 8.4 Security Risks / Gaps

- `RouteAccessPolicy.canAccess()` currently always returns `true` (no real route gating).
- Production AI should remain behind the target-scoped provider/backend boundary so provider credentials and privileged actions are not exposed to the client.
- No server-side auth model because app is local-first and backend-less.

---

## 9. User Interface

### Brief Summary
The UI is built with Compose and structured as navigable feature flows. The implementation includes responsive layout patterns and explicit accessibility semantics on major interactive components.

### 9.1 Core User Flows

1. **Auth flow:** Auth -> Register (optional verification) -> Home.
2. **Camera flow:** Home -> Camera AR -> (QR/Object/AR mode) -> Story/AR/History.
3. **AR flow:** Camera/Home -> AR viewer or in-app AR -> overlays/actions.
4. **Content flow:** Home/Search -> Story detail -> references/map/AI enrich.
5. **History flow:** Interaction history/saved -> revisit and curate items.
6. **Settings flow:** Account + app settings + security + readiness checks.

### 9.2 Responsive Design Practices

- Extensive use of Compose adaptive primitives (`fillMaxWidth`, `widthIn`, `LazyColumn`, `LazyRow`, weighted layouts).
- Separate section components for home discover/map/catalog cards.
- State-driven composables and route argument handling for reusable screens.

### 9.3 Accessibility

- `contentDescription` coverage across actions/icons.
- `semantics` roles and labels on buttons/cards.
- Live region usage for status updates in camera workflows.
- `testTag` usage for automation hooks in camera mode controls.
- RTL support enabled at manifest level.

---

## 10. Results and Metrics

### Brief Summary
Architectural and functional requirements for a deterministic AR heritage MVP are largely achieved. Quantitative production telemetry is not yet included in the repository.

### 10.1 Technical Outcome Assessment

| Requirement | Status | Notes |
|---|---|---|
| Modular architecture | Achieved | 22 Gradle modules; clear layered separation |
| Deterministic recognition | Achieved | Rule-based use cases + thresholds + fallbacks |
| Production AR path | Achieved | Scene Viewer launch path implemented |
| Experimental in-app AR | Achieved (experimental) | Separate route and service stack |
| Local-first persistence | Achieved | Room + DataStore + file cache |
| CI automation | Achieved (baseline) | Unit + assemble + optional instrumentation smoke |
| Perf benchmarking | Partial | Benchmark module exists but scenarios missing |

### 10.2 Performance Metrics

- Code-level optimization primitives are present (throttling, confidence gating, caching).
- Repository does not provide benchmark output artifacts (FPS/P95 latency/etc.) in committed results.
- Thesis should classify quantitative perf as **future measured validation** unless new benchmark runs are attached.

### 10.3 Usage / Request Metrics

- DAU/MAU, crash-free rates, server request metrics are **not available** in this repository.
- Reason: No backend analytics dataset included; app is largely local and mobile-client centric.

### 10.4 Comparison with Intended Scope

- Project successfully meets core educational/technical MVP scope:
  - deterministic authored recognition,
  - AR storytelling integration,
  - local profile/history persistence,
  - modular architecture.
- Remaining maturity tasks:
  - stronger automated AR instrumentation on real devices,
  - benchmark scenario implementation,
  - expanded access-control policy layer,
  - production telemetry integration strategy.

---

## Conclusion

`History in AReality` demonstrates a strong thesis-grade implementation of a modular Android AR application with deterministic recognition logic, local-first storage, and clear architectural separation. The codebase is advanced enough for academic defense as a complete technical system, while still leaving realistic future work areas (benchmarking depth, route policy hardening, extended observability) suitable for discussion in the final thesis chapter.

---

## Appendix A. Evidence Reference Index (Repository Paths)

| Area | Key Files |
|---|---|
| Module graph / build | `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties` |
| App navigation | `app/src/main/java/com/heritage/app/navigation/AppNavGraph.kt`, `core/navigation/.../HeritageRoutes.kt` |
| Security/auth | `data/content/src/main/java/com/heritage/data/content/UserPreferencesStore.kt`, `app/src/main/AndroidManifest.xml` |
| Room schema/queries | `data/content/src/main/java/com/heritage/data/content/db/ContentDatabase.kt`, `ContentDao.kt`, `data/content/schemas/.../4.json` |
| AR runtime | `core/ar/src/main/java/com/heritage/core/ar/ArEngine.kt`, `ArCoreEngine.kt`, `feature/arviewer/...` |
| Scanner/camera logic | `feature/home/.../CameraArExperienceScreen.kt`, `feature/scanner/.../ScannerEntrypoint.kt` |
| Assets/offline | `data/assets/src/main/java/com/heritage/data/assets/AssetDownloadRepository.kt`, `sync/.../SyncEntrypoint.kt` |
| Story/AI | `domain/story/src/main/java/com/heritage/domain/story/ai/AiEnrichment.kt`, `feature/story/.../StoryDetailScreen.kt` |
| CI pipeline | `.github/workflows/android-ci.yml` |

## Appendix B. Word Export Guidance

- Keep heading hierarchy (`##`, `###`) for automatic Word table-of-contents generation.
- Mermaid blocks can be:
  1) inserted as code listings, or  
  2) rendered externally and added as UML figures.
- If required by academic formatting, convert markdown tables to Word table objects after paste.
# History in AReality — Полный технический отчёт (для дипломной работы)

## Краткое резюме

`History in AReality` — модульное Android-приложение для детерминированного взаимодействия с историческим контентом через QR-сканирование, AR-сценарии, карту ближайших мест и режим распознавания объектов. Проект реализован как **модульный монолит** с чётким разделением на слои `feature / domain / data / core`, локальным хранением данных (Room + DataStore), и production-приоритетом внешнего AR через Google Scene Viewer.

---

## 1. Общая информация о проекте

### Краткое резюме
Проект ориентирован на объяснимые, воспроизводимые сценарии работы (deterministic pipelines), а не на «чёрный ящик» общего компьютерного зрения.

### 1.1 Название приложения и назначение
- **Название:** `History in AReality`
- **Назначение:** дать пользователю удобный способ изучать исторические места/объекты с помощью:
  - QR-сканирования и распознавания авторских целей,
  - AR-просмотра моделей,
  - контекстного контента (story/detail),
  - карты ближайших точек,
  - локальной истории взаимодействий.

### 1.2 Цели и задачи разработки
- Обеспечить надёжное и контролируемое распознавание целей.
- Стабилизировать AR-флоу: production-путь через внешний AR Viewer, in-app AR — как экспериментальный.
- Сохранять действия пользователя локально и прозрачно.
- Сформировать расширяемую архитектуру с независимыми модулями.
- Поддержать тестируемость и CI-проверки.

### 1.3 Технологический стек

**Frontend (mobile UI):**
- Kotlin
- Jetpack Compose (Material 3, Navigation Compose)
- CameraX
- ML Kit (Barcode, Object Detection, Image Labeling)
- ARCore
- Google Maps Compose

**Domain/Data:**
- Room (контентная БД)
- DataStore Preferences (история/настройки/аккаунтные данные)
- WorkManager (фоновые задачи)
- Hilt DI

**Инструменты и сборка:**
- Gradle (Kotlin DSL)
- Android Gradle Plugin
- GitHub Actions CI

### 1.4 Структура проекта (дерево модулей и назначение)

- `:app` — оболочка приложения (Application, Activity, NavHost, манифест).
- `:core:common` — общие утилиты/диспетчеры.
- `:core:model` — общие модели данных.
- `:core:designsystem` — тема и UI-компоненты.
- `:core:ar` — AR-абстракция и ARCore-движок.
- `:core:media` — аудио-абстракции.
- `:core:navigation` — маршруты и route-helpers.
- `:core:testing` — общие test utilities.
- `:core:ui` — общие UI-вспомогательные элементы.
- `:data:content` — репозиторий контента, Room, DataStore, scanner-history bridge.
- `:data:assets` — скачивание/кэш ассетов.
- `:data:location` — локационные провайдеры.
- `:domain:recognition` — use-case распознавания/резолва таргетов.
- `:domain:story` — use-case сцен/историй и AI-enrichment policy.
- `:feature:home` — основной набор экранов (auth/home/camera/history/map/settings/chat).
- `:feature:scanner` — scanner-поток и recognition wiring.
- `:feature:arviewer` — AR viewer + in-app AR.
- `:feature:story` — экран story detail.
- `:feature:settings` — экран readiness/capabilities.
- `:feature:discover` — минимальный placeholder.
- `:sync` — orchestration фоновой синхронизации/prefetch.
- `:benchmark` — макробенчмарк-модуль (заготовка).

### 1.5 Версии ключевых зависимостей

- AGP: `9.2.1`
- Kotlin: `2.3.20`
- Gradle: `9.4.1`
- Compose BOM: `2026.04.01`
- Navigation Compose: `2.9.7`
- Hilt: `2.59.2`
- Room: `2.8.4`
- WorkManager: `2.11.2`
- ARCore: `1.53.0`
- CameraX: `1.4.1`
- ML Kit Barcode: `17.3.0`
- ML Kit Object Detection: `17.0.2`
- ML Kit Image Labeling: `17.0.9`
- Media3: `1.10.0`
- Maps Compose: `8.3.0`

---

## 2. Архитектура приложения

### Краткое резюме
Архитектура — модульный монолит, где UI-потоки управляются фичами, бизнес-правила — в domain, источники данных и персистентность — в data, а повторно используемые контракты — в core.

### 2.1 Общая архитектурная модель
- Тип: **Modular Monolith**
- Внутренний стиль: **Clean Architecture-like layering**
- Навигация: один `NavHost` в `AppNavGraph`.
- DI: Hilt.

### 2.2 Component diagram (Mermaid)

```mermaid
graph TD
  App[:app] --> Home[:feature:home]
  App --> Scanner[:feature:scanner]
  App --> ArViewer[:feature:arviewer]
  App --> Story[:feature:story]
  App --> Settings[:feature:settings]

  Home --> DomainRec[:domain:recognition]
  Home --> DataContent[:data:content]
  Home --> CoreAR[:core:ar]

  Scanner --> DomainRec
  Scanner --> DataContent
  ArViewer --> CoreAR
  ArViewer --> DataContent

  DomainRec --> DataContent
  DomainStory[:domain:story] --> DataContent

  DataContent --> Room[(Room DB)]
  DataContent --> DS[(DataStore)]
  DataContent --> WorkMgr[WorkManager]
```

### 2.3 Sequence diagram ключевого сценария (Object mode)

```mermaid
sequenceDiagram
  participant U as User
  participant UI as CameraArScreen
  participant AN as HomeCameraAnalyzer
  participant ML as ML Kit
  participant VM as CameraArViewModel
  participant HB as ScannerResultHistoryBridge
  participant HS as LocalScanHistoryService

  U->>UI: Переключает режим на Object
  UI->>AN: Старт анализа CameraX кадров
  AN->>ML: Обработка кадра (throttled)
  ML-->>AN: Объекты/лейблы/уверенность
  AN->>VM: onObjectDetectionsDetected(...)
  VM-->>UI: Новое состояние панели
  U->>UI: Save
  UI->>VM: saveDetectedObject()
  VM->>HB: handleScannerResult(Object)
  HB->>HS: addScanHistoryItem()
```

### 2.4 ER diagram базы данных (Room)

```mermaid
erDiagram
  TARGETS ||--o{ SCENES : has
  TARGETS ||--o{ RECOGNITION_RULES : matched_by
  SCENES ||--o{ BODY_BLOCKS : contains
  SCENES ||--o{ APP_ACTIONS : triggers
  SCENES }o--|| REENACTMENT_CONFIGS : uses
  TARGETS }o--o{ EXTERNAL_REFERENCES : cites
  TARGETS }o--o{ MEDIA_ASSETS : references
```

### 2.5 API endpoints / внешние интерфейсы

В проекте **нет собственного backend REST API**. Используются внешние сервисы и on-device SDK:

- Target-scoped AI provider interface / future backend proxy
- Google Scene Viewer (Intent ACTION_VIEW)
- Google Maps SDK / external map intents
- ML Kit on-device APIs
- ARCore session APIs

---

## 3. Детальное описание функциональности (по экранам/модулям)

### Краткое резюме
Функциональность распределена по feature-модулям, а критическая логика распознавания и сохранения результата централизована в domain/data слое.

### 3.1 Auth / Registration
- **Назначение:** локальная регистрация/вход.
- **Логика:** валидация email/пароля/профиля, сохранение состояния аккаунта.
- **Вход:** user credentials, профильные поля.
- **Выход:** авторизованная сессия, переход на `home`.
- **Ошибки:** слабый пароль, некорректный email, превышение лимита попыток.
- **Интеграции:** DataStore (`UserPreferencesStore`), PBKDF2 hashing.

### 3.2 Home screen
- **Назначение:** центральная навигационная панель приложения.
- **Логика:** маршрутизация в Camera/Map/History/Search/Settings/Account.
- **Интеграции:** Compose Navigation.

### 3.3 Camera AR screen (QR + AR + Object)
- **Назначение:** основной интерактивный экран камеры.
- **Логика:**
  - QR mode: распознавание QR и резолв таргета.
  - AR mode: каталог AR-моделей, inline preview, external AR launch.
  - Object mode: detection + labeling fallback + save в history.
- **Вход:** кадры CameraX, пользовательские действия.
- **Выход:** scanner result state + навигационные события + история.
- **Ошибки:** `Unsupported`, `AnalyzerError`, `No object`, `AR unavailable`.
- **Интеграции:** CameraX, ML Kit, ArLaunchService, ScanHistoryService.

### 3.4 AR Viewer / In-App AR
- **Назначение:** отображение AR-сценариев по выбранному объекту.
- **Логика:**
  - production: внешний Scene Viewer.
  - experimental: in-app AR с readiness/diagnostics/fallback placement.
- **Вход:** `targetId`/`itemId`, AR session status.
- **Выход:** размещение модели, сохранение AR interaction history.
- **Ошибки:** tracking limited, no plane, model_not_loaded, session_not_ready.
- **Интеграции:** ARCore (`ArCoreEngine`), `ArSessionService`, `ArPlacementService`.

### 3.5 Story detail
- **Назначение:** отрисовка сюжетного/исторического контента для target.
- **Логика:** получение scene/body/actions/media.
- **Интеграции:** domain story use-cases + content repository.

### 3.6 Nearby map
- **Назначение:** показ ближайших landmark-кандидатов на карте.
- **Интеграции:** Maps Compose, location provider.

### 3.7 Interaction history / Saved / Settings / Account
- **Назначение:** пользовательские настройки, безопасность, история, сохранённые элементы.
- **Логика:** агрегация истории из DataStore-источников + фильтрация/отображение.
- **Интеграции:** `LocalScanHistoryService`, `UserPreferencesStore`.

---

## 4. Ключевые алгоритмы и бизнес-логика

### Краткое резюме
Алгоритмы проекта оптимизированы под устойчивость real-time UX: confidence thresholds, временная стабилизация результатов и fallback-стратегии.

### 4.1 Алгоритм выбора кандидата в Object mode (псевдокод)

```text
1) Получить кадр (с ограничением частоты анализа).
2) Запустить Object Detection.
3) Если есть уверенные labels -> выбрать лучший кандидат.
4) Если labels неуверенные/пустые -> запустить Image Labeling fallback.
5) Нормализовать labels, вычислить confidence.
6) Применить стабилизацию:
   - streak повторов метки >= N
   - длительность видимости >= T миллисекунд
7) Выдать состояние:
   - ObjectClassified
   - ObjectFoundUnclassified
   - AnalyzerError (только при техническом сбое)
8) По кнопке Save сохранить ScannerResult.Object.
```

### 4.2 Алгоритм внешнего AR-launch (псевдокод)

```text
1) Проверить arModelUrl (public HTTPS).
2) Определить AR availability и условия запуска.
3) Собрать Scene Viewer intent.
4) Выполнить launch.
5) Зафиксировать результат (success/failure reason).
6) Сохранить событие в историю взаимодействий.
```

### 4.3 Производительность
- Throttling анализа кадров (CameraX/ML Kit).
- Throttling обновлений tracking diagnostics (ARCore -> Compose).
- Стабилизация UI-результатов (streak + min-duration).
- Local-first доступ к контенту и истории (минимизация I/O задержек сети).

---

## 5. База данных и хранение данных

### Краткое резюме
Используется гибридная модель хранения: Room для структурированного контента; DataStore для состояния пользователя и истории; файловый кэш для медиа.

### 5.1 Схема БД и сущности
`ContentDatabase` (`version = 4`) содержит таблицы:
- `targets`
- `scenes`
- `body_blocks`
- `recognition_rules`
- `media_assets`
- `external_references`
- `app_actions`
- `reenactment_configs`

### 5.2 Миграции и seed
- Реализованы миграции `1->2`, `2->3`, `3->4`.
- Seed-данные загружаются через `SeedData` и `ensureSeeded()`.

### 5.3 Хранение истории и настроек
- `scan_history_store`: JSON-массив `ScanHistoryItem`.
- `heritage_preferences`: аккаунт, interaction history, saved items, chat history.

### 5.4 Важные SQL/операции
- Выбор target по recognition rule.
- Получение scene + body/media/action связей.
- Обновление/чтение агрегированной истории взаимодействий.

---

## 6. Инфраструктура и деплой

### Краткое резюме
Проект ориентирован на Android CI-сборку и тестирование без серверной инфраструктуры.

- CI: `.github/workflows/android-ci.yml`
  - `testDebugUnitTest`
  - `:app:assembleDebug`
  - instrumentation smoke (PR, non-blocking)
- Build: Gradle Kotlin DSL + version catalog.
- Конфигурация ключей через Gradle properties / `local.properties` / env vars:
  - `ARCORE_API_KEY`
  - `MAPS_API_KEY`
  - AI provider credentials are not embedded in Android build fields.
- Docker/K8s отсутствуют (не требуется для mobile-only клиента).

---

## 7. Тестирование

### Краткое резюме
Покрытие сфокусировано на unit-уровне в критичных слоях и базовых instrumentation smoke-тестах.

### 7.1 Виды тестов
- Unit tests:
  - auth rules,
  - route policy,
  - recognition use-cases,
  - story AI safety/cache,
  - repo mapping.
- Android instrumentation:
  - navigation smoke,
  - compose overlay smoke.
- Macrobenchmark:
  - модуль есть, сценарии пока минимальны.

### 7.2 Покрытие
- Сильнее покрыты `domain` и часть `data`.
- Недостаточно глубокие end-to-end/device-matrix проверки AR/Object режимов.

### 7.3 Mock data
- Используются seed fixtures и тестовые doubles/fakes в unit-тестах.

---

## 8. Безопасность

### Краткое резюме
Базовые механизмы безопасности реализованы корректно, но есть зоны для усиления (например, route access policy сейчас permissive).

### 8.1 AuthN/AuthZ
- Локальная аутентификация.
- Хеширование паролей: PBKDF2-HMAC-SHA256 + salt.
- Валидация полей и контроль попыток регистрации/верификации.

### 8.2 Защита от уязвимостей
- `usesCleartextTraffic=false`.
- API keys не захардкожены в исходниках.
- WebView: блокировка `intent://`/`market://` схем.

### 8.3 Валидация данных
- Email/password/profile validation.
- Ограничение сохранения `Person` детекций в object mode (privacy guard).

---

## 9. Пользовательский интерфейс

### Краткое резюме
UI построен на Compose с акцентом на ясные сценарии, testability и доступность.

### 9.1 Базовые пользовательские сценарии
1. Вход/регистрация -> Home.
2. Переход в Camera:
   - QR scan -> target/story.
   - AR catalog -> external AR launch.
   - Object detection -> result panel -> save.
3. Просмотр истории взаимодействий.
4. Переход в map/search/story/settings/account.

### 9.2 Адаптивность
- Ограничение максимальной ширины контента.
- Использование `weight`, `LazyColumn/LazyRow`, системных паддингов.
- Поддержка разных размеров экранов и системных insets.

### 9.3 Доступность (Accessibility)
- `contentDescription`, `semantics`, `liveRegion`, `testTag`.
- `supportsRtl=true`.

---

## 10. Результаты и метрики

### Краткое резюме
Функциональные цели по архитектуре, локальному хранению, AR-стабилизации и object mode MVP в целом достигнуты; количественные продуктовые метрики в репозитории отсутствуют.

### 10.1 Производительность
- Реализованы точечные оптимизации в камере/AR (throttling, stabilization).
- Отдельный benchmark-модуль создан, но требует наполнения реальными сценариями.

### 10.2 Пользователи/запросы
- В репозитории нет production telemetry набора (DAU/MAU, P95 latency, request volume).
- Это должно быть оформлено в дипломе как ограничение текущей стадии.

### 10.3 Сопоставление с требованиями
- **Детерминированный pipeline распознавания:** выполнено.
- **Primary production AR через Scene Viewer:** выполнено.
- **In-app AR как experimental:** выполнено.
- **Object mode MVP:** выполнено (с fallback-механизмом).
- **Локальная история и настройки:** выполнено.
- **CI и тесты:** частично выполнено (нужен рост e2e/perf-покрытия).

---

## Заключение

`History in AReality` демонстрирует зрелую модульную мобильную архитектуру с сильным фокусом на объяснимость поведения, локальную устойчивость и поэтапную эволюцию сложных AR/ML-функций. В контексте дипломного проекта система уже содержит полноценную основу production-ready мобильного продукта и при этом сохраняет исследовательскую составляющую (экспериментальный in-app AR, донастройка object mode, расширение метрик и benchmark-профилирования).

---

## Appendix A. Current Application Evidence Pack (Academic Draft Support)

### Executive Summary

This evidence pack is prepared to support thesis writing with **verifiable artifacts only**.  
It separates:

1. **Evidence already available in the repository** (code/config/documentation paths), and  
2. **Evidence that must be attached externally** (screenshots, recorded demo, signed build notes).

No claim in this section requires invented measurements or undocumented behavior.

### A.1 Repository and Code Appendix Location

- **Project workspace path:** `/Users/ilepeha/History in reality`
- **Build system root files:**
  - `/Users/ilepeha/History in reality/settings.gradle.kts`
  - `/Users/ilepeha/History in reality/build.gradle.kts`
  - `/Users/ilepeha/History in reality/gradle/libs.versions.toml`
  - `/Users/ilepeha/History in reality/gradle/wrapper/gradle-wrapper.properties`
- **Main technical documents:**
  - `/Users/ilepeha/History in reality/README.md`
  - `/Users/ilepeha/History in reality/PROJECT_CONCEPT.md`
  - `/Users/ilepeha/History in reality/THESIS_REPORT.md`

> If you have a remote Git host (GitHub/GitLab), add the repository URL and commit hash/tag used for thesis submission in this exact subsection.

### A.2 Evidence-Based Core Module Inventory

The following modules are present in the build graph and can be cited as architectural evidence:

- `:app` — Android application shell, navigation host, manifest.
- `:core:common`, `:core:model`, `:core:designsystem`, `:core:ar`, `:core:media`, `:core:navigation`, `:core:testing`, `:core:ui`.
- `:data:content`, `:data:assets`, `:data:location`.
- `:domain:recognition`, `:domain:story`.
- `:feature:home`, `:feature:scanner`, `:feature:arviewer`, `:feature:story`, `:feature:settings`, `:feature:discover`.
- `:sync`, `:benchmark`.

Primary source files:
- `/Users/ilepeha/History in reality/settings.gradle.kts`
- `/Users/ilepeha/History in reality/app/build.gradle.kts`

### A.3 Architecture Diagram Evidence (Ready-to-Cite Sources)

Use these files to justify architecture diagrams in the thesis:

- **Navigation/component orchestration:**
  - `/Users/ilepeha/History in reality/app/src/main/java/com/heritage/app/navigation/AppNavGraph.kt`
  - `/Users/ilepeha/History in reality/core/navigation/src/main/java/com/heritage/core/navigation/HeritageRoutes.kt`
- **AR engine boundary and implementation:**
  - `/Users/ilepeha/History in reality/core/ar/src/main/java/com/heritage/core/ar/ArEngine.kt`
  - `/Users/ilepeha/History in reality/core/ar/src/main/java/com/heritage/core/ar/ArCoreEngine.kt`
  - `/Users/ilepeha/History in reality/core/ar/src/main/java/com/heritage/core/ar/InAppArServices.kt`
- **Feature workflow layers:**
  - `/Users/ilepeha/History in reality/feature/home/src/main/java/com/heritage/feature/home/CameraArExperienceScreen.kt`
  - `/Users/ilepeha/History in reality/feature/arviewer/src/main/java/com/heritage/feature/arviewer/InAppArScreen.kt`
  - `/Users/ilepeha/History in reality/feature/scanner/src/main/java/com/heritage/feature/scanner/ScannerEntrypoint.kt`

### A.4 Database and Persistence Evidence

Database-related claims should be supported with:

- **Room DB definition and entities:**
  - `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/db/ContentDatabase.kt`
  - `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/db/TargetEntity.kt`
  - `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/db/SceneEntity.kt`
  - `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/db/ContentDao.kt`
- **Schema export snapshots (migration evidence):**
  - `/Users/ilepeha/History in reality/data/content/schemas/com.heritage.data.content.db.ContentDatabase/1.json`
  - `/Users/ilepeha/History in reality/data/content/schemas/com.heritage.data.content.db.ContentDatabase/2.json`
  - `/Users/ilepeha/History in reality/data/content/schemas/com.heritage.data.content.db.ContentDatabase/3.json`
  - `/Users/ilepeha/History in reality/data/content/schemas/com.heritage.data.content.db.ContentDatabase/4.json`
- **DataStore evidence (history/preferences):**
  - `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/UserPreferencesStore.kt`
  - `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/scanner/LocalScanHistoryService.kt`
  - `/Users/ilepeha/History in reality/data/content/src/main/java/com/heritage/data/content/scanner/ScannerResultHistoryBridge.kt`

### A.5 Navigation Map Evidence

For navigation-map figures and flow discussion, use:

- Route constants and route builders:
  - `/Users/ilepeha/History in reality/core/navigation/src/main/java/com/heritage/core/navigation/HeritageRoutes.kt`
- Actual NavHost wiring:
  - `/Users/ilepeha/History in reality/app/src/main/java/com/heritage/app/navigation/AppNavGraph.kt`

Recommended thesis artifacts:
- Figure: “Global navigation graph (Auth → Home → Camera/AR/Story/History)”.
- Table: “Route pattern, argument list, destination screen”.

### A.6 Core Sample Code Excerpts Safe to Cite

The following snippets are suitable for short academic citations (method signatures/state models), because they represent core architecture decisions:

1. **Navigation composition and route registration**
   - `AppNavGraph.kt`
2. **AR abstraction and placement contracts**
   - `ArEngine.kt`, `InAppArServices.kt`
3. **Object detection state machine and camera analysis**
   - `CameraArExperienceScreen.kt`
4. **Persistence boundary for scan/object/AR history**
   - `ScannerResultHistoryBridge.kt`, `LocalScanHistoryService.kt`
5. **Room schema modeling for authored content**
   - `ContentDatabase.kt`, `TargetEntity.kt`, `SceneEntity.kt`
6. **Security-relevant validation/hashing path**
   - `UserPreferencesStore.kt`

Citation guidance:
- Keep each excerpt short (typically 10–40 lines).
- Prefer interfaces/contracts and critical logic branches.
- Add path + function/class name in caption or footnote.

### A.7 Build and Installation Evidence (What to Attach)

The repository already includes build scripts and CI workflow evidence:

- Local build toolchain:
  - `/Users/ilepeha/History in reality/gradlew`
  - `/Users/ilepeha/History in reality/gradlew.bat`
- CI pipeline:
  - `/Users/ilepeha/History in reality/.github/workflows/android-ci.yml`
- Benchmark module presence:
  - `/Users/ilepeha/History in reality/benchmark/build.gradle.kts`

For thesis defense, attach the following externally (manual evidence package):

1. **Build proof**
   - Screenshot of successful `assembleDebug` run.
   - Screenshot of successful selected test run.
2. **Install proof**
   - Device/emulator screenshot after app installation and launch.
3. **Runtime proof**
   - Screen capture for:
     - QR detection flow
     - AR external launch flow
     - Object mode detection and save flow
4. **Version proof**
   - Screenshot of current commit hash and branch (if Git remote exists).
   - Optional release tag used for thesis submission.

### A.8 Screenshots Pack Checklist (To Avoid Missing Academic Evidence)

Add these screenshots as numbered figures:

- `Figure S1` — Authentication screen.
- `Figure S2` — Home screen with entry points.
- `Figure S3` — Camera screen in QR mode.
- `Figure S4` — Camera screen in AR mode with catalog.
- `Figure S5` — External AR launch (Scene Viewer handoff).
- `Figure S6` — Object mode with classified result.
- `Figure S7` — Interaction history screen.
- `Figure S8` — Story detail screen.
- `Figure S9` — Nearby map screen.
- `Figure S10` — Account/Settings security section.

Optional:
- `Figure S11` — In-app AR experimental screen (if demonstrated).

### A.9 Diagram Pack Checklist

Include these diagrams in final thesis attachments:

1. Component Diagram (modules and dependencies).
2. Navigation Flow Diagram (screen-level).
3. Sequence Diagram:
   - QR scan → resolve target → open story/AR.
   - Object detection → classify → save history.
4. ER Diagram (Room entities + logical links).
5. Data Flow Diagram:
   - Camera input → analyzer → ViewModel → persistence.

### A.10 Academic Integrity Note

This evidence pack intentionally avoids fabricated telemetry (e.g., DAU/MAU, P95 production latency, real user volumes) because such metrics are not present as auditable artifacts in the current repository.

For publication-quality rigor:
- report only measured values with reproducible setup,
- label all future work as planned validation,
- keep code/path references for every technical claim.

### A.11 Ready-to-Use “Evidence Index” Template (Fill Before Submission)

Use this short template in your thesis appendix:

```text
EVID-01  Repository snapshot            -> <Git URL / local archive / commit hash>
EVID-02  Build success screenshot       -> <file name>
EVID-03  Test run screenshot            -> <file name>
EVID-04  Navigation diagram             -> <file name>
EVID-05  Component diagram              -> <file name>
EVID-06  Database ER diagram            -> <file name>
EVID-07  Camera QR flow demo            -> <video/file name>
EVID-08  AR external launch demo        -> <video/file name>
EVID-09  Object mode demo               -> <video/file name>
EVID-10  Security validation excerpt    -> <path + section>
```
