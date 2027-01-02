# TASKS.md — AI Companion Mod

## Batch 4A–5 — threat-only shield and mob tactics — 2026-12-27
- [x] **Batch 4A — shield policy tests:** updated only `CombatShieldPolicyTest.java` for zero-tick threat-only shielding, immediate lowering and magic suppression. Final code/test head `d1cca99301b182d2928e5c2a4ae37b3edbd23597` passed PR #15 run `53264863280`.
- [x] **Batch 4B — mob tactics:** updated only `CombatTacticsController.java` and `CombatMobTacticsPolicy.java`; final head `12941c7a4ac65e82f25f1922a5fa25fef71c0943` passed PR #15 run `53265350204`. The legacy kite policy remains compatible and Ravager has its own `2.6`-block threshold.
- [x] **Batch 5A — architecture and tasks:** this commit changes only `ARCHITECTURE.md` and `TASKS.md`. Its exact-head CI is checked before the separate single-file `CHANGELOG.md` commit; no result is claimed here before that check.
- [ ] **Batch 5B — changelog and final verification:** update only `CHANGELOG.md`, push and report the final exact-head CI result. PR #15 must remain open, draft and unmerged. Local Java/Gradle, runtime, GameTest, measured-TPS and zero-hit validation remain unavailable.

## B19–B34 — weighted terrain search, climbables and route safety — 2026-12-27
- [x] **B19 — JUnit regressions:** added empty/nonpositive budget and immutable empty-route coverage before the implementation batches.
- [x] **B20 — Weighted A*:** added `WeightedAStarPolicy` with `f=g+1.35h`, applied it to initial and successor queue entries, raised the terrain expansion budget to `6000`, and covered the score/budget boundaries.
- [x] **B21 — A* telemetry:** async workers record elapsed nanoseconds in `Result`; the consuming thread forwards them to `DebugLogger.astarMs` without losing worker timing to a worker `ThreadLocal`.
- [x] **B22 — `nodes=0` protection:** null/empty fallback refresh and queued-route consumers now guard missing routes; focused regressions cover both cases.
- [x] **B23–B28 — climbable and doorway behavior:** shared climbable recognition covers ladders, scaffolding and vine variants in terrain search, vanilla routing, snapshots and clearance; vertical/cardinal climb edges and wooden-versus-iron door/trapdoor state regressions are included.
- [x] **B29–B33 — focused coverage and records:** weighted-score, async-timing, empty-route, vine-route and doorway tests are committed in two-file batches. This commit updates only `ARCHITECTURE.md` and `TASKS.md`.
- [x] **B34 — final exact-head CI:** code/test head `7af54f4e90af32efe0169340264ba4e57e4b214f` passed PR #15 run `53250441365`; documentation head `b8c8acb808e017fbac5c07815e14775794251bec` also passed run `53250595308` with build and mod-JAR upload. This audit-only TASKS update is the last documentation change; its exact-head CI result is reported separately. PR #15 remains draft and unmerged. Remote CI is not runtime, TPS, GameTest or zero-hit validation.

## Route continuity, continuous terrain and reactive combat — 2026-12-27
- [x] **Batch 1–4 — route retention and progression:** double-buffered async route retention, passed-node projection/`0.85` radius advance, removal of intermediate node braking, rear-steering guard, shortest-arc sprint and forward continuation after partial routes.
- [x] **Batch 5–9 — terrain surfaces and costs:** physical collision-top heights, `0.60` auto-step, `0.60–1.25` early jump, `>1.25` rejection, `0.62` gap predicate, stair/slab `0.75` versus jump `2.4` costs, strict diagonal shoulders and valid stair-flight A* transitions.
- [x] **Batch 10–14 — shield and combat loop:** five-tick shield warmup, 90-degree alignment, `4.2`-block pre-raise proxy, direct attacker aim, counter-only lowering at `>=0.90`, decoupled ready attacks, `reach - 0.2` reactive spacing, zombie centroid repath and rear-wall side escape.
- [x] **Batch 13–14 — focused regressions:** follow continuity, terrain retention/routing/surface heights, shield warmup, close-range attack gates, combat loop and rear-wall escape tests added in two-file batches.
- [x] **Batch 15 — architecture and tasks:** updated only `ARCHITECTURE.md` and this file. Code/test head `29b7487` passed PR #15 run `53237414451`; the final changelog head receives a separate exact-head CI check.
- [x] **Batch 16 — changelog and final audit:** updated only `CHANGELOG.md`; the `e084c59` documentation head passed PR #15 run `53237555549`. Remote CI is compile/unit-test evidence only; no local Java/Gradle, runtime, GameTest, measured-TPS or zero-hit claim. All Java classes remain ≤250 lines, `CompanionPlayer.java` remains 147 lines, `client/`/`build.gradle` are unchanged, and PR #15 remains open, draft and unmerged.

## 4-Layer Half-Slab & Motion Fluidity Engineering — 2026-12-27
- [x] **Batch 1A — continuous terrain surfaces:** `TerrainContext.java` + `FollowPathEvaluator.java`; collision-shape maximum Y supplies fractional surface heights and partial-support standing nodes.
- [x] **Batch 1B — fallback surfaces and focused coverage:** `VanillaPathfinder.java` + `HalfSlabSurfaceTest.java`; airborne goals resolve through the continuous collision surface.
- [x] **Batch 2A — continuous step/gap policy:** `TerrainMoveControl.java` + `FollowTraversal.java`; auto-step is inclusive through `0.60`, ordinary jump rise is strictly greater, and valid gaps retain their policy.
- [x] **Batch 2B — follow jump gate and tests:** `FollowModule.java` + `EarlyJumpTest.java`; all follow jump producers use the continuous-rise gate. Existing traversal/module expectations were reconciled in a separate two-file test commit.
- [x] **Batch 3A — distance pursuit and progress planes:** `FollowSteering.java` + `FollowRouteState.java`; 3.0-block lookahead, `dot(toCurrent, toNext) <= 0`, and sharp turns above `45°`.
- [x] **Batch 3B — cosine throttle and pursuit tests:** `FollowModule.java` + `FollowPursuitTest.java`; sharp-turn forward throttle uses nonnegative `cos(yawError)`.
- [x] **Batch 3C — architecture and task records:** `ARCHITECTURE.md` + this file.
- [x] **Batch 3D — changelog:** the following single-file `CHANGELOG.md` update completes the documentation sequence.
- [x] **Final static audit and code-head CI:** all Java classes are ≤250 lines, `CompanionPlayer.java` is 147 lines and untouched in this revision, and `client/`/build files were not edited. Code head `c4f1741` passed PR #15 run `53227172040` / job `164831430719`; the final changelog-only head receives a separate exact-head CI check after this batch. Remote CI is compile/unit-test evidence only; no live-game, GameTest, measured-TPS, zero-hit or merge claim is made. PR #15 remains open, draft and unmerged.

## Follow-up: glass parkour, combat, diagnostics and equipment — 2026-12-27
- [x] **Batch 1–5 — parkour:** full-top glass/stained/tinted support, fallback preservation, rising/one-block-gap early jumps, 0.6–1.1 step-up policy and safe follow momentum. Focused glass, fallback and early-jump JUnit coverage added.
- [x] **Batch 6–9 — combat:** Pythagorean 3D reach, reach−0.15 spacing, 2.4-block cooldown kite, 3.0–5.5 sprint-jump window, airborne critical branch and airborne-target parkour guard; nearest mob threats and lowest-current-HP player priority; food-use melee gates in both combat layers; 10-tick shield hold/cancel and ClipContext hitbox aiming.
- [x] **Batch 10–13 — diagnostics and equipment:** unified `[COMBAT_XRAY]` common-stream/HUD/file telemetry with the requested fields; armor/off-hand snapshot synchronization, immediate hit-time sync and empty-stack break propagation.
- [x] **Batch 14–15 — focused regressions:** combat distance/movement/target policy, shield/food gates, diagnostics stream/file and swimming/upper-body hitbox tests added.
- [x] **Batch 16 — architecture/tasks:** this section and `ARCHITECTURE.md` updated without changing protected client/build files.
- [ ] **Batch 17 — changelog:** separate `CHANGELOG.md` update; final exact-head CI will be reported after it is pushed.
- [ ] **Batch 18 — final audit and CI:** audit imports and Java/CompanionPlayer line counts, push the final head and verify its exact-head PR #15 build without merging. Local Java/Gradle and live-game/zero-hit validation remain unavailable; CI is compile/unit-test evidence only. PR #15 remains open, draft and unmerged.

## Milestone 2 Phase 2B — attitudes and acrobatic combat — 2026-12-27
- [x] **Batch 1A — attitude model and damage guard:** `CompanionBlackboard.java` + `CompanionDamageController.java`; head `c4bb95b` passed run `53204474927` / job `164758880477`.
- [x] **Batch 1B — commands and viewer suggestions:** `CompanionTargets.java` + `CompanionAttitudeCommands.java`; head `d49c95b` passed run `53204677205` / job `164759509691`.
- [x] **Batch 1C — registration and outgoing guard:** `CompanionCommand.java` + `CompanionPlayer.java`; head `446a138` passed run `53204790203` / job `164759866086`.
- [x] **Batch 2A — universal weapon and shield timing:** `combat/CombatDefenseAndWeapon.java`; head `1d9954e` passed run `53204954234` / job `164760378356`.
- [x] **Batch 3A — sector planner and combat module:** `combat/CombatMovementPlanner.java` + `combat/CombatModule.java`; head `6ac63ee` passed run `53205138527` / job `164760966526`.
- [x] **Batch 3B — module registration and follow suspension:** `CompanionPlayer.java` (149 lines); head `f929a37` passed run `53205256990` / job `164761353582`.
- [x] **Batch 4A — attitude/command tests:** `CompanionAttitudeTest.java` + `CompanionAttitudeCommandTest.java`; head `a0c5388` passed run `53205406662` / job `164761840531`.
- [x] **Batch 4B — combat tests:** `CombatDefenseAndWeapon.java` + `CombatDefenseAndWeaponTest.java` (`7324949`, run `53205540619`), then `CombatMovementPlannerTest.java` alone (`4a7a720`, run `53205659577`) to preserve the two-file limit.
- [x] **Batch 4C — documentation:** Updated only `ARCHITECTURE.md` and this file. Batch 4D updates only `CHANGELOG.md`; final exact-head PR #15 CI is checked separately without merging.
- [ ] **Runtime validation:** Remote Gradle compile/unit-test CI is not runtime, GameTest, measured-TPS, live-game or zero-hit validation. `client/`, `build.gradle` and navigation/pathfinding classes remain untouched; PR #15 remains open, draft and unmerged.

## Milestone 2 Phase 2A — companion inventory, survival and equipment — 2026-12-27
- [x] **Batch 1A — server inventory menu and commands:** `CompanionInventoryMenu.java` + `CompanionCommand.java` implement the real companion inventory with armor/off-hand/owner slots, the approved two-page layout, ownership/permission checks, tab completion and duplication-safe transfers. Head `34462b4` passed PR #15 run `53202154425` / job `164751550788`.
- [x] **Batch 2A — survival:** `CompanionSurvivalModule.java` + `CompanionPlayer.java` enable vanilla food ticking/regeneration and native best-item consumption while preserving the no-socket `CompanionPacketListener`. Head `00f7710` passed PR #15 run `53201660916` / job `164749966131`.
- [x] **Batch 3A — gear and idle pickup:** `CompanionGearManager.java` + `CompanionPlayer.java` implement universal attribute-based scoring, best melee/off-hand equipment and idle-only six-block drop pickup. Head `9170f06` passed PR #15 run `53201931142` / job `164750839751`.
- [x] **Batch 4A — inventory/survival tests:** `CompanionInventoryMenuTest.java` + `CompanionSurvivalModuleTest.java` cover zero-duplication transfers, best-food selection, bowl stacking and native food contracts. Head `e9de2a3` passed PR #15 run `53202445146` / job `164752481601`.
- [x] **Batch 4B — gear/command/safety tests:** `CompanionGearManager.java` + `CompanionGearManagerTest.java` expose package-private scoring/idle predicates and cover universal attributes, durability, off-hand choice and every idle safety flag. Head `86b1719` passed PR #15 run `53202762910` / job `164753453492`.
- [x] **Batch 4C — documentation:** Updated only `ARCHITECTURE.md` and this file. Batch 4D updates only `CHANGELOG.md`; final exact-head PR #15 CI is checked separately without merging.
- [ ] **Runtime validation:** No independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed. All Java classes remain ≤250 lines, `CompanionPlayer.java` ≤150 lines, `client/`/`build.gradle`/navigation classes are untouched, and PR #15 remains open, draft and unmerged.

## Closed doorway routing and exterior enclosure detours — 2026-12-27
- [x] **1 — Batch 1A production routing:** `TerrainContext.java` and `TerrainRouteBridge.java` accept closed/open hand-openable wooden doors, non-iron trapdoors and fence gates as route nodes while retaining iron, transparent, solid-wall, support, headroom, collision and diagonal safety checks.
- [x] **2 — Batch 1B fallback alignment:** `VanillaPathfinder.java` and `VanillaPathfinderTest.java` preserve eligible doorway states in the fallback region, map iron/transparent states to solid stone, and cover safe exterior detour validation.
- [x] **3 — Batch 2 focused regressions:** `TerrainContextTest.java` and `TerrainRouteBridgeSchedulerTest.java` cover eligible and rejected doorway/wall states, the closed-door 19-node glass room, backtracking safety, and a complete back-wall enclosure route around the exterior through the front closed wooden door with A* coverage.
- [x] **4 — Batch 3A records:** Updated only `ARCHITECTURE.md` and this file. Batch 3B is reserved for the separate `CHANGELOG.md` update; documentation-head exact-head CI is checked separately. Code/test head `06bbd8c20b010f45fff04f57cea4d0dae025d6b3` passed PR #14 run `53185816012` / job `164699691219`.
- [x] **4A — Static safety follow-up:** `TerrainVoxelSnapshot` preserves exact captured block metadata for async planning; `TerrainContext` scopes doorway collision exemptions without bypassing headroom/other collision; fallback prefixes use complete-pair lookahead progress and retain valid U-turns. Final code/test head `4bdd983dc1ce9f8671dfafd2900126d296d6ee90` passed PR #14 run `53187500165` / job `164705009686`.
- [ ] **5 — Runtime validation:** No independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed. PR #14 remains open, draft and unmerged. All Java classes remain ≤250 lines, `CompanionPlayer.java` remains 145 lines, `client/` isolation is unchanged, and no external dependency was added.

## Glass-cell recovery and long-gap movement — 2026-12-27
- [x] **1 — Doorway and backoff policy (Batch 1):** `TerrainRouteBridge.java` and `TerrainContext.java` allow collision-free open doorway detours while retaining glass, solid and closed-door rejection. Head `d5e632ffc14182f4d384b8fdee245b904cf3b56b` passed PR #14 run `53175462226` / job `164666935009`.
- [x] **2 — Focused regressions (Batch 2):** `TerrainRouteBridgeSchedulerTest.java` and `TerrainContextTest.java` cover open/closed doorway states, a 19-node glass-room route toward `{x=-43, y=63, z=67}`, deferred detours and 59/60-tick backoff boundaries. Head `465b8a8cd9f600eea6b290659b23501aa1296f77` passed run `53180267874` / job `164682159706`.
- [x] **3 — Long-gap movement (Batch 3):** `TerrainMoveControl.java` and `TerrainMoveControlTest.java` cover `gapSize >= 2`, sprint plus `zza = 1.0`, grounded flat/rising takeoff at inclusive `distanceToTakeoffEdge <= 1.25`, and rejected boundaries. Head `fe50839f90140a623dfea25bab4c9f7bc5dd11db` passed run `53180511048` / job `164682926877`.
- [x] **4 — Documentation handoff (Batch 4):** Updated only `ARCHITECTURE.md` and this file. Batch 5 is reserved for the separate `CHANGELOG.md` update; documentation-head exact-head CI is reported after that commit. All Java classes remain ≤250 lines, `CompanionPlayer.java` remains 145 lines, protected paths and `client/` are unchanged, and no external navigation dependency was added.
- [ ] **5 — Runtime validation:** No independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed. PR #14 remains open, draft and unmerged.

## Bounded doorway detours and validated fallback prefixes — 2026-12-27
- [x] **1 — A* regression (Batch 1):** `TerrainAStarPathfinderTest.java` covers the closed glass-room/front-door U-turn, exact goal `{x=-45, y=63, z=69}`, `nodes > 15`, at least 20 transitions and wall-safe steps. The existing A* expansion budget remains `2500`; no unsupported budget increase was made. Head `c4f5effaf804ffc95cdefc361d1a7f4a57aa3938` passed PR #14 run `53172900256` / job `164658873004`.
- [x] **2 — Bounded partial fallback (Batch 2):** `VanillaPathfinder.java` and `VanillaPathfinderTest.java` add the separate 48-node emitted-prefix limit, preserve complete routes, and cover 47/48/49 plus a synthetic doorway detour longer than 20 steps. Head `991f58f84bc10b92d76cb33c1de814c42dcf5708` passed run `53173116257` / job `164659550866`.
- [x] **3 — Validated progress prefixes (Batch 3):** `TerrainRouteBridge.java` and `TerrainRouteBridgeSchedulerTest.java` preserve complete valid routes and accept only wall-safe incomplete prefixes with at least four progressing nodes in two-node waypoint windows. Tests cover a U-turn with temporarily increasing final-goal distance, three-node rejection, backtracking, glass, solid-wall crossings and complete-route preservation. Head `07c11f2128fbe09ed59d6720d7619cd77841061e` passed run `53173484320` / job `164660713554`.
- [x] **4 — Architecture and task records (Batch 4):** Updated only `ARCHITECTURE.md` and this file. The documentation head requires separate exact-head PR #14 CI; no result is claimed in this entry before that check.
- [ ] **5 — Changelog and final verification (Batch 5):** Update only `CHANGELOG.md`, push the documentation head and report its exact-head CI result. PR #14 must remain open and unmerged.
- [ ] **6 — Runtime validation:** No independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed. Touched Java classes remain ≤250 lines, `CompanionPlayer.java` remains untouched at 145 lines, and `client/` isolation is unchanged.

## Ladder and aquatic surface stabilization — 2026-12-27
- [x] **1 — Ladder (Batch 3):** `FollowModule.java` and `FollowModuleTest.java` implement empty-route rising-goal ladder entry, `zza = 0.98` plus jump, and guarded missing-head top exit for a walkable platform/leaves exit near the reported `y = 68.7`. Exact-head `390e71935ce6348742d1d0c74e91fd40e7ab795f` passed PR #14 run `53168855508` / job `164646086859`.
- [x] **2 — Aquatic surface policy (Batch 3B):** `AquaticMotionController.java` uses own-column depth and head-above-water state for normal surface motion. Depth `< 2` selects `STANDING`; `entity.getAirSupply() < 260` out of the standard `300` maximum is the near-surface fallback when depth is unavailable. Measured depth `>= 2` remains steady `SWIMMING`; active diving and the existing `< 140` breathing exception retain priority. Normal surface/bob paths no longer request jump every tick.
- [x] **3 — Focused tests and scope:** `AquaticMotionControllerTest.java` covers `259`/`260`, depth `1.99`/`2.0`, head submersion, invalid depths and `< 140` breathing. Final code/test head `2b2678342a543efb584ad61c66620f433d66e498` passed PR #14 run `53169750540` / job `164648966012`. Only the approved Java pairs were changed; all 132 Java files remain ≤250 lines and `CompanionPlayer.java` remains 145 lines.
- [ ] **4 — Documentation and final verification:** Batch 4 updates only `ARCHITECTURE.md` and this file; Batch 5 updates only `CHANGELOG.md`. Final documentation-head CI is checked separately. PR #14 remains open and unmerged.
- [ ] **5 — Runtime validation:** No independent local test execution, runtime, GameTest, measured-TPS or live-game validation is claimed; those checks remain separate.

