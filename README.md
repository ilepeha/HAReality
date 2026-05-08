# History in AReality - Milestones 1-5

Production-oriented Android project for a deterministic, story-driven heritage AR app.

## Table of Contents

- [Documentation Hub](#documentation-hub)
- [Product Vision Extension](#product-vision-extension)
- [Architecture](#architecture)
- [Project Tree](#project-tree)
- [Implemented Scope](#implemented-scope)
- [Camera Modes](#camera-modes)
- [How To Run](#how-to-run)
- [How To Test](#how-to-test)
- [Add More Targets](#add-more-targets)
- [Prepare Augmented Image Databases](#prepare-augmented-image-databases)
- [Geospatial Authoring](#geospatial-authoring)
- [Living-History Scenes](#living-history-scenes)
- [Offline Downloads](#offline-downloads)
- [AI Enrichment](#ai-enrichment)
- [Verification](#verification)
- [Next Hardening](#next-hardening)

## Documentation Hub

For role-based and task-based documentation, start at:

- [`docs/index.md`](docs/index.md)

Developer-first quick links:

- [`docs/getting-started.md`](docs/getting-started.md)
- [`docs/architecture-overview.md`](docs/architecture-overview.md)
- [`docs/testing-guide.md`](docs/testing-guide.md)
- [`docs/deployment-guide.md`](docs/deployment-guide.md)

## Product Vision Extension

The product vision extension document (`PROJECT_CONCEPT.md`) is referenced by the project text, but that file is not present in the current repository snapshot.
If needed, restore or recreate it as a separate product/roadmap artifact.

Locale defaults:
- Language: English (United Kingdom), `en-GB`
- Time zone assumption for authored operations: Europe/Sofia
- Current project date: 2026-05-04

## Architecture

This is a single-activity, multi-module Android app. Compose owns navigation, overlays, permission rationale, fallback UI, accessibility, and all normal story surfaces. ARCore is hosted behind a dedicated Android `View` boundary in `:core:ar`; the rest of the app talks to the renderer through `ArEngine`, keeping recognition, content loading, and rendering replaceable.

Clean Architecture boundaries:
- `feature:*`: Compose UI and ViewModels with immutable `StateFlow` UI state.
- `domain:*`: deterministic recognition, story, reenactment, and AI-enrichment use cases.
- `data:*`: Room, DataStore, WorkManager, CDN asset cache, and repository entry points.
- `core:*`: shared models, AR, media, design system, navigation, and testing utilities.

User data:
- Local account sessions are stored in DataStore with per-email account credentials and profile snapshots.
- Interaction history, saved items, and AI chat history are keyed by the signed-in email, so logging out clears the active session without exposing another user's local data.
- Chat history survives process death and app restarts for the same local account.

Recognition remains deterministic:
- Paintings and old photos use ARCore Augmented Images with curated image databases.
- Buildings and monuments are not generically recognised with computer vision.
- Outdoor sites use authored geospatial rules, location radius, heading/viewpoint checks, VPS/accuracy state, and manual fallback.
- AI enrichment never changes recognition, scene selection, or privileged actions.
- The app is AR Optional; unsupported devices still get catalogue and non-AR story details.

## Project Tree

```text
.
├── app
├── benchmark
├── core
│   ├── ar
│   ├── common
│   ├── designsystem
│   ├── media
│   ├── model
│   ├── navigation
│   ├── testing
│   └── ui
├── data
│   ├── assets
│   ├── content
│   └── location
├── domain
│   ├── recognition
│   └── story
├── feature
│   ├── arviewer
│   ├── discover
│   ├── home
│   ├── scanner
│   ├── settings
│   └── story
└── sync
```

## Implemented Scope

Milestone 1:
- Compose app shell, Navigation Compose, Hilt, Room catalogue, DataStore preferences, WorkManager scaffold, Media3 audio, and ARCore session wrapper.
- One painting target using Augmented Images: Mona Lisa.
- One monument target using manual selection plus plane/depth hit-test placement: Arc de Triomphe.
- AR overlay actions: Learn More, Listen, Show Map, Replay, Dismiss.
- Camera denial, AR unsupported/install/update, tracking loss, missing image DB, and non-AR fallback states.

Milestone 2:
- One authored outdoor geospatial site: St Alexander Nevsky Cathedral, Sofia.
- Fine location rationale with camera and location permission tracked independently, so non-geospatial AR remains available after location denial.
- Live `ViewpointProvider` for current device location, bearing when available, location age, and horizontal accuracy checks.
- ARCore geospatial capability checks, VPS availability checks, Earth tracking, and accuracy states.
- Heading/viewpoint candidate filtering with weak-confidence manual picker fallback.
- Terrain, rooftop, WGS84, and local plane fallback anchor strategy hooks.
- Map handoff through an external geo intent.

Milestone 3:
- `ReenactmentConfig`-driven living-history character scene for the Sofia site.
- Anchored placement near a recognised building/monument.
- Timeline parsing for animation clip, narration asset, and caption steps.
- Replay and dismiss actions, tracking-loss degrade, Room-backed safety radius metadata, optional spatial audio asset hook, and depth occlusion option.
- Main narrative remains screen-space Compose UI.

Milestone 4:
- Room remains the source of truth for metadata.
- CDN-backed asset cache with resumable partial downloads, checksum validation, safe cache-key handling, failure/retry states, and quota enforcement.
- Hilt-backed WorkManager asset download and sync entry points for prefetch assets.
- Offline playback path for cached audio and bundled text/model hook points.
- Optional Play Asset Delivery scaffold for later large packs.

Milestone 5:
- AI enrichment only, behind provider abstractions.
- Fake provider for tests, prompt templates, target-scoped cache keys, safety policy, and telemetry hooks.
- Supported enrichment kinds: summaries, narration drafts, translations, audience rewrites, and recognised-target Q&A.
- Structured suggested actions are limited to predefined app actions and cannot alter recognition or scene selection.

Current app shell hardening:
- The Camera / AR tab now opens a live CameraX preview instead of a placeholder.
- Camera modes are explicit: QR for deterministic QR rules, AR for authored target selection plus AR viewer handoff, and Object for suggestion-only visual labels that require user confirmation.
- Resolved camera targets can open the matching story or continue into the AR viewer.
- Global Search is backed by the Room catalogue and feature destinations instead of static mock rows; target results can open Story or AR directly.
- Interaction history, saved items, and chat history are scoped to the signed-in local email account and survive logout/login on the same device.
- App Settings are DataStore-backed rather than in-memory: theme, notifications, language, audio autoplay, offline mode, scanner diagnostics, and analytics consent survive app restarts.
- UI and navigation depend on `UserPreferencesRepository`, keeping ViewModels testable while `UserPreferencesStore` remains the DataStore implementation.
- `PostAuthScreens.kt` has been split by feature area: home chrome, nearby/map, world landmarks, chat, account, global search, history/saved/settings, and camera now live in separate files.

## Camera Modes

The Camera / AR tab is a full-screen camera surface with mode controls at the bottom.

QR mode:
- Uses CameraX frames and ML Kit barcode scanning for authored QR codes.
- A matched QR value is resolved through deterministic recognition rules.
- If a target resolves, the user can open Story or AR; no generic visual recognition is involved.
- The full Scanner screen remains available for manual QR input and diagnostics.

AR mode:
- Keeps the camera preview live, but disables expensive frame analysis in the home camera.
- The user chooses an authored target from the local catalogue or opens the AR viewer directly.
- Real AR placement, Augmented Images, geospatial checks, anchors, and story overlay remain behind the AR viewer and `ArEngine` boundary.

Object mode:
- Runs local visual labels only as suggestion signals for already-authored targets.
- It never auto-selects a story or changes recognition/scene selection by itself.
- The user must confirm the suggested authored target before opening Story or AR.

## How To Run

1. Open this folder in the latest stable Android Studio.
2. Use JDK 17.
3. Let Android Studio install Android SDK Platform 36.1 and Build Tools 36 if prompted.
4. Build the debug app:

```bash
./gradlew :app:assembleDebug
```

5. For Geospatial testing, provide an ARCore API key at build time:

```bash
./gradlew :app:assembleDebug -PHERITAGE_ARCORE_API_KEY=your_api_key
```

The app still builds without this property, but the Device Readiness screen will mark Geospatial as not configured.

6. For **Maps SDK** tiles on Home and the nearby-places screen, enable the Maps SDK for Android in Google Cloud and pass a key at build time (separate from the ARCore key unless you reuse the same project):

```bash
./gradlew :app:assembleDebug -PHERITAGE_MAPS_API_KEY=your_maps_key
```

Without this property, the map areas show a short setup hint instead of map tiles.

7. Run `:app` on a physical ARCore-capable Android device for camera, Augmented Images, hit-test placement, and geospatial testing.

8. Open **Readiness** from the home screen before testing outdoors. It checks ARCore runtime availability, camera permission, fine-location permission, network availability, the Geospatial API key manifest entry, and whether the sample Augmented Image database is bundled.

Unsupported devices can still browse the Room-backed catalogue and open non-AR story details.

## How To Test

Focused JVM tests:

```bash
./gradlew :data:content:testDebugUnitTest \
  :data:assets:testDebugUnitTest \
  :domain:recognition:testDebugUnitTest \
  :domain:story:testDebugUnitTest \
  :feature:arviewer:testDebugUnitTest \
  :feature:settings:testDebugUnitTest
```

Compose instrumentation overlay test:

```bash
./gradlew :feature:arviewer:connectedDebugAndroidTest
```

AR testing notes:
- Use physical ARCore-certified devices for tracking, depth, hit-tests, and Geospatial API behaviour.
- Android Emulator AR support is limited and device-image dependent.
- Geospatial tests need location permission, network access, Google Play Services for AR, and a VPS-supported outdoor area.
- The Device Readiness screen is a pre-flight helper only. Final VPS availability and Earth tracking accuracy are still checked inside the AR viewer session.
- Future regression support should add ARCore recording/playback hooks at the `ArEngine` boundary.
- `:core:ui` contains a screenshot-test-ready surface helper for future screenshot tooling.

Suggested smoke path:
1. Open catalogue and story details on any device.
2. Register and verify a local account, send a chat message, log out, log back in, and confirm the chat/history belong to that account.
3. Open Camera / AR and confirm the live preview starts after camera permission is granted.
4. Switch between QR, AR, and Object modes from the camera tab.
5. From QR mode, open the full scanner, resolve a target, then open both Story and AR from the scanner result actions.
6. Deny camera permission and confirm non-AR fallback remains usable.
7. Place the Arc de Triomphe marker with local plane or depth hit-test.
8. Scan the Mona Lisa reference after bundling `louvre_paintings_m1.imgdb`.
9. Test the Sofia Geospatial flow outdoors with fine location, internet, an ARCore API key, and VPS availability.
10. Move away from the Sofia site and confirm the manual picker appears.

## Add More Targets

1. Add `TargetEntity` rows in `data/content/seed/SeedData.kt`.
2. Add deterministic `RecognitionRuleEntity` rows:
   - `AugmentedImage` for curated paintings/photos.
   - `PlanePlacement` and `ManualSelection` for local authored monuments.
   - `GeospatialSite` for outdoor buildings/monuments.
3. Add `SceneEntity`, `BodyBlockEntity`, `MediaAssetEntity`, `AppActionEntity`, `ExternalReferenceEntity`, and optional `ReenactmentConfigEntity` rows.
4. Link target `recognitionRuleIds`, `defaultSceneId`, and `externalReferenceIds`.
5. Keep business logic out of composables. Expose behaviour through repositories, use cases, and ViewModels.

## Prepare Augmented Image Databases

The sample painting rule expects:

```text
app/src/main/assets/ar/louvre_paintings_m1.imgdb
```

Prepare databases outside the app with `arcoreimg`:

```bash
arcoreimg build-db \
  --input_image_list_path=louvre_paintings_m1_images.txt \
  --output_db_path=louvre_paintings_m1.imgdb
```

Example image list entry:

```text
mona_lisa_reference|/absolute/path/mona_lisa_reference.jpg|0.53
```

Guidelines:
- Keep databases venue-specific or collection-specific.
- Include physical width metadata when known.
- Run `arcoreimg eval-img` during content authoring and exclude poor-quality image targets.
- Disable Augmented Images when scanning geospatial sites or placing local anchors.

## Geospatial Authoring

The sample site is St Alexander Nevsky Cathedral in Sofia:

```text
Target: building_alexander_nevsky_cathedral
Rule: rule_nevsky_geospatial
Latitude: 42.6958
Longitude: 23.3329
Radius: 120 m
Heading centre: 270 degrees
Heading tolerance: 85 degrees
Preferred placement: TerrainAnchor
Fallbacks: DepthHitTest, ManualSelection
```

Flow:
- Request `ACCESS_FINE_LOCATION` only when starting an outdoor geospatial site.
- Use the live device viewpoint from `:data:location`; authored coordinates are never treated as the visitor's position.
- Check device support and required VPS availability before placing a geospatial anchor.
- Resolve candidates from authored radius, current location accuracy, and heading/viewpoint constraints.
- If confidence is weak, show manual candidates instead of guessing.
- Prefer terrain or rooftop anchors when supported; fall back to WGS84 or local plane placement when accuracy or capability is insufficient.

## Living-History Scenes

Character scenes are driven by `ReenactmentConfigEntity` and parsed by `ParseReenactmentTimelineUseCase`.

The Sofia sample uses:
- `model_the_kiss_relief_obj` as the bundled living-history model asset.
- Animation clips: `idle`, `gesture_left`, `point_to_facade`.
- Timeline rows shaped as `offsetMs:animationClipId:narrationAssetId:caption`.
- `DepthWhenAvailable` occlusion and a configurable safety radius.

The current renderer hook is intentionally lightweight. Replace `NoOpCharacterSceneRenderer` with a Sceneform/Filament/custom renderer adapter later without changing recognition or story loading.

## Offline Downloads

Metadata remains in Room. Assets use `AssetDownloadRepository`:
- `Prefetch` assets are queued from `SyncEntrypoint`.
- `.part` files support resumable downloads only when the CDN returns HTTP 206; otherwise the partial is discarded and restarted.
- SHA-256 checksums are required for prefetch assets and validated before files become available offline.
- Failed downloads retry through WorkManager.
- Cache quota enforcement evicts oldest completed files.
- Bundled `asset:///` audio, text, and transcript assets are considered offline. The milestone build includes `asset:///audio/sample-guide.wav` and `asset:///transcripts/nevsky-en-gb.txt` so the Listen path and story transcript path can be smoke-tested without a CDN.

Play Asset Delivery is represented by `PlayAssetDeliveryStrategy` only as an optional future path for large asset packs.

## AI Enrichment

The in-app Chat surface uses a local, deterministic assistant for app help. Production AI must be connected through a target-scoped domain provider or backend proxy; provider API keys are not embedded into Android client builds.

AI is isolated in `domain/story/ai`:
- `AiEnrichmentProvider` is the provider boundary.
- `FakeAiEnrichmentProvider` is bound for tests and local scaffolding.
- `AiPromptTemplates` prepares target-scoped prompts from already resolved catalogue content.
- `AiEnrichmentCache` caches by target, scene, locale, audience, kind, and question.
- `AiSafetyPolicy` blocks attempts to identify targets, alter recognition, unlock flows, or choose privileged actions.
- `AiTelemetrySink` is the hook for request/result observability.

Any production provider must return structured results with only `AiActionKind` values already defined by the app. AI may enrich content; it must not recognise targets or choose scenes.

## Verification

Verified locally:

```bash
./gradlew :app:assembleDebug --no-daemon
./gradlew testDebugUnitTest --no-daemon
./gradlew :feature:home:testDebugUnitTest :app:assembleDebug --no-daemon
./gradlew :feature:settings:testDebugUnitTest :feature:scanner:compileDebugKotlin --no-daemon
./gradlew :data:content:testDebugUnitTest :data:assets:testDebugUnitTest :domain:recognition:testDebugUnitTest :domain:story:testDebugUnitTest :feature:arviewer:testDebugUnitTest :feature:settings:testDebugUnitTest --no-daemon
./gradlew :feature:arviewer:compileDebugAndroidTestKotlin --no-daemon
./gradlew :feature:scanner:compileDebugKotlin :app:compileDebugAndroidTestKotlin --no-daemon
./gradlew :sync:compileDebugKotlin :data:location:compileDebugKotlin --no-daemon
```

Connected AR/Compose instrumentation was not run here because it requires a device.

## Next Hardening

- Replace the placeholder model CDN URL with signed production URLs and real checksums, or bundle a small valid GLB for offline character-renderer development.
- Add real GLB/animation rendering behind `CharacterSceneRenderer`.
- Add ARCore recording/playback tests for geospatial and tracking-loss regressions.
- Add production AI provider bindings only after privacy, safety, and telemetry policies are approved.
