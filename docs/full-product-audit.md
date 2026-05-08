# Full Product Audit Report

Back to [Documentation Index](./index.md)

## 1. Executive Summary

`History in AReality` has a strong product foundation: deterministic recognition, clean module boundaries, and AR-optional UX that preserves non-AR value. The largest stability and retention risks are concentrated in AR runtime complexity, in-app AR model loading strategy, and a few hard-fail data/navigation assumptions.

For the next 90 days (stability-first, solo-developer capacity), the best strategy is:

1. Reduce crash/ANR risk in AR + content mapping paths.
2. Improve AR/Map reliability communication and fallback UX.
3. Strengthen CI/test gates to prevent regression escape.
4. Add minimal analytics instrumentation to observe reliability and retention.

## 2. Overall Application Evaluation

| Dimension | Score (10) | Assessment |
|---|---:|---|
| Product clarity | 8.0 | Strong deterministic AR narrative and authored-content strategy |
| UX flow quality | 6.8 | Good structure, but AR/Map readiness friction remains high |
| Performance | 6.2 | Camera/AR pipeline is heavy; in-app model loading path is risky |
| Architecture | 7.6 | Multi-module layering is solid; some module drift and large files |
| Security/privacy | 7.1 | Good local secrets handling and encrypted preferences; still client-side key exposure constraints |
| Reliability/stability | 6.0 | AR and data-mapping hard-fail points can impact production stability |
| Scalability (technical) | 6.5 | Reasonable for current scope, but needs stronger guardrails for growth |
| QA/CI maturity | 6.4 | Good baseline, but soft coverage gates and emulator-heavy CI risks |
| Growth readiness | 5.4 | Minimal analytics currently blocks evidence-driven iteration |
| Monetization readiness | 4.8 | Not monetized yet; value-loop and instrumentation must come first |

## 3. Key Issues

1. **AR reliability hotspot concentration** in `:core:ar` and `feature/arviewer`.
2. **Potential ANR risk** from synchronous local model loading and parsing in in-app AR flows.
3. **Hard-fail data assumptions** (`requireNotNull`, `checkNotNull`, enum `valueOf`) across story/content paths.
4. **AR/Map readiness friction** likely harms trust and early retention.
5. **Coverage gate softness** (warning-only) and emulator-based CI variance.
6. **Analytics gap** prevents precise retention and funnel optimization.

## 4. UX/UI Audit

### Main Friction Findings

| Issue | Business Impact | Priority | Complexity | Expected Impact | Concrete Implementation |
|---|---|---|---|---|---|
| Auth route is always start destination before session routing | Perceived startup friction and trust dip | Medium | Medium | Medium | Add authenticated start-routing gate before rendering auth screen |
| Device Readiness is nested in settings path | Users may test AR without preflight checks and fail | High | Low | High | Add explicit home CTA: `Run Device Readiness` near Camera/AR |
| Map fallback is informative but static | Users may not know exact next action | High | Low | Medium | Add actionable fallback buttons: `Grant location`, `Open key setup docs`, `Retry` |
| In-app AR “experimental” fallback appears after multiple failures | Recovery can feel late | High | Medium | High | Trigger adaptive guidance earlier using diagnostics and per-device reliability memory |
| Nearby places are static landmark seeds | Lower perceived relevance for diverse users | Medium | Medium | Medium | Add “dynamic authored nearby content” source and label static seed mode |

### UX Flow Diagram (Current)

```mermaid
flowchart TD
    appStart[AppStart] --> authRoute[AuthRoute]
    authRoute -->|authenticated| home[Home]
    home --> cameraAr[CameraAR]
    home --> nearbyMap[NearbyMap]
    home --> appSettings[AppSettings]
    appSettings --> readiness[DeviceReadiness]
    cameraAr --> arViewer[ArViewer]
    cameraAr --> inAppAr[InAppAr]
    arViewer --> storyDetail[StoryDetail]
    nearbyMap --> placeSelection[PlaceSelection]
```

## 5. Performance Audit

### Bottlenecks

| Issue | Impact | Priority | Complexity | Proposed Fix |
|---|---|---|---|---|
| Synchronous OBJ read/parse in in-app AR load path | ANR/jank risk on large assets | Critical | Medium | Offload to `Dispatchers.IO`, add progressive load state + timeout + size guard |
| Camera analyzer workload in home camera mode | Frame drops, battery cost | High | Medium | Introduce adaptive analyzer cadence tied to thermal/perf state |
| Heavy AR frame loop responsibilities in one engine class | Hard to optimize and isolate faults | High | High | Split `ArCoreEngine` by concern: session lifecycle, geospatial, rendering, scanner |
| Cache quota scan is O(n) walk/sort | Potential background stutter on large cache | Medium | Low | Incremental quota ledger + periodic maintenance worker |

