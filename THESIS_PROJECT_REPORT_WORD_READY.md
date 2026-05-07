# History in AReality: Complete Project Report

Prepared for thesis / graduation project documentation.  
Project analysed from repository: `/Users/ilepeha/History in reality`  
Analysis date: 7 May 2026  
Application package: `com.heritage.app`  
Current Android version name: `1.0.0-m1`

## Table of Contents

1. General project information  
2. Application architecture  
3. Detailed description of functionality  
4. Key algorithms and business logic  
5. Database  
6. Infrastructure and deployment  
7. Testing  
8. Security  
9. User interface  
10. Results and metrics  
11. Conclusions and future development

---

## 1. General Project Information

### Summary

`History in AReality` is an Android heritage application that combines a curated cultural catalogue, camera-based interaction, QR-driven content access, AR viewing, local historical storytelling, nearby map experiences, user accounts, saved history, and an AI-assisted chat/enrichment layer. The project is implemented as a modular Android Studio application in Kotlin, using modern Android architecture patterns and Jetpack Compose for the user interface.

The app is not designed as a generic computer-vision product that recognises any monument or building. Its recognition model is authored and deterministic where heritage content is concerned: QR codes, curated ARCore Augmented Image rules, manual target selection, authored plane-placement targets, and authored geospatial rules. Object mode exists as a user-facing MVP workflow for exploratory object suggestions, but it is academically bounded as a non-authoritative recognition feature.

### Application Name and Purpose

| Field | Description |
|---|---|
| Application name | History in AReality |
| Android package | `com.heritage.app` |
| Main purpose | To help users discover heritage objects, paintings, monuments, buildings, and cultural stories through camera, QR, AR, map, and narrative content. |
| Target platform | Android phones and tablets, minSdk 24, targetSdk 36 |
| Primary language of implementation | Kotlin |
| UI technology | Jetpack Compose and Material 3 |
| Data strategy | Local-first catalogue using Room, DataStore, encrypted local preference storage, and WorkManager-backed asset downloads |

### Development Goals and Objectives

The project goals are:

1. Provide a working Android application for cultural heritage exploration.
2. Support multiple entry points into content: home discovery, search, camera, QR scan, AR, nearby map, and saved/history screens.
3. Keep authored heritage recognition separate from experimental AI/object-recognition features.
4. Provide AR as an optional experience, with a usable non-AR story/detail fallback.
5. Store user-specific data locally so each account can see its own saved items, interaction history, and chat messages.
6. Support offline-friendly media and catalogue metadata through Room, asset cache policies, and WorkManager.
7. Keep the software modular enough for future extension: geospatial scenes, living-history characters, richer downloads, translations, and production AI providers.

### Technology Stack

| Layer | Technologies |
|---|---|
| Language | Kotlin 2.3.20 |
| Build system | Gradle Kotlin DSL, Android Gradle Plugin 9.2.1 |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | Single-activity app, modular monolith, MVVM, unidirectional data flow, Clean Architecture style boundaries |
| Dependency injection | Hilt 2.59.2, AndroidX Hilt 1.3.0 |
| Local database | Room 2.8.4 |
| Preferences | DataStore 1.2.1 and encrypted local storage |
| Background work | WorkManager 2.11.2 |
| Media playback | Media3 ExoPlayer 1.10.0 |
| AR | Official ARCore Android SDK 1.53.0 |
| Camera | CameraX 1.4.1 |
| QR and object/image analysis | ML Kit Barcode Scanning, Image Labelling, Object Detection |
| Maps | Google Maps Compose 8.3.0 |
| Image loading | Coil Compose 2.7.0 |
| Testing | JUnit 4, kotlinx-coroutines-test, AndroidX Compose test, AndroidX Navigation test, AndroidX Work test |
| CI | GitHub Actions workflow for unit tests and debug assembly |

### Versions of Key Dependencies

| Dependency | Version |
|---|---:|
| Android Gradle Plugin | 9.2.1 |
| Kotlin | 2.3.20 |
| KSP | 2.3.6 |
| Hilt | 2.59.2 |
| Compose BOM | 2026.04.01 |
| Activity Compose | 1.13.0 |
| Navigation Compose | 2.9.7 |
| Lifecycle | 2.10.0 |
| Room | 2.8.4 |
| DataStore | 1.2.1 |
| WorkManager | 2.11.2 |
| Media3 | 1.10.0 |
| ARCore | 1.53.0 |
| CameraX | 1.4.1 |
| ML Kit Barcode | 17.3.0 |
| ML Kit Image Labelling | 17.0.9 |
| ML Kit Object Detection | 17.0.2 |
| Maps Compose | 8.3.0 |
| Coil Compose | 2.7.0 |
| Security Crypto | 1.1.0-alpha06 |

### Project Structure

The project is a multi-module Android Studio workspace. The root Gradle project name is `HeritageStoriesAR`.

```text
History in reality/
|-- app/                         Main Android application module
|   |-- src/main/java/...         Application class, MainActivity, navigation graph
|   |-- src/main/res/             App icon, manifest resources, strings, theme
|   |-- src/main/assets/          Bundled AR model, audio, transcript assets
|   `-- src/androidTest/          App-level navigation smoke tests
|-- core/
|   |-- common/                   Shared coroutine dispatchers and utility boundaries
|   |-- model/                    Immutable domain models and repository interfaces
|   |-- designsystem/             Compose theme and reusable UI components
|   |-- ar/                       ARCore abstraction, renderer, OBJ parser, readiness checks
|   |-- media/                    Media3 audio guide player
|   |-- navigation/               Route constants and route builder functions
|   |-- testing/                  Test rules and common test infrastructure
|   `-- ui/                       Screenshot-test-ready Compose surfaces, currently not included in settings
|-- data/
|   |-- content/                  Room catalogue, seed data, preferences, history, scanner services
|   |-- assets/                   Asset cache, download repository, WorkManager worker
|   `-- location/                 Viewpoint and location/geospatial helper services
|-- domain/
|   |-- recognition/              Deterministic recognition and candidate resolution use cases
|   `-- story/                    Story loading, reenactment parsing, AI enrichment abstraction
|-- feature/
|   |-- home/                     Auth, home, camera tab, chat, account, maps, search, history
|   |-- scanner/                  QR scanner feature
|   |-- arviewer/                 AR viewer and in-app AR screens
|   |-- story/                    Story detail screen
|   |-- settings/                 Device readiness and settings-related screens
|   `-- discover/                 Discover entrypoint source exists but is not included in settings.gradle.kts
|-- sync/                         Sync and prefetch entrypoint
|-- benchmark/                    Benchmark module scaffold
|-- gradle/libs.versions.toml     Central dependency versions
|-- settings.gradle.kts           Module inclusion list
|-- README.md                     Project documentation
|-- THESIS_REPORT.md              Existing project report draft
`-- THESIS_PROJECT_REPORT_WORD_READY.md
```

The codebase currently contains approximately 117 Kotlin source files and 172 Kotlin, Gradle, XML, and Markdown project files, excluding build output folders.

---

## 2. Application Architecture

### Summary

The application uses a single-activity, multi-module architecture. The app module owns process-level wiring, the activity, Hilt application setup, and the Navigation Compose graph. Feature modules own screen-level UI and ViewModels. Domain modules contain use cases and business rules. Data modules implement repositories using Room, DataStore, WorkManager, location services, and file storage. Core modules define shared models, UI styles, AR abstractions, media playback, and navigation contracts.