## Automatic stall x-ray telemetry — 2026-12-27
This section supersedes conflicting earlier stall/diagnostic entries below; earlier terrain records remain as history.
- [x] **1 — Diagnostics and emission:** `DebugLogger.java` and `DebugLoggerTest.java` define the immutable `STALL_XRAY` snapshot, compact formatter, `CompanionDebugEvents.trace` emission and field/listener tests. Exact fractional coordinates are preserved rather than rounded.
- [x] **2 — Detection and context:** `TerrainMoveControl.java` and `FollowModule.java` add per-UUID five-observation windows using strict `distanceSqr < 0.0025`, ten-tick emission limiting, approved branch values, surrounding block IDs and movement inputs. Proximity holds and route/lifecycle resets suppress or clear tracking.
- [x] **3 — Focused tests:** `TerrainMoveControlTest.java` and `FollowModuleTest.java` cover the fifth observation, strict threshold, tick gaps, rate limiting and the follow/proximity gate. Corrective commits also fix the jump-input API and preserve exact coordinates without changing protected files.
- [x] **4 — Architecture and tasks:** This two-file documentation batch records the snapshot, lifecycle and validation scope; `CHANGELOG.md` remains the separate final batch.
- [ ] **5 — Final verification:** The final documentation head is checked separately on PR #14. PR #14 remains open and unmerged; runtime, GameTest, measured-TPS and live-game validation remain separate.

## Stable terrain goals and stair traversal — 2026-12-27 (historical, superseded above)
This section supersedes conflicting earlier terrain movement entries below; the prior Batch 6 record is retained as history.
- [x] **1 — Water goal stability:** `TerrainRouteBridge` uses entity/fluid water evidence and pins water-target goal Y to `floor(targetY - 0.5)`, keeping the `62.6`/`63.1` bob samples on one goal while preserving dry-target resolution.
- [x] **2 — Crowded wall slide:** `TerrainMoveControl` requires horizontal collision, no permitted jump, `speedSquared <= 0.025` and forward progress `< 0.04`; open-side `xxa = ±0.85` is selected without reopening glass-corner cutting.
- [x] **3 — Stair routing:** `TerrainContext` covers stair/full-block transitions at `dy = -1, 0, +1` with headroom checks; `TerrainAStarPathfinder` uses standable feet nodes and covers exact ascending/descending multi-flight routes without intermediate stair-support nodes.
- [x] **4 — Forward non-gap movement:** valid cardinal stair/platform steps precede `TERRAIN_GAP`, face the next center with `xxa = 0` and `zza = 0.98`, and release the early return on entry for FollowModule advancement.
- [x] **5 — Focused tests and scope:** Regressions cover water bobbing, crowded `0.003..0.015` speed-squared values, exact routes, headroom and non-gap steps. Only permitted files changed in ≤2-file batches; all 132 Java sources are ≤250 lines, `CompanionPlayer.java` remains 145 lines and `AquaticMotionControllerTest.java` remains 250 lines.
- [x] **6 — Exact-head code/test CI:** `4d300e4` passed PR #14 Actions run `53160824394` / job `164620750027`. The final documentation head is checked separately; PR #14 remains open and unmerged.
- [ ] **7 — Runtime validation:** The reported telemetry and live crowded-corner/stair behavior were not independently reproduced. Runtime, GameTest, measured-TPS and live-game validation remain separate; no merge is claimed.

## Batch 6 movement follow-up — 2026-12-27 (historical, superseded above)
- [x] **1 — Code and focused tests:** Updated only `TerrainMoveControl.java` and `TerrainMoveControlTest.java`. Added stalled wall-slide gating with open-side `xxa = ±0.75` probes and grounded stair-landing forward throttle `zza = 0.98`; existing gap damping and route/aquatic policies remain separate.
- [x] **2 — Architecture and task records:** Batch 7 updates only `ARCHITECTURE.md` and this file. `CHANGELOG.md` remains the separate Batch 8 record.
- [x] **3 — Exact-head verification:** Code/test head `77ce6a3` passed PR #14 Actions run `53154151750` / job `164599858466`. The pull request remains open, draft, and unmerged; CI is compile/unit-test evidence only.
- [ ] **4 — Runtime validation:** The earlier Batch C checks for `0.55` versus `0.5501`, blocked/crowded landings, and genuine rises remain open. Wall-slide side selection, actual stair-throttle behavior, FollowModule interaction, runtime, GameTest, measured-TPS, and live-game behavior are not claimed verified by this batch.

## Four physical edge-case fixes — 2026-12-27
This section supersedes conflicting earlier shallow-water, surface-bob, stair-transition and diagonal-step entries below.
- [x] **A — Aquatic clearance and hysteresis:** Shallow pockets require two vertical fluid/open positions and lateral head clearance before horizontal swimming. Target water/surface state uses a `0.55`-block deadband and three-sample confirmation to prevent bobbing pose flicker.
- [x] **B — Terrain corners and stairs:** Diagonal steps require both signed orthogonal side columns to be loaded and fully passable. Full-block/stair entry and exit are recognized with support and headroom checks; `LeavesBlock` remains walkable.
- [x] **C — Movement and bobbing gate:** Bottom entry and top exit use safe step/hop transitions without bypassing collision or crowding guards. Target vertical fluctuations `<= 0.55` blocks are ignored only for elevation-jump decisions; real stair rises remain intact.
- [x] **D — Tests, records and CI handoff:** Focused regressions are in batches A–C. `ARCHITECTURE.md` and `TASKS.md` are updated here, `CHANGELOG.md` is the separate D2 batch, and exact-head PR #14 CI is reported separately without merging. No new runtime, GameTest, measured-TPS or merge claim is made.

## Four aquatic and terrain safety fixes — 2026-12-27
This section supersedes conflicting earlier active-diving, surface-target, shoreline and terrain queued-step entries below.
- [x] **1 — Aquatic dive and breathing:** `shouldDive` uses absolute entity heights and a genuinely submerged target; direction-only steering and surface-swimming targets do not dive. Air `< 140` selects surface breathing with `vy >= 0.14`, while emergency/magma priority and the released-magma path are preserved.
- [x] **2 — Shoreline and terrain support:** Shore hops retain `vy = 0.42`, carry at least `0.16` blocks/tick toward the dry bank and accept replaceable short/tall grass as open. Stairs and bottom slabs are partial support; replaceable grass, ferns and flowers are passable with loaded/hazard/fluid guards; leaves remain walkable.
- [x] **3 — Consecutive stairs and queued terrain steps:** `TerrainMoveControl` checks one-cardinal-rise clearance/collision. `TerrainRouteBridge` emits a pending-async one-step advance only for an empty route, with loaded/passable/body-clear/`canWalkOn` validation and glass/unsupported/invalid suppression; scheduler and A* policy are unchanged.
- [x] **4 — Focused regressions:** Tests cover low air, surface/deep targets, vegetated shoreline carry, stairs, bottom slabs, consecutive steps, leaves and valid/glass/unsupported queued steps.
- [x] **5 — Architecture and task records:** Updated only `ARCHITECTURE.md` and `TASKS.md` in this two-file batch; Java classes remain at most 250 lines.
- [x] **6 — Changelog and verification handoff:** Changelog recorded in Batch 6; exact-head PR #14 CI is reported separately without merging. No runtime, GameTest, measured-TPS or merge claim is made.

## Multi-companion pacing and active aquatic diving — 2026-12-27
This section supersedes conflicting earlier one-search, four-snapshot and surface-bob entries below.
- [x] **1 — Aquatic scheduler:** `AquaticRouteBridge` permits four searches per server tick with a cyclic four-UUID window and duplicate denial. Queued searches use a guarded one-block fallback only for empty/exhausted routes, with loaded and clearance checks; active-route cooldown and failed-route policy remain intact.
- [x] **2 — Terrain scheduler:** `AsyncTerrainPlanner` remains the sole global snapshot budget at eight claims per tick. `TerrainRouteBridge` uses the matching eight-UUID cyclic window and owner cleanup; existing per-entity four-tick slots and 60-tick unreachable backoff are unchanged.
- [x] **3 — Active diving:** Submerged targets and downward active steering bypass surface bob, use underwater pose and bounded vertical motion, and retain dry-land guards. Underwater players are no longer classified as shallow surface targets.
- [x] **4 — Focused static checks:** Added scheduler, queued-step and diving regression sources. Parser, whitespace, client-isolation and line-limit audits pass across 132 Java sources; `CompanionPlayer.java` remains 145 lines and protected paths/`client/` are unchanged.
- [ ] **5 — Compile and live verification:** Push the final head and report exact-head PR #14 CI separately without merging. The live target remains `aquaticMs < 1.0 ms` for 100 companions entering water together; no local Java/Gradle test, runtime, GameTest, measured-TPS or merge claim is made.

## Aquatic pacing, bounded partial routes and shore exits — 2026-12-27
- [x] **1 — Global aquatic budget:** Updated `AquaticRouteBridge.java` and `AquaticRouteBridgeTest.java` with ordered cyclic UUID ownership, one search per server tick, owner cleanup, and a 12-tick active-route cooldown; failed and exhausted routes retain distinct handling.
- [x] **2 — Bounded A* fallback:** Updated `AquaticAStarPathfinder.java` and `AquaticAStarPathfinderTest.java` to cap normal and magma searches at 320 visited nodes and return the best discovered contiguous partial route, with wide-lake and river coverage.
- [x] **3 — Supported shoreline exits:** Updated `AquaticMotionController.java` and `AquaticMotionControllerTest.java` to retain supported dry-land exits beyond 3.5 blocks while rejecting invalid distances and unsupported exits.
- [x] **4 — Architecture and tasks:** Updated only `ARCHITECTURE.md` and `TASKS.md` in this two-file batch, superseding conflicting older aquatic limit entries.
- [x] **5 — Changelog and scope:** The changelog records the same changes in a separate batch. Only the six approved aquatic Java/test files and three permitted records were changed in ≤2-file batches; touched classes remain ≤250 lines, `CompanionPlayer.java` remains untouched at 145 lines, and protected paths/`client/` are unchanged.
- [ ] **6 — Live verification:** The target remains `aquaticMs < 1.0 ms` for 100 companions entering water together and still requires live verification. Push the final head and report exact-head PR #14 CI separately without merging; no local Java/Gradle test, runtime, GameTest or merge claim is made.

## Follow continuity and fair snapshot rotation — 2026-12-27
- [x] **1 — Moving-player routes:** `FollowModule` uses `FollowRangePolicy.MAX_RANGE` (`1000.0`) for its range gate. `TerrainRouteBridge` retains pending async work across small goal changes and accepts completed results when `goal.distSqr(result.goal()) <= 36.0` (`6.0` blocks); larger changes cancel and stale results request a fresh search.
- [x] **2 — Safe jumps and horizon locks:** Ordinary jumps require block-backed solid steps/obstacles and body clearance, never entity-only collisions. Intentional gap takeoff keeps its separate policy. `MacroHorizonPlanner` keeps valid locks only inside the inclusive `45°` player-direction cone while retaining strict progress, arrival and `40`-tick checks.
- [x] **3 — Shared range and fair budget:** `AsyncTerrainPlanner` owns the single four-snapshot-per-tick budget. `TerrainRouteBridge` uses a round-robin four-UUID cursor without a second authoritative counter. Focused tests cover 74-companion rotation, duplicate/per-tick limits, skipped requests, cancellation, rollback and cross-layer budget enforcement.
- [x] **4 — Expanded snapshots and surface policy:** `TerrainVoxelSnapshot` retains `64x32x64` bounds, origin `center + (-32,-16,-32)`, horizontal `[-32,+31]` and vertical `[-16,+15]`. `FollowRangePolicy` retains `1000.0`, `16–20` waypoints, nearest-first `±4` surface offsets and the separate two-block step limit.
- [x] **5 — Scope and records:** Updated only the permitted production/test files and documents in ≤2-file batches. Every Java class remains ≤250 lines, `CompanionPlayer.java` remains untouched at 145 lines, and protected paths/`client/` are unchanged.
- **Verification handoff:** Push the final head and report exact-head CI on PR #14 separately without merging. CI is not a runtime, GameTest or measured-TPS guarantee.

## Asynchronous terrain worker and immutable snapshots — 2026-12-27
- [x] **1 — Snapshot:** Added `TerrainVoxelSnapshot` and focused tests for the immutable `48x24x48` capture, packed flags, support/collision adapter, bounds and snapshot-only pathfinding. Capture is server-thread only and retains no live world access.
- [x] **2 — Worker:** Added `AsyncTerrainPlanner` and tests for two named daemon workers, bounded submission, per-companion latest results, non-blocking polling, cancellation, empty results and global snapshot/fallback tick budgets.
- [x] **3 — Bridge:** Wired `TerrainRouteBridge` to asynchronous submission/polling with stale-result rejection, support validation, active-route/stall checks, `12`-tick minimum refresh cooldown and `60`-tick preserved unreachable backoff. Fallback is restricted to successful empty async results, no parkour/elevated-parkour, no backoff and one global invocation per tick.
- [x] **4 — Scope and records:** Updated only terrain sources/tests and these documents in ≤2-file batches. All Java classes remain ≤250 lines; `CompanionPlayer.java` remains untouched at 145 lines and protected paths/`client/` are unchanged.
- [ ] **5 — Verification handoff:** Push the final head and report exact-head CI on PR #14 separately without merging. CI is not a measured-TPS, runtime, GameTest or merge guarantee.

## Long-range, backoff, shore-exit and PERF corrections — 2026-12-27
- [x] **1 — Forward horizon:** Constrained macro waypoints to `16–22` blocks ahead with strict horizontal and 3D progress checks, lock revalidation and a non-looping safe fallback; added 30/64-block, sideways/backward, vertical-progress and reversed-target tests.
- [x] **2 — Terrain backoff and support:** Preserved the original failed goal and full `30`-tick backoff for goal movement `<4`, without A* or fallback searches during the quiet window. Added next-two-node `TerrainContext.canWalkOn` validation and immediate invalidation/replanning for broken bridge support.
- [x] **3 — Shore exit and cave handoff:** Prevented jump/hop stacking and rising-velocity hops, capped `SHORE_EXIT` upward velocity at `0.42`, and made aquatic-plus-dry-target proximity hold return `false` without invoking its supplier.
- [x] **4 — Automatic PERF telemetry:** Added `DebugLogger` and `FollowModule` tick instrumentation for `totalMs`, `terrainMs`, `astarMs`, `vanillaMs`, `aquaticMs` and distinct `companions`, using the existing System Log listener every 20 ticks and immediately above `8.0 ms`.
- [x] **5 — Tests, scope and handoff:** Added focused `*Test.java` coverage and updated only the permitted files in batches of at most two. All Java classes remain ≤250 lines, `CompanionPlayer.java` remains untouched at 145 lines, and protected paths/`client/` are unchanged. Commit/push is on `arena/3ae411d9-prj-4829-alpha`; exact-head CI on PR #14 is reported separately without merging. No local runtime, GameTest or measured-TPS claim is made.

## Terrain multi-companion stress fixes — 2026-12-27
- [x] **1 — Search pacing:** Added the per-companion `(serverTick + entityId) % 4 == 0` search slot for A* and fallback work, with only the initial empty-route spawn search exempted.
- [x] **2 — Unreachable backoff:** Added a `30`-tick backoff when both route sources are null, empty, or singleton without movement progress; goal changes, progress, and cancellation reset it.
- [x] **3 — Parkour geometry:** Rejected diagonal gaps with nonzero X/Z components and Manhattan distance greater than `3`, while retaining `(2,0,0)`, `(3,0,0)`, and `(2,0,1)`. Added the inclusive `0.30` leading-edge takeoff window with forced sprint.
- [x] **4 — Tests and scope:** Added focused slot, backoff, diagonal, ledge, and sprint tests in terrain test sources only. Touched Java classes remain at most 250 lines; protected paths and client isolation are unchanged.
- [x] **5 — Verification handoff:** Exact-head CI on PR #14 is the compile/unit-test gate and its result is reported separately. No local build, runtime, GameTest, measured TPS, or merge claim is made.

## Aquatic gameplay corrections — 2026-12-27
This section supersedes conflicting earlier aquatic surface-bob, cave-opening, vertical-facing and magma-refill entries below.
- [x] **1 — Reliable surface bob:** Target-driven open-surface depth/range activation now covers submerged and jump-apex companions; standing/no-swimming flags and forced jumping are retained until a deep or dry-land target releases bobbing.
- [x] **2 — Cave opening and shore exit:** Low-ceiling water nodes use `node.getY()+0.06` targets with upward-velocity clamping; supported dry cave exits within `2.5` blocks request jumping/forward drive, and final water nodes use a `0.45` anti-orbit deadzone.
- [x] **3 — Vertical columns and magma pacing:** Squared horizontal distance `<0.1225` freezes yaw/head yaw while preserving bounded vertical motion; locked magma oxygen refill is `min(maxAir, air + 2)` per tick.
- [x] **4 — Focused tests and records:** Updated only permitted aquatic tests and these documents in ≤2-file batches; touched Java classes remain ≤250 lines and protected paths are unchanged.
- [x] **5 — Verification handoff:** Commit/push the current branch and report exact-head PR #14 CI separately without merging; no local runtime, GameTest or merge claim is made.

## Logged follow and magma fixes — 2026-12-27
- [x] **1 — Proximity guard:** Suppressed proximity holding while airborne or during an active terrain gap/ledge jump, with normal holding restored only after solid landing and route advancement.
- [x] **2 — Ascending gap filter:** Rejected pathfinder edges with `dy >= 1` and horizontal Chebyshev distance greater than `2`, while retaining flat gaps and shorter ascending edges.
- [x] **3 — Isolated magma approach:** Added the magma-only `air <= max(150, requiredAirTicks(dist) + 40)` trigger and forward sprint approach with destination facing and Shift released; cooperative magma handling remains separate.
- [x] **4 — Lock and gradual refill:** Preserved the inclusive `0.55` lock, crouching/Shift/player-eye facing, and changed eligible oxygen refill ticks to `min(maxAir, air + 2)` with focused regression coverage.
- [x] **5 — Verification:** Code/test head `04bc910` passed PR #14 Actions run `53059503496` / job `164300767408`. Documentation-head exact-head CI is reported separately; PR #14 remains draft/open/unmerged. No local compilation/test, runtime, GameTest, TPS measurement, full entity integration or merge claim is made.

## Terrain parkour motion and route pacing — 2026-12-27
This section supersedes conflicting earlier terrain gap and fallback entries below.
- [x] **1 — Gap movement:** Added `TerrainMoveControl` with full-sprint takeoff/air policy and landing-center-only `GAP_DAMPING` (`0.45` horizontal, `0.15` Y tolerance), preserving the existing bridge delegate.
- [x] **2 — Parkour fallback protection:** Valid parkour routes and elevated parkour support suppress `VanillaPathfinder` fallback; unrelated water and special-block fallback remains intact, and deferred fallback is logged separately.
- [x] **3 — Pathfinding pacing:** Added a `16`-tick far-target cooldown, valid/progressing-route refresh suppression, an A* expansion-budget overload and one-search-per-tick fallback deferral.
- [x] **4 — Tests and records:** Added focused terrain tests in ≤2-file batches and updated only the three permitted documents.
- [x] **5 — Verification:** Code/test head `af406bc` passed PR #14 Actions run `53056438887` / job `164290752595`. Static scope, whitespace, forbidden-name and line-limit audits pass; every Java class is ≤250 lines and `CompanionPlayer.java` remains 145 lines. Final documentation-head CI is checked separately; no local compilation/test, runtime, GameTest, TPS measurement, full entity integration or merge claim is made.