### Performance/Scalability Recommendations

- Add `Startup` and screen transition metrics (`Auth`, `Home`, `CameraAR`, `InAppAr`).
- Add frame-time and placement-latency telemetry (dev + release safe sampling).
- Add model asset size budgets and reject oversize in-app assets before load.

## 6. Architecture Audit

### Strengths

- Clear module boundaries (`feature/domain/data/core`).
- Deterministic recognition architecture is product-safe and testable.
- AR optional fallback preserves product usefulness on unsupported devices.

### Weaknesses

| Issue | Priority | Complexity | Why It Matters |
|---|---|---|---|
| Very large classes in AR and camera flows | High | High | Raises defect density and slows safe changes |
| `:feature:discover` exists in settings but not app dependency graph | Medium | Low | Indicates architecture/product drift |
| Multiple hard-fail conversions from persistence to domain | High | Medium | Corrupt/legacy data can crash user flows |

### Concrete Architecture Improvements

1. Introduce `SafeDomainMapper` layer that returns `Result`/sealed errors instead of throwing.
2. Decompose AR stack into:
   - `ArSessionCoordinator`
   - `ArGeospatialCoordinator`
   - `ArRenderCoordinator`
   - `ArSignalScanner`
3. Add runtime feature flag service (in DataStore) for AR experiments and graceful rollback.

## 7. Security Audit

### Findings

| Area | Current State | Risk | Priority | Action |
|---|---|---|---|---|
| API keys in manifest placeholders | Properly resolved from local/env properties | Key misuse if cloud restrictions are weak | High | Enforce package/signing restrictions; add setup checklist validation |
| Local credentials and profile storage | Uses encrypted shared preferences + DataStore | Device compromise still exposes local context | Medium | Add optional device auth gate for sensitive actions |
| Remote asset download | HTTPS + host allowlist | Integrity and abuse risk still depends on strict checks | Medium | Extend signed URL policy and expiry validation |
| Backup/cleartext settings | `allowBackup=false`, cleartext disabled | Good baseline | Low | Keep as-is |

### Additional Hardening

- Add integrity checks for all remote model/audio assets (checksum required, fail closed).
- Add request throttling policies for auth retry and geospatial probing events.
- Create security runbook in docs for key rotation and incident response.

## 8. Scalability Audit

### Technical Scalability

| Concern | Current | Risk | Priority | Recommendation |
|---|---|---|---|---|
| AR state and rendering scalability | Monolithic runtime class | Hard to evolve under increasing feature count | High | Coordinator split + typed event bus boundaries |
| Test scalability | Good baseline but uneven distribution | Slower confidence as code grows | High | Mandatory critical-suite matrix per module |
| CI scalability | Emulator-heavy paths on macOS | Cost/flakiness growth | High | PR fast lane + nightly extended lane + flaky quarantine policy |

## 9. Code Quality Audit

### Key Code Smells

| Smell | Example Area | Priority | Recommendation |
|---|---|---|---|
| Hard-fail assertions in runtime paths | Story/content mapping and viewmodel init | High | Replace with recoverable domain errors and UX fallback states |
| Oversized composable/viewmodel files | CameraAR and InAppAR areas | High | Split into UI state reducer + action handlers + render modules |
| Enum `valueOf` deserialization fragility | Room mapper conversion | High | Introduce safe enum parsing with fallback + telemetry |
| Partial governance in docs vs enforcement | Tests/gates documented, not fully enforced | Medium | Convert standards into CI checks and PR template |

## 10. Product Growth Audit

### Current Constraints

- No reliable analytics stack means retention and funnel optimization are mostly guesswork.
- Reliability pain in AR/Map path likely suppresses habit formation.

### Growth Improvements (Stability-Aligned)

1. Add event instrumentation for core funnel:
   - `auth_success`
   - `camera_ar_opened`
   - `device_readiness_passed`
   - `in_app_ar_place_success`
   - `map_tile_ready`
2. Add reliability trust loop:
   - preflight readiness CTA
   - contextual fallback guidance
   - immediate “what to do next” action.
3. Improve first-session flow:
   - guided AR check
   - one successful non-AR story outcome
   - one successful AR or map action.

## 11. Monetization Audit

### Current State

- Not monetized. Right decision for current phase because reliability/retention foundation is not yet mature.

### Staged Monetization Readiness

| Stage | Goal | Recommendation |
|---|---|---|
| Pre-monetization | Reliability and trust | Stabilize AR/Map flows and capture event baselines |
| Readiness | Value packaging | Define premium narratives, guided routes, downloadable packs |
| Early monetization | Low-friction model | Consider freemium content packs only after D7 retention baseline improves |

## 12. Prioritized Improvements