This structure is a modular monolith: all modules are built into one Android application, but responsibilities are separated to reduce coupling and support future extension.

### Architectural Style

| Concern | Architectural decision |
|---|---|
| Application shell | Single-activity Android app |
| UI pattern | MVVM with ViewModel, StateFlow, immutable UI state |
| Data flow | Strict unidirectional data flow: events enter ViewModel/use cases, state returns to Compose |
| Business logic | Domain use cases in `domain:*` modules |
| Data access | Repository interfaces and Room/DataStore implementations |
| AR boundary | `ArEngine` interface shields UI/ViewModel from ARCore implementation details |
| Navigation | Central route constants in `core:navigation`, route wiring in `app:navigation` |
| Dependency injection | Hilt modules in app/data/feature modules |

### Component Diagram

```mermaid
flowchart TB
    User["User"]
    MainActivity["MainActivity"]
    NavGraph["AppNavGraph"]
    HomeFeature["feature:home"]
    ScannerFeature["feature:scanner"]
    ArFeature["feature:arviewer"]
    StoryFeature["feature:story"]
    SettingsFeature["feature:settings"]
    RecognitionDomain["domain:recognition"]
    StoryDomain["domain:story"]
    ContentData["data:content"]
    AssetData["data:assets"]
    LocationData["data:location"]
    CoreModel["core:model"]
    CoreAR["core:ar"]
    CoreMedia["core:media"]
    DesignSystem["core:designsystem"]
    RoomDb["Room heritage_content.db"]
    DataStore["DataStore and encrypted preferences"]
    WorkManager["WorkManager"]
    ARCore["ARCore SDK"]
    Media3["Media3 ExoPlayer"]
    MLKit["ML Kit"]
    Maps["Google Maps SDK"]
    Intents["Android external intents"]

    User --> MainActivity
    MainActivity --> NavGraph
    NavGraph --> HomeFeature
    NavGraph --> ScannerFeature
    NavGraph --> ArFeature
    NavGraph --> StoryFeature
    NavGraph --> SettingsFeature

    HomeFeature --> RecognitionDomain
    ScannerFeature --> RecognitionDomain
    ArFeature --> RecognitionDomain
    ArFeature --> StoryDomain
    StoryFeature --> StoryDomain

    RecognitionDomain --> CoreModel
    StoryDomain --> CoreModel
    ContentData --> CoreModel

    HomeFeature --> DesignSystem
    ScannerFeature --> DesignSystem
    ArFeature --> DesignSystem
    StoryFeature --> DesignSystem

    ArFeature --> CoreAR
    StoryFeature --> CoreMedia
    ArFeature --> CoreMedia

    ContentData --> RoomDb
    ContentData --> DataStore
    AssetData --> WorkManager
    AssetData --> DataStore
    LocationData --> Intents

    CoreAR --> ARCore
    CoreMedia --> Media3
    ScannerFeature --> MLKit
    HomeFeature --> MLKit
    HomeFeature --> Maps
    StoryFeature --> Intents
```

### Key Navigation Routes

| Route | Purpose |
|---|---|
| `auth` | Sign-in screen |
| `register` | Registration and verification flow |
| `home` | Main post-auth home screen |
| `camera-ar` | Full-screen camera tab with QR, AR, and object modes |
| `scanner` | Dedicated scanner route |
| `arviewer?targetId={targetId}` | AR viewer for optional target ID |
| `in-app-ar/{itemId}` | In-app AR model viewing route |
| `story/{targetId}` | Detailed story screen for a heritage target |
| `ai-chat` | Chat / AI assistant screen |
| `nearby-map?selectedPlaceId={selectedPlaceId}` | Nearby map screen |
| `interaction-history` | User-scoped interaction history |
| `saved` | User-scoped saved content |
| `account-settings` | Account hub |
| `personal-information` | User profile data |
| `security` | Password/security settings |
| `app-settings` | App settings |
| `device-readiness` | Device AR capability/readiness screen |

### Sequence Diagram: QR to Story or AR

```mermaid
sequenceDiagram
    participant U as User
    participant C as Camera or Scanner Screen
    participant ML as ML Kit Barcode Scanner
    participant VM as Feature ViewModel or screen logic
    participant UC as ResolveTargetUseCase
    participant Repo as Content Repository
    participant Nav as AppNavGraph
    participant Story as StoryDetailScreen
    participant AR as ArViewerScreen

    U->>C: Opens camera QR mode
    C->>ML: Sends camera frame
    ML-->>C: Returns QR payload
    C->>VM: Emits scanned code
    VM->>UC: RecognitionSignal.QrCodeMatched(code)
    UC->>Repo: Load QR recognition rules
    Repo-->>UC: Matching authored target and scene
    UC-->>VM: Resolved target or unresolved state
    VM-->>C: Show actions
    U->>C: Chooses Story or AR
    C->>Nav: Navigate to story/{targetId} or arviewer?targetId=...
    Nav->>Story: Load story detail when selected
    Nav->>AR: Load AR viewer when selected
```

### Sequence Diagram: Authored Geospatial AR Target

```mermaid
sequenceDiagram
    participant U as User
    participant ARUI as ArViewerScreen
    participant VM as ArViewerViewModel
    participant VP as AndroidViewpointProvider
    participant GeoUC as ResolveGeospatialCandidateUseCase
    participant Engine as ArEngine
    participant ARCore as ARCore Earth/VPS
    participant Repo as Content Repository

    U->>ARUI: Opens outdoor authored target
    ARUI->>VM: Requests geospatial start
    VM->>VP: Request current viewpoint
    VP-->>VM: Location, heading, accuracy, or unavailable reason
    VM->>GeoUC: Resolve candidates using live viewpoint
    GeoUC->>Repo: Load authored geospatial rules
    Repo-->>GeoUC: Candidate site rules
    GeoUC-->>VM: Strong match, weak candidates, or no reliable target
    VM->>Engine: Configure geospatial session if strong
    Engine->>ARCore: Check Earth, VPS and tracking
    ARCore-->>Engine: VPS and accuracy state
    Engine-->>VM: Anchor strategy or fallback state
    VM-->>ARUI: Show story overlay, manual picker, or local fallback
```

### Sequence Diagram: Offline Asset Download

```mermaid
sequenceDiagram
    participant UI as UI or SyncEntrypoint
    participant Repo as AssetDownloadRepository
    participant WM as WorkManager
    participant Worker as AssetDownloadWorker
    participant CDN as CDN
    participant FS as App private file cache
    participant State as Persisted asset cache state

    UI->>Repo: Request asset prefetch/download
    Repo->>WM: Enqueue unique download work
    WM->>Worker: Execute download
    Worker->>CDN: HTTP GET with optional Range
    CDN-->>Worker: 206 partial content or 200 full content
    Worker->>FS: Write temp/partial file and validate checksum
    Worker->>State: Persist availability, bytes, retry, error
    Worker-->>WM: Success, retry, or failure
    WM-->>UI: Work state/progress available
```

### ER Diagram