## Aquatic surface-bob and breathing hardening — 2026-12-27
This section supersedes conflicting earlier surface-bob and Water Breathing entries below.
- [x] **1 — Stable surface bob:** Added feet/below-water fallback for a flickering `isInWater()` result, retaining the open-surface depth `[0.0, 2.0)` and inclusive `6.0` horizontal-range guards.
- [x] **2 — Hold and pose synchronization:** Bypassed proximity hold during bob without querying it; retained standing/no-swimming pose flags and `shouldSurfaceBobJump(self)` while preserving jump ascent and board synchronization.
- [x] **3 — Water Breathing cancellation:** For duration `>100`, cleared air state and returned `null` before emergency selection when no valid cooperative magma target applies. The exemption uses the same `coop` target as `MAGMA_COOP`; cooperative magma and release behavior remain intact.
- [x] **4 — Focused regressions and records:** Added fallback, depth/range, proximity and duration-boundary tests in batches of at most two files; updated only the three permitted documents.
- [x] **5 — Verification:** Code/test head `d0ba289` passed PR #14 Actions run `53053888647` / job `164282515512`. Static scope, whitespace, forbidden-name and 250-line audits pass across 121 Java sources; `CompanionPlayer.java` remains 145 lines. Final documentation-head CI is checked separately; no local compilation/test, runtime, GameTest, full entity integration or merge claim is made.

## System Log telemetry — 2026-12-27
- [x] **1 — Core tracing:** Added the optional gate, server tick supplier, StackWalker call sites, standard trace prefix, transition/heartbeat helpers and full exception/cause records in `CompanionDebugEvents`.
- [x] **2 — Module and blackboard telemetry:** Added fourteen-field snapshots, deterministic diffs, module crash tracing with original-exception rethrow, and hurt source/amount/entity state records while keeping `CompanionPlayer` within its line cap.
- [x] **3 — Client log:** Raised retention to 2500 lines and added the synchronized `System Log: ON/OFF` screen toggle without exceeding the screen line cap.
- [x] **4 — Navigation and aquatic coverage:** Added follow/terrain/door transitions and five-tick heartbeats, plus aquatic intent, route, bob, magma, shore, pose, position, velocity and input records.
- [x] **5 — Focused tests and records:** Added call-site/format, exception-chain, diff, crash-rethrow, retention and toggle tests; updated architecture, tasks and changelog in batches of at most two files.
- [x] **6 — Exact-head verification:** Code/test head `90c41a8` passed PR #14 Actions run `53050162651` / job `164270289564`. The documentation-only head is checked separately and reported in the final handoff; no merge, runtime, GameTest or full entity integration is claimed.

Mod: `aicompanion` · Paket: `com.povrax.aicompanion` · MC 1.21.1 (Java 21) · Tek modül Fabric

Mapping: resmî Mojang mappings (`loom.officialMojangMappings()`)

## Aquatic surgical hardening follow-up — 2026-12-27
This section supersedes conflicting earlier aquatic entries below.
- [x] **1 — Route and magma geometry:** `f943056` aligns valid magma stands to bottom centers and keeps separate line-of-sight centers; `d228a48` rejects a horizontal lock below the destination stand while retaining the inclusive `0.55` radius. Existing route limits and cooldowns are unchanged.
- [x] **2 — Hazard and lock state:** Actual magma blocks and downward bubbles no longer produce generic `HAZARD` side escape; unrelated thermal hazards retain bounded escape behavior. Active magma remains `MAGMA_OXYGEN`/`MAGMA_COOP`, and the shared `aiMagmaLock` field/reset remains the cross-module lock state.
- [x] **3 — Depth-based surface stand:** `shouldSurfaceBob` uses `AquaticEmergencyPolicy.depth(target, access)` with inclusive `6.0` horizontal range and finite depth `[0.0, 2.0)`. Standing/no-swimming flags and submerged/fluid-height jump are retained below `2.0`; at `>=2.0` or no open surface, jump releases and underwater route/hold/node selection takes over. The existing bobbing cap and magma-lock priority are preserved.
- [x] **4 — Rotation and position synchronization:** `7a9c692` restores the zero-direction facing guard. `2dbcc11` uses public `moveTo(...)` with current yaw/pitch for the direct magma position update, preserving lock policy and vertical velocity; the protected `reapplyPosition()` call in `df6bd3f` was corrected after CI.
- [x] **5 — Magma release:** The first non-magma tick clears Shift/jump and `aiMagmaLock`, releases the shore latch, sets swimming/`Pose.SWIMMING`, and forces one 3D underwater node-following tick before normal policy resumes. No magma side-step or spin escape is generated.
- [x] **6 — Records and static checks:** Updated architecture, task and changelog records in batches of at most two files. Parser, whitespace, scope, `client/` isolation and Java line-limit checks pass; all 118 Java sources are at most 250 lines and `CompanionPlayer.java` remains 142 lines.
- [x] **7 — Exact-head code/test verification:** `3c8f241` passed PR #14 Actions run `53045430382` / job `164254779596` (Build mod and JAR upload). The documentation-only head is checked separately and its exact-head run is reported in the final handoff. Local build command is `gradlew.bat build`; no local compilation/test, runtime, GameTest, full entity-integration or merge claim is made.

## Aquatic surgical motion and continuous routing — 2026-12-27
- This section supersedes conflicting earlier aquatic entries below.
- [x] **1 — Cached bounded routing:** Added 15-tick per-companion magma caching, three-candidate/1500-node magma searches, the normal 4000-node cap, and 10-tick empty/failed/start-only route cooldown with strict `>2.5` movement override and retained partial/F9 snapshots.
- [x] **2 — Direct magma stands and lock:** Restricted stands to `magma.above()` with terminal-only downward-bubble permission; implemented the `1.5` approach, inclusive `0.55` capture radius and magma-specific `0.35` center pull; direct X/Z locking zeroes horizontal velocity/inputs, centered vertical velocity is at most `-0.06`, and crouching plus Shift is protected without jump/sprint. Hazard escapes are suppressed during active refill/cooperative magma handling, and target-eye-only smooth facing is retained.
- [x] **3 — Distance-based air policy:** Added the clamped `ceil(dist*10.0)+50` air budget and inclusive trigger, fresh 3D eye distances, nearest reachable magma/same-column surface selection at most `2.5` blocks above, preserved Water Breathing timing/full-air refill/normal fallback, and removed `findAirEscape`/`surfaceAir`.
- [x] **4 — Surface bobbing and regressions:** Bypassed proximity hold for a water-surface target within 6 horizontal blocks whenever the companion is in water, including underwater-rising eyes; preserved standing/no-swimming pose and blackboard flags, and enabled bob jumps while submerged or at fluid height `>=0.15`. Surface-target routes may use a clear one-block `waterSurface.above()` air node, and bobbing preserves unclamped jump ascent. Emergency priority and target-underwater exit to 3D nodes remain. Updated only aquatic tests and permitted records in batches of at most two files; all Java classes remain ≤250 lines and static syntax/whitespace/scope checks pass.
- [x] **5 — Exact-head verification:** Push and verify exact-head CI on PR #14 without merging; the result is reported in the final handoff. Local compilation/tests, runtime, GameTest and merging are not claimed by this record.

## Aquatic bounded routing, deep-water refill and cooperative magma — 2026-12-27
- [x] **1 — Full aquatic routes:** Replaced the direct shortcut with step-by-step 3D A* routes, set the 24/32/2000 limits, added clamped exterior-goal projection and continuous `bestSoFar` progress, and publish every remaining node through `CompanionDebugEvents` for F9.
- [x] **2 — Dry exits and tunnels:** Accept supported clear-foot dry exits and one-block-tall dry tunnels using the requested water/support/clearance rule; hand off directly while retaining `Pose.SWIMMING`.
- [x] **3 — Deep-water oxygen:** Restrict surface refill to the 3-block companion-or-target surface rule. In deep water at low air or insufficient Water Breathing, select only reachable, visible magma within 12 blocks with two clear water blocks above and eye-line validation; hold standing plus Shift until full air.
- [x] **4 — Cooperative magma and centering:** Keep `MAGMA_COOP` separate from oxygen refill, suppress flight from the target's adjacent magma, approach a clear standing column with standing plus Shift, and apply center-pull alignment across underwater waypoints.
- [x] **5 — Tests and records:** Updated only aquatic tests and the three permitted documents in batches of at most two files. Static syntax, line-limit and scope audits pass; every Java class is ≤250 lines, `CompanionPlayer.java` remains at 142 lines and protected paths are unchanged.
- [ ] **6 — Verification handoff:** Local build command is `gradlew.bat build`. Exact-head CI on PR #14 remains the compile/unit-test gate and will be reported separately; no local compilation/test, GameTest, runtime or merge claim is made.

## Aquatic Phase 3 — Node-centered steering follow-up — 2026-12-27
- [x] **1 — Deterministic route steering:** Added bounded look-ahead selection over `nodeIndex..nodeIndex+2`, with active-node center fallback, clear-line checks and shore/tight-turn guards.
- [x] **2 — 3D motion and smooth ascent:** Replaced retained raw horizontal velocity with normalized 3D steering plus off-axis damping, and replaced binary underwater ascent with proportional `0.14`-scaled vertical velocity clamped to `[-0.16, 0.16]`.
- [x] **3 — Focused regression coverage:** Updated `AquaticMotionControllerTest` and `AquaticRouteBridgeTest` for normalized 3D direction, lateral damping, vertical limits, look-ahead bounds and blocked/shore/tight-turn fallback.
- [x] **4 — Scope and records:** Production edits are limited to `AquaticMotionController.java` and `AquaticRouteBridge.java`; the two named tests and the three project documents were updated in batches of at most two files. Java line limits, protected-file scope and `client/` isolation are preserved.
- [x] **5 — Verification handoff:** Local build command is `gradlew.bat build`; exact-head CI on PR #14 is reported separately. GameTest, dedicated-server runtime, live-game validation and merging are not claimed.

## Aquatic Phase 3 — 2026-12-27
- [x] **1 — Bounded aquatic bridge:** Added `AquaticRouteBridge` with emergency → shore → proximity → route ordering, goal classification, immutable remaining-route snapshots and 15-tick/2.5-block/stalled refresh policy over `AquaticAStarPathfinder`.
- [x] **2 — Motion, pose and travel integration:** Unified aquatic input/pose/caps in `AquaticMotionController` and `AquaticPoseAndTravel`; moved `CompanionPlayer` ascent hooks to `AquaticTravelController`; preserved the strict sprint threshold and swimming+jump prohibition.
- [x] **3 — Land pipeline rewiring:** `FollowModule` delegates aquatic goals to the bridge while retaining land/terrain/door/ladder routing. `FollowPathEvaluator`, `FollowTraversal` and `VanillaPathfinder` no longer depend on the legacy water graph/shore policy.
- [x] **4 — Focused regression coverage and records:** Added `AquaticRouteBridgeTest` and `AquaticPoseAndTravelTest`, expanded `AquaticContextTest`, and updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`. Java classes remain ≤250 lines and `CompanionPlayer` ≤150; protected files and `client/` are unchanged.
- [x] **5 — Explicit legacy cleanup:** After the rewiring reference audit, exactly the approved 19 production files and 20 corresponding tests were removed in two-file batches. The remaining-source legacy-reference scan is empty; protected files are unchanged. Exact-head CI is still the compile/unit-test gate; GameTest, runtime validation and merge are not claimed.

## Aquatic Phase 2 — 2026-12-27
- [x] **1 — Single-authority motion:** Added `AquaticMotionController` with emergency-intent precedence, stable dry-target surface swimming, supported shoreline latch/hop, deep-dive and ascent limits, strict sprint threshold, and approved near/far horizontal caps.
- [x] **2 — Hazard and air policy:** Added `AquaticHazardAndAir` with oxygen/Water Breathing hysteresis, bounded air escape, magma/downward-bubble protection and safe horizontal escape intents; it does not write entity inputs.
- [x] **3 — Focused tests and records:** Added `AquaticMotionControllerTest` and `AquaticHazardAndAirTest`; updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`. Java classes remain ≤250 lines, `CompanionPlayer` ≤150, protected files/build files and `client/` remain unchanged. Phase 3 wiring is not included; exact-head CI is reported separately and PR #14 is not merged.

## Aquatic Phase 1 — 2026-12-27
- [x] **1 — Server context:** Added `AquaticContext` with server-side swim/surface/shore/bubble/hazard and swim-box queries, the approved 20-TPS swim/sprint costs, wall/shore penalties and horizontal/vertical speed constants.
- [x] **2 — Unified bounded pathfinder:** Added `AquaticAStarPathfinder` with six-axis water, corner-safe diagonals, same-Y/Y+1 supported shore exits, direct routing, bounded air escape and horizon-exterior `bestSoFar` fallback within the requested node and radius limits.
- [x] **3 — Focused tests and scope:** Added `AquaticContextTest` and `AquaticAStarPathfinderTest`; FollowModule, legacy water, terrain, door/ladder, CompanionPlayer and client files remain untouched. Exact-head CI is reported separately; no merge was performed.

## Terrain Phase 3 — 2026-12-27
- [x] **1 — Route bridge:** Added `TerrainRouteBridge` with hitbox-corner support resolution at depths `0..1`, terrain A* selection, special-block fallback, debug publication and gap take-off/landing policy.
- [x] **2 — Follow and debug wiring:** Delegated land updates and terrain gap execution from `FollowModule`; added 12-segment parabolic arcs for qualifying step/gap segments in `DebugWorldRenderer` without changing protected systems.
- [x] **3 — Tests and records:** Added `TerrainRouteBridgeTest` and `DebugWorldRendererTest`; updated architecture/task/changelog records in bounded batches. Java line caps and `client/` isolation are preserved. Exact-head PR #13 CI is reported separately; PR #13 remains open, draft and unmerged.
- [x] **4 — Surgical gap policy:** Retained the grounded active-gap advance guard; set one-block cardinal `dist=2` to non-sprinting `0.75F` approach/`0.85F` take-off at `0.32`, `dist=3` cardinal and `(2,1)`/`(1,2)`/`(2,2)` diagonals to sprinting `1.0F` at `0.35`, and cardinal `dist=4` to sprinting `1.0F` at `0.42`. Applied the `0.65`-block landing radius and existing `0.55` horizontal damping to affected leaps. Updated only the bridge and its test in the code batch; protected systems and Phase 1/2 terrain files remain untouched.

## Terrain Phase 2 — 2026-12-27
- [x] **1 — Step and parkour edges:** Added `StepAndParkourEvaluator` with cardinal `dist=1`, `dy=-1..+1` traversal and gap-validated `dist=2..4`, `dy=0..+1` jumps; signed multi-block diagonal leaps require clear take-off, trajectory, landing support and shoulders.
- [x] **2 — Bounded A*:** Added `TerrainAStarPathfinder` with `MAX_VISITED_NODES=2500`, `HORIZON_RADIUS=16`, `VERTICAL_RADIUS=32`, immutable `List<BlockPos>` routes and `bestSoFar` partial progress for goals beyond the horizon.
- [x] **3 — Focused tests and scope:** Added `StepAndParkourEvaluatorTest` and `TerrainAStarPathfinderTest`; Phase 1, existing `Follow*` classes, `CompanionPlayer` and `client/` are unchanged. No Phase 3 wiring or external dependency was added. Exact-head PR #13 CI is reported separately; PR #13 remains open, draft and unmerged.

## Terrain Phase 1 — 2026-12-27
- [x] **1 — Server context:** Added `TerrainContext` with conservative support, passage, full-passability, AABB body-clearance and avoidance queries plus tick-based cost and physics helpers.
- [x] **2 — Strict diagonal edges:** Added `DiagonalStepEvaluator` with signed unit diagonals, jump/fall costs and rejection of either shoulder failure at both endpoint heights.
- [x] **3 — Focused tests and records:** Added `TerrainContextTest` and `DiagonalStepEvaluatorTest`; Java line caps and `client/` isolation are preserved. Local command: `gradlew.bat build`; exact-head CI is reported separately.

## Surgical follow navigation tuning — 2026-12-27
- [x] **1 — Node overshoot:** Set `FollowModule.NODE_APPROACH_DISTANCE` to `1.10` and the shoreline approach to `0.55`; removed the decreasing-previous-distance rejection from normal and downhill advancement, relaxed passed-node dot checks to `<= 0.25`, and set land `PASSED_NODE_DISTANCE = 2.0` while preserving underwater `0.35`/`0.85`/`0.28` thresholds and route guards.
- [x] **2 — Sky bridge and parkour costs:** Made `resolveGroundGoal` scan `0..3` before the `4..32` fallback without changing grounded or missing-goal returns, set `VanillaPathfinder.MAX_VISITED_NODES = 2500`, and applied flat `1.5F`/ascending `2.0F` maluses to cardinal and diagonal edges.
- [x] **3 — Corner diagonals and ascending take-off:** Rejected unit `(±1,±1)` diagonal graph generation while retaining `(±2,±1)`, `(±1,±2)` and `(±2,±2)` with existing `dy` handling; `edgeJumpLip` now permits ascending distance `>= 0.05`, retains the flat `0.32` lip and current-block exception, without adding wall-pinch state or a helper.
- [x] **4 — Focused tests and limits:** Updated `FollowRouteStateTest`, `FollowParkourTest`, `FollowDiagonalParkourTest` and `VanillaPathfinderTest`; changed Java classes remain within the 250-line limit, `CompanionPlayer` remains at 142 lines, and `client/` isolation is unchanged.
- [x] **5 — Records and static verification:** Updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`; whitespace and source-policy checks are separate from compilation. Exact-head PR #13 CI is reported separately; PR #13 remains draft/open/unmerged.

## Parkour take-off/landing and stable surface swimming — 2026-12-27 (superseded by the surgical follow navigation tuning record above)
- [x] **1 — Workspace recovery:** Restored the pushed `967fdfc` head on `arena/3ae411d9-prj-4829-alpha` and verified a clean checkout before editing.
- [x] **2 — Parkour tuning:** Lowered grounded take-off lips to `0.32 - 1.0E-9` and diagonal readiness to `0.25 - 1.0E-9`; flat sprint now starts at `dist >= 3`, rising jumps retain sprint, and airborne input within `0.55` blocks of the landing disables sprint and sets `zza=0.25F`.
- [x] **3 — Stable surface swimming:** Pose selection now precedes guarded jump writes; dry-target and locked surface swimming use full moving `zza=1.0F`, no bobbing, and surface `vy` clamped to `[-0.02, 0.02]`. Underwater rise and standing shore-exit behavior remain unchanged.
- [x] **4 — Focused tests and limits:** Updated the existing parkour and water policy tests. All Java classes remain ≤250 lines, `CompanionPlayer` ≤150, and `client/` isolation is unchanged.
- [x] **5 — Records and static verification:** Updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`; changed-file brace/whitespace and client-import checks passed. Exact-head PR #13 CI is reported separately; GameTest, dedicated-server runtime and live-game validation are not claimed.