| ID | Improvement | Category | Priority | Complexity | Expected Impact |
|---|---|---|---|---|---|
| P1 | Move in-app model loading off main-sensitive path with timeout/size guard | Performance/Stability | Critical | Medium | Very high |
| P2 | Replace runtime hard-fail assertions with recoverable error states | Reliability/Architecture | Critical | Medium | Very high |
| P3 | Add Home-level Device Readiness CTA before AR launch | UX/Stability | High | Low | High |
| P4 | Add safe enum parser for DB-to-domain mapping | Reliability/Data | High | Medium | High |
| P5 | Split AR engine into coordinator components | Architecture/Scalability | High | High | High |
| P6 | Enforce hard CI gate for critical test suite (not warning-only) | QA/CI | High | Medium | High |
| P7 | Add sampled runtime telemetry for AR placement and map readiness | Growth/Stability | High | Medium | High |
| P8 | Add adaptive analyzer throttle strategy in camera mode | Performance | Medium | Medium | Medium-high |
| P9 | Resolve module drift (`feature:discover` integration decision) | Architecture/Product | Medium | Low | Medium |
| P10 | Establish security/key rotation runbook | Security/Operations | Medium | Low | Medium |
| P11 | Add accessibility pass for AR fallback actions and map messages | Accessibility/UX | Medium | Low | Medium |
| P12 | Introduce staged monetization experiment framework | Growth/Monetization | Low | Medium | Long-term |

## 13. Quick Wins

1. Add prominent `Run Device Readiness` button in Home.
2. Add retry + action buttons in map fallback panel.
3. Guard story/content null cases with user-facing fallback messages.
4. Make critical coverage/test checks visible in PR summary.
5. Add simple event logging layer for key reliability funnel points.

## 14. High-Impact Roadmap

### 7 Days

- Ship Home readiness CTA and map fallback action buttons.
- Patch hard-fail story/content paths to recoverable errors.
- Add AR placement success/failure telemetry events.
- Define and publish release-blocking test suite in CI checks.

### 30 Days

- Move in-app model load/parse fully off UI-sensitive path with limits.
- Add safe enum/data mapper with migration-tolerant behavior.
- Improve camera analyzer scheduling strategy.
- Enable hard CI gate for critical suite + coverage floor for critical modules.

### 90 Days

- Refactor AR engine into coordinators and isolate responsibilities.
- Add resilience layer for geospatial failure orchestration.
- Introduce reliability dashboards (crash-free, placement success rate, readiness pass rate).
- Begin monetization readiness experiments only if stability KPIs improve.

## 15. Refactoring Plan

### Phase A: Safety Refactors (Low/Medium complexity)

- Replace `requireNotNull`/`checkNotNull` runtime assumptions with typed `Result` errors.
- Add mapper-safe enum parsing utility and fallback defaults.
- Introduce `UiErrorMapper` for consistent user-facing recovery messages.

### Phase B: Structural Refactors (Higher complexity)

- Break `ArCoreEngine` into smaller orchestrators.
- Split large camera and in-app AR screen files into reducer + effect handlers + UI surface files.
- Add module integration review (`feature:discover` decision and cleanup).

## 16. Recommended Stack Improvements

| Area | Current | Recommendation |
|---|---|---|
| Coverage tooling | Kover warning-only | Keep Kover, move critical modules to fail-on-threshold |
| Runtime telemetry | Minimal | Add lightweight analytics abstraction with offline queue |
| Crash diagnostics | Basic logs | Add production crash and ANR reporting pipeline |
| Performance tracing | Ad-hoc | Add startup and AR placement tracing markers |
| CI orchestration | PR + nightly lanes | Add explicit critical lane + flaky quarantine automation |

## 17. Final Strategic Recommendations

1. **Reliability before expansion:** stabilize AR/Map reliability loop before adding significant new feature scope.
2. **Treat AR as capability tier:** design explicit “best effort” and “fallback” pathways so users always succeed.
3. **Convert docs into enforcement:** standards exist; now encode them in CI/PR policy.
4. **Instrument now, optimize next:** without event baselines, optimization remains speculative.
5. **Solo-dev leverage:** prioritize small, high-confidence improvements (P1-P4, P6, P7) before large refactors.

## KPI Targets (Suggested)

| KPI | Baseline | 30-Day Target | 90-Day Target |
|---|---|---|---|
| Crash-free sessions | Unknown | >= 99.3% | >= 99.6% |
| In-app AR placement success | Unknown | +20% over baseline | +35% over baseline |
| Readiness preflight completion | Unknown | >= 50% of AR attempts | >= 70% of AR attempts |
| CI flaky failure rate | Unknown | < 5% | < 2% |
| D7 retention (overall) | Unknown | establish baseline | +10-15% vs established baseline |