```mermaid
erDiagram
    TARGETS ||--o{ SCENES : has
    TARGETS ||--o{ RECOGNITION_RULES : has
    SCENES ||--o{ BODY_BLOCKS : contains
    REENACTMENT_CONFIGS ||--o{ SCENES : optional_for

    TARGETS {
        string id PK
        string kind
        string displayName
        string subtitle
        string shortDescription
        string primaryLocale
        string tags
        string recognitionRuleIds
        string defaultSceneId
        double mapLatitude
        double mapLongitude
        string mapLabel
        string externalReferenceIds
    }

    SCENES {
        string id PK
        string targetId FK
        string sceneType
        string title
        string summary
        string audioGuideAssetId
        string videoAssetIds
        string actionIds
        string reenactmentConfigId FK
        int estimatedDurationSeconds
    }

    BODY_BLOCKS {
        string id PK
        string sceneId FK
        int sortOrder
        string type
        string text
        string spokenVariant
        string audienceVariant
        string quizQuestion
        string quizOptions
        int quizCorrectIndex
    }

    RECOGNITION_RULES {
        string id PK
        string targetId FK
        string type
        string fallbackRuleIds
        string imageDatabaseKey
        string referenceImageName
        float physicalWidthMeters
        float minimumQualityScore
        double latitude
        double longitude
        float radiusMeters
        float headingCentreDegrees
        float headingToleranceDegrees
        boolean requiresVps
        string preferredPlacementMode
        string qrCodeValue
    }

    MEDIA_ASSETS {
        string id PK
        string type
        string uri
        string cacheKey
        string checksum
        string mimeType
        long durationMs
        string languageTag
        string downloadPolicy
    }

    EXTERNAL_REFERENCES {
        string id PK
        string label
        string url
        string sourceName
        string kind
    }

    APP_ACTIONS {
        string id PK
        string kind
        string label
        string payload
    }

    REENACTMENT_CONFIGS {
        string id PK
        string type
        string placementStrategy
        string modelAssetIds
        string animationClipIds
        string timelineSteps
        string loopPolicy
        string occlusionMode
        float safetyRadiusMeters
        string spatialAudioAssetId
    }
```

### API Endpoints and External Interfaces

This app does not currently define a first-party backend REST API. The external interfaces are SDKs, Android intents, and provider abstractions.

| Interface | Method / access style | Parameters | Response / result | Purpose |
|---|---|---|---|---|
| ARCore SDK | In-process SDK calls | Camera session, AR config, image database, anchors | Tracking, plane/depth hit test, augmented image, geospatial/VPS state | AR recognition and placement |
| Google Maps SDK / Maps Compose | In-process SDK rendering | Map coordinates, markers, camera position | Interactive map view | Nearby map and selected place display |
| ML Kit Barcode | On-device analyser | Camera image frame | Barcode text/value | QR scanning |
| ML Kit Object/Image Labelling | On-device analyser | Camera image frame | Labels, object candidates, confidence scores | Object mode MVP suggestions |
| Android map intent | `geo:` / navigation URI | Latitude, longitude, label | External map app opened | Map handoff |
| Android browser / Custom Tab style handoff | HTTPS URL | External reference URL | Browser opened | External references |
| Google Scene Viewer intent | Intent URI for 3D asset where applicable | Model URL or asset reference | External AR/model viewer | Model preview fallback |
| WorkManager | Local job API | Worker input data | Work state/progress/result | Offline asset sync/download |
| Media3 ExoPlayer | In-process playback API | Media URI | Audio playback state | Audio guide |
| AI enrichment provider | Kotlin interface | Target-scoped request and prompt | Structured enrichment result | AI summaries, translations, drafts, and Q&A boundary |

---

## 3. Detailed Description of Functionality

### Summary

The current application implements a broad vertical slice of heritage app functionality: local authentication, modular navigation, camera/QR/object workflows, AR model viewing, authored story screens, nearby map support, user-scoped persistence, settings, account screens, saved/history screens, and AI interaction. Several advanced parts are implemented as MVP or bounded subsystems rather than mature production platforms, especially object recognition, experimental in-app AR, benchmarking, and production AI provider deployment.

### Application Entry Points

| Component | Files | Purpose | Input | Output | Error handling |
|---|---|---|---|---|---|
| Application class | `app/src/main/java/com/heritage/app/HeritageApp.kt` | Hilt application entrypoint | Android process startup | Dependency graph available | Standard Android/Hilt startup failure reporting |
| Main activity | `app/src/main/java/com/heritage/app/MainActivity.kt` | Hosts Compose app content | Activity lifecycle | App UI | Compose and lifecycle-aware state collection |
| App navigation | `app/src/main/java/com/heritage/app/navigation/AppNavGraph.kt` | Central route graph | User navigation events | Screen transitions | Route access policy redirects unauthorised routes |
| Session navigation VM | `NavSessionViewModel.kt` | Tracks session/access mode | Stored preferences/session state | Navigation access mode | Falls back to auth flow |

### Authentication and Registration

| Item | Description |
|---|---|
| Main files | `feature/home/AuthScreen.kt`, `feature/home/RegistrationScreen.kt`, `feature/home/AuthScreensVisuals.kt`, `data/content/UserPreferencesStore.kt` |
| Purpose | Provide local account registration, login, verification, logout, account state, and session restoration. |
| Business logic | The app stores local credentials and profile data in secure local storage. Passwords are hashed using PBKDF2-style logic with salt and policy validation. Session state is persisted so users can leave and return to the app. |
| Input data | Email, password, password confirmation, verification code, profile/account edits. |
| Output data | Authenticated session, account profile, validation messages. |
| Error handling | Invalid email/password, incorrect verification code, repeated attempts, missing session, local storage exceptions. |
| Integrations | DataStore, encrypted preference storage, Navigation Compose. |

Important design point: user-owned chat, history, saved data, and profile fields are scoped by account identity and are not deleted on logout. Logout ends the session but does not erase the user's local history.

### Home and Discovery

| Item | Description |
|---|---|
| Main files | `HomeScreen.kt`, `HomeChrome.kt`, `HomeDiscoverVisuals.kt`, `PostAuthScreens.kt`, `WorldLandmarksCatalog.kt` |
| Purpose | Main hub for the app after sign-in. Gives access to search, camera/AR, AI chat, world landmarks, nearby map, history, saved items, and account settings. |
| Business logic | Home surfaces high-level actions and curated heritage entry points while keeping bottom navigation available for repeated workflows. |
| Input data | User taps, selected catalogue items, navigation callbacks. |
| Output data | Navigation to feature routes. |
| Error handling | Missing content routes return to known navigation destinations. |
| Integrations | Navigation Compose, design system components, local drawable assets for world landmarks. |

### Camera Tab

| Item | Description |
|---|---|
| Main file | `feature/home/CameraArExperienceScreen.kt` |
| Purpose | Full-screen camera experience with mode switching between QR, AR, and object mode. |
| Business logic | CameraX preview is shown as the primary surface. Bottom controls switch between QR scanning, authored AR launch flow, and object-recognition suggestions. |
| Input data | Camera frames, user mode selection, detected QR payloads, object labels, selected AR items. |
| Output data | Recognised QR result, suggested object information, AR viewer launch, in-app AR route, story route, history entry. |
| Error handling | Camera permission denial, analyser exceptions, unsupported camera state, weak object confidence, missing AR model. |
| Integrations | CameraX, ML Kit Barcode, ML Kit Object Detection/Image Labelling, content/scanner services, navigation. |

Camera modes:

| Mode | How it works | Academic/product boundary |
|---|---|---|
| QR | Reads QR codes through ML Kit Barcode and resolves authored target rules. | Deterministic and suitable for authored heritage access. |
| AR | Opens authored AR content from the catalogue, including model hooks and AR viewer handoff. | AR Optional; fallback detail content remains available. |
| Object | Runs local ML Kit object/image labelling, ranks candidates, and shows explanatory suggestions. | MVP suggestion workflow, not a production-grade universal heritage recogniser. |

### Dedicated Scanner