## Gap-only diagonal parkour and two-tier horizon — 2026-12-27 (superseded by the parkour/surface tuning record above)
- [x] **1 — PR #11 surgical rollback:** Restored the requested navigation files and tests to the `2b8c844` baseline, removed `PlayerBreadcrumbTracker` and its test, and removed breadcrumb/last-known-target fields and calls without merging PR #12.
- [x] **2 — Diagonal refinement:** Preserved cardinal graph/execution and added gap-gated unit diagonals plus signed multi-block diagonal leaps with support, headroom, hazard and `4.5F`/`5.5F` malus policies; diagonal execution aims at bottom center, sprints and jumps at grounded `0.28` forward progress.
- [x] **3 — Macro tier and command range:** Added `MacroHorizonPlanner` with a bounded 4-block/256-node surface scout, 18/128 near/far thresholds, approximately 16-block waypoint and 3.5-block/40-tick hysteresis; added `FollowCommandParser` with `followrange` maximum `128.0` and default `32.0`.
- [x] **4 — Local tier and focused tests:** Bounded `VanillaPathfinder` to 16-block horizontal/`±32` vertical local A*, added `bestSoFar` fallback and 3.5-block partial refresh; added diagonal, macro-planner and command-limit tests while retaining cardinal/water/door/protected baselines.
- [x] **5 — Records and static verification:** Updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`; all Java classes remain ≤250 lines, `CompanionPlayer` ≤150 and `client/` isolation is unchanged. Static parser/line/isolation/whitespace checks passed; exact-head CI and runtime/TPS validation are reported separately and are not claimed here.

## Diagonal parkour, bounded horizon and breadcrumbs — 2026-12-27 (superseded)
- [x] **1 — Diagonal graph and stateless movement:** Added all signed `(±1,±1)`, `(±2,±1)`, `(±1,±2)` and `(±2,±2)` edges for flat/ascending parkour with `4.5F`/`5.5F` maluses, shoulder/headroom/support checks and adjacent hazard rejection. `FollowTraversal.tickEdgeJump` uses the requested diagonal recognition, bottom-center aim, sprint and grounded normalized-lip thresholds without persistent diagonal state or backsteps.
- [x] **2 — Bounded horizon:** `VanillaPathfinder` uses `HORIZON_RADIUS=16`, `MAX_VISITED_NODES=1500`, capped region/path distance and a 15-block interim projection for distant goals. Partial routes refresh within `3.5` blocks of their last node; fallback searches remain bounded. The intended TPS result is `20.0`, not a measured guarantee.
- [x] **3 — Breadcrumb trail:** Added `PlayerBreadcrumbTracker` with a 128-entry ring, inclusive `1.5`-block supported/surface-water recording, `1.5`-block companion pruning, furthest-first horizon candidates and vertical (`>=3`) or unreachable-direct-route fallback. The tracker is updated for land and water follow ticks and cleared when following is cancelled.
- [x] **4 — Focused coverage and limits:** Added diagonal graph/movement and horizon tests plus `PlayerBreadcrumbTrackerTest`; all Java classes remain ≤250 lines, `CompanionPlayer` ≤150 and `client/` isolation is unchanged. Batch line-limit, isolation, brace and whitespace checks pass.
- [x] **5 — Records and exact-head validation:** Updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`. Local build command is `gradlew.bat build`; exact-head CI is required for draft PR #12 and its result is reported separately. No GameTest, dedicated-server runtime, live-game validation or measured TPS claim is made.

## Stateless cardinal edge-jump bridge — 2026-12-27 (superseded by the diagonal/horizon/breadcrumb record above)
- [x] **1 — Baseline rollback:** Deleted both `navigation/parkour` source/test packages and restored the requested swimming, door, ladder, follow, blackboard and affected test files to the exact `origin/main` baseline. Removed `aiParkourActive`, `ParkourController`, `ParkourGraphEdges`, `initialNodeIndex` and the prior `resolveGroundGoal` changes.
- [x] **2 — Stateless graph:** Added `FollowParkour` for grounded, non-floating cardinal N/S/E/W edges at `dist=2..4`, including adjacent air/floor/hazard and headroom checks, ascent/flat landing rules and exact `3.5F`/`4.5F` maluses. No route locks or diagonal/backstep policy were added.
- [x] **3 — ServerPlayer keybind bridge:** `FollowTraversal.tickEdgeJump`, called before route advancement in `FollowModule.tickRoute`, faces `next.getBottomCenter()`, holds `zza=1.0F`, applies the sprint and grounded-lip rules, and maintains the same inputs while airborne until landing. `FollowRouteState`, `FollowSteering` and `VanillaPathfinder.resolveGroundGoal` remain unchanged.
- [x] **4 — Focused coverage and limits:** Added `FollowParkourTest` outside the deleted package for graph and input boundaries. All Java classes remain ≤250 lines, `CompanionPlayer` ≤150 and `client/` isolation is unchanged; batch line-limit/isolation checks were rerun.
- [x] **5 — Records and exact-head validation:** Updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`. Local build command is `gradlew.bat build`; exact-head PR #11 CI is the compile/unit-test gate and its result is reported on PR #11. GameTest, dedicated-server runtime and live-game validation are not claimed.

## Swimming jump and submerged-target corrections — 2026-12-27
- [x] **1 — No SWIMMING + Jump:** `FollowWaterInput.allowWaterJump` and the swimming pose writers suppress jump across water, dry-target surface, proximity, air-surface, tunnel and mirrored/retained pose paths. Moving dry-target surface swimming retains `Pose.SWIMMING`, `setSwimming(true)`, `jumping=false` and `zza=1.0F`.
- [x] **2 — Submerged targets are never dry:** Added `FollowShoreExitPolicy.isTargetOnDryLand(ServerLevel, ServerPlayer)` with the exact non-null, `!isInWater`, `!isUnderWater`, and no feet/below-water conditions. Effective in-water/underwater state is used by shore preparation, the water controller, water goals, A*, route refresh and water-exit/airborne decisions.
- [x] **3 — Shore water stays on the water route:** `FollowModule.shouldUseWaterRoute` now uses `inWater || hasShoreWater` without requiring `aiShoreExitActive`; `FollowWaterController.isCompanionInWater` shares feet/below water context. Standing shore exit remains shallow-water armed, with jumping and the `0.42` hop only on `horizontalCollision`.
- [x] **4 — Focused regression coverage:** Added pure tests for SWIMMING jump suppression, ceiling-contact/feet-water target classification and latch-independent shore-water routing; obsolete three-argument route helper calls were removed. All Java classes remain ≤250 lines and `CompanionPlayer` ≤150, with `client/` isolation unchanged.
- [x] **5 — Records and validation:** Updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`. Local build command: `gradlew.bat build`; exact-head CI is required after commit. GameTest, dedicated-server runtime and live-game validation are not claimed by this edit.

## Shore-contact jumping and near-target ceiling corrections — 2026-12-27 (superseded by the current swimming/submerged-target record above)
- [x] **1 — Contact-only shore jump:** `FollowWaterInput.lockedShoreExitInput` now uses `self.setJumping(self.horizontalCollision)` while preserving standing/non-swimming/level-pitch/`zza=1.0F` and the `0.42` hop floor on contact.
- [x] **2 — Active shore climb stays on water route:** `FollowModule.shouldUseWaterRoute` includes feet/below `FluidTags.WATER` only while `aiShoreExitActive` is true, preventing `VanillaPathfinder` from interrupting the step hop. Its lazy probe and truth table have focused tests.
- [x] **3 — Ceiling ascent distance gate:** `FollowAscentPolicy.shouldApplyCeilingAscent(distance, followDistance)` returns `distance > followDistance + 2.5`, or `true` for unknown/non-finite follow distance; the bound-target overload uses current 3D distance.
- [x] **4 — Near-target ceiling/corridor suppression:** `FollowWaterCentering` skips the `0.28` slide and `0.24` corridor boosts near the bound target. Only blocked positive upward `vy` is clamped to `0.0`; horizontal velocity and far-target behavior remain unchanged. Focused tests cover gate boundaries, unknown distance and velocity clamping.
- [x] **5 — Records and validation:** Updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`; all Java classes remain ≤250 lines and `CompanionPlayer` ≤150, with `client/` isolation unchanged. Local command is `gradlew.bat build`; exact-head CI, GameTest, dedicated-server runtime and live-game validation are not claimed by this edit.

## Shallow shore, dry-target rise and pitch/3D motion corrections — 2026-12-27 (superseded by the current shore-contact/ceiling record above)
- [x] **1 — Shallow shore latch:** `FollowShoreExitPolicy.isShallowShoreWater` checks water at feet/below, no water above and nonempty collision below. In-water dry-target shallow water arms the latch immediately; locked input writes standing/level pose and the `0.42` collision hop until dry grounded land clears it. Superseded forward-ground arming helpers and their obsolete test class are removed.
- [x] **2 — Dry-target surface rise:** Non-shallow water with a non-null dry target and requested `followDistance >= 2.0` retains `Pose.SWIMMING`/`setSwimming(true)` and applies a minimum upward `vy` of `0.08` while below the surface.
- [x] **3 — Pitch/distance vertical sprint:** `FollowWaterInput` requires both `abs(pitch)>60.0F` and `distance>followDistance+2.5`; the normal horizontal cone remains `-60..+60`. The old direction-`0.65` policy, record and tests are removed.
- [x] **4 — Near underwater 3D cap:** `FollowWaterMotion.capIfNotSprinting` clamps the full velocity magnitude when underwater and `distance<=followDistance+1.5`, using the target player's current 3D speed clamped to `0.05..0.09`; knockback, sprint and shore-latch guards remain.
- [x] **5 — Focused tests and records:** Updated focused JUnit sources plus `ARCHITECTURE.md`, this file and `CHANGELOG.md`; all Java classes remain ≤250 lines and `CompanionPlayer` ≤150. Local command is `gradlew.bat build`; exact-head CI, GameTest, dedicated-server runtime and live-game validation are not claimed by this edit.

## Shore and underwater movement corrections — 2026-12-27 (superseded by the current shallow-shore/pitch/3D record above)
- [x] **1 — Fluid-aware shore latch:** `FollowShoreExitPolicy.shouldClear` now clears only for `targetNull`, `targetInWater`, or `(!inWater && grounded && !inShoreWater)`. `hasShoreWater` checks `FluidTags.WATER` at the companion's feet and the block below, so shallow-water flicker cannot cancel the latch. The earlier dry-target arming, dead-code cleanup and raised-step probe remain unchanged; no obsolete four-argument `shouldClear` overload remains.
- [x] **2 — Shore-step hop:** `FollowWaterInput.lockedShoreExitInput` retains `STANDING`, non-swimming, jumping and `zza=1.0F`; in-water horizontal collision raises low vertical velocity to at least `0.42` without changing horizontal components.
- [x] **3 — Controlled underwater approach:** `FollowWaterController` routes `deepTarget || target.isUnderWater() || directTarget` through underwater movement instead of `surfaceWalkInput`. `FollowWaterMotion` retains the `0.09`/`0.06` horizontal caps and caps non-sprinting underwater upward velocity at `0.10` unless `aiShoreExitActive` is true; sprint, knockback and shore-exit behavior remain guarded.
- [x] **4 — Trace cleanup and focused tests:** Temporary `SHORE`/`SPEED` emission and blackboard trace-rate-limit state remain removed. Added focused coverage for shallow-water clearing, feet/below water detection, underwater routing and vertical caps; the changed helpers have production/test references and the obsolete four-argument `shouldClear` overload is removed. Client isolation and all Java line limits, including `CompanionPlayer` ≤150, are preserved.
- [x] **5 — Records and validation:** Updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed.

## Historical single-authority water movement corrections — 2026-12-27 (superseded)
- [x] **1 — Boolean shore-exit latch:** Replaced the production 20-tick timer with `CompanionBlackboard.aiShoreExitActive`; board/reset/cancel clears it, grounded dry exit and target water re-entry clear it, and arming uses `canWaterExit` or the `<=4.5` forward-ground fallback without route-emptiness conditions.
- [x] **2 — Single locked-input path:** `FollowModule` prepares before proximity; `FollowWaterController.tick` calls `lockedShoreExitInput` once and returns before pose/route/A* work while active. Route/A* refresh and pose/reset/ascent/centering writers are gated, and the vanilla pose latch remains immediately after `onClimbable()`.
- [x] **3 — Water throttle and final speed cap:** Preserved strict `distance > followDistance + 2.5` sprinting. `FollowWaterMotion` supplies `0.55F` without sprint and `1.0F` only with sprint, prevents water `walk` overwrites, and caps final non-sprint horizontal magnitude to `0.15` while preserving direction/vertical velocity through centering, corridor, ascent and travel hooks.
- [x] **4 — Combined centering:** Set `CENTER_PULL=0.15`; `narrowCenterVelocity` now combines current-axis and next-node correction before one interpolation, while the separate ascent pull remains `0.35`.
- [x] **5 — Focused tests and records:** Updated timer/pose/speed/centering tests and added latch/motion regression tests; updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`. All Java classes remain ≤250 lines and `CompanionPlayer` ≤150. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed.

## Historical shoreline exit and underwater sprint corrections — 2026-12-27 (superseded)
- [x] **1 — Stable shoreline exit:** dry and grounded targets use `waterExit` or the `<=4.5` empty/exhausted-route fallback with solid ground in a forward cardinal/diagonal neighboring column; diagonal dominant-axis flicker no longer selects the only probe. Existing supported-`next` shore behavior remains for targets in water.
- [x] **2 — Superseded timer lock:** The former continuous countdown lock was replaced by `CompanionBlackboard.aiShoreExitActive`; the current arming, clearing and single locked-input path are recorded in the single-authority task above.
- [x] **3 — Underwater sprint gate:** deep-dive sprint uses only `distance > followDistance + 2.5`; `directTarget` no longer forces sprint at or below the threshold.
- [x] **4 — Focused tests and records:** updated controller/input/route/pathfinder tests and added diagonal-ground fallback coverage; updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`. Java classes remain ≤250 lines, `CompanionPlayer` ≤150, and `client/` isolation is unchanged. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation remain separate and are not claimed.

## Underwater corridor, downhill and shore-exit corrections — 2026-12-27
- [x] **1 — Underwater ascent corridor:** three-node look-ahead is disabled for an active node above the companion or a rising node in the inclusive three-node window. Root intent uses rising next/direction `>0.05`/air surfacing (velocity remains `>0.01`, with controlled intent; this supersedes the earlier direction `>0.01` summary); corridor activation requires a rising underwater next or ascending air surfacing. The `0.15` tolerance, lifted-`0.2` full-AABB blocked/tight probe, `0.24` centering speed with `vy=0`, and centered `0.16` ascent/horizontal column lock are implemented without removing the prior ceiling slide-out.
- [x] **2 — Smooth straight descent:** downhill suppresses every jump source, including recovery; current-node approach and passed-node advancement use horizontal geometry with a following node and negative horizontal dot product. `faceDownhill` aligns head yaw to forward body yaw with bounded shortest-arc steps instead of tracking the player's eyes.
- [x] **3 — Boolean shore-exit pose loop:** `aiShoreExitActive` is reset by board/reset/cancel paths and cleared on grounded dry exit or target water re-entry. Locked input faces the target and writes standing, jumping and forward input; controller/input/reset/vanilla-pose guards prevent swimming overwrite while the latch is active.
- [x] **4 — Focused tests:** Added ascending look-ahead suppression/window boundaries, corridor hold/center/climb-column and intent tests, downhill no-jump/horizontal progression/wrap-safe head-yaw tests, and shore-exit countdown/pose-lock/reset coverage. Existing ceiling, `>3.0` drop, and supported-ground/creative-flying tests remain.
- [x] **5 — Records and static checks:** Updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`; all Java classes remain ≤250 lines, `CompanionPlayer` ≤150, and `client/` isolation is unchanged. Parser/static checks pass. Exact-head PR #9 CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation remain separate and are not claimed.

## Problems 5–7 navigation corrections — 2026-12-27
- [x] **1 — Underwater ceiling slide-out:** upward intent includes direction/velocity above `0.01`, controlled ascent and
  `airSurfacing`, even with a null ascent target. The lifted `0.2` AABB probe releases blocked `vy` to `-0.03`; horizontal
  fallback is target → direction → velocity → nearest clear water neighbor among eight cardinal/diagonal positions, with
  a `0.28` slide component and preserved horizontal velocity. `FollowAscentPolicy` retains upward/air-surface targets.
- [x] **2 — Smooth safe step-down:** `isNearWaterOrDrop` uses a strict `>3.0` drop threshold while retaining water and
  unknown-support hazards. Safe downhill steering uses the active/next node's horizontal projection, keeps forward input,
  skips sharp-turn damping/early clearing, and allows genuinely passed upper nodes to advance without backward spinning.
- [x] **3 — Surface pose flicker:** dry-target swimming lock now requires `target.onGround()` or creative `flying`;
  airborne water-surface jumps retain `updateSurfacePose` and `aiSurfacePoseLockTicks` hysteresis instead of toggling pose.
