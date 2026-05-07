# History in AReality - Expanded Project Concept

## 1) Mission

`History in AReality` is an Android AR application that turns real-world cultural objects into interactive learning moments.
The project demonstrates practical AR, where digital overlays are used to improve understanding, memory, and emotional connection, not only visual entertainment.

Core question:

> How can augmented reality genuinely improve the everyday mobile experience?

The project answers this by combining deterministic recognition, contextual storytelling, and optional AI support in a clear, low-friction mobile flow.

## 2) Product Positioning

- **Primary value**: make historical and cultural information easier to discover and remember on location.
- **Differentiator**: practical AR with guided educational outcomes, not generic effects.
- **Design principle**: "Understand first, wow second."
- **Access principle**: users can continue without registration and still use core AR capabilities.

## 3) Problem Statement

Current guides (labels, brochures, static web pages) are often disconnected from place and context.
Users must map abstract text to physical objects on their own, which reduces engagement and recall.
`History in AReality` solves this by attaching interpretation directly to the viewed object through camera-based interaction.

## 4) Target Segments and Use Cases

### A. Tourists
- Fast contextual info at monuments and buildings.
- Multilingual summaries and optional audio guide.
- Route-based AR city walks.

### B. Students and Teachers
- Lesson-aligned object exploration.
- Short quizzes after each scene for reinforcement.
- Classroom and museum activity mode through QR/NFC triggers.

### C. Museums and Cultural Institutions
- Reusable scene templates for exhibits.
- Controlled publishing of object narratives.
- Hybrid recognition approach (visual + QR/NFC) for reliability.

### D. Families and Casual Learners
- Child-friendly narratives and simplified language mode.
- Optional character-based storytelling.
- Gamified discovery without mandatory account creation.

## 5) Product Scope (Functional)

### 5.1 Access and Identity
- Sign in / registration for saved progress and personal history.
- Guest mode for immediate use.
- Optional profile preferences: language, audio autoplay, quiz difficulty.

### 5.2 Recognition Layer
- AI/computer vision for curated targets.
- QR scan fallback for difficult objects and controlled environments.
- Optional NFC support for museum and school deployments.

### 5.3 AR Experience Layer
- Scene composition: 3D model, caption cards, reconstructions, timeline snippets.
- Anchoring near the recognized object.
- Minimal interface during camera view; secondary actions in hidden or collapsible menu.

### 5.4 Interpretation Layer
- Object information cards (date, creator, context, relevance).
- Audio introduction (short form, 30-90 seconds).
- Optional long-form deep dive.

### 5.5 Interactive Learning Layer
- AI chat constrained to recognized target context.
- Optional quiz after content exploration.
- Progressive challenge levels (easy, medium, expert).

### 5.6 Discovery Layer
- Nearby places list/map.
- AR historical tours (multi-stop path).
- "Time portal" scenes for before/after reconstructions.

## 6) Non-Functional Requirements

- **Clarity**: first-time users should reach first AR scene in under 60 seconds.
- **Reliability**: deterministic scene routing for recognized target IDs.
- **Performance**: smooth camera/AR rendering on supported mid-tier devices.
- **Accessibility**: readable typography, audio alternatives, high-contrast UI.
- **Offline tolerance**: previously cached scenes/cards/audio available without network.
- **Privacy**: explain camera/location usage clearly; avoid unnecessary data retention.

## 7) Suggested MVP Definition

The MVP should prove educational value and product usability with minimal risk.

### MVP Content Scope
- 10 curated targets total:
  - 4 monuments/buildings
  - 3 artworks
  - 2 archival photos
  - 1 QR-first target
- 1 city pilot route (5 stops).

### MVP Feature Scope
- Guest access + optional sign in.
- Camera recognition + QR fallback.
- AR overlay with info card and one interactive element.
- Audio introduction from compact hidden menu.
- AI chat with strict target-scoped answers.
- Quiz module (3-5 questions per target).

### MVP Exclusions (for later)
- Full social features.
- Complex user-generated content.
- Broad uncontrolled object recognition.
- Multi-user synchronized AR.

## 8) User Journey (Reference Flow)

1. User opens app.
2. Login/Register/Continue as guest.
3. User points camera at object or scans QR.
4. Target is resolved to known content ID.
5. AR scene appears with short contextual overlay.
6. User opens details card and optional audio.
7. User asks follow-up in AI chat.
8. User completes optional short quiz.
9. App offers next nearby object or tour continuation.

## 9) Content System Blueprint

To scale beyond prototype, content should be modular and CMS-friendly.

### Core Content Entities
- `Target` (real-world object identity)
- `RecognitionRule` (image/QR/geospatial logic)
- `Scene` (AR composition and sequence)
- `NarrativeBlock` (text/audio script parts)
- `QuizSet` (questions and answers)
- `ChatContext` (safe grounding snippets)

### Authoring Workflow
1. Curator creates target record.
2. Adds recognition rules and confidence thresholds.
3. Attaches scene assets and narrative blocks.
4. Adds quiz and AI chat grounding notes.
5. Reviews in staging environment.
6. Publishes to production content channel.

## 10) AI Strategy (Safe and Useful)

AI should enrich explanations, not control core app behavior.