| Item | Description |
|---|---|
| Main file | `feature/scanner/ScannerEntrypoint.kt` |
| Purpose | Provides a scanner-focused route for QR-driven recognition and manual entry fallback. |
| Business logic | QR payloads are resolved through deterministic recognition use cases and content repository rules. |
| Input data | Barcode text, manual code input. |
| Output data | Story or AR navigation target. |
| Error handling | Unknown code, permission denial, scanner unavailable state. |
| Integrations | ML Kit Barcode, `ResolveTargetUseCase`, content repository, navigation. |

### AR Viewer

| Item | Description |
|---|---|
| Main files | `feature/arviewer/ArViewerScreen.kt`, `feature/arviewer/vm/ArViewerViewModel.kt`, `feature/arviewer/ui/StoryOverlay.kt`, `core/ar/ArEngine.kt`, `core/ar/ArCoreEngine.kt` |
| Purpose | Host ARCore rendering inside a dedicated Android View boundary while Compose controls overlays and navigation. |
| Business logic | Loads authored rules and scenes, checks AR availability, requests camera/location permissions where needed, resolves targets, manages anchors, and exposes overlay state to Compose. |
| Input data | Initial target ID, AR session frames, hit-test taps, augmented image events, geospatial status, user actions. |
| Output data | AR overlay, resolved story scene, audio state, map actions, fallback states. |
| Error handling | Unsupported device, camera permission denial, ARCore install/update required, tracking lost, VPS unavailable, poor image target quality, offline mode, manual picker fallback. |
| Integrations | ARCore, Media3, Room content repository, location provider, map/browser intents. |

The AR viewer keeps business logic out of composables. The ViewModel owns UI state and calls use cases/repositories. Compose displays state and sends user events back up.

### In-App AR Model Viewer

| Item | Description |
|---|---|
| Main files | `feature/arviewer/InAppArScreen.kt`, `core/ar/InAppArServices.kt`, `core/ar/ObjModelParser.kt`, `core/ar/VirtualObjectRenderer.kt`, `core/ar/RenderableModel.kt` |
| Purpose | Allows in-app AR/model viewing for selected heritage items. |
| Business logic | Loads a local OBJ model asset, validates and parses geometry, normalises it, and renders it through a lightweight OpenGL path. |
| Input data | AR item ID, bundled model asset path, user placement actions. |
| Output data | Rendered model/preview and readiness information. |
| Error handling | Missing model, invalid geometry, oversized model, renderer setup failure. |
| Integrations | Android assets, OpenGL ES, AR service abstraction. |

This subsystem is implemented but academically bounded: it is functional for the provided local model path, yet not equivalent to a full production GLB/Filament rendering stack for arbitrary remote 3D assets.

### Story Detail

| Item | Description |
|---|---|
| Main file | `feature/story/StoryDetailScreen.kt` |
| Purpose | Shows detailed historical content for a resolved target. |
| Business logic | Loads the target's default scene and displays structured body blocks, quotes, facts, timeline, captions, quizzes, references, and actions. |
| Input data | Target ID from navigation route. |
| Output data | Story UI, action buttons, audio/listen action, map/reference handoff, quiz state. |
| Error handling | Missing target, missing scene, empty content, invalid action payload. |
| Integrations | `GetStorySceneUseCase`, Room content repository, Media3 player, browser/map intents, AI enrichment use case. |

### Audio Guide

| Item | Description |
|---|---|
| Main file | `core/media/AudioGuidePlayer.kt` |
| Purpose | Plays narrated audio guide assets. |
| Business logic | Wraps Media3 ExoPlayer and exposes audio playback state to Compose/ViewModels. |
| Input data | Media asset URI or bundled asset reference. |
| Output data | Playing, paused, position, duration, and error state. |
| Error handling | Missing file, player error, lifecycle release/reset. |
| Integrations | Media3 ExoPlayer. |

### Nearby Map

| Item | Description |
|---|---|
| Main files | `NearbyMapViews.kt`, `PlacesNearbyScreens.kt` |
| Purpose | Shows nearby heritage/cultural places on a live map and supports selected place navigation. |
| Business logic | Uses live map support and location-aware place calculation. If live location is unavailable, the UI should present a clear fallback rather than silently pretending a hardcoded location is nearby. |
| Input data | Current location, selected place ID, user map selection. |
| Output data | Map markers, place cards, navigation handoff. |
| Error handling | Missing location permission, location unavailable, Maps key/config issues. |
| Integrations | Maps Compose, Android location APIs, map intents. |

### Search, Saved Items, and Interaction History

| Item | Description |
|---|---|
| Main files | `GlobalSearchScreen.kt`, `HistorySavedSettingsScreens.kt`, `LocalScanHistoryService.kt`, `ArInteractionHistoryService.kt`, `UserPreferencesStore.kt` |
| Purpose | Helps users find content, revisit previous interactions, and save items. |
| Business logic | Search uses local catalogue/state. History and saved state are account-scoped and persisted locally. |
| Input data | Query text, scan/AR/story events, save/remove actions. |
| Output data | Search results, history entries, saved list. |
| Error handling | Empty state, invalid target reference, no signed-in user. |
| Integrations | Room content repository, DataStore/encrypted local storage. |

### Account and Settings

| Item | Description |
|---|---|
| Main files | `AccountScreens.kt`, `HistorySavedSettingsScreens.kt`, `DeviceReadinessScreen.kt`, `DeviceReadinessModule.kt` |
| Purpose | Manage account, profile data, security settings, saved items, app preferences, and device readiness. |
| Business logic | Preferences are persisted, account changes are validated, and AR readiness checks are exposed to the user. |
| Input data | Profile edits, password/security inputs, toggles, readiness checks. |
| Output data | Persisted preferences/profile, readiness status. |
| Error handling | Invalid input, password mismatch, missing AR support, missing permissions. |
| Integrations | DataStore, encrypted local storage, AR readiness checker. |

### AI Chat and AI Enrichment

| Item | Description |
|---|---|
| Main files | `ChatScreens.kt`, `feature/home/chat/ChatAssistant.kt`, `domain/story/ai/AiEnrichment.kt`, `domain/story/ai/AiModule.kt` |
| Purpose | Provide chatbot-style interaction and target-scoped AI enrichment hooks. |
| Business logic | AI is not allowed to change recognition, target IDs, scene selection, or privileged actions. The domain layer defines structured prompt/result types, safety policy, cache, telemetry hook, and fake provider for tests. |
| Input data | User question, target/scene context, enrichment kind, audience, locale. |
| Output data | Chat response, target-scoped summary, narration draft, translation, rewrite, or Q&A result. |
| Error handling | Blocked prompt, missing target/scene, cache fallback, local assistant fallback. |
| Integrations | Provider abstraction. Production backend provider can be added without changing deterministic recognition. |

The chatbot and AI enrichment are implemented as a functional app layer and domain abstraction, but production-grade AI remains technically constrained until a real backend provider, moderation, cost control, and telemetry pipeline are added.

---

## 4. Key Algorithms and Business Logic

### Summary

The key business rules are recognition resolution, geospatial candidate filtering, object-mode ranking, AR placement, user-scoped persistence, asset download integrity, and AI safety boundaries. The app intentionally keeps target recognition deterministic for authored heritage content.

### Deterministic Target Resolution

The main use case is `ResolveTargetUseCase` in `domain/recognition`.

Supported recognition signals include:

1. Augmented image matched.
2. QR code matched.
3. Plane placement requested.
4. Geospatial target resolved.
5. Manual target selected.