- [x] **4 — Focused tests and records:** Updated ceiling, neighbor-selection, `3.0`-drop, passed-upper-node and lock
  predicate tests; updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`. Java classes remain ≤250 lines,
  `CompanionPlayer` ≤150 and `client/` isolation is unchanged. Parser/static checks passed; exact-head CI, GameTest and
  live-game validation are not claimed by this record.

## Four navigation fixes — 2026-12-27
- [x] **1 — Pre-contact step-up:** `canPreContactStepJump(self, moveDirection)` uses normalized horizontal steering
  ×`0.85`, with velocity fallback only at `<=1.0E-6`; ahead/edge probes require solid top `selfY+0.55..1.05` and loaded
  collision-free `above()`/`above(2)`. Rising next nodes within `1.35` force jump without near/narrow/low-ceiling suppression;
  the existing sprint policy is unchanged.
- [x] **2 — Water pose, shore and flying routes:** a dry target locks swimming pose/flags while the companion remains in
  water, without surface-walk/reset pose writes. Movement continues toward a real supported solid shore or until leaving water.
  Creative-flying targets route to the nearest surface below/ground goal without air direct-line or per-tick direct refresh.
- [x] **3 — Rocket-speed overshoot:** surface follow (`!deepTarget && !directTarget`) requests `sprint=false`; centering
  velocity pull is restricted to `narrow == true`, and open water receives no extra `centeredVelocity`.
- [x] **4 — Underwater ceiling velcro:** the full entity AABB is lifted `0.2`; blocked upward travel clamps `vy<=0` and
  slides `0.28` blocks/tick toward the next open node's horizontal center. Clearance restores upward speed while preserving
  horizontal velocity; upward graph full swim-box/AABB clearance remains required.
- [x] **5 — Focused tests and records:** Added regression sources for all four policies and updated `ARCHITECTURE.md`, this
  file and `CHANGELOG.md`. Parser/static checks passed; exact-head CI, GameTest and live-game validation are not claimed here.

## Step, pre-jump, proximity-height and ascent-centering corrections — 2026-12-27
- [x] **1 — Bounded pre-jump:** `FollowTraversal.shouldPreJump` examines only `nodeIndex+1`, requires a rise above
  `selfY+0.1` and horizontal bottom-center distance `<=1.35`. `FollowModule` retains narrow/low-ceiling, edge and
  downhill guards; a single-node `FollowJumpClearance.hasClearRisingAhead` overload retains loaded/front/openable
  and target-clearance checks without changing the existing two-node rising-ahead policy.
- [x] **2 — Proximity height limit:** `FollowProximityController.MAX_HEIGHT_DIFFERENCE` is `0.35`. Both `holding`
  entry and exit require `abs(dy)<=0.35`, preventing a lower-step hold when the target is on an upper step; water's
  full-3D distance hysteresis is unchanged.
- [x] **3 — Current-voxel ascent centering:** upward water travel with `direction.y>0.1`, including air surfacing,
  applies a `0.35` horizontal pull toward the current water voxel's `x+0.5/z+0.5` axis. Vertical rising speed,
  downward/horizontal motion and knockback/water guards remain unchanged.
- [x] **4 — Focused tests:** Added pre-jump lookahead/range/height cases, `0.35` proximity enter/exit boundaries,
  current-voxel ascent pull/vertical-preservation and `direction.y=0.1` threshold coverage.
- [x] **5 — Records and static checks:** `ARCHITECTURE.md`, this file and `CHANGELOG.md` are updated. All main Java
  classes remain ≤250 lines, `CompanionPlayer` is 149 lines, no changed main file imports client code, and neither
  `client/` nor `WaterVoxelGraph` changed. Exact-head PR #9 `build` remains the final compile/unit-test gate;
  GameTest, dedicated-server runtime and live-game validation are not claimed.

## Rising-node, oxygen-lock and underwater-ceiling corrections — 2026-12-27
This section supersedes conflicting historical air-surface and sprint descriptions below.
- [x] **1 — Oxygen surfacing lock:** `FollowAirController.AIR_SURFACE_TRIGGER=45`; while `board.airSurfacing` is
  active, `air < maxAir` retains the surface lock and only `air >= maxAir` releases it. Water Breathing helper
  policies remain available; the shared magma low-air trigger follows `45`, while magma recovery remains `240`.
- [x] **2 — Rising-node traversal:** land node advancement, including forward-recovery progression, is held while
  `self.getY() < next.getY() - 0.15`. Rising/active and next-two-node height-change routes suppress sprint;
  `collisionJump` uses forward recovery with jump instead of backward recovery and remains a valid jump request.
- [x] **3 — Ceiling-aware swimmer targets:** `FollowWaterCentering.swimmerCenter(pos, ceilingBlocked)` keeps the
  horizontal center and uses `pos.getY()+0.20` for a solid ceiling, otherwise the normal `+0.5` center. Progression,
  centering and look-ahead in `FollowWaterRoute` and `WaterRouteSteering` use the same target; land bottom centers
  and the `WaterVoxelGraph` engine are unchanged.
- [x] **4 — Focused tests:** Updated air/magma boundary tests and added rising-node, collision-recovery, solid-ceiling,
  centering, route-progression and look-ahead coverage without changing the water pathfinding engine.
- [x] **5 — Final records and exact-head CI:** `ARCHITECTURE.md`, this file and `CHANGELOG.md` are updated; production
  classes remain ≤250 lines, `CompanionPlayer` ≤150 and `client/` isolation is unchanged. Exact-head PR #9 `build`
  is the compile/unit-test gate. GameTest, dedicated-server runtime and live-game validation are not claimed.

## Bounded water, tunnel and oxygen corrections — 2026-12-27
- [x] **1 — Bounded surface search:** `WaterSurfaceFinder.scan` uses only the clamped `eyeY-6..eyeY+18` vertical band
  (`max(minBuildHeight, ...)` / `min(maxBuildHeight-1, ...)`), includes `eyeY` in its cache key, and
  `WaterAStarPathfinder.MAX_VISITED_NODES` is `1200`. Focused band/clamp and budget tests are included.
- [x] **2 — Swimming proxy and dry tunnel edges:** `VanillaPathfinder.proxy` uses `FollowPathfindingProxy` plus
  `prepare(proxy, true)` for every requested companion swimming state, even during land pathfinding.
  `FollowPathEvaluator` adds supported horizontal `WALKABLE` dry-tunnel neighbors only with clear feet, blocked head
  and solid support while `Pose.SWIMMING` is active. Other land pathfinding rules and `WaterVoxelGraph` are unchanged.
- [x] **3 — Narrow-passage steering:** `WaterRouteSteering` and `FollowModule` disable the three-node look-ahead when
  the current/next node is narrow or a tunnel, or `board.aiTunnelSwimming` is set, and steer only to the next node
  center. `FollowWaterCentering` actively centers a swimming companion on the current block's `x+0.5/z+0.5` axis and
  the next node's full center in a narrow passage.
- [x] **4 — Full-oxygen recovery:** `FollowAirController.AIR_RESUME=300`; each tick passes `maxAir=self.getMaxAirSupply()`
  to `shouldResumeAfterAirSurface(air, maxAir, waterBreathingSurfacing)`. Normal recovery requires `air >= maxAir`,
  while the existing Water Breathing interruption behavior is preserved. Magma recovery remains at `240`.
- [x] **5 — Focused validation and records:** Added focused vertical-band, `1200`-budget, dry swimming-proxy,
  dry-tunnel `WALKABLE`, look-ahead suppression/centering and full-oxygen tests. `ARCHITECTURE.md`, this file and
  `CHANGELOG.md` are updated. Exact-head PR #9 `build` is the final compile/unit-test gate; GameTest, dedicated-server
  runtime and live-game validation are not claimed.

## Live-test narrow-water and debug corrections — 2026-12-27
- [x] **1 — Centered underwater transitions:** underwater approach/passed thresholds are `0.35`/`0.85`, land remains `0.75`/`1.8`, and a blocked next-line transition cannot advance before the current center is within `0.28`.
- [x] **2 — Narrow-passage center pull:** `FollowWaterCentering` applies a `0.25` full-3D pull to the existing velocity toward the active underwater node center; direct fallback, shore exits and land steering are unchanged. The controller remains ≤250 lines.
- [x] **3 — Corner-safe water diagonals:** `FollowWaterGraph` requires both orthogonal side voxels to be water and collision-clear. The existing `WaterVoxelGraph` water-only engine is preserved.
- [x] **4 — Continuous debug routes:** normal and escape routes publish the remaining node slice every tick through `CompanionDebugEvents`; `DebugWorldRenderer` stays in `client/` and uses center-height route segments.
- [x] **5 — Focused tests and records:** threshold, centered-hold, center-pull, diagonal-side and remaining-route tests are included; `ARCHITECTURE.md`, this file and `CHANGELOG.md` are updated. Final exact-head PR #9 `build` is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed.

## Water-only 3D A* routing — 2026-12-27
- [x] **Water voxel graph:** `WaterVoxelGraph` uses only loaded `FluidTags.WATER` nodes with collision-free
  0.6-block swimming clearance. It provides six axis edges, corner-safe horizontal diagonals, excludes every
  `DRAG_DOWN` bubble node, and adds `1.5F` for wall-adjacent destinations. No ground-support search,
  `WalkNodeEvaluator`, `Zombie`, or swim proxy is used.
- [x] **3D A* integration:** `WaterAStarPathfinder` owns water-only A*, direct eye/body line-of-sight routing,
  safe start/goal snapping and route refresh state. `FollowWaterRoute` now uses it instead of `VanillaPathfinder(true)`;
  land pathfinding and land rules are untouched.
- [x] **Real surface recovery:** `WaterSurfaceFinder` requires water at the candidate and below it, no water in
  either of the two blocks above, and two collision-free air blocks. `FollowAirEscape` probes candidates with the
  new A* engine, excludes the stalled target after 15 ticks, tries alternatives, and releases air locks for player
  following when every candidate is blocked. Direct ascent also requires a continuous clear water column.
- [x] **Node steering:** `WaterRouteSteering` selects the farthest clear look-ahead node within three nodes and
  feeds node-centered directions to `FollowRotation.faceNode`; direct lines retain the 3D target direction. The
  `FollowAscentPolicy` rising limit remains `0.16` block/tick.
- [x] **Focused tests and scope:** Added graph/hitbox/diagonal/wall-cost/A*/cave/surface/look-ahead tests. Production
  classes remain ≤250 lines, `CompanionPlayer` ≤150 lines, and `client/` isolation is unchanged. Exact-head PR #9
  `build` is the compile/unit-test gate; GameTest, dedicated-server and live-game validation are not claimed.

## Live-test anchor, orbit and ascent corrections — 2026-12-27
- [x] **Open-surface graph edge:** allow the upward air edge only from a genuine open surface with two clear
  blocks above; sealed cave air pockets remain excluded. Focused graph tests cover both cases.
- [x] **Escape progress recovery:** apply the 15-tick/0.2-block progress check to air escapes, reset and reroute
  to another open surface when stalled. The previous goal is retained when no alternative exists; suppression
  state and its early giving-up return are removed, while player-follow fallback preserves air-recovery locks.
  Alternative selection, route-goal restoration and lock retention have focused tests.
- [x] **Node-centered underwater steering:** face the active A* node center in deep-dive/escape movement, use
  the 1.15 approach radius and 2.2 tangent-passed threshold, and keep player-eye facing only for proximity holds.
  Rotation, approach and tangent-boundary tests are included; land thresholds remain unchanged.
- [x] **Controlled vertical ascent:** remove the vertical `-90° + W + Jump` double impulse on upward ascent,
  deep-dive and vertical-sprint paths; disable upward sprint/jump/vertical forward input and cap rising velocity
  at 0.16 block/tick before and after travel. `FollowAscentPolicy` restores node pitch after the physics step;
  downward vertical-sprint, land, knockback and magma behavior remain unchanged. Focused policy/input tests included.
- [x] **Final tests, records and CI:** focused policy/input/route tests, documentation and boundary checks are
  complete; exact-head PR #9 `build` is the compile/unit-test gate. GameTest, dedicated-server runtime and live-game
  validation are not claimed.

## Remaining live-test underwater fixes — 2026-12-27
- [x] **Swim path malus and proxy AABB:** float mode sets `WATER` and `WATER_BORDER` malus to `0.0F`;
  land retains its fallback. The swimming proxy refreshes dimensions and explicitly rebuilds a `0.6 × 0.6`
  AABB. Focused policy and bounding-box tests are included.
- [x] **Indirect air escape:** prefer a direct clear-line open exit, then use the nearest genuine open exit
  in the approved search volume with a dedicated water A* route; return `null` only when no such exit exists.
  Focused selection and escape-direction tests are included.
- [x] **Controlled ascent (earlier iteration):** disabled ascent sprint and capped vertical velocity at `0.26`
  while retaining the requested swimming pose, pitch, jump and forward input. This is superseded by the active
  `FollowAscentPolicy` 0.16/no-double-impulse correction above; downward vertical-sprint behavior remains unchanged.
- [x] **Focused tests, records and CI gate:** graph/proxy/air-escape/route/ascent tests, documentation,
  line/client-boundary checks and the final exact-head PR #9 `build` are the compile/unit-test gate.
  GameTest, dedicated-server runtime and live-game validation are not claimed.

## Current hazard and navigation hardening — 2026-12-27
This section supersedes conflicting historical policy descriptions below.
- [x] **Damage/knockback scope:** `CompanionDamageController` skips the custom knockback/recording path for an
  attacker-null source or `DamageTypes.DROWN`/`HOT_FLOOR`; hurt lifecycle bookkeeping still runs. Other attacker
  damage keeps the existing knockback path. The focused policy test covers all three predicate inputs.
- [x] **Closed-cave exits:** `FollowAirEscape` keeps the 3D search and clear-line reachability check, but an exit
  must have an open surface or open sky. Two clear air blocks alone and nearest closed-water fallback are not
  accepted; no reachable exit returns `null` for selection, while an existing escape goal is retained for retry.
- [x] **Magma protection:** low-air magma following uses the shared air threshold (`45`), yields to a reachable
  open surface, and retains target-on-magma priority. Approach/destination protection keeps Shift/crouching;
  the water fallback scans an expanded AABB, includes magma at the feet or below with non-positive height, and
  does not replace a swimming pose with crouching. Water-scoped crouch retention remains in
  `CompanionSwimmingPose`.
- [x] **Water fallback and 3D input:** direct-target fallback requires distance beyond `followDistance` plus an
  empty, unreachable, stalled, or finished route. It bypasses the shore-exit branch and requests swimming. The
  vertical sprint threshold is strict `abs(dy)>0.65`; ninety-degree pitch is used only for a fully vertical
  direction (`horizontalDistanceSqr()<=1.0E-6`), while diagonal directions use normal facing.
- [x] **Focused tests and records:** the changed damage, air, magma, knockback, route and water-input tests are
  included. The final exact-head PR #9 `build` is the compile/unit-test gate; local command is
  `gradlew.bat build`. These tests are helper/policy tests, not GameTest, dedicated-server or live-game validation.

## Underwater pathfinding fidelity — 2026-12-27
- [x] **One-block water gates:** same-Y and vertical water transitions require water at both endpoints and a
  collision-free destination feet block, not destination head clearance. Supported shore transitions retain
  their two-clear-block rule; downward-bubble and open-surface protections remain unchanged.
- [x] **Evaluator and proxy:** float mode maps clear water to `PathType.WATER` without disturbing existing
  tunnel/door policy order. Land pathfinding keeps the ordinary Zombie proxy; only swim mode prepares a
  `SWIMMING` proxy with 0.6-block dimensions.
- [x] **Real underwater goal and stalled refresh:** underwater targets resolve to `target.blockPosition()`;
  only surface swimmers use `topWater`, with a separate surface query for deep-dive depth. Both land and
  underwater targets now refresh a route after 15 ticks below `0.2` blocks of progress (`distanceSqr < 0.04`).
- [x] **A* node fidelity:** underwater route nodes use `getCenter()` and full 3D `0.75` approach distance.
  Deep dives follow `next.getCenter()` only for a valid original A* direction; direct target movement remains
  limited to an exhausted route or `directTarget` fallback. Land/shore progression is unchanged.
- [x] **Focused validation and records:** graph, evaluator, proxy, goal, progress, route and controller tests
  are included. `ARCHITECTURE.md`, this file and `CHANGELOG.md` are updated. Final exact-head PR #9 `build`
  is compile/unit-test evidence only; GameTest, dedicated-server runtime and live-game validation are not claimed.
  Main classes remain ≤250 lines, `CompanionPlayer` ≤150 lines, and `client/` isolation is unchanged.

## v0.3.0 closed-cave follow correction — 2026-12-27 (historical, superseded above)
- [x] **Reachable open exits:** `FollowAirEscape.find` uses `CompanionPlayer`/`BlockPos` and
  `FollowSteering.clearLine(self, pos.getCenter())`; `select` requires both open-exit and reachability predicates.
  Removed the nearest-clear-water and sealed-ceiling fallbacks; no genuine reachable exit returns `null`.
- [x] **Player-follow handoff:** Underwater without ascent and with `escape == null`, the controller clears
  `airSurfacing` and `waterBreathingSurfacing`, sets `airFollowSuppressed`, and returns `false` so normal player
  following resumes. Suppression releases for a reachable exit, valid ascent, air recovery, or leaving water;
  blackboard reset clears it. Focused tests cover blocked clear-line, null selection, flag/return behavior,
  suppression and recovery.
- [x] **Release 0.3.0:** `mod_version=0.3.0`, target artifact `aicompanion-0.3.0.jar`, and the complete feature
  list is in `CHANGELOG.md` under `v0.3.0`. All classes remain ≤250 lines, `CompanionPlayer` ≤150, and `client/`
  isolation is unchanged. CI is compile/unit-test evidence only; no GameTest, dedicated-server runtime or live-game
  validation is claimed.

## Prior live-test water-navigation corrections — 2026-12-27 (superseded by v0.3.0)
The earlier N/W/S/M entries below are historical where they conflict with this completed correction.
- [x] **L1 — Low-ceiling air and 3D escape:** `isAtSurface` requires `isOpenSurface(level, feet)` or
  `isOpenSurface(level, feet.below())`; low-ceiling pockets retain `Pose.SWIMMING`. `FollowAirEscape` searches
  `dy=-4..+2`, `x/z=±12`, prefers open-sky/open-surface/two-open-air water and otherwise nearest clear/clearAbove
  water. Escape uses `SWIMMING`, Sprint/Ctrl, `zza=1.0F` and target-Y-based vertical speed without a zero-velocity stop.
- [x] **L2 — Surface bobbing:** `SURFACE_BOB_FLUID_HEIGHT=0.22`; jumping is true at `>=0.22` and false below it,
  including oxygen-refill bobbing. Boundary and far/near surface-input tests are included.
- [x] **L3 — Stable surface pose:** `DEEP_DIVE_DEPTH=1.35`, `SURFACE_STAND_DISTANCE=3.8`,
  `SURFACE_SWIM_DISTANCE=5.5`, and `SURFACE_POSE_LOCK_TICKS=20`. Hysteresis and lock-boundary tests are included.
- [x] **L4 — Magma protection:** `FollowMagmaProtection` keeps Shift and `Pose.CROUCHING` in the `1.5`-block
  approach and at the destination. `FollowMagmaController.move` never calls `setShiftKeyDown(false)`. Without that
  controller, `FollowWaterController.tick` and the proximity return path retain Shift on magma underfoot or within
  `0.4` blocks above it after final pose writes; the swimming-pose guard preserves crouching.
- [x] **L5 — Focused tests and records:** Added low-ceiling, 3D candidate/input, bobbing, dive/pose hysteresis,
  magma approach/underfoot and crouch-pose tests. Updated `ARCHITECTURE.md`, this file and `CHANGELOG.md`.
  All classes remain within 250 lines, `CompanionPlayer` within 150, and `client/` is unchanged. Code head `c9b1b14`
  passed CI run `52549486225` / job `162587772271`; the final documentation head is checked by PR #9 exact-head
  `build`. CI is compile/unit-test evidence only; GameTest, dedicated-server runtime and live-game validation remain
  separate and are not claimed.

## Navigation input and hazard corrections — 2026-12-27 (historical)
- [x] **N1 — Air and surface inputs:** Ascent uses `SWIMMING`, negative pitch, Sprint+W+Jump. Air-surface breathing
  uses `STANDING` and fluid-height-only bobbing (`<0.35` false, `>=0.35` true); far horizontal targets use W+jump
  without sprint, near targets use `zza=0` and bobbing, and air `>=240` resumes normal diving.
- [x] **N2 — Vertical dive inputs:** Strict `abs(direction.y)>0.25` selects `SWIMMING` input. Downward uses positive
  pitch, Sprint+W, no jump/Shift; upward uses upward look, Sprint+W+Jump. Boundary and input tests are included.
- [x] **N3 — Bubble and magma safety:** Downward bubble columns cannot add upward graph edges, including pre-existing
  neighbors. Magma/target departure holds Shift on magma or in a downward bubble, seeks the nearest safe horizontal
  water at `magmaPos.above().relative(N/S/E/W)`, and releases only after safe water; magma escape retains `STANDING`.
- [x] **N4 — Supported shore routing:** Open-water vertical air exits are removed. Only horizontal same-Y/`Y+1`
  shore transitions with non-climbable solid support below are accepted; `shouldShoreExit` checks `next.below()`.
  The `>4.8` sprint-swim and `<=4.2` standing+bobbing hysteresis is preserved.
- [x] **N5 — Focused tests and records:** Added far/near surface, both vertical directions/thresholds, downward-bubble
  graph, magma Shift, open-water exit and solid-ground shore coverage. Updated `ARCHITECTURE.md`, this file and
  `CHANGELOG.md`; these rules supersede conflicting earlier W1/W2/M1 descriptions. Class limits remain 250 lines and
  `CompanionPlayer` remains within 150. Final PR #9 exact-head `build` is the compile/unit-test gate; GameTest,
  dedicated-server runtime and live-game validation remain separate.

## Five live-game water-surface corrections — 2026-12-27
- [x] **W1 — Natural surface bobbing:** `FollowWaterInput`, `FollowProximityController` and `FollowAirController`
  disable jumping below fluid height `0.35`, enable it at `>=0.35` or eye-near-water contact, and cover standing
  breathing, waiting and surface walking. Commit `97bf18e`; exact-head CI `52474654387` / job `162334355124` passed.
- [x] **W2 — Stable water goals and routing:** `FollowWaterController.resolveWaterGoal(ServerLevel, ServerPlayer)`
  locks the goal to the target column's top water block; `FollowWaterGraph` adds the top-water-to-open-air edge;
  direct surface steering is limited to horizontal `<=6.0` with a clear line. Commit `001b12f`; exact-head CI
  `52475027864` / job `162335586545` passed.
- [x] **W3 — Depth-gated diving and surface pose:** Deep dive requires
  `surfaceY - target.getY() >= 0.8` using the real fluid height. Surface sprint-swim requires `SWIMMING` and horizontal
  distance `>4.8`; hysteresis is swim-to-standing `<=4.2`, standing-to-swim `>4.8`, with a `10`-tick blackboard pose
  lock shared by proximity and water ticks. Initial commit `ffaca8c` passed exact-head CI `52475593062` / job
  `162337420844`; the final depth-only predicate is covered by the W5 exact-head gate.
- [x] **W4 — Shore transitions and route refresh:** `FollowWaterGraph.isShoreTransition` accepts same-Y and `Y+1`
  horizontal shore nodes with the requested water/solid/clear checks. `FollowWaterRouteProgress` resets/recomputes
  after `15` ticks below `0.2` blocks of progress for a land target; leaving water clears the route immediately.
  Commit `90064f4`; exact-head CI `52475873179` / job `162338350679` passed.
- [x] **W5 — Focused tests and records:** Added boundary coverage for every threshold, graph edge, pose lock and
  route-refresh rule, including blackboard reset and immediate land clearing; updated `ARCHITECTURE.md`, this file and
  `CHANGELOG.md`. Final PR #9 exact-head `build` is the compile/unit-test gate; GameTest, dedicated-server runtime and
  live-game validation remain separate and are not claimed.

## Live-game stability corrections — 2026-12-27
- [x] **S1 — Climbable pose override:** `CompanionSwimmingPose.updateSwimming` and `FollowTunnelController.update`
  clear `aiTunnelSwimming`/`aiSwimming`, call `setSwimming(false)`, and force `Pose.STANDING` on climbable blocks.
- [x] **S2 — Ladder-top exits:** `FollowLadderGraph.hasSupport` accepts the top above a `CLIMBABLE` block when the
  position is not a `TrapDoorBlock`; `FollowModule.ladderStep` aligns top exits to `x+0.5`, `z+0.5`.
- [x] **S3 — Airborne goals:** `VanillaPathfinder.resolveGroundGoal` checks support columns touched by the horizontal
  corners of an airborne target's bounding box, not only its center column.
- [x] **S4 — Surface and air following:** `SURFACE_WALK_DISTANCE=3.5` uses `STANDING + jumping` at `<=3.5` and swimming
  above it. Air-surface following keeps standing/jumping, softly faces every tick, follows a non-underwater
  surface/upper-layer target beyond `followDistance` with `zza=1.0F` and `sprint=false`, and resumes diving after the
  target dives and `airSupply>=240`.
- [x] **S5 — Underwater pose and sprint:** A walking/`STANDING` underwater target synchronizes to `STANDING` only at
  3D distance `<=3.0`; farther targets remain `SWIMMING`. Water/surface ticks clear sprint whenever the companion is
  not in `SWIMMING`.
- [x] **S6 — Magma seating:** `FollowMagmaController.stand` retains `STANDING + Shift`, damps horizontal velocity by
  `0.2`, uses `Math.min(vy, -0.08)`, and soft-faces the target on every active tick.
- [x] **S7 — Focused tests and records:** Added boundary/policy tests for these rules, updated the three project docs,
  preserved `client/` isolation, and kept all Java classes within 250 lines (`CompanionPlayer` within 150). PR #9's
  exact-head `build` workflow is compile/unit-test evidence only; GameTest, dedicated-server runtime and live-game
  validation remain separate.

## Magma following and regression coverage — 2026-12-29
- [x] **M1 — Underwater magma following:** `FollowMagmaController` is integrated after `waterController.tickAir(...)`.
  It remains water-only, triggers for an underwater target above `Blocks.MAGMA_BLOCK` or air `<=150` without Water
  Breathing, searches within `12` blocks, preserves adjacent-empty/same-block fallback with player-block exclusion,
  and uses `Pose.STANDING` plus Shift on `magmaPos.above()`. Target departure with air `>=240` releases Shift and
  resumes normal following. `FollowModule` remains within 250 lines.
- [x] **M2 — Focused regression tests:** Added magma trigger/radius/fallback/player-exclusion/pose tests and direct
  coverage for Water Breathing lock clearing, nearest clear-head tunnel escape and the horizontal `5.0` surface
  policy. Existing tests retain the `3.0` default, underwater pose mirroring, surface breathing `0.0F`/jump/`STANDING`,
  swimming-tunnel `WALKABLE`/`1.5` entry, open wooden trapdoor/ladder continuation and `1.2..2.8` door reach policies.
  `ARCHITECTURE.md`, this file and `CHANGELOG.md` are updated; final exact-head CI is compile/unit-test evidence only.
  GameTest setup and runtime/in-game validation remain separate user approvals.

## Unified 3D navigation upgrade — 2026-12-27
- [x] **U1 — Unified ladder graph:** `FollowLadderGraph` is called by `FollowPathEvaluator.getNeighbors`; it adds
  climbable entry and `y+1`/`y-1` edges plus clearance-checked top-platform horizontal edges with `0.5F` malus.
  Ordinary non-ladder drops of at least two blocks receive an idempotent `16.0F` malus. `FollowModule` owns the single
  main route and directly climbs/descends with `DESCENT_SPEED = -0.15`; the later dead-code audit removed the disabled
  `FollowLadderController` and its progress state. Vertical route progress uses full 3D distance. Focused graph and route-policy tests are included.
- [x] **U2 — Bottom trapdoors:** Allow closed wooden `Half.BOTTOM` trapdoors in `canRouteInteract` despite hitbox
  intersection, within `<= 2.5` blocks and with valid `FollowBarrierClearance`, including head-below/ladder-above cases.
- [x] **U3 — Swimming and air:** Added real `Pose.SWIMMING`/`setSwimming` movement toward the target, reset on stop
  or water exit except for the collision-blocked one-block tunnel exception, and water-only same-column `y±1` graph
  transitions requiring water at both endpoints and clear
  destination/head positions. Low air (`<=90`) suspends target following for direct upward surfacing and holds breathing
  until `>=240`. Added `FollowAirController`, `FollowWaterGraph`, focused graph/air/vertical-route tests; code head
  `0bc39e1` passed CI `52429464343` / job `162185070389`. CI is compile/unit-test evidence only.
- [x] **U4 — Partial-route refresh:** `VanillaPathfinder` refreshes immediately when `!routeReachable && !route.isEmpty()`
  and the companion is within `2.0` blocks of the last node, bypassing only the periodic wait. Focused tests cover the
  distance boundary, reachable/empty routes and the pre-interval case; code head `87bebff` passed CI `52429727761` /
  job `162185890675`.
- [x] **U5 — Validation:** Focused ladder/fall, bottom-trapdoor, underwater vertical-node, air-threshold and partial-route
  tests are present; `ARCHITECTURE.md`, `TASKS.md` and `CHANGELOG.md` are updated. CI is compile/unit-test evidence only,
  not GameTest, dedicated-server runtime or in-game approval; the final documentation head is validated by PR #9's
  exact-head `build` workflow.
- [x] **U6 — Deep diving and surface swimming:** Underwater targets and lower active water nodes use swimming pose,
  no jumping and `vy = clamp(dy * 0.12, -0.22, 0.22)`; low air (`<=90`) and the Water Breathing duration/depth policy
  can interrupt the follow. Other targets beyond `followDistance + 2.5` swim without jumping, with `vy = 0.06` only at
  eye depth `>=0.4`; nearer targets reset
  swimming/standing pose and use normal walk/jump input. Focused policy tests are included; code head `1936cfb` passed
  CI `52440351089` / job `162221593069`. CI is compile/unit-test evidence only.
- [x] **U7 — Supported shore edges:** `FollowWaterGraph` adds horizontal `from.relative(dir).above()` exits only from
  water nodes to non-water destinations with solid non-climbable support below and two clear body positions. Focused
  geometry, fluid, support, clearance and closed-node tests are included.
- [x] **U8 — Ladder fall/top entrances:** `FALL_MALUS` is `16.0F`; horizontal ladder-top entrances require a climbable
  destination `below()` and two clear body positions and use the shared `0.5F` minimum malus. Focused fall and entrance
  policy tests are included.
- [x] **U9 — Own-column trapdoors:** `FollowDoorController.tickRoute` uses `FollowTrapdoorScanner` to check feet,
  `above()` and `above(2)` for closed non-iron wooden trapdoors within `2.5` blocks without eye-to-top head collision.
  The scanner is separate so `FollowDoorController` remains within 250 lines.
- [x] **U10 — Follow range and search horizon:** `followrange` accepts `64.0` while the blackboard default remains
  `32.0`; `VanillaPathfinder` caps region/path calculations at `effectiveRange = min(followRange, 40.0F)` and retains
  the `2.0`-block partial-route refresh. Focused command and pathfinder tests are included.
- [x] **U11 — Focused validation and records:** Water, shore, ladder, trapdoor, command and pathfinder unit tests are
  present; `ARCHITECTURE.md`, `TASKS.md` and `CHANGELOG.md` record the changes. Code head `04406ac` passed CI
  `52441163451` / job `162224301337`. CI is compile/unit-test evidence only, not GameTest, dedicated-server runtime or
  in-game approval; the final documentation head is checked by PR #9's exact-head `build` workflow.

## Current proximity, water, tunnel and trapdoor corrections — 2026-12-27
- [x] **P1 — Water proximity hold:** `FollowProximityController` owns the extracted hold policy and uses full 3D
  distance, horizontal damping and zero underwater vertical drift. Surface holding resets swimming and requests jumping;
  deep-dive sprinting starts only beyond `followDistance + 2.5` and stops inside that radius. Non-underwater targets use
  swimming beyond horizontal `5.0` blocks and surface walk/jump otherwise. Focused distance, hysteresis, velocity and threshold tests
  are included.
- [x] **P2 — Shore exit:** A non-water or rising active route `next`, or `waterExit`, takes priority over deep diving and
  surface swimming. `FollowWaterInput` writes reset swimming, the appropriate `Pose` (`STANDING` when clear, retained
  `SWIMMING` in a blocked tunnel), `jumping = true` and `zza = 1.0F`.
- [x] **P3 — One-block tunnels:** `CompanionSwimmingPose` preserves `Pose.SWIMMING`/`setSwimming(true)` while the block
  above has solid collision, including after water ends, and stands only when clear. `FollowPathEvaluator` maps the
  collision-free swimming tunnel position to `WALKABLE`; focused retention and path-policy tests are included.
- [x] **P4 — Water Breathing:** While underwater, `FollowAirController` checks `MobEffects.WATER_BREATHING`, calculates
  remaining `effect.getDuration()` and nearest-open-surface depth, and suspends target following with `airSurfacing` when
  duration is at most `(int) Math.ceil(depth) * 8 + 60`. The interruption reason is tracked separately, and existing
  low-air `90`/`240` hysteresis is preserved without cancelling an active Water Breathing interruption.
- [x] **P5 — Wooden trapdoors:** `FollowTrapdoorPolicy`, `FollowLadderGraph`, `FollowDoorController.canRouteInteract`
  and `FollowTrapdoorScanner` support closed hand-openable wooden `Half.TOP` and `Half.BOTTOM` except iron. Shared range
  is `<=2.5` blocks with `FollowBarrierClearance`; the established bottom hitbox exception and top `1.0`-block lower-bound
  and hitbox rules are covered by focused tests.
- [x] **P6 — Focused validation and records:** Underwater hold, sprint thresholds, shore pose/jump/forward output, tunnel
  pose/path preservation, Water Breathing threshold and TOP/BOTTOM trapdoor tests are present. `ARCHITECTURE.md`,
  `TASKS.md` and `CHANGELOG.md` are updated. Final exact-head CI is required before reporting; CI is compile/unit-test
  evidence only, not GameTest, dedicated-server runtime or in-game approval.

- [x] **P7 — Surface defaults and pose synchronization:** `followDistance` defaults to `3.0`; non-underwater targets
  use horizontal `<=5.0` standing+jump and `>5.0` swimming. Underwater target `SWIMMING`/`STANDING` pose is mirrored
  with an `aiStandingUnderwater` override. Open-surface air breathing writes pitch `0.0F`, jumping and `STANDING`.
  Focused default, threshold, pose and breathing-input tests are included; exact-head CI is required.

- [x] **P8 — Underwater tunnel and breathing locks:** Sufficient Water Breathing duration immediately releases an
  existing surfacing lock. Blocked eye-above tunnels use horizontal escape toward a clear-head water candidate;
  `FollowPathEvaluator` accepts water/swimming one-block tunnels and `FollowTunnelController` preserves swim pose on
  dry route sections within the `1.5`-block entrance policy. Focused unlock, escape, path and entry tests are included;
  exact-head CI is required.

- [x] **P9 — Trapdoor ladder continuation and door reach:** Open wooden trapdoors are `WALKABLE`; open wooden
  trapdoors with climbable support directly below continue the ladder column. `FollowDoorReach` enforces closing at
  `1.2..2.8` blocks with hitbox clearance, and `FollowDoorController` removes tracked blocks beyond `2.8` so remote
  closing cannot occur. Focused path, ladder and reach tests are included; exact-head CI is required.

## Current navigation/debug corrections — 2026-12-27

### Live follow-up — jump, passages, doors and ladders
- [x] **B1** Normal one-block front obstacles no longer activate narrow-passage jump suppression. Near-player
  movement (`targetHorizontal <= followDistance + 2.5`) disables flat pre-jump and sprint; the current next node and
  either following node (`nodeIndex+1..nodeIndex+2`) within 1.5 blocks can request a real rising jump, and
  clearance-checked collision steps remain supported, while farther grounded routes use automatic sprint-jump.
- [x] **B2** Route all hand-openable wooden doors, trapdoors and fence gates through `WALKABLE_DOOR`, with iron
  doors/trapdoors and obstructed trapdoors blocked in both open and closed states. Door-aware routing runs first so
  the shortest passable route can use a closed door directly; an empty route retains the open-only fallback.
- [x] **B3** Scan only `nodeIndex..nodeIndex+2` route passages and their active route-segment fronts, open
  hand-openable blocks at 1.0–2.2 blocks before entry, and track only blocks opened by the controller. A tracked
  block must be entered before it can close; closing then requires the inflated hitbox to be fully clear and the
  block center to be at least 1.2 blocks away. Ladder trapdoor interaction remains direct.
- [x] **B4** Publish ladder approach/climb debug frames, ignore a failed `ladderPos` for 60 ticks after timeout or
  a missing platform, and search for a new climbable base within two blocks of the top for consecutive ladders.
  Valid platforms retain priority; distinct attached ladders can be entered directly without reattaching to the
  previous column. The cooldown survives controller resets; normal routing resumes after cancellation.
- [x] **B5** Complete focused tests, documentation and exact-head CI validation for B1–B4.

### Live gameplay corrections — 2026-12-27
- [x] **C1** Rising steps use target-step `above()`/`above(2)` clearance instead of the origin ceiling guard;
  `FollowJumpClearance` shares the policy with narrow-passage and follow movement, with focused boundary tests.
- [x] **C2** Ladder ascent/exit opens wooden trapdoors at `ladderPos.above()`, `above(2)` and `above(3)`;
  `tickExit` opens the front trapdoor and writes forward/jump inputs. Lower unreachable targets find the nearest
  climbable within `followRange`, approach its center and descend at `-0.15`; missing platform/second ladder
  blacklists the failed ladder for 60 ticks and descends the same column to safe ground.
- [x] **C3** Door, fence-gate and trapdoor opening/closing requires rear passage clearance: door/gate rear feet and
  head positions, or trapdoor `above()`. Route-direction-aware checks reject barrier-backed passages.
- [x] **C4** `FollowPathEvaluator` keeps thin side-drop/gap nodes traversable and applies an idempotent `3.0F`
  transition-cost malus, preferring wider routes without blocking the only passage.
- [x] **C5** Complete focused tests and documentation for C1–C4; exact-head compile/unit-test validation is
  tracked by PR #8's `build` workflow (run `52418639013` passed at `be6a436`). No GameTest or runtime approval is claimed.

- [x] **A1** Client-tick debug cleanup removes `VISUALS` entries when the companion UUID is absent from
  `minecraft.level.players()` or the frame route is empty, using `VISUALS.remove(id)` semantics.
- [x] **A2** The earlier open-route-first door fallback is retained as an empty-route fallback, while B2 makes
  door-aware routing primary so a passable closed door is not bypassed for a detour. `FollowPathEvaluator` covers
  wooden doors, trapdoors and fence gates with iron exclusions and trapdoor-top clearance; `FollowDoorController`
  performs the vanilla interaction. Narrow doorway/2×1 routes disable look-ahead, jump and sprint and steer directly
  to the relevant block/route center within 3.0 blocks or below a collision ceiling.
- [x] **A3** `HazardEvaluator.isNearWaterOrDrop(self)` checks forward/left/right water and drops `>1.0`.
  Active shore/turn guarding disables look-ahead and steers to `next.getBottomCenter()`; its `0.35` approach
  is retained, while passed-node overshoot uses the common dot-product and `<1.8` rule.
- [x] **A4** During stair/drop recovery, forward input and `jumping=true` steer to the exact next-node
  `x + 0.5, z + 0.5` center. After 10 stationary recovery ticks, an available next node is advanced or the
  route is cleared; backward recovery elsewhere remains unchanged.
- [x] **A5** `FollowLadderController` (≤250 lines) uses the resolved airborne `groundGoal` for the strict
  `selfY + 1.5` high-target check. Approach, climb and exit reset after 30 ticks without progress. B4 supersedes
  the old missing-platform branch with a 60-tick blacklist and an optional second-base transition; closed wooden
  trapdoors at `ladderPos.above()` and `above(2)` are opened before platform exit.
- [x] **A6** `VanillaPathfinder.resolveGroundGoal(ServerLevel, ServerPlayer)` projects an airborne,
  non-water target downward through at most 32 blocks to the first collidable support and routes to its top;
  normal routing and ladder high-target checks use that resolved goal.
- [x] **A7** Passed-node advancement requires a following route node, negative `toCurrent · toNext`, and
  distance `<1.8`. Sprint is disabled when either of the next two route nodes differs from `selfY` by `>0.1`.
- [x] **A8** Hand-openable wooden doors, trapdoors and fence gates use vanilla interaction with a main-hand swing
  and a horizontal-faced `BlockHitResult`; only iron doors/trapdoors are excluded. B3 narrows route opening to the
  1.0–2.2-block active-segment window. The 3.0-block passage guard forces jump/sprint off and centers on the
  relevant block or next-two-node entry.
- [x] **Focused coverage (historical controller tests removed by the later audit)** `VanillaPathfinderTest`, `FollowLadderSearchTest`,
  `FollowLadderDescentTest`, `FollowRouteStateTest`, `FollowTraversalTest`, `FollowDoorControllerTest`, and `FollowPathEvaluatorTest` cover
  ground projection, ladder timeout/reset/cooldown, upcoming-node jumps, passed-node advancement, openable
  block/fallback policy, recovery, door range/hitbox safeguards, and the 3.0-block passage boundary.
  Exact-head validation uses PR #8's `build` workflow. CI is compile/unit-test evidence only; in-game and GameTest
  validation remain separate.
- [x] **F1** Forward air control: `FollowModule.applyAirControl` uses `zza = 1.0F`; no reverse-throttle
  air-control path remains. The separate stuck `recover` backward input is unchanged except for the A4 drop/stair
  forward-recovery exception. B1 now owns target-aware jump decisions; the legacy flat pre-jump rule applies only
  outside the near-player policy, and clearance-checked collision steps remain supported.
- [x] **F2** The base sprint policy requires an active route, `onGround()`, not in water, no horizontal collision,
  and `abs(nextY-selfY) <= 0.1`. B1 replaces the fixed route threshold with `followDistance + 2.5`: near-player
  movement disables sprint, while farther routes can sprint; either of the next two nodes with `>0.1` height
  difference also disables sprint.
- [x] **F3** Valid `waterExit` uses direct `targetPos.subtract(selfPos)` steering; the near-shore water-target
  fallback uses it below horizontal distance `4.5`. Forward `zza = 1.0F` and `shouldSurface` remain. The no-exit
  shore route and distant empty-route fallback are handled by `FollowWaterController` as described in F12/F18.
- [x] **F4** F9 single cycle is `HIDDEN -> DEBUG focused -> CONSOLE focused -> HIDDEN unfocused`. A double F9 within
  `400 ms` toggles focus on the initial non-hidden overlay while retaining its live HUD; another double refocuses it.
  A double starting at `HIDDEN` opens Debug without a special console mode.
- [x] **F5** `DebugWorldRenderer` uses `ROUTE_WIDTH = 7.0F`, bright magenta/cyan routes, a bright box at every route
  `BlockPos.getCenter()`, a bright yellow active-goal frame, and a thin companion-eye-to-target-player line.
- [x] **F6** `FollowSteering` inspects `nodeIndex..min(route.size()-1, nodeIndex+3)`, considers only nodes within
  `0.1` of `selfY` with a collision-clear direct line, and selects the farthest clear node's `getBottomCenter()`
  as the steering target. `nodeIndex` advancement remains tied to the active/next route node.
- [x] **F7** The shortest wrapped requested-yaw/current-yaw difference `>25°` disables sprint and damps `vx` and
  `vz` by `0.65` for that tick; vertical velocity and backward recovery remain unchanged outside the A4
  drop/stair forward-recovery exception.
- [x] **F8** `HazardEvaluator.isNearDropEdge(CompanionPlayer)` checks forward/left/right support columns one block
  away for drops `>2` blocks. On a flat route (`nextY <= selfY + 0.1`), jump and sprint are suppressed near the
  edge; the stateless guard restores normal flow after the edge.
- [x] **F9** On land, `followrange` gates route/input cancellation while the target is outside the configured range
  and resumes through `VanillaPathfinder.update` on re-entry; the F18 water exception is explicit. Proximity uses
  `enterDistance = max(1.2, board.followDistance)` and `exitDistance = enterDistance + 0.7`.
- [x] **F10** `FollowRotation.faceTargetSoft` accepts `dy` and `horizontal`, tracks pitch with
  `CLOSE_RANGE_PITCH_STEP = 18.0F`, and clamps soft pitch to `±45°`; `FollowModule` supplies the target delta.
- [x] **F11** `HazardEvaluator.isDownhillSlope(self, next)` detects a lower next node or a `>1.5`-block descent in
  the next two support columns. `FollowModule` forces `jump = false` and `sprint = false` on downhill routes only.
- [x] **F12** `WATER_EXIT_MAX_HEIGHT = 0.65`. `FollowWaterController` owns swim-enabled water route snapshots and
  follows them when no valid exit exists instead of driving into an unclimbable shore; valid exits use `shouldSurface`.
  Water-target direct swimming remains as a fallback when the route is unavailable.
- [x] **F13** `FollowTraversal.hasLowCeiling` checks collision at `pos.above(2)`. A low-ceiling current/next node
  disables jump and sprint and replaces look-ahead/separation steering with the exact next-node `x + 0.5, z + 0.5`
  center direction; this guard takes precedence over the other jump/sprint policies.
- [x] **F14** `FollowDoorController` handles closed hand-openable wooden doors, trapdoors and fence gates
  (iron doors/trapdoors excluded). B3 limits route opening to the current/next-two-node passage window at
  1.0–2.2 blocks; it faces the block, calls `swing(MAIN_HAND, true)`, and uses vanilla `state.useWithoutItem`
  with a horizontal-faced `BlockHitResult`. Upper door halves resolve to the lower half, and tracked blocks are
  closed only after the B3 hitbox/distance safeguards pass.
- [x] **F19** `FollowLadderController` publishes approach/climb debug frames through the loader-neutral debug
  event path. `FollowLadderSearch` ignores a failed ladder for exactly 60 ticks after a 30-tick timeout or missing
  platform, preserves that cooldown across resets, and can select a nearby second climbable base before platform
  exit. Consecutive ladders no longer reuse the failed column as the same ladder.
- [x] **F15** Stair/slab support disables sprint. `FollowTraversal.stairJumpAllowed` permits jumping only when
  `nextY > selfY + 0.1`; flat and descending stair/slab routes do not jump and retain center/slow traversal.
- [x] **F16** `FollowRotation` keeps body yaw on the path through `setYRot`/`yBodyRot`, while head yaw and pitch
  softly track the target player's eye position. Head yaw uses an 18-degree step and a ±55° body-relative neck limit;
  air control keeps the locked body yaw and forward input while applying the same head tracking. Normal route/air
  head pitch keeps the previous ±90° limit with an 18-degree soft step; close-range pitch retains ±45°.
- [x] **F17** `VanillaPathfinder` uses `MAX_VISITED_NODES = 4000`, `regionRadius = ceil(min(followRange, 40.0F) + 8)`,
  and `findPath(..., min(followRange, 40.0F) * 1.5F, REACH_RANGE, ...)`. Pure tests cover the 32-block values `40` and
  `48.0F`, plus the 40/64-block capped values `48` and `60.0F`.
- [x] **F18** In water, a target beyond `board.followDistance` bypasses the normal range cancellation and empty-route
  fallback points toward the target. The U6 deep-dive/far-surface policy owns jumping and swimming pose; invalid targets,
  knockback, and other safety cancellations still retain priority.
- [x] **Coverage/CI** `FollowModuleTest`, `FollowTraversalTest`, `FollowDoorControllerTest`, `FollowWaterControllerTest`,
  `HazardEvaluatorTest`, `VanillaPathfinderTest`, and `DebugOverlayStateTest` cover the revised pure
  policies. Exact-head Actions builds passed for `d784ad8`/`52314727182`, `3e505f4`/`52314935798`,
  `4d6ae2d`/`52315175257`, `4c14bb5`/`52315936809`, `eacdee0`/`52316217717`, `56eb525`/`52316557320`,
  `e9e0712`/`52316738686`, `3684e10`/`52317021891`, `5da5fc1`/`52317188475`, and
  `c693eb3`/`52317876273`. Follow look-ahead/edge-safety exact-head runs also passed for `54ac225`/`52326971936`,
  `792dcda`/`52327212985`, `80d4052`/`52327467899`, `30049d8`/`52327937272`, and `0fad963`/`52328102577`.
  `HazardEvaluatorTest` and the new look-ahead/brake cases cover the pure policy boundaries. Follow range/pitch/
  terrain/water exact-head runs also passed for `06bb78e`/`52337500656`, `bae04bd`/`52337749813`,
  `3c36dca`/`52337985258`, `410706c`/`52338229022`, `d817091`/`52338418206`, `fd9d3ae`/`52338658541`,
  `4680c49`/`52338903174`, `3bfb996`/`52339290870`, `74769e5`/`52339579643`, `8086185`/`52339762266`,
  `0ac6ee5`/`52340155684`, `b3dac47`/`52340447131`, `48d703d`/`52340632467`, `01dd098`/`52340956658`,
  and `5d33619`/`52341094983`.
  The final downhill check compares each forward column with the current ground; no separate drop threshold
  between adjacent forward columns is introduced. Realism/safety/door/path/water exact-head runs also passed for
  `2f26445`/`52349167704`, `d27b8d2`/`52349415595`, `60af442`/`52349657697`, `2d537de`/`52349836478`,
  `9b712b1`/`52350080790`, `a87bf99`/`52350305828`, `5e6de03`/`52350548553`, `a038bcc`/`52350798866`,
  `6b2468f`/`52351022750`, `fd69766`/`52351314232`, `21cc100`/`52352023224`, and `4e71653`/`52352704099`.
- [ ] In-game movement, configured range/distance, ceiling/stair centering, door/trapdoor interaction, body/head
  tracking, long-range stair routes, continuous water exit, sharp-turn braking, soft pitch, cliff-edge/downhill
  recovery, F9 focus, and 3D rendering validation remains separate. CI is not GameTest, dedicated-server runtime,
  or user in-game approval.

> **Historical notice:** The sections below are historical records. The executor/legacy search/A* classes and the old
> `>4.0` sprint, jump-on-collision, and speed-scaled water look-ahead thresholds were superseded by the current
> synchronous `VanillaPathfinder` pipeline and the rules above; they are not current acceptance criteria.

## Historical Step 6 — Node-indexed executor / goal selection (superseded)
- [x] **N14** `CompanionPathExecutor` keeps an active `pathIndex`, starts at the route's first node,
  uses inclusive `±0.65` node-center tolerance and never steers back to `current` in `alignStart`/`traverse`.
  Only a non-last grounded `TRAVERSE` node with increasing distance `<1.1` is treated as overshoot and advanced;
  `ASCEND`, `DESCEND`, `PARKOUR`, pre-jump and air-lock policies remain separate. A finished route requests
  another route only beyond `FollowProximityController.EXIT_DISTANCE` (`3.2`); collision fallback remains.
- [x] **N15** `PathExecutorGeometry` owns the pure transition, center-tolerance and route-deviation calculations.
  New route requests are gated by target movement `>3.5` blocks or companion deviation `>2.5` blocks;
  asynchronous completion metadata prevents an unaccepted route from being replaced by a newer request.
  The `ownsRoute()` follow stop lock is removed, and flow fallback remains available while a finished route
  waits for its replacement.
- [x] **N16** `legacy pathfinder` targets the actual standable `goal` directly when the full 3D target
  distance is `<=40` blocks. Only farther targets select a standable `24`-block segment candidate; the
  asynchronous search still validates the route and retains `bestSoFar` behavior.
- [x] **N17** `FollowTraversal.shouldSurface` holds jump for underwater eyes, water height `>0.15`, a detected
  water exit, or horizontal collision. `FollowModule` retains water sprint-off and `zza=1.0F` surfacing input.
- [x] **N18** `legacy search` returns only collision-checked movement-graph steps; `smooth()` and any-angle
  parent relaxation are disabled. Its standalone LOS helper retains a `0.48`-block horizontal corner radius and
  flat center/corner standable checks, but is not used to splice routes.
- [x] Focused coverage: `CompanionPathExecutorTest`, `legacy search test` and the updated
  `legacy pathfinder test` cover graph-step/wall routes, transition classification, `±0.65` tolerance,
  overshoot predicates, the strict `3.2` finished-route threshold, direct goals, 24-block segments and LOS helpers.
- [x] Code CI for commit `307c7ce`: run `52237333291` / job `161538568756`, build pass (47s), JAR uploaded.
- [x] Corner/route correction CI for commit `9c59a6e`: run `52240177805` / job `161547606268`, build pass (41s), JAR uploaded.
- [x] Graph-only route CI for commit `2f76cc9`: run `52243548646` / job `161558321208`, build pass (42s), JAR uploaded.
- [x] Proximity threshold CI for commit `5bcf1a0`: run `52243705007` / job `161558812322`, build pass (47s), JAR uploaded.
- [x] Corrected node-overshoot CI for commit `1538ba0`: run `52244309232` / job `161560704613`, build pass (36s), JAR uploaded.
  The initial `f3cf965` run caught a floating-point boundary assertion in the new test; only that test value was corrected.
- [ ] In-game startup, graph-only corner traversal, node overshoot, ascent/descent/parkour, water surfacing,
  route re-request and long-range segment behavior remain separate; CI does not establish GameTest, runtime or in-game approval.

## Historical v0.2.3 universal navigation / movement / debug HUD — superseded pipeline notes
- [x] **N6** `legacy voxel cache` captures collision Y bounds from `BlockState.getCollisionShape`; the movement graph uses `floorTopY`, the `1.05` unjumpable-wall limit and the `1.80` body-clearance interval without a block-name wall list.
- [x] **N7** `legacy search` uses `MAX_EXPANSIONS = 3000` and `SEARCH_RADIUS = 48`; `FollowPathController` exposes async pending state, an empty blocked route stops inputs without cancelling the search, look-ahead is `1.15`, and upward route nodes request jumping.
- [x] **N8** `FollowProximityController` and `FollowRotation` implement the close-range input stop, velocity damping, `18.0F` soft yaw and strict `> 3.2` exit hysteresis.
- [x] **N9** Water sprint is off; higher-target `WATER_EXIT` checks collision shapes on `ahead`/`ahead.below()` above or below water up to `1.25`, holds jumping during horizontal collision, and retains `BlockTags.CLIMBABLE` climbing.
- [x] **N10** `DebugWorldRenderer` uses Minecraft's buffer source, `RenderType.lines()` and `LevelRenderer.renderLineBox`, with camera-relative geometry, `4.0F` routes and blend/depth state restoration.
- [x] **N11** Single F9 cycles closed → focused DEBUG → unfocused live DEBUG HUD → focused DEBUG. Double F9 within 400 ms enters focused CONSOLE from closed/DEBUG, releases focused CONSOLE to a live HUD, and re-enters focused CONSOLE from playing/HUD; `[X]` and focused `ESC` fully close them.
- [x] **N12** legacy search LOS samples every `0.25` block with center and four horizontal corner checks, requires standable flat shortcuts, uses vertical cache radius `12`, and searches segment `oy = -6..+6`.
- [x] **N13** Debug and console logs have scissor clipping, width truncation, bottom-anchored `scrollOffset`, wheel scrolling and thin right scrollbars; offset zero follows new logs at the bottom.
- [x] **R4** Air-lock and take-off yaw state now live in `CompanionBlackboard`, shared by the air controller, pre-jump controller and follow pipeline.
- [x] Code CI for commit `6f5a8f2`: run `52227741631` / job `161508179416`, build pass (30s), JAR uploaded.
- [x] Code CI for implementation commit `95f9bd5`: run `52233496564` / job `161526427612`, build pass (41s), JAR uploaded.
- [ ] In-game startup, universal wall/route behavior, open-field turning, water exit/climbing, 3D lines, log scrolling and F9 focus validation remain separate; CI does not establish runtime approval.

## v0.2.2 startup / runtime fixes — code CI complete; in-game pending
- [x] **M1** Common mixin config is scoped to `com.povrax.aicompanion.mixin`; client mixin config is
  separate and registers only `com.povrax.aicompanion.client.mixin.PlayerInfoMixin`.
- [x] **M2** `fabric.mod.json` registers both configs, keeping `AiCompanionMod` outside every mixin package.
- [x] **D6** Client-tick 64-point trails, UUID-matched companion hitboxes/3-block rays, colored routes and
  render-state restoration are implemented in the client debug bridge/renderer.
- [x] **D7** `3D DEBUG: ON` HUD label is registered through the client HUD callback.
- [x] **R1** `FollowRotation` extraction keeps `FollowModule` at 239 lines; `PreJumpController` is 242 lines.
- [x] **R2** `AirControlController` holds take-off yaw and applies `throttle = -1` until landing/water/cancel;
  `FollowModule` yields air inputs while locked and `PreJumpController` starts/ends the lock with jump decisions.
- [x] **R3** `AirControlControllerTest` covers yaw, zero direction, cancel and landing/water hold policy.
- [x] Code CI for commit `f5def17`: run `52220804191` / job `161486046383`, build pass (39s), JAR uploaded.
- [ ] In-game startup, client model application, 3D/debug, projectile and air-lock runtime validation remain separate.

## v0.2.1 debug UI / 3D — Step 1 implementation; CI/runtime pending
- [x] **D1** Non-pausing debug window and curtain; static window geometry, single-F9 toggle and double-F9 within 400 ms.
- [x] **D2** Curtain bottom-edge resizing plus Copy/Clear; vanilla menu background is suppressed so the world stays visible.
- [x] **D3** Loader-neutral `CompanionDebugEvents` + client-only `CompanionDebugBridge`; no client imports in core/navigation/command/spawn.
- [x] **D4** Live logs from `FollowModule`, `legacy pathfinder`, and `CompanionPlayer`; bounded log buffer.
- [x] **D5** `WorldRenderEvents.AFTER_TRANSLUCENT` camera-relative hitboxes, routes, trails, and view rays for companion/player modes.
- [x] Real Gradle/CI build for commit `0400e87`: run `52212160883` / job `161458352636`, `build pass` (42s), JAR uploaded.
- [ ] In-game F9, dragging, log, and 3D rendering validation remain separate.
- [ ] GameTest remains subject to separate user approval; no runtime completion is claimed.

## Step 2 — Projectile hit / i-frame / knockback — implementation; final CI pending
- [x] **P1** `CompanionDamageController` rejects projectile hits when the prior `invulnerableTime > 10`;
  the `<=10` boundary is covered by policy tests. Positive-damage hits retain the vanilla path.
- [x] **P2** Zero-damage snowball/egg hits apply hurt animation, nearby `ClientboundHurtAnimationPacket`,
  `PLAYER_HURT` sound, velocity-directed knockback and blackboard recording without changing health.
- [x] **P3** Non-projectile vanilla `> 10` cooldown behavior is unchanged. The projectile full-hit value `20`
  is recorded separately and is not claimed to be identical to the earlier ten-tick cooldown behavior.
- [x] **P4** `CompanionDamageControllerTest` covers clear/active i-frame and successful/failed hit policy;
  `CompanionPlayer.java` remains 142 lines.
- [x] Final Gradle/CI build for commit `9fb66ed`: run `52219964024` / job `161483326825`, `build pass` (35s), JAR uploaded.
- [ ] In-game projectile spam/knockback validation remains separate; no runtime completion is claimed.

## Step 3 — Server fall damage — CI complete; in-game pending
- [x] **F1** `CompanionFallController` captures the start position around every vanilla travel call.
- [x] **F2** For a live server companion, `afterTravel` calls `doCheckFallDamage(dx, dy, dz, onGround())`
  with the actual movement delta, matching the real ServerPlayer move-packet fall-damage path.
- [x] **F3** No explicit second `causeFallDamage` call or suppression is used: `ServerPlayer.checkFallDamage()`
  remains empty during entity movement, while vanilla fall-distance accumulation, landing reset and damage
  run through `doCheckFallDamage`; `CompanionPlayer.java` is 145 lines.
- [x] `CompanionFallControllerTest` covers the live-server guard.
- [x] Final Gradle/CI build for corrective revision `9e49f24`: run `52212994790` / job `161460997985`,
  `build pass` (35s), JAR uploaded.
- [ ] In-game fall-damage validation remains separate; GameTest needs separate approval.

## Step 4 — Real slim/wide model sync — code CI complete; runtime pending
- [x] **S1** `CompanionModelPreference` carries an unsigned `aicompanion:slim` profile property through
  the existing PlayerInfo update; the Mojang `textures` value and signature are never rewritten.
- [x] **S2** `CompanionPlayer.slimModel` is initialized from the profile and updated by `changemodel`;
  `changeskin` reads the source model metadata without modifying its texture property.
- [x] **S3** Client-only `client/mixin/PlayerInfoMixin` changes only `PlayerSkin.Model` to SLIM/WIDE and
  preserves texture, cape, elytra and secure records; the mixin is registered in the client mixin section.
- [x] **S4** `CompanionModelPreferenceTest` covers signed-texture preservation and read-only metadata parsing.
- [x] Step 4 code CI for commit `62fde5e`: run `52214172730` / job `161464794186`, `build pass` (43s), JAR uploaded.
- [ ] In-game slim/wide, signed-texture and client mixin application validation remains separate;
  GameTest needs separate approval.

## Step 5 — Clean-room navigation and movement — code CI complete; in-game pending
- [x] **N1** `AStarMovementCosts` uses the complete supplied 20 TPS table, edge/jump costs and the exact
  decaying `distanceToTicks` formula; `LocalAStarPathfinder` carries double costs end to end.
- [x] **N2** `legacy search` tracks separate `bestSoFar[i]` candidates for all seven coefficients with
  `score = h + g / COEFFICIENTS[i]` and `MIN_IMPROVEMENT = 0.01`.
- [x] **N3** `legacy movement graph` and `PreJumpController` implement the flat/ascent distance rules,
  destination+dir feet/head safety, wall penalty and unsafe-route invalidation.
- [x] **N4** `SprintJumpSimulator` implements the supplied physics constants, three speed margins,
  unsafe-bonk/fall checks, `throttle = -1` air braking and one/two-tick run-up simulation.
  `PreJumpController` consumes safe results and cancels pending run-up on route/input stop.
- [x] **N5** `FollowModule`/`FollowTraversal` use fixed water sprint+jump inputs, `WATERLINE_DEPTH = 0.15`,
  `horizontalSpeed * 5.0` early turns and chest-slot usable elytra gliding for distant open-sky targets.
- [x] Unit coverage: `AStarMovementCostsTest`, `legacy search test`, `legacy movement graph test`,
  `PreJumpControllerTest`, `SprintJumpSimulatorTest`, `FollowModuleTest` and `FollowTraversalTest`.
- [x] Source CI for commit `88d866e`: run `52216903108` / job `161473518975`, `build pass` (48s), JAR uploaded.
- [ ] In-game navigation, water, parkour, simulator behavior and elytra validation remains separate;
  GameTest needs separate approval. No runtime completion is claimed from CI alone.

## Milestone 1 — Spawn + Pasif Takip (MVP)  🟡 KAYNAK KONTROLÜ GEÇTİ; GERÇEK BUILD/RUNTIME BEKLENİYOR
- [x] **T1** Proje iskelesi: `gradle.properties`, `settings.gradle`, `build.gradle`, `fabric.mod.json`, `AiCompanionMod`
- [x] **T2** `CompanionModule` arayüzü + `CompanionBlackboard` (ortak durum)
- [x] **T3** `CompanionManager` (isim/UUID kayıt/arama ve AI pipeline)
- [x] **T4** `CompanionPlayer` (`ServerPlayer` alt sınıfı + pipeline conductor)
- [x] **T5** Spawn/lifecycle: async Mojang skin, private no-socket connection/listener, PlayerInfo→`addNewPlayer`, late-join sync, blok-içine-girme kontrolü, bağımsız UUID, death/removal/server-stop cleanup
- [x] **T5b** Global `PlayerList` stats/advancement map'lerine companion kaydı yok: `PlayerListMixin` + `CompanionPersistentState`
- [x] **T6** Pasif takip modülü (`navigation/`): vanilla player tick/`travel()`, `followdistance`/`followrange`, doğrulanmış yaw/pitch
- [x] **T7** `/companion spawn <isim>` komutu (async owner/name recheck dahil)
- [x] **T8** `CHANGELOG.md`, `TASKS.md` ve `ARCHITECTURE.md` güncellemesi
- [ ] **T9** Java 21/Gradle build + in-game spawn/follow/late-join/death/skin doğrulaması

## v0.2.0 follow-up — kaynak ve unit doğrulaması tamam; CI/runtime bekleniyor
- [x] **B1** `PreJumpController`: hız/istenen yön doğrultusunda erken one-block step jumping.
- [x] **B2** `HazardEvaluator`: lava/fire/magma/cactus hitbox-margin, düz rota ve >3 blok drop kontrolü.
- [x] **B3** `LocalAStarPathfinder`: budgeted asynchronous snapshot-based lokal A*; vanilla `travel()` collision/wall sliding korunur.
- [x] **B4** Owner'a ait `/companion followdistance` (default 1.8) ve `/companion followrange` (default 32.0), maksimum 32.0.
- [x] Knockback state/counter, natural friction/gravity, hit/collision sprint interruption ve strict >4.0 flat-route resume.
- [x] MAIN_HAND swing, non-empty equipment broadcast ve water surfacing entegrasyonu.
- [x] JUnit 4 unit testleri: **3 test geçti**; production ECJ/Java 21 derlemesi exit 0.
- [ ] Gerçek server GameTest: kullanıcı ayrı onay istediği için EULA/gametest source set kurulumu yapılmadı.
- [x] Gerçek Gradle build GitHub Actions üzerinden tamamlandı; yerel `gradlew.bat build` sandbox'ta mevcut değil.

## v0.2.0 patch — CI tamam; in-game/runtime bekleniyor
- [x] Tam menzilli asenkron A*: ±36 yatay/±16 dikey pencere, 8.000 node, 8 yönlü/corner-safe parkur maliyetleri.
- [x] PreJump jumping reset'i ve hızla ölçeklenen look-ahead; FollowModule 3D takip mesafeleri.
- [x] 15 tick ilerlemeyen waypoint için recalculate ve yerinde dönme yerine input durdurma.
- [x] Spawn `invulnerableTime=0`, ThrowableItemProjectile knockback ve mevcut delta vektörünü koruyan travel yolu.
- [x] Owner UUID ile her tick followTarget yeniden bağlama.
- [x] `changeskin`, `changemodel wide|slim`, hedef seçicili follow/kill, owner-only `list` ve ownership filtreleri.
- [x] Appearance-only PlayerInfo/entity refresh; companion isim ve UUID değiştirilmiyor.
- [x] GitHub Actions gerçek Gradle build ve JAR upload: run `52172236837`, artifact ID `18001281273`.
- [ ] Oyun içi skin/model/knockback/pathfinding ve owner-rebind doğrulaması.
- [ ] GameTest kurulumu hâlâ ayrı onayda; EULA/source set eklenmedi.

## v0.2.1 follow-up — 1. faz kod ve CI tamam; in-game bekleniyor
- [x] Selector target parser'ı: tırnaksız `@a/@e/@p/@n/@r/@s`, quoted isim ve filtreli öneriler; JUnit regresyon testi eklendi. Actions run `52187593441` geçti.
- [x] `CompanionPlayer`: ana hedef/sweep/projectile knockback, önceki i-frame kontrolü ve delta movement travel yolu uygulandı (150 satır).
- [x] `CompanionSkin.changeModel`: texture URL/metadata korunarak imzasız property ile wide/slim güncellemesi uygulandı.
- [x] `PreJumpController`: 0.85/4.2 look-ahead; zıplama sırasında horizontal collision sprint kesintisi istisnası eklendi.
- [x] 1. fazın tamamı Actions run `52187841081` / job `161380299792` ile `build pass` (39s) aldı.
- [ ] In-game selector/knockback/model/sprint doğrulaması.

## v0.2.1 corrections — kaynak ve CI doğrulaması; in-game bekleniyor
- [x] `CompanionPlayer`: lokal kontrol override'ı, standart `super.hurt()`/vanilla invulnerability ve knockback,
  spawn `invulnerableTime=0`, delta movement ve `super.travel(Vec3.ZERO)` knockback yolu korundu.
- [x] `LocalAStarPathfinder`: `HORIZONTAL_RADIUS=14`, `VERTICAL_RADIUS=5`, `MAX_SNAPSHOT_BLOCKS=25_000`,
  `MAX_NODES=2_000`; başlangıç merkezli snapshot, 12–14-block clamped goal ve en iyi noda kısmi yol.
- [x] Su içinde A* update'i atlanır, yol iptal edilir ve takip mesafesi aşılmışsa doğrudan `zza=1.0F`/
  `setJumping(true)` ile yüzülür; 20 TPS, eight-way/corner-safe movement ve stuck recovery korunur.
- [x] Hedef komutları `StringArgumentType.word()` + canlı isim/seçici önerilerine geçti; manager-based
  live/owner/`hasPermission(2)` filtering ve `@a/@e/@p/@n/@r/@s` mapping uygulanır.
- [x] Owner-UUID rebinding, owner-only `list`, targeted follow, 20 tick cleanup ve `changeskin`/`changemodel`
  isim-UUID koruma davranışı korunur.
- [x] `ARCHITECTURE.md`, `TASKS.md` ve `CHANGELOG.md` güncellendi; Java sınıfı satır sınırları sağlandı.
- [x] PR #5 Actions run `52176236328` / job `161342807027`: Gradle `build` ve JAR upload başarılı (`build pass`, 33s).
- [ ] Yerel `gradlew.bat build`: sandbox'ta wrapper/Gradle bulunmadığı için exit 127 ile çalıştırılamıyor; gerçek build CI'dadır.
- [ ] In-game spawn/follow/water/knockback/pathfinding/target/skin/model doğrulaması bekleniyor.
- [ ] GameTest kurulumu ayrı onayda; EULA veya GameTest source set/registration eklenmedi.

## v0.2.1 command + knockback fix — kod ve CI tamam; runtime bekleniyor
- [x] `CompanionTargets`: anonymous `ArgumentType` kaldırıldı; kayıtlı vanilla string argument ve selector tablosu/çözümü korundu.
- [x] `CompanionCommand`: tırnaksız `@a/@e/@p/@n/@r/@s` için selector literal'ları target argument'ın sibling'i; quoted isim ve filtreli öneriler korundu.
- [x] Selector regression testleri ayrıldı; quoted-name ve unquoted selector parse coverage eklendi.
- [x] `CompanionPlayer`: vanilla cooldown/i-frame korundu; damage/projectile attacker-directed knockback snapshot'ı ve `hurtMarked` temizlenince tek seferlik delta restore eklendi.
- [x] Actions run `52203608715` / job `161430868392`: `build pass` (31s), selector regression testleri dahil.
- [ ] In-game login/selector/knockback/i-frame/travel doğrulaması bekleniyor; GameTest ayrı onayda.

## Phase 3 — Hibrit Terrain + legacy search 3D Voxel Pathfinding (kod ve CI)
- [x] `legacy voxel cache`: dört voxeli bir byte'ta 2-bit paketleyen immutable snapshot; world capture yalnız server thread'de.
- [x] `legacy movement graph`: 3D standable node, rise/drop sınırları, corner/column kontrolü ve parkour transition'ları.
- [x] `legacy search` + `legacy pathfinder`: any-angle LOS relaxation, `bestSoFar`, asynchronous 14/15/16-block splicing.
- [x] `PurePursuitSteering`: lookahead, center/left/right whiskers ve 15-tick stuck → 20-tick recovery.
- [x] `SwarmFlowField` + `BoidsSeparation`: voxel BFS fallback ve 0.8-block horizontal separation.
- [x] `FollowModule`: hybrid path/steering/flow integration; vanilla travel, knockback, owner and water behavior korunuyor.
- [x] JUnit regression tests for cache, graph, legacy search, Pure Pursuit, Boids and flow field; code CI run `52191519306` / job `161392126996` build pass (43s).
- [ ] In-game hybrid path/parkour/swarm validation; real GameTest remains subject to separate approval.

## Milestone 2 (daha geniş sonraki kapsam)
- [ ] Gamemode (hardcore/survival/creative) + ölüm güvenliği (AI tick durdurma, eşya düşürme, kayıttan silme)
- [ ] Durum makinesi (`state`/`player-state`), `sit`/`stand`, `attack <isim> <gercek_oyuncu>`
- [ ] Combat modülü (`combat/`): hedef seçimi, saldırı, pre-jump, duvar kayması
- [ ] Envanter GUI + sıkı slot filtrelemesi + sıfır duplication
- [ ] Async pathfinding (`ExecutorService`): 3 katmanlı hibrit (breadcrumb/raycast → flow field/boids → HPA*/JPS);
  follow-up'taki budgeted lokal A* bu daha geniş hibritin tamamı değildir.
- [ ] GameTest otomatik testleri — follow-up kurulumu ayrı kullanıcı onayı bekliyor.

## 1.21.1 İmzaları — Resmî JAR/Mappings Kontrolü
Resmî 1.21.1 server JAR ve mappings indirildi; SHA-1 değerleri resmî metadata ile eşleşti.
İlgili bytecode ve access flags kontrol edildi:
- `Connection(PacketFlow)`, public `send`, `tick`, `setupInboundProtocol`, `isConnected`, `isConnecting`, `isMemoryConnection`.
- `CommonListenerCookie(GameProfile, int, ClientInformation, boolean)` ve `createInitial(GameProfile, boolean)` referansı.
- `ServerGamePacketListenerImpl(MinecraftServer, Connection, ServerPlayer, CommonListenerCookie)`.
- `ServerPlayer.doTick()`, `hasDisconnected()`, `ServerLevel.addNewPlayer(ServerPlayer)` ve `removePlayerImmediately(...)`.
- `PlayerList.placeNewPlayer(Connection, ServerPlayer, CommonListenerCookie)`; bu path'in `setupInboundProtocol` çağırdığı ve null channel'ı dereference ettiği doğrulandı.
- `PlayerList.getPlayerStats(Player)` ve `getPlayerAdvancements(ServerPlayer)` public/non-final; companion constructor path'i için mixin injection noktası doğrulandı.
- `Player.isAlwaysTicking()` true; level entity callback'leri `ServerPlayer.tick()`, listener ise `doTick()` çağırır.
- `ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(Collection<ServerPlayer>)` ve `ClientboundPlayerInfoRemovePacket(List<UUID>)`.
- `Connection.channel()` kullanılmaz; Forge/NeoForge-only accessor'a dayanılmaz.

## Hâlâ In-Game/Build Doğrulaması Gerekenler
- Yerel `gradlew.bat build` için sandbox'ta wrapper/Gradle bulunmuyor; gerçek Java 21/Fabric Loom build PR #5 Actions run `52176236328` ile doğrulandı. ECJ named-classpath kaynak kontrolü önceki revizyon için geçti.
- Mixin'in production refmap ile uygulanması, equipment packet'ının gerçek viewer'lara ulaştığı ve no-socket listener'ın spawn sırasında packet queue/NPE üretmediği.
- Knockback friction/gravity, hit/collision sprint interruption/resume, water surfacing, pre-jump, hazard/drop avoidance ve async pathfinding'in in-game davranışı.
- Companion'ın level `tick()` + explicit `doTick()` ile hareket/inventory update yaptığı.
- Late joiner'ın companion body'den önce PlayerInfo aldığı; removal/death sonrası ghost/profile kalmadığı.
- Random UUID ile kopyalanan signed texture'ların klient tarafından nasıl işlendiği; default skin iddiası yapılmaz.

## İlerleme Notları
- 2026-12-27: Resmî 1.21.1 JAR/mappings doğrulandı; direct no-socket tasarımın eksikleri bytecode ile belirlendi.
- 2026-12-27: Kullanıcı `independent_safe` seçimini onayladı. Global `PlayerList` player kaydı kullanılmıyor; late-join ve cleanup hook'ları eklendi.
- 2026-12-27: Constructor'ın global stats/advancement map side effect'i için companion-only mixin/factory eklendi; ECJ kaynak kontrolü zero warning ile geçti.
- 2026-12-27: Follow yaw'ı vanilla view/input vektörleriyle düzeltildi; async spawn recheck ve identity-safe cleanup eklendi.
- 2026-12-27: Inventory menu initialization, `SERVER_STOPPING` cleanup ve companion chunk-queue discard eklendi; ECJ tüm kaynaklar için exit 0/zero warning verdi.
- 2026-12-27: `CompanionLifeCycle` ölüm zamanlaması public `MinecraftServer.getTickCount()` tabanına alındı; 20 tam server tick sonra `DISCARDED` removal/cleanup path'i çağrılıyor (in-game doğrulama bekleniyor). `busyWithCombat` takip modülünü artık otomatik durduruyor.
- 2026-12-27: `CompanionSpawner` 216 satıra indirildi; no-socket ağı `CompanionNetwork`, Mojang skin lookup'ı `CompanionSkin` içine ayrıldı. Tüm Java sınıfları 250 satır altında; `CompanionPlayer` 134 satır.
- 2026-12-27: ECJ 3.39.0/Java 21, named 1.21.1 server + bundled libraries + compile-only Fabric/Mixin stubs ile tüm kaynakları exit 0 ve diagnostic olmadan derledi. Gerçek Gradle/Fabric build ve in-game test hâlâ bekleniyor.
- 2026-12-27: Sürüm `0.1.1` yapıldı; PR #2 açıldı ve GitHub Actions run `52156080216` gerçek Gradle build + JAR upload ile başarılı tamamlandı. Actions artifact adı `aicompanion-mod`.
- 2026-12-27: Sandbox, Actions artifact'ının Azure storage redirect'ini TLS EOF ile karşılayıp yerel JAR indirmeyi tamamlayamadı; CI artifact'ı PR #2 Actions sayfasında mevcuttur. In-game test hâlâ bekleniyor.
- 2026-12-27 follow-up: B1–B4 kaynakları ve owner command'ları eklendi; knockback/hit/collision sprint state'i,
  equipment broadcast, water surfacing ve vanilla travel korunumu entegre edildi. ECJ production derlemesi
  exit 0; gerçek JUnit 4.13.2 runner ile 3 unit test geçti. `CompanionPlayer` 126 satır, en uzun Java sınıfı
  `LocalAStarPathfinder` 245 satır; 150/250 satır sınırları sağlanıyor.
- 2026-12-27 follow-up: Kullanıcı gerçek GameTest kurulumunu ayrı onaya erteledi; EULA veya ayrı gametest
  source set eklenmedi. Gerekli `gradlew.bat build` sandbox'ta wrapper/Gradle olmadığı için exit 127 ile
  çalıştırılamadı; v0.2.0 sürümü hazırlandı ve CI/PR doğrulaması bekleniyor.
- 2026-12-27 v0.2.1: Kullanıcı onaylı düzeltmeler uygulandı; lokal A* bütçeleri/segment hedefleri, su yüzmesi,
  standart hurt/knockback yolu ve word-based hedef çözümü eklendi. Gerekli komut `gradlew.bat build`;
  sandbox yerel çalıştıramıyor (exit 127), PR #5 Actions run `52176236328` başarılı. In-game/GameTest bekleniyor.
- Önceki not: Milestone 1 planlandı; modid/paket/MVP/Mojang mappings kararları onaylandı. Build/runtime hâlâ bekleniyor.

## Live-game specification follow-up — 2026-12-27
- [x] Clean `§`-free companion suggestions with colored tooltip-only components.
- [x] `PASSIVE/NEUTRAL/AGGRESSIVE` attitudes, passive spawn defaults, owner attack protection, and name/selector command support.
- [x] `sit`/`stand`/`follow` stationary states, visible sitting pose, temporary combat stand, and automatic re-sit.
- [x] Vertical parkour arrival guard and upward step/gap prefix preservation.
- [x] Idle pickup distance thresholds and smooth drop looking.
- [x] Full vanilla MAIN_HAND eating duration and finish ordering.
- [x] Complete death inventory/armor/off-hand drops and vanilla death smoke event.
- [x] Full-cooldown reach engagement, low-HP-only retreat, smooth aiming, facing/LOS attack lock, dedicated combat file logger.
- [x] `LivingEntity` ground/aquatic adapters and `combatTarget` terrain/aquatic chase handoff.
- [x] Focused JUnit regression batches and architecture/task/changelog updates.
- [ ] In-game verification of parkour timing, sitting visibility, zero-hit combat, eating animation, death drops, and 3D chase.
- [ ] PR #15 final exact-head CI result must be green; PR remains draft and unmerged.