- AI can summarize, translate, adapt tone, and answer contextual questions.
- AI must not select target identity, override scene mapping, or trigger privileged flows.
- AI answers must remain constrained to approved historical context and safety policy.
- Include source-backed snippets for institutional trust where possible.

## 11) UX Principles

- **Progressive disclosure**: show essential info first; advanced options on demand.
- **One clear action at a time**: avoid button overload in AR view.
- **Natural language, short cards**: simple wording for broad audience.
- **Low-latency feedback**: immediate confirmation after scan/recognition.
- **Respect environment**: readable in outdoor light and crowded spaces.

## 12) Technical Architecture Direction

Current modular Android structure is strong and can support scale.
Recommended expansion path:

- Keep recognition deterministic with explicit target IDs.
- Use provider abstraction for AI and external services.
- Maintain Room/content seed + remote sync hybrid model.
- Add telemetry for recognition success, drop-off points, and quiz completion.
- Keep AR renderer replaceable via stable engine boundary.

## 13) Measurement Framework (KPIs)

### Product Value Metrics
- Time to first meaningful scene.
- Session completion rate (recognition -> learn -> quiz).
- Average number of objects explored per session.
- Return rate by 7-day and 30-day cohorts.

### Educational Metrics
- Quiz completion and score improvements.
- User-reported perceived understanding.
- Recall uplift in follow-up mini checks (optional research mode).

### Experience Quality Metrics
- Recognition success/failure ratio.
- AR load time and frame stability.
- AI chat satisfaction and fallback frequency.

## 14) Risks and Mitigation

- **Recognition failures** -> QR/NFC fallback and manual target picker.
- **AR device variability** -> readiness checks + non-AR content path.
- **Content quality inconsistency** -> curator templates and review workflow.
- **UI overload** -> hidden secondary controls and concise default overlays.
- **Trust/safety concerns with AI** -> constrained prompts, policy checks, and logging.

## 15) Roadmap (Suggested)

### Phase 1 - Pilot (4-8 weeks)
- Finalize MVP target set and first city route.
- Ship guest flow, recognition, AR card, audio, quiz basics.
- Conduct small real-world usability testing.

### Phase 2 - Validation (8-12 weeks)
- Add AI chat grounding and multilingual support.
- Improve analytics and educational outcomes dashboard.
- Expand to museum-ready QR/NFC deployment kit.

### Phase 3 - Scale
- CMS authoring portal for partner institutions.
- Multi-city content packs.
- Advanced reconstructions and thematic tours.

## 16) Research and Validation Plan

- **Usability tests**: tourists, students, museum visitors.
- **Field testing**: outdoor lighting, noise, crowd, and connectivity conditions.
- **A/B checks**: hidden-menu vs visible controls, short vs long cards.
- **Educational validation**: compare understanding with/without AR flow.

## 17) Deliverables for Academic/Project Defense

- Problem statement and motivation.
- System architecture and data flow.
- MVP demonstration with at least one end-to-end scenario.
- User testing methodology and findings.
- KPI baseline and improvement plan.
- Limitations, ethical considerations, and future work.

## 18) Extended Vision

`History in AReality` can evolve from a prototype into a content platform where cities, museums, and schools publish localized AR learning experiences with reusable templates.
The long-term value is not only in rendering 3D scenes, but in making place-based knowledge accessible, emotionally resonant, and educationally effective for everyday users.

## 19) Recognition Rollout Preset Matrix

Recognition remains deterministic. Camera labels are allowed only as suggestion signals for authored targets, and the app must not auto-select scenes from generic object labels.

### Preset A - Deterministic Baseline
- `HERITAGE_CAMERA_RECOGNITION_STRONG_THRESHOLD=0.72`
- `HERITAGE_CAMERA_RECOGNITION_SOFT_THRESHOLD=0.50`
- QR, ARCore Augmented Images, authored geospatial rules, and manual target selection are enabled.
- Recommended for demos, QA, and production baseline.

### Preset B - Stricter Suggestions
- `HERITAGE_CAMERA_RECOGNITION_STRONG_THRESHOLD=0.78`
- `HERITAGE_CAMERA_RECOGNITION_SOFT_THRESHOLD=0.58`
- Visual suggestions appear less often and still require explicit user confirmation.
- Recommended when false positives are more costly than missed suggestions.

### Preset C - Discovery-Friendly Suggestions
- `HERITAGE_CAMERA_RECOGNITION_STRONG_THRESHOLD=0.68`
- `HERITAGE_CAMERA_RECOGNITION_SOFT_THRESHOLD=0.45`
- Visual suggestions appear more often, but scene routing still requires confirmation.
- Recommended only for guided internal testing with authored content.

### Example Build Command

```bash
./gradlew :app:assembleDebug \
  -PHERITAGE_CAMERA_RECOGNITION_STRONG_THRESHOLD=0.72 \
  -PHERITAGE_CAMERA_RECOGNITION_SOFT_THRESHOLD=0.50
```

### Tuning Guidance
- Raise `HERITAGE_CAMERA_RECOGNITION_STRONG_THRESHOLD` when suggestions feel too eager.
- Raise `HERITAGE_CAMERA_RECOGNITION_SOFT_THRESHOLD` to reduce noisy suggestions.
- Keep generic camera labels suggestion-only; deterministic target resolution must still come from authored QR, Augmented Images, geospatial rules, plane placement, or manual selection.