Pseudocode:

```text
function resolveTarget(signal):
    if signal is QR_CODE:
        rules = repository.getRecognitionRulesByType(QrCode)
        rule = first rule where rule.qrCodeRule.codeValue == signal.codeValue
        if rule exists:
            target = repository.getTarget(rule.targetId)
            scene = repository.getStoryScene(target.defaultSceneId)
            return Resolved(target, scene)
        return Unresolved

    if signal is AUGMENTED_IMAGE:
        rules = repository.getRecognitionRulesByType(AugmentedImage)
        rule = first rule where databaseKey, referenceImageName and quality match
        if rule exists:
            return target and default scene
        if image quality is below threshold:
            return PoorImageTargetQuality
        return Unresolved

    if signal is MANUAL_SELECTION:
        return target and default scene for selected targetId

    if signal is PLANE_PLACEMENT or GEOSPATIAL_TARGET:
        verify authored rule and target
        return target and default scene
```

This logic ensures that generic labels or AI-generated guesses cannot select a heritage scene.

### Geospatial Candidate Filtering

The geospatial algorithm is implemented in `ResolveGeospatialCandidateUseCase`.

Input:

- Live viewpoint latitude and longitude.
- Optional heading.
- Authored geospatial rules from the catalogue.
- Rule radius and heading tolerance.

Pseudocode:

```text
function resolveGeospatial(viewpoint):
    rules = repository.getRecognitionRulesByType(GeospatialSite)
    candidates = []

    for rule in rules:
        distance = haversine(viewpoint.location, rule.location)
        if distance > rule.radiusMeters:
            continue

        headingScore = 1.0
        if rule has heading centre and tolerance:
            if viewpoint heading missing:
                headingScore = weak_default
            else:
                delta = smallestAngleDelta(viewpoint.heading, rule.headingCentre)
                if delta > tolerance:
                    continue
                headingScore = 1 - (delta / tolerance)

        distanceScore = 1 - (distance / radius)
        confidence = distanceScore * 0.65 + headingScore * 0.35
        candidates.add(rule.targetId, confidence)

    sort candidates by confidence descending
    if best confidence >= strong threshold:
        return Strong(best)
    if candidates not empty:
        return Weak(candidates for manual picker)
    return NoReliableCandidate
```

The algorithm is deterministic and site-authored. It does not perform generic building computer vision.

### Viewpoint Provider

The location layer provides live or recently acceptable viewpoint data. It checks permission, last known providers, freshness, horizontal accuracy, and requests a fresh location if existing data is too stale. The result contains coordinates, optional bearing/heading, and accuracy metadata, or a structured unavailable reason.

### QR Edge Trigger Gate

QR scanning can produce repeated detections for the same code over many frames. The project includes a `QrEdgeTriggerGate` test, indicating a gate that suppresses duplicate triggers and reduces repeated navigation/history events.

Pseudocode:

```text
function onQrDetected(code, timestamp):
    if code == lastCode and timestamp - lastTimestamp < debounceWindow:
        ignore
    else:
        lastCode = code
        lastTimestamp = timestamp
        emitScanEvent(code)
```

### Object Mode Ranking

Object mode ranks local ML Kit labels and object candidates. It is an MVP suggestion workflow, not authoritative recognition.

Pseudocode:

```text
function rankObjectCandidates(labels, detectedObjects):
    normalise labels and confidence scores
    merge related labels into candidate categories
    discard candidates below threshold
    sort by confidence and relevance
    return suggestions with explanation and optional local information
```

The output is used for explanatory suggestions and history, not for deterministic heritage target selection.

### AR Placement and Fallback Logic

The AR viewer separates recognition from placement. Once a target is resolved, AR placement may use:

1. Plane hit-test.
2. Depth hit-test when supported.
3. Geospatial anchor.
4. Terrain or rooftop anchor strategy.
5. Local plane fallback.
6. Manual picker / non-AR detail fallback.

Pseudocode:

```text
function placeResolvedTarget(target, rule):
    if deviceUnsupported:
        showNonArDetailFallback
        return

    if rule is Geospatial:
        check fine location permission
        resolve live viewpoint
        check ARCore Earth tracking and VPS if required
        if VPS/accuracy acceptable:
            create geospatial terrain/rooftop/WGS84 anchor
        else:
            offer manual picker or local plane fallback

    if rule is PlanePlacement:
        wait for user tap
        run plane/depth hit-test
        create local anchor if result stable

    if rule is AugmentedImage:
        enable augmented image mode only during image scanning
        when image recognised, create image-related anchor
```

### Asset Download Integrity

The asset repository handles downloadable media/assets with safe cache keys, download policies, resumable download behaviour, HTTP range response checks, checksum validation, and persisted cache state.

Pseudocode:

```text
function download(asset):
    ensure URL host is allowed
    ensure cache path remains inside app cache directory
    if partial file exists:
        request Range bytes=partialSize-
        if response is 206:
            append to partial
        if response is 200:
            restart from zero
    write through temporary/partial file
    verify checksum when required
    atomically move to final cache file
    persist cache state
```

### AI Safety Boundary

The AI enrichment use case evaluates user requests before calling a provider. It blocks requests that attempt to change recognition or target selection. Results are cached by target, scene, enrichment kind, locale, audience, and question.

Pseudocode:

```text
function generateAiEnrichment(request):
    key = cacheKey(request)
    if cache contains key:
        return cached

    safety = safetyPolicy.evaluate(request)
    if safety == Blocked:
        return blockedResult

    target = repository.getTarget(request.targetId)
    scene = repository.getStoryScene(request.sceneId)
    prompt = templates.buildPrompt(request, target, scene)
    result = provider.generate(prompt, request)
    cache.put(result)
    telemetry.record(result)
    return result
```

---

## 5. Database

### Summary

The app uses Room as the structured source of truth for authored catalogue metadata: targets, scenes, story body blocks, recognition rules, media assets, references, actions, and reenactment configs. User-specific dynamic state is stored through DataStore and encrypted local preferences. Asset cache state is persisted by the asset layer and coordinated with WorkManager.

### Room Database

| Field | Value |
|---|---|
| Database class | `ContentDatabase` |
| Database file | `heritage_content.db` |
| Version | 6 |
| Schema export | Enabled |
| Schema files | `data/content/schemas/com.heritage.data.content.db.ContentDatabase/1.json` through `6.json` |

### Tables

| Table | Entity | Purpose |
|---|---|---|
| `targets` | `TargetEntity` | Main heritage target catalogue |
| `scenes` | `SceneEntity` | Story scene metadata for targets |
| `body_blocks` | `BodyBlockEntity` | Structured body text, facts, quotes, timelines, quizzes |
| `recognition_rules` | `RecognitionRuleEntity` | Authored recognition and placement rules |
| `media_assets` | `MediaAssetEntity` | Audio, video, image, model, subtitle, transcript assets |
| `external_references` | `ExternalReferenceEntity` | External URLs and citation/source links |
| `app_actions` | `AppActionEntity` | Content-driven action buttons |
| `reenactment_configs` | `ReenactmentConfigEntity` | Living-history/character scene configuration |

### Important Relationships

| Relationship | Rule |
|---|---|
| `targets` to `scenes` | One target can have one or more scenes. `scenes.targetId` cascades on target delete. |
| `targets` to `recognition_rules` | One target can have multiple recognition rules. `recognition_rules.targetId` cascades on target delete. |
| `scenes` to `body_blocks` | One scene can contain many ordered body blocks. `body_blocks.sceneId` cascades on scene delete. |
| `reenactment_configs` to `scenes` | Scene can optionally reference a reenactment config. Missing config sets null. |

### Indexes

| Table | Index |
|---|---|
| `scenes` | `targetId`, `reenactmentConfigId` |
| `body_blocks` | `sceneId`, composite `sceneId + sortOrder` |
| `recognition_rules` | `targetId`, `type` |

### Migrations

| Migration | Description |
|---|---|
| 1 -> 2 | Adds quiz fields, QR code value, reenactment safety radius, and spatial audio fields. |
| 2 -> 3 | No-op version transition. |
| 3 -> 4 | No-op version transition. |
| 4 -> 5 | Rebuilds scenes, body blocks, and recognition rules with foreign keys and indexes. |
| 5 -> 6 | Replaces deprecated civic guide model asset references and removes deprecated media asset rows. |

### Seed Data

Seed data is located in `data/content/src/main/java/com/heritage/data/content/seed/SeedData.kt`.

Representative seeded content includes:

| Target | Recognition / placement | Scene |
|---|---|---|
| Mona Lisa painting target | Augmented image and manual fallback | Painting story overlay |
| Arc de Triomphe monument target | Local plane placement and manual fallback | Monument commemoration scene |
| Alexander Nevsky Cathedral building target | Authored geospatial rule, plane fallback, manual fallback | Historical character narration / living-history style scene |
| QR-authored sample content | QR code rule | Story and content access through deterministic scanner flow |

Bundled assets include:

- `app/src/main/assets/ar/models/the_kiss_relief.obj`
- `app/src/main/assets/audio/sample-guide.wav`
- `app/src/main/assets/transcripts/nevsky-en-gb.txt`

### Important DAO Queries

| Query method | Purpose |
|---|---|
| `observeTargets()` | Stream all targets sorted by display name |
| `getTarget(targetId)` | Load one target |
| `getScene(sceneId)` | Load one scene |
| `getBodyBlocks(sceneId)` | Load ordered story blocks |
| `getRecognitionRules(ruleIds)` | Load rules by explicit IDs |
| `getRecognitionRulesForTarget(targetId)` | Load all target rules |
| `getRecognitionRulesByType(type)` | Load rules for QR, Augmented Image, Geospatial, etc. |
| `getMediaAssetsForPolicies(policies)` | Find assets for prefetch/offline policies |
| `insertSeedData(...)` | Transactional seed insertion and deprecated seed cleanup |

### DataStore and Secure Local Data

The preferences layer stores:

- Language and app settings.
- Theme and autoplay preferences.
- Offline/debug scanner preferences.
- Auth session and account snapshot.
- Account-scoped chat messages.
- Account-scoped interaction history.
- Account-scoped saved items.
- Profile and security-related fields.

The current design is local-first and device-local. It is suitable for a thesis prototype and offline-friendly application, but a production multi-device product would require server-backed accounts and sync.

---

## 6. Infrastructure and Deployment

### Summary

The project builds with Gradle Kotlin DSL and Android Studio. It includes CI for unit tests and debug APK assembly. There is no Docker infrastructure and no production backend deployment in the current repository. API keys are injected through Gradle properties, environment variables, or local developer configuration, not printed in source documentation.

### Build Configuration

| Item | Value |
|---|---|
| Root project | `HeritageStoriesAR` |
| Android namespace | `com.heritage.app` |
| Application ID | `com.heritage.app` |
| minSdk | 24 |
| targetSdk | 36 |
| compileSdk | 36, minor API level 1 |
| Java/Kotlin target | Java 17 |
| Compose | Enabled |
| Release minification | Enabled |

### Secret and Key Configuration

The app supports reading ARCore and Maps keys from:

1. Gradle properties:
   - `HERITAGE_ARCORE_API_KEY`
   - `HERITAGE_MAPS_API_KEY`
2. `secrets.properties`
3. `local.properties`
4. Environment variables.

The project includes `local.properties.example` as a template. Real keys should be stored outside source control and restricted in Google Cloud by Android application ID and signing certificate.

### Android Manifest

Important manifest choices:

| Manifest item | Current value / purpose |
|---|---|
| `CAMERA` | Required for scanner and AR experiences |
| `INTERNET` | Required for maps, remote references, and downloads |
| `ACCESS_NETWORK_STATE` | Used for connectivity-aware behaviour |
| `ACCESS_FINE_LOCATION` | Required for geospatial/map/location flows |
| `android.hardware.camera.ar` | `required=false`, making AR optional |
| `android.hardware.camera` | `required=false`, allowing unsupported-device fallback |
| `com.google.ar.core` | `optional` |
| `allowBackup` | `false`, protecting local user data from Android backup extraction |
| `usesCleartextTraffic` | `false`, requiring HTTPS by default |

### CI/CD

GitHub Actions workflow: `.github/workflows/android-ci.yml`.

| Job | Trigger | Main commands |
|---|---|---|
| `unit-and-assemble` | Push to `main`/`master`, pull request | `./gradlew testDebugUnitTest --stacktrace`, `./gradlew :app:assembleDebug --stacktrace` |
| `instrumentation-smoke` | Pull request | `./gradlew :feature:arviewer:connectedDebugAndroidTest --stacktrace`, continue-on-error |

The CI covers unit tests and build assembly. Connected tests are optional and require an emulator/device environment.

### Deployment

There is no Play Store deployment configuration in the current repository. Production deployment would require:

1. Release signing configuration.
2. Restricted API key configuration for the release signing certificate.
3. Play Console setup.
4. Privacy policy and data safety form.
5. Release build validation.
6. Device compatibility testing for camera, ARCore, maps, and location.

---

## 7. Testing

### Summary

The repository includes unit tests across recognition, content repository, asset downloads, AR parsing/rendering services, home utilities, settings readiness, story AI enrichment, and navigation policy. It also includes Compose/instrumentation-style tests for overlays and scanner navigation smoke flow. The debug unit test suite and debug app assembly were verified successfully during this analysis.

### Verification Run

Command executed:

```bash
./gradlew testDebugUnitTest :app:assembleDebug --no-daemon
```

Result:

```text
BUILD SUCCESSFUL in 12s
495 actionable tasks: 495 up-to-date
```

### Test Types Present

| Test type | Examples |
|---|---|
| Unit tests | Recognition use cases, Room content repository, asset storage policy, auth rules, object ranking |
| ViewModel-oriented tests | AR viewer ViewModel, settings readiness ViewModel |
| Domain tests | Geospatial candidate filtering, target resolution, AI enrichment, reenactment timeline parsing |
| Repository tests | Room content repository, asset download worker input, asset storage policy |
| Compose / UI tests | AR story overlay instrumentation test |
| Navigation smoke tests | Camera to scanner result to Story/AR app smoke test |
| Build verification | Gradle debug unit tests and debug APK assembly |

### Important Test Files

| File | Purpose |
|---|---|
| `app/src/androidTest/java/com/heritage/app/navigation/CameraScannerNavigationSmokeTest.kt` | Smoke-test navigation across camera/scanner/story/AR flow |
| `app/src/test/java/com/heritage/app/navigation/RouteAccessPolicyTest.kt` | Navigation access policy tests |
| `core/ar/src/test/java/com/heritage/core/ar/ObjModelParserTest.kt` | OBJ parsing and model validation |
| `core/ar/src/test/java/com/heritage/core/ar/DefaultArModelServiceTest.kt` | AR model service logic |
| `core/ar/src/test/java/com/heritage/core/ar/QrEdgeTriggerGateTest.kt` | QR duplicate trigger control |
| `data/assets/src/test/java/com/heritage/data/assets/AssetDownloadWorkerInputTest.kt` | Worker input validation |
| `data/assets/src/test/java/com/heritage/data/assets/AssetStoragePolicyTest.kt` | Cache and storage policy checks |
| `data/content/src/test/java/com/heritage/data/content/UserPreferencesAuthRulesTest.kt` | Authentication and preferences validation |
| `data/content/src/test/java/com/heritage/data/content/repo/RoomContentRepositoryTest.kt` | Room repository mapping and seed behaviour |
| `domain/recognition/src/test/...` | QR, geospatial, camera/object, and target resolution tests |
| `domain/story/src/test/...` | Reenactment timeline and AI enrichment tests |
| `feature/home/src/test/...` | Chat assistant, nearby places, object ranking, settings/search UI state tests |
| `feature/arviewer/src/test/java/com/heritage/feature/arviewer/ArViewerViewModelTest.kt` | AR viewer state and logic tests |
| `feature/arviewer/src/androidTest/java/com/heritage/feature/arviewer/StoryOverlayComposeTest.kt` | Compose overlay test |

### Testing Gaps

| Gap | Why it matters |
|---|---|
| Real-device ARCore testing | AR tracking, anchors, depth, VPS, and camera permissions cannot be fully verified with JVM unit tests. |
| Full e2e camera tests | CameraX and ML Kit frame timing require emulator/device validation. |
| Performance benchmarks | Benchmark module exists but mature macrobenchmark scenarios are not yet exhaustive. |
| Accessibility testing | Needs TalkBack, large font, contrast, touch target, and focus-order testing. |
| Production AI provider tests | Current AI layer is bounded by abstraction/fake provider; backend integration tests would be needed after a real provider is added. |
| Multi-device account sync tests | Current account data is local-device scoped; server sync does not exist. |

---

## 8. Security

### Summary

The app has several important security-oriented decisions already implemented: backup is disabled, cleartext traffic is disabled, credentials are handled locally with secure storage, no direct production LLM key is embedded in the app, WebView bridge risk has been reduced, external references are handed off through intents, and downloadable assets are host-allowlisted and checksum-capable. However, because the app includes local authentication, maps, AR, camera, and AI-like functionality, production release would still require a dedicated security review.

### Authentication and Authorisation

| Area | Current implementation |
|---|---|
| Account model | Local account system stored on device |
| Credentials | Secure local persistence with password hashing/salt logic |
| Session | Persisted auth session and account snapshot |
| User data scoping | Chat, history, saved items, and profile fields are scoped by account identity |
| Logout | Ends session without deleting user-owned local data |
| Server auth | Not implemented in current repository |

### Sensitive Data and Backup

The manifest sets:

```xml
android:allowBackup="false"
android:usesCleartextTraffic="false"
```

This is important because the app stores account profile data, history, saved items, and chat messages locally. Disabling backup reduces the risk of extracting local user data through Android backup mechanisms.

### API Keys

Maps and ARCore API keys are injected through build configuration and should be restricted to:

1. Android package `com.heritage.app`.
2. Debug signing SHA-1 for development.
3. Release signing SHA-1 for production.
4. Only required APIs in Google Cloud.

The thesis report intentionally does not include secret values.

### Network and Download Safety

The asset download layer includes:

- HTTPS-oriented configuration through app cleartext blocking.
- Allowed CDN host validation.
- Safe cache key/path policy.
- HTTP range handling for resumable downloads.
- Checksum validation for assets where required.
- WorkManager retry/failure states.

### Web and External Content

External references are opened with browser/custom-tab style handling or Android intents. The model preview path avoids exposing broad privileged actions to remote content. Any future remote-authored HTML/model metadata should continue using strict URL allowlisting, escaping, and preferably native rendering rather than JavaScript bridges.

### AI Safety

AI enrichment is isolated behind a domain provider abstraction. It cannot change recognition, target IDs, scene IDs, or privileged actions. The safety policy blocks recognition-changing requests and restricts allowed structured actions.

### Remaining Security Risks

| Risk | Recommendation |
|---|---|
| Local-only accounts | Add server-backed authentication if multi-device identity or account recovery is required. |
| Debug APK key exposure | Never distribute debug APKs with unrestricted API keys; restrict keys by package/signing certificate. |
| External model/content growth | Keep allowlists, checksums, content validation, and native rendering for future remote assets. |
| AI production hardening | Put real LLM calls behind a backend with rate limits, moderation, logging, and cost controls. |
| Privacy compliance | Add privacy policy, consent screens where required, and data deletion/export plan before production. |

---

## 9. User Interface

### Summary

The UI is written in Jetpack Compose and follows a modular screen structure. The design language is consistent with a heritage/cultural application: screen-space story content, clear camera modes, account settings, map cards, saved/history states, and AR overlays. AR is treated as an optional layer, while core narrative content remains readable in normal Compose screens.

### Main User Flows

#### Flow 1: Sign In and Explore

```text
Open app -> Auth screen -> Sign in or register -> Home -> Search / Camera / Map / Chat / History
```

#### Flow 2: QR to Story

```text
Home -> Camera -> QR mode -> Scan authored QR -> Recognition result -> Open Story -> Read content/listen/open map
```

#### Flow 3: QR to AR

```text
Home -> Camera or Scanner -> Scan QR -> Recognised target -> Open AR -> Place/view AR scene -> Learn More
```

#### Flow 4: Authored AR Target

```text
Home -> Camera -> AR mode -> Select or resolve target -> AR viewer -> Overlay actions -> Story detail
```

#### Flow 5: Nearby Places

```text
Home -> Nearby map -> Allow location -> View markers -> Select place -> Map handoff or content
```

#### Flow 6: AI Chat

```text
Home -> AI Chat -> Ask target/history question -> Receive bounded local/AI response -> Continue or open related screen
```

### Screen Inventory

| Screen | Main file | Role |
|---|---|---|
| Auth | `AuthScreen.kt` | Login and session restoration |
| Registration | `RegistrationScreen.kt` | Local account creation and verification |
| Home | `HomeScreen.kt`, `HomeChrome.kt` | Main dashboard and navigation hub |
| Camera AR | `CameraArExperienceScreen.kt` | Full-screen camera, QR/AR/Object mode switch |
| Scanner | `ScannerEntrypoint.kt` | Dedicated QR scanning route |
| AR Viewer | `ArViewerScreen.kt` | ARCore-backed AR scene and story overlay |
| In-App AR | `InAppArScreen.kt` | Local model/AR viewing route |
| Story detail | `StoryDetailScreen.kt` | Full narrative content |
| Nearby map | `NearbyMapViews.kt`, `PlacesNearbyScreens.kt` | Map and nearby place display |
| AI chat | `ChatScreens.kt`, `ChatAssistant.kt` | Chat interaction |
| Search | `GlobalSearchScreen.kt` | Local discovery search |
| World landmarks | `WorldLandmarksCatalog.kt` | Curated landmark catalogue |
| History | `HistorySavedSettingsScreens.kt` | User interaction history |
| Saved | `HistorySavedSettingsScreens.kt` | Saved user items |
| Account | `AccountScreens.kt` | Account, personal info, security |
| Settings | `HistorySavedSettingsScreens.kt`, `DeviceReadinessScreen.kt` | Preferences and readiness |

### Responsive Design

Compose layouts are adaptive by default through modifiers, scrollable surfaces, and Material components. The app should still be manually checked on:

- Small phones.
- Large phones.
- Tablets/foldables.
- Landscape orientation.
- Large font accessibility mode.
- Dark theme.

### Accessibility

Accessibility considerations present in the design:

- Main content remains screen-space, not floating 3D text.
- AR overlay has explicit actions such as Learn More, Listen, Show Map.
- Non-AR fallback allows unsupported devices to access content.
- Camera permission and location permission states are explained.
- Compose Material components provide baseline accessibility semantics.

Accessibility work still needed before production:

1. Complete TalkBack pass on all screens.
2. Verify content descriptions for every icon-only control.
3. Test dynamic font sizes.
4. Test touch target sizes.
5. Check contrast for all custom colours.
6. Externalise and translate all user-facing strings.

---

## 10. Results and Metrics

### Summary

The project currently compiles and passes the debug unit test suite. It implements the requested major application capabilities, while several advanced areas remain academically bounded or technically constrained. No production usage analytics, real-user metrics, or exhaustive performance benchmark results are available in the repository.

### Implemented Functionality

The current project should be presented as having the following implemented functionality:

| Functionality | Status |
|---|---|
| Android application developed in Android Studio | Implemented |
| Modular Android project structure | Implemented |
| Authentication | Implemented locally |
| Account and settings screens | Implemented |
| User-scoped local data storage | Implemented |
| QR scanner integration | Implemented |
| QR-driven target recognition and content access | Implemented |
| Camera tab with QR, AR, and object modes | Implemented |
| Object mode / object-recognition workflow | Implemented as MVP/suggestion workflow |
| Storyline and detailed historical content screens | Implemented |
| Nearby map functionality using live map support | Implemented |
| AR viewing of 3D content | Implemented, with in-app AR bounded by current renderer/model support |
| Media3 audio guide | Implemented |
| Local Room-backed catalogue | Implemented |
| Offline asset download/cache subsystem | Implemented with WorkManager |
| Gemini/AI-style chatbot and AI enrichment boundary | Implemented at app/domain layer, production provider constrained |
| Tests and benchmarking structure | Implemented partially, with unit tests passing and benchmark scaffold present |

### Technically Constrained Areas

| Area | Constraint |
|---|---|
| In-app AR | Functional for current local model path and AR flow, but not yet a fully mature GLB/Filament production renderer for arbitrary assets. |
| Object mode | MVP workflow based on local ML Kit suggestions; not a fully benchmarked universal recognition system. |
| Chatbot / AI interaction | Functionally present and architecturally bounded; production-grade backend provider, moderation, cost control, and grounding require further work. |
| Testing and benchmarking | Unit tests pass, but full emulator/device AR, camera, geospatial, accessibility, and performance validation remain incomplete. |
| Performance/e2e validation | Debug build and tests pass, but exhaustive startup/jank/memory metrics are not yet measured. |

### Build and Test Result

| Metric | Result |
|---|---|
| Kotlin source files | Approximately 117 |
| Project files counted | Approximately 172 Kotlin/Gradle/XML/Markdown files excluding build outputs |
| Gradle debug unit tests | Passed |
| Debug APK assembly | Passed |
| Verification command | `./gradlew testDebugUnitTest :app:assembleDebug --no-daemon` |
| Verification result | `BUILD SUCCESSFUL` |

### Comparison with Requirements

| Requirement | Current state |
|---|---|
| Kotlin Android app | Satisfied |
| Jetpack Compose UI | Satisfied |
| Single-activity architecture | Satisfied |
| Clean Architecture style modules | Satisfied |
| Hilt DI | Satisfied |
| Room catalogue metadata | Satisfied |
| DataStore preferences | Satisfied |
| WorkManager downloads | Satisfied |
| Media3 audio | Satisfied |
| ARCore integration | Satisfied, with AR optional fallback |
| Deterministic QR recognition | Satisfied |
| Augmented Images scaffold | Present for authored image targets |
| Geospatial authored target flow | Present |
| Living-history config hooks | Present |
| No AI in core recognition | Satisfied by architecture boundary |
| AI enrichment later/isolated | Satisfied through provider abstraction |
| Non-AR fallback | Present |
| User-scoped history/chat/saved state | Present |

---

## 11. Conclusions and Future Development

### Summary

`History in AReality` is a substantial Android heritage application rather than a simple prototype screen. It demonstrates modern Android modular architecture, authored recognition, AR optional design, local-first catalogue storage, user-specific state, camera/QR/object workflows, map integration, story content, audio playback, offline asset infrastructure, and an AI enrichment boundary.

The strongest engineering choices are:

1. Clear module boundaries.
2. Strong separation between recognition metadata and story content.
3. Deterministic authored recognition for heritage targets.
4. Compose-led UI with AR contained behind an Android View and `ArEngine` abstraction.
5. Room-backed catalogue and account-scoped local state.
6. Testable use cases and repository abstractions.
7. Security-conscious handling of local data, network traffic, and AI boundaries.

### Recommended Future Development

#### Milestone A: Production AR Renderer

Replace or augment the current lightweight model-rendering path with a production renderer such as Filament/SceneView for GLB/glTF support. Add:

- Physically based material support.
- Animation clip playback.
- Model scaling/orientation metadata.
- Better occlusion and lighting.
- Device performance profiling.

#### Milestone B: Geospatial Outdoor Validation

Perform real-device tests around the authored outdoor site:

- Location permission rationale.
- VPS available/unavailable paths.
- Heading accuracy.
- Terrain, rooftop, WGS84, and local plane fallback anchors.
- Manual picker behaviour when confidence is weak.

#### Milestone C: Object Mode Maturity

Keep object mode as a suggestion feature unless an authored recognition dataset is added. Improve:

- Confidence thresholds.
- Explainable result cards.
- User confirmation flow.
- Local taxonomy.
- False-positive testing.
- Clear labelling that this is exploratory object information, not deterministic heritage recognition.

#### Milestone D: Production AI Provider

Add a backend-hosted AI provider rather than direct client-side model calls. Include:

- API authentication.
- Rate limits.
- Prompt logging with privacy controls.
- Moderation/safety checks.
- Structured output validation.
- Cost monitoring.
- Cache persistence.

#### Milestone E: Full Offline Mode

Move asset cache state into a more queryable source of truth if the app grows:

- Room table for asset status.
- Sync package versions.
- Incremental catalogue updates.
- Storage quota UI.
- Retry/backoff dashboards.

#### Milestone F: Accessibility and Localisation

Prepare for production users by adding:

- Complete string resource externalisation.
- Bulgarian and English locale resources.
- TalkBack testing.
- Dynamic font testing.
- High-contrast review.
- Accessibility labels for all custom controls.

#### Milestone G: Production Release Pipeline

Before Play Store release:

1. Add release signing configuration.
2. Restrict Maps/ARCore API keys by package and signing certificate.
3. Run release build with minification.
4. Add privacy policy and data deletion/export wording.
5. Add crash reporting/analytics with consent.
6. Run device compatibility matrix for camera, ARCore, maps, and location.
7. Run macrobenchmark startup and camera/AR performance tests.

### Final Assessment

The project is suitable for a graduation thesis as a modern Android software system with a clearly defined product domain, relevant architecture, real integrations, local data persistence, and testable business logic. It should be described as an implemented application with several academically bounded areas rather than as a fully hardened commercial release. The most important distinction is that deterministic heritage recognition and content access are implemented as authored flows, while object recognition and AI remain constrained enrichment or assistance layers.

