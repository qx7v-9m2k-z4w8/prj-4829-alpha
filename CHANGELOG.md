# CHANGELOG

## 2026-12-27 — Batch 4A–5: threat-only shield and mob tactics
### Eklenenler (Added)
- Added zero-tick, threat-only shield raising for nearby melee swings/animations and incoming projectiles, with Witch/magic exemption and immediate lowering on block, hurt, magic or ready counter. Added continuous `xxa = ±0.85F` strafing, post-strike W-Tap sprint reset and sector-escape jumping.
- Added Creeper reverse-direction sprint-jump escape beyond `6.5` blocks, Skeleton/Pillager perpendicular arrow/firework dodge with `xxa = ±1.0F`, bow/crossbow sprint-jump movement, Ravager `2.6`-block kiting, movement-only Enderman approach with `CombatHitboxAim`-owned `minY + 0.35` ankle aim, and Witch potion side-strafing, continuous sprint-jumps and healing-potion cancellation.

### Düzeltilenler (Fixed)
- Preserved the legacy `heavyKite` contract while giving Ravager a separate `2.6`-block threshold, and preserved B18's single attack path and existing combat priorities.

### Doğrulama (Verification)
- Batch 4A final code/test head `d1cca99301b182d2928e5c2a4ae37b3edbd23597` passed PR #15 run `53264863280`. Batch 4B final head `12941c7a4ac65e82f25f1922a5fa25fef71c0943` passed run `53265350204`.
- Batch 5A documentation head `9c43a4ce448685bd967442d424bf67f7e8adf2da` passed run `53265507105` / job `164953919758`, including mod-JAR upload. This Batch 5B changes only `CHANGELOG.md`; its final exact-head CI is checked separately. Remote CI is compile/unit-test evidence only — no independent local Java/Gradle, runtime, GameTest, measured-TPS or zero-hit validation is claimed. All Java files remain ≤250 lines, `CompanionPlayer.java` remains ≤150 lines, `client/` and `build.gradle` are unchanged, and PR #15 remains open, draft and unmerged.

## 2026-12-27 — Weighted terrain search, climbables and route safety
### Eklenenler (Added)
- Added terrain weighted A* queue scoring `f=g+1.35h`, a `6000`-node expansion budget and focused score/budget regressions.
- Added asynchronous A* duration propagation into `astarMs` telemetry, null/zero-node route guards, shared vine/ladder/scaffolding recognition and clearance-checked climb edges.
- Added vine climbing and wooden-versus-iron door/trapdoor JUnit regressions while preserving B18's single combat attack path and `CombatHitboxAim`-owned Enderman ankle aim.

### Doğrulama (Verification)
- Code/test head `7af54f4e90af32efe0169340264ba4e57e4b214f` passed PR #15 remote Gradle compile/unit-test CI run `53250441365`, including mod-JAR upload.
- This single-file changelog batch is followed by a separate final exact-head CI check. Remote CI is not independent local Java/Gradle, runtime, measured-TPS, GameTest or zero-hit validation. All Java files remain ≤250 lines, `CompanionPlayer.java` remains 149 lines, `client/` and `build.gradle` are unchanged, and PR #15 remains open, draft and unmerged.

## 2026-12-27 — Route continuity, continuous terrain and reactive combat
### Eklenenler (Added)
- Added double-buffered async route retention, projection/`0.85`-block passed-node advancement, partial-route forward continuation, physical collision-top surface policy, five-tick shield warmup and focused follow/terrain/combat regressions.
- Added reactive combat spacing, opposite-centroid zombie repath and rear-wall side escape while retaining valid-target, reach, `35°`, LOS and food-use guards.

### Düzeltilenler (Fixed)
- Removed intermediate node braking and preserved sprint through short stair/slab rises and grounded land near shore water. Terrain step/jump/cost boundaries and diagonal shoulder checks are centralized; valid stair-flight A* routes remain reachable.
- Ready attacks are no longer suppressed by hurt/knockback, spam hits, close range or blocked path nodes. Shield pre-raise uses direct attacker alignment and lowers only for an executed counter-strike at own cooldown `>=0.90`.

### Doğrulama (Verification)
- Code/test head `29b7487` passed PR #15 remote Gradle compile/unit-test CI run `53237414451`. Batch 15 updated only `ARCHITECTURE.md` and `TASKS.md`; this Batch 16 changes only `CHANGELOG.md` and receives a separate final exact-head CI check.
- Remote CI is not independent local Java/Gradle, live-game, GameTest, measured-TPS or zero-hit validation. All Java classes remain ≤250 lines, `CompanionPlayer.java` remains 147 lines, `client/` and `build.gradle` are unchanged, and PR #15 remains open, draft and unmerged.

## 2026-12-27 — Continuous half-slab surfaces and pursuit fluidity
### Düzeltilenler (Fixed)
- Collision-shape maximum Y now supplies continuous surface heights for bottom/top slabs, stairs and full blocks; empty shapes resolve to zero height, and fallback airborne goals use the same surface resolution.
- Auto-step remains jump-free through `0.60` blocks. Ordinary rising jumps require a continuous rise strictly above `0.60` through `1.25`; valid gap route eligibility and takeoff policy remain separate, including rejection of invalid route rises.
- Pursuit steering uses a `3.0`-block distance lookahead with same-plane/clear-line guards, a `dot(toCurrent, toNext) <= 0` progress boundary, sharp turns above `45°`, and nonnegative cosine forward throttle.
- Focused coverage was added or reconciled for continuous surfaces, auto-step/gap boundaries, pursuit distance, progress planes, wrapped turn angles and throttle values.

### Doğrulama (Verification)
- Code head `c4f1741` passed PR #15 remote Gradle compile/unit-test CI run `53227172040` / job `164831430719`.
- This Batch 3D changes only `CHANGELOG.md`; the final exact-head CI is checked separately after the push and audit. No independent local Java/Gradle execution, runtime, GameTest, measured-TPS, live-game or merge claim is made. All Java classes remain ≤250 lines, `CompanionPlayer.java` remains at 147 lines and untouched in this revision, and `client/`/build files were not edited in this revision. PR #15 remains open, draft and unmerged.

## 2026-12-27 — Follow-up: parkour, combat, diagnostics and equipment synchronization
### Düzeltilenler (Fixed)
- Full-top `minecraft:glass`, stained glass and tinted glass are walkable based on collision height rather than occlusion flags; fallback routing preserves all glass variants. Early jumping now covers rising steps, one-block gaps and approximately 0.6–1.1-block step-ups while retaining safe forward/sprint momentum.
- Combat now uses Pythagorean 3D reach with `reach - 0.15` spacing, active cooldown kiting within 2.4 blocks, sprint-jumps at 3.0–5.5 blocks, downward-fall critical swings and an airborne-target parkour guard. Melee remains available while swimming/in water but is blocked during food consumption in both attack layers. Mob threats and lowest-current-HP enemy-player priority are explicit.
- Shields hold for at least 10 ticks unless an incoming hit cancels them. Aiming uses `ClipContext` and visible AABB candidates, distinguishes swimming 0.6×0.6×0.6 cubes from standing hitboxes and can target exposed upper body.
- `[COMBAT_XRAY]` now reaches the common `CompanionDebugEvents`/HUD stream and the dedicated file with XYZ, look angles, target/attitude/decision/stall details, cooldown percentage, shield hold ticks and inputs. Armor/off-hand changes and durability breaks, including `ItemStack.EMPTY`, are broadcast through equipment snapshots and hit-time synchronization.

### Doğrulama (Verification)
- Added focused JUnit regression coverage for glass/support/prefix/fallback behavior, early jumps, combat distance/movement/target policy, shield and food gates, diagnostics stream/file output, equipment comparison and hitbox aiming.
- `ARCHITECTURE.md` and `TASKS.md` were updated in the preceding two-file batch. Final exact-head CI is checked after this changelog commit and the final audit; no result is claimed here before that check. Local Java/Gradle execution, live-game behavior and zero-hit combat remain unverified. Every Java class remains ≤250 lines, `CompanionPlayer.java` remains ≤150 lines, `client/` and `build.gradle` are unchanged, and PR #15 remains open, draft and unmerged.

## 2026-12-27 — Milestone 2 Phase 2B: attitudes and acrobatic combat
### Düzeltilenler (Fixed)
- Added `ALLY`/`NEUTRAL`/`ENEMY` attitudes, per-player UUID overrides, forced attack targets and owner-safe resolution. Added sit/stand/state/playerstate/attack/stop commands with selector support and viewer-specific `§c`/`§e`/`§a` chat suggestions.
- Added incoming and outgoing ALLY friendly-fire guards without changing companion ownership. Explicit `/companion attack` orders remain the exception and `/companion stop` restores the ALLY baseline.
- Added universal weapon attribute inspection, full-cooldown and `reach - 0.15` attack rules, critical-opening detection, and shield strike/counter timing.
- Added priority-8 combat with ENEMY auto-aggro, NEUTRAL retaliation, eight-sector 360° threat scanning, terrain-safe escape selection, kiting and low-health retreat. `FollowModule` is suspended through the core tick pipeline during combat; navigation files were not modified.
- Added focused attitude, command, weapon, shield, sector and fake-terrain tests.

### Doğrulama (Verification)
- Production heads: 1A `c4bb95b` run `53204474927`; 1B `d49c95b` run `53204677205`; 1C `446a138` run `53204790203`; 2A `1d9954e` run `53204954234`; 3A `6ac63ee` run `53205138527`; 3B `f929a37` run `53205256990`.
- Test heads: 4A `a0c5388` run `53205406662`; 4B `7324949` run `53205540619`; planner test `4a7a720` run `53205659577`. All succeeded on PR #15. The planner test was a separate one-file commit to preserve the two-file limit.
- This Batch 4D changes only `CHANGELOG.md`; its exact-head CI is checked separately. Remote Gradle compile/unit-test CI only — no independent local Java/Gradle execution, runtime, GameTest, measured-TPS, live-game or zero-hit validation is claimed. All Java classes remain ≤250 lines, `CompanionPlayer.java` is 149 lines, and `client/`, `build.gradle` and navigation classes are untouched. PR #15 remains open, draft and unmerged.

## 2026-12-27 — Milestone 2 Phase 2A: companion inventory, survival and equipment
### Düzeltilenler (Fixed)
- Added a server-authoritative companion inventory menu bound to the real 36-slot inventory, four armor slots, `OFF_HAND` and the owner's 36 slots, with the approved two-page layout, live read-only Health/Armor strip, duplication-safe transfers, and `/companion inv`/`/companion inventory` ownership-checked commands with tab completion.
- Enabled vanilla food ticking and natural regeneration, best-item consumption via `ItemStack.finishUsingItem` (native nutrition, saturation, sounds, container returns and status effects), and main-inventory stacking including empty bowls, without changing the no-socket `CompanionPacketListener`.
- Added universal `ItemAttributeModifiers`/`ArmorItem`/`ShieldItem`/`DataComponents` gear scoring for damage, attack speed, reach, armor and durability, best melee/off-hand equipment, and idle-only six-block drop pickup guarded by combat, sitting, air-surfacing and hostile-mob safety checks.
- Added focused tests for zero-duplication transfers, best-food selection, bowl stacking, native food contracts, universal attribute scoring, durability/off-hand choices and idle safety flags.

### Doğrulama (Verification)
- Batch heads: 1A `34462b4` run `53202154425`; 2A `00f7710` run `53201660916`; 3A `9170f06` run `53201931142`; 4A `e9de2a3` run `53202445146`; 4B `86b1719` run `53202762910`; 4C documentation `7b639e3` run `53202900804`. All succeeded on PR #15 except any later head reported separately.
- This Batch 4D changes only `CHANGELOG.md`; its exact-head CI is checked separately. Remote Gradle compile/unit-test CI only — no independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed. All Java classes remain ≤250 lines, `CompanionPlayer.java` ≤150 lines, `client/`, `build.gradle` and navigation classes are untouched. PR #15 remains open, draft and unmerged.

## 2026-12-27 — Closed doorway routing and exterior enclosure detours
### Düzeltilenler (Fixed)
- Closed and open hand-openable wooden doors (`door.type().canOpenByHand()`), non-iron trapdoors and fence gates are now traversable route nodes. Iron doors/trapdoors, transparent blocks and iron bars remain blocked, along with solid stone, cobblestone, wood and glass crossings. Conservative support, headroom, collision and diagonal checks are retained.
- Fallback routing preserves eligible doorway states, maps iron/transparent states to solid stone, and accepts wall-safe exterior detours. Prefix validation uses complete two-node windows with lookahead waypoints, strict progress, the four-node minimum, safe truncation, and prefix backtracking guards while allowing valid U-turns whose initial steps temporarily increase distance to the player.
- Async snapshots retain exact captured block metadata, including iron/open/upper door state. Doorway collision exemptions are limited to eligible doorway blocks without bypassing headroom or other collision checks. Focused tests cover eligible doors/gates, rejected iron doorways and walls, the closed-door 19-node glass room, a complete back-wall enclosure route, unique-node backtracking truncation, and A* iron-door rejection.

### Doğrulama (Verification)
- Final code/test head `4bdd983dc1ce9f8671dfafd2900126d296d6ee90` passed PR #14 CI run `53187500165` / job `164705009686`. These are remote Gradle compile/unit-test results only.
- Documentation head `98e65cd6310de72d3d38df269fdf97e9af808d0e` (`ARCHITECTURE.md` and `TASKS.md`) passed run `53187718902` / job `164705700068`; this Batch 3B changes only `CHANGELOG.md`. Final documentation-head exact-head CI is checked separately.
- Every Java class remains at or below 250 lines, `CompanionPlayer.java` remains untouched at 145 lines, `client/` isolation is unchanged, and no external dependency was added. No independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed. PR #14 remains open, draft and unmerged.

## 2026-12-27 — Glass-cell doorway recovery and long-gap sprint jumps
### Düzeltilenler (Fixed)
- Batch 1 allows collision-free open door, trapdoor and fence-gate detours while preserving glass, solid-wall and closed-door rejection. Diagonal fallback checks retain corner safety, and backoff decisions now account for deferred detour attempts and nonempty routes rather than holding every empty route unconditionally.
- Batch 2 adds scheduler/context regressions for open and closed doorway states, a synthetic 19-node glass-room detour toward `{x=-43, y=63, z=67}` through a one-block open doorway, and the 59/60-tick backoff boundary. The original live failing transition was not independently reproduced.
- Batch 3 gives active `TERRAIN_GAP` edges with `gapSize >= 2` (two or three empty blocks) a sprinting approach with `zza = 1.0`. Grounded flat and `dy = +1` takeoff uses the inclusive `distanceToTakeoffEdge <= 1.25` approach window, with boundary tests for grounding, height, rejected gaps and short gaps.

### Doğrulama (Verification)
- Batch 1 head `d5e632ffc14182f4d384b8fdee245b904cf3b56b` passed PR #14 run `53175462226` / job `164666935009`.
- Batch 2 head `465b8a8cd9f600eea6b290659b23501aa1296f77` passed run `53180267874` / job `164682159706`.
- Batch 3 head `fe50839f90140a623dfea25bab4c9f7bc5dd11db` passed run `53180511048` / job `164682926877`.
- Batch 4 updated only `ARCHITECTURE.md` and `TASKS.md`; head `e51df05fd368ffee1da7119e4cb0f85e13231de7` passed run `53180690545` / job `164683511091`. Batch 5 changes only this `CHANGELOG.md`; its exact-head CI is checked separately.
- Every Java class remains at or below 250 lines, `CompanionPlayer.java` remains untouched at 145 lines, protected paths and `client/` isolation are unchanged, and no external navigation library or dependency was added.
- These are remote Gradle compile/unit-test results only. No independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed. PR #14 remains open, draft and unmerged.

## 2026-12-27 — Bounded doorway detours and validated fallback prefixes
### Düzeltilenler (Fixed)
- Batch 1 added the walled glass-room/front-door U-turn regression for exact goal `{x=-45, y=63, z=69}`, requiring more than 15 nodes, at least 20 transitions and wall-safe steps. The existing A* expansion budget remains `2500`; no unsupported budget increase was made.
- Batch 2 added `VanillaPathfinder.MAX_PARTIAL_ROUTE_NODES=48`, separate from the existing `2500` visited-node budget. Complete routes retain their full length; incomplete routes emit a bounded prefix instead of a best-so-far truncation. Tests cover 47/48/49 nodes and a synthetic doorway detour longer than 20 steps.
- Batch 3 added explicit fallback selection and validated progress prefixes. Complete valid routes are preserved; incomplete routes require at least four post-start nodes in two-node waypoint windows, with every transition wall-safe and strictly progressing toward the current waypoint. A U-turn may temporarily increase final-goal distance while progressing toward the doorway/intermediate waypoint. Glass, solid-wall crossings, backtracking and insufficient prefixes are rejected.

### Doğrulama (Verification)
- Batch 1 head `c4f5effaf804ffc95cdefc361d1a7f4a57aa3938` passed PR #14 run `53172900256` / job `164658873004`.
- Batch 2 head `991f58f84bc10b92d76cb33c1de814c42dcf5708` passed run `53173116257` / job `164659550866`.
- Batch 3 head `07c11f2128fbe09ed59d6720d7619cd77841061e` passed run `53173484320` / job `164660713554`.
- Batch 4 updated only `ARCHITECTURE.md` and `TASKS.md`; head `3c552c32cbc446f3d8c5e875e0063bda98a0ccd1` passed run `53173655031` / job `164661212136`. Batch 5 changes only this `CHANGELOG.md`; its exact-head CI is checked separately.
- Touched Java classes remain at or below 250 lines, `CompanionPlayer.java` remains untouched at 145 lines, and `client/` isolation is unchanged. No external routing dependency was added.
- These are remote compile/unit-test results only. No independent local Java/Gradle execution, runtime, GameTest, measured-TPS, live-game or merge claim is made. PR #14 remains open, draft and unmerged.

## 2026-12-27 — Ladder entry/exit and steady aquatic surface behavior
### Düzeltilenler (Fixed)
- Batch 3 stabilizes `FollowModule` ladder entry for an empty route with a rising goal, using ladder-facing input, `zza = 0.98` and jump, and guards the missing-head top exit when a platform/leaves exit is walkable near the reported `y = 68.7` case.
- Batch 3B stabilizes `AquaticMotionController` surface poses: normal non-diving motion uses own-column depth and head-above-water state, with `STANDING` for shallow water and the near-surface `entity.getAirSupply() < 260` fallback out of the standard `300` maximum. Measured depth `>= 2` remains steady `SWIMMING`; active diving and the existing `< 140` breathing exception retain priority.
- Normal surface/bob paths no longer request jump on every tick. The shared standing writer clears swimming/sprint/jump inputs and resets surface-pose hysteresis, while the `< 140` breathing path retains explicit upward/jump handling.

### Doğrulama (Verification)
- Focused regressions cover ladder entry/top-exit predicates and aquatic `259`/`260`, depth `1.99`/`2.0`, head submersion, invalid depths and the `< 140` breathing boundary. Final Batch 3B code/test head `2b2678342a543efb584ad61c66620f433d66e498` passed PR #14 run `53169750540` / job `164648966012`; Batch 3 head `390e71935ce6348742d1d0c74e91fd40e7ab795f` passed run `53168855508` / job `164646086859`.
- Batch 4 updated only `ARCHITECTURE.md` and `TASKS.md`; its head `2286363f59edaaecc71c756e4ab005c14c675d71` passed run `53169909390` / job `164649426602`. This Batch 5 entry changes only `CHANGELOG.md`.
- Final documentation-head CI is reported separately. PR #14 remains open and unmerged. No independent local test execution, runtime, GameTest, measured-TPS, live-game or merge claim is made.

## 2026-12-27 — Automatic stall x-ray telemetry
### Düzeltilenler (Fixed)
- Added automatic `STALL_XRAY` system-log telemetry for an actively following companion whose squared position displacement remains strictly below `0.0025` over five consecutive observations. Tracking is isolated per companion UUID and emission is limited to once per ten ticks.
- Added immutable diagnostic snapshots through `CompanionDebugEvents.trace("STALL_XRAY", ...)` with exact unrounded position coordinates, next route node, goal, approved branch, front/below/head block registry IDs, collision/ground state and `zza`/`xxa`/jump/sprint inputs.
- Wired active branch context and lifecycle cleanup so proximity holds, cancellation, route resets, air control and ladder handling do not leave stale stall windows. Corrected jump snapshot access and preserved fractional coordinates.

### Doğrulama (Verification)
- Added focused formatter/listener, strict-threshold, tick-gap, rate-limit and follow/proximity-gate tests. `ARCHITECTURE.md` and `TASKS.md` were updated in the preceding two-file batch; this is the separate changelog batch.
- Touched Java classes remain at or below 250 lines; protected companion/aquatic/pathfinding files and `client/` isolation are unchanged. The final documentation-head CI is checked separately; PR #14 remains open and unmerged.
- No independent local JUnit execution, runtime, GameTest, measured-TPS, live-game, or merge claim is made.

## 2026-12-27 — Stable water goals, crowded wall slide and multi-flight stairs (historical, superseded above)
This entry supersedes conflicting earlier terrain movement records below.
### Düzeltilenler (Fixed)
- Stabilized water-target route goals with `floor(targetY - 0.5)`, so the reported `62.6`/`63.1` bob samples retain one water-surface base instead of changing goal Y and requesting land jumps.
- Made crowded wall slide activate with horizontal collision, no permitted jump, finite `speedSquared <= 0.025` and forward progress `< 0.04` blocks/tick. Open-side steering uses `xxa = ±0.85`; glass-wall corner cutting remains prohibited.
- Added stair/full-block support transitions at `dy = -1, 0, +1` with body/headroom checks and standable feet-node A* routes for ascending and descending `1st Stair -> Platform -> 2nd Stair` sequences.
- Valid cardinal stair/platform steps now precede `TERRAIN_GAP`, face the next center with `xxa = 0` and `zza = 0.98`, and preserve FollowModule node advancement on entry.

### Doğrulama (Verification)
- Focused regressions cover water bobbing, crowded `0.003..0.015` speed-squared values, exact ascending/descending routes, headroom rejection and non-gap stair steps. Code/test head `4d300e4` passed PR #14 Actions run `53160824394` / job `164620750027`.
- `ARCHITECTURE.md` and `TASKS.md` were updated in the preceding two-file batch; this is the separate changelog batch. All 132 Java sources remain ≤250 lines, `CompanionPlayer.java` remains 145 lines and `AquaticMotionControllerTest.java` remains 250 lines.
- The final documentation-head CI is checked separately. PR #14 remains open and unmerged; no runtime, GameTest, measured-TPS or live-game claim is made, and the reported telemetry was not independently reproduced.

## 2026-12-27 — Stall-gated wall slide and stair landing (historical, superseded above)
### Düzeltilenler (Fixed)
- Added wall slide only when horizontal collision coincides with a stalled companion and no permitted jump. The movement controller probes both sides and selects `xxa = +0.75` or `xxa = -0.75` from the open side, with zero forward input and jump/sprint disabled for that tick.
- Added a grounded cardinal stair-landing path with safe step/support validation and `zza = 0.98`, keeping forward input at `0.98` instead of applying the gap landing damping throttle. Other stair throttle cases retain `1.0`; route selection, aquatic control, and glass-wall corner-cutting guards are unchanged.

### Doğrulama (Verification)
- Batch 6 changed only `TerrainMoveControl.java` and `TerrainMoveControlTest.java`; Batch 7 updated `ARCHITECTURE.md` and `TASKS.md` separately, and this is the sole Batch 8 changelog edit. Focused tests cover the wall-slide gate, open-side signs, blocked-side result, and stair throttle boundaries.
- Code/test head `77ce6a3` passed PR #14 Actions run `53154151750` / job `164599858466`; Batch 7 documentation head `09f8712` passed run `53154341963` / job `164600457437`. The final documentation head is checked separately without merging.
- The earlier Batch C checks for `0.55` versus `0.5501`, blocked/crowded landings, and genuine rises remain open validation items. No runtime, GameTest, measured-TPS, live-game, or merge claim is made.

## 2026-12-27 — Four physical edge-case fixes
### Düzeltilenler (Fixed)
- Prevented horizontal swimming poses in shallow shoreline pockets without two-block vertical fluid/open clearance and lateral head clearance, reducing wall-suffocation risk beside sand and stairs.
- Stabilized target water/surface classification with a `0.55`-block deadband and three-sample confirmation so player water bobbing does not flicker companion poses.
- Added diagonal corner validation requiring both signed orthogonal side columns to be loaded and passable, rejecting glass/solid corner-cutting while preserving open diagonal movement.
- Added safe full-block/stair entry and exit transitions and filtered target vertical bobbing `<= 0.55` blocks from elevation-jump decisions without bypassing collision or crowding guards. `LeavesBlock` remains walkable.

### Doğrulama (Verification)
- Added focused aquatic, terrain-context and movement-control regressions in two-file batches A–C; updated architecture/task records in D1 and this changelog in D2. Touched Java classes remain ≤250 lines, and protected files/`client/` isolation are unchanged.
- Exact-head PR #14 CI is the compile/unit-test gate and is reported separately without merging. No new runtime, GameTest, measured-TPS or merge claim is made.

## 2026-12-27 — Four aquatic and terrain safety fixes
### Düzeltilenler (Fixed)
- Aquatic diving now requires a genuinely submerged target and an absolute height drop; direction-only steering does not start a dive.
- Air `< 140` selects surface breathing with upward velocity, while emergency and magma-release priority remain unchanged.
- Shore hops retain their vertical cap and carry toward open dry banks; replaceable short/tall grass is accepted without making leaves passable.
- Terrain support now includes stairs and bottom slabs, replaceable vegetation and safe consecutive stair rises.
- Pending-async terrain output is limited to a guarded one-step advance for empty routes; snapshot scheduling and A* policy are unchanged.

### Doğrulama (Verification)
- Added focused dive, breathing, vegetation, stairs and queued-step regressions in two-file batches. `ARCHITECTURE.md` and `TASKS.md` were updated separately; this entry is the only changelog edit in Batch 6.
- Exact-head PR #14 CI is the compile/unit-test gate and is reported separately. No local Java/Gradle, runtime, GameTest, measured-TPS or merge result is claimed here.

## Unreleased multi-companion pacing and active aquatic diving (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- Raised the shared aquatic scheduler to at most `4` searches per server tick with cyclic four-UUID rotation and per-tick duplicate denial. Denied searches are queued, with a guarded one-block steering fallback only for empty/exhausted routes and loaded/clearance validation.
- Raised the authoritative terrain snapshot budget to `8` claims per server tick and matched the bridge's cyclic eight-UUID window while preserving owner cleanup, per-companion four-tick search slots and `60`-tick unreachable backoff.
- Submerged targets and downward active steering now bypass surface bob and use underwater pose plus bounded vertical motion; dry-land motion remains guarded and underwater players are no longer treated as shallow surface targets.

### Doğrulama (Verification)
- Added focused scheduler, queued-step and active-dive regression sources. Parser, whitespace, client-isolation and 250-line checks pass across all `132` Java sources; `CompanionPlayer.java` remains `145` lines and protected paths/`client/` are unchanged.
- Exact-head PR #14 CI is the compile/unit-test gate and will be reported separately without merging. No local Java/Gradle test, runtime, GameTest, measured-TPS or merge claim is made.

## Unreleased aquatic global pacing and shoreline hardening (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- Added a shared cyclic UUID scheduler for `AquaticRouteBridge`: at most one aquatic search per server tick across all companions, owner cleanup on reset or invalid routes, and a minimum 12-tick refresh wait for a valid active route. Failed and exhausted routes retain their separate refresh behavior.
- Reduced normal and magma aquatic A* searches to at most 320 visited nodes. Exhaustion now selects the best discovered node, including open nodes, and returns a contiguous partial route toward the requested target, including wide-lake and river cases.
- Removed the old 2.5-block upper bound from supported dry-land `SHORE_EXIT` arming, so supported shoreline exits work beyond 3.5 blocks while water, grounding, support and finite-distance checks remain enforced.

### Doğrulama (Verification)
- Added focused scheduler, cooldown, wide-lake/river partial-route and far-shoreline tests in ≤2-file batches. Touched Java classes remain ≤250 lines; `CompanionPlayer.java` remains untouched at 145 lines and protected paths/`client/` are unchanged.
- The live target remains `aquaticMs < 1.0 ms` for 100 companions entering water together and requires live verification. Exact-head CI on PR #14 is the compile/test gate and its result is reported separately; no local Java/Gradle test, runtime, GameTest, measured-TPS or merge claim is made.

## Unreleased follow continuity and safe navigation (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- `FollowModule` now uses `FollowRangePolicy.MAX_RANGE` (`1000.0`) for its range gate, including non-finite-distance rejection without changing the existing water exception.
- `TerrainRouteBridge` preserves pending async work across small goal changes and accepts completed routes when `goal.distSqr(result.goal()) <= 36.0` (`6.0` blocks). Larger goal changes cancel the request, and stale results trigger a fresh search instead of leaving the companion waiting.
- Ordinary step/collision jumps require block-backed solid support or obstacle evidence and body clearance; entity-only horizontal collisions never qualify. Intentional gap takeoff retains its separate policy and limits.
- `MacroHorizonPlanner` keeps valid horizon locks only within an inclusive `45°` cone of the current player direction while preserving strict progress, arrival and `40`-tick checks.
- `AsyncTerrainPlanner` is the sole owner of the four-snapshot-per-tick budget. `TerrainRouteBridge` uses a round-robin four-UUID cursor without a second authoritative counter. This section supersedes conflicting earlier exact-goal and one-snapshot entries below.

### Doğrulama (Verification)
- Added focused range, async-goal, jump, horizon-lock, 74-companion scheduler and cross-layer budget regression tests in ≤2-file batches. Every Java class remains ≤250 lines, `CompanionPlayer.java` remains untouched at 145 lines, and protected paths/`client/` are unchanged. Exact-head CI on PR #14 will be reported separately without merging; no local test, runtime, GameTest, measured-TPS or merge claim is made.

## Unreleased fair companion snapshots and long-range macro horizon (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- Replaced first-come snapshot starvation in `TerrainRouteBridge` with an ordered UUID registry and persistent cyclic four-UUID cursor. `AsyncTerrainPlanner` owns the single budget of at most four snapshot claims per server tick. Added focused tests for 74-companion rotation, duplicate/per-tick limits, skipped requests, cancellation and tick rollback while preserving async polling, fallback restrictions and `60`-tick backoff.
- Expanded `TerrainVoxelSnapshot` to `64x32x64` with documented asymmetric inclusive bounds, explicit origin coverage and conservative unloaded/out-of-volume/collision behavior, including AABBs that cross a snapshot boundary.
- Added `FollowRangePolicy` for `1000.0`-block range, `16–20` waypoints, nearest-first `±4` surface scanning and the separate two-block maximum single-step height rule. `FollowModule`, `MacroHorizonPlanner` and `TerrainRouteBridge` call the policy directly; long-range candidates retain strict horizontal/3D progress, loop rejection and safe out-of-range/unloaded holds. This section supersedes conflicting earlier snapshot-size, range and waypoint entries below.

### Doğrulama (Verification)
- Added focused policy, 74-companion scheduler, snapshot-boundary and `256/1000`-block macro-horizon/ground-snap tests in ≤2-file batches. Every Java class remains ≤250 lines, `CompanionPlayer.java` remains untouched at 145 lines, and protected paths/`client/` are unchanged. Exact-head CI on PR #14 will be reported separately without merging; no new runtime, GameTest or measured-TPS claim is made.

## Unreleased asynchronous terrain worker and voxel snapshots (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added immutable `48x24x48` `TerrainVoxelSnapshot` captures with snapshot-only terrain access, plus a shared bounded two-daemon-worker `AsyncTerrainPlanner` and per-companion atomic latest-route polling. Global snapshot and fallback tick budgets allow at most one of each per server tick across all companions.

### Düzeltilenler (Fixed)
- Moved terrain A* execution off the server thread while retaining server-thread snapshot capture, goal/support checks and the explicitly restricted `VanillaPathfinder` fallback. Added stale-result rejection, active-route/stall validation, a `12`-tick minimum refresh cooldown and `60`-tick unreachable backoff preserved across `<4`-block goal shifts; backoff logging occurs only on entry.
- Fallback now requires a successful empty asynchronous A* result, no parkour/elevated-parkour route and no active backoff. This section supersedes conflicting earlier synchronous-A* and `30`-tick-backoff entries below.

### Doğrulama (Verification)
- Added focused snapshot, worker, global-budget, route-activity, fallback-guard and backoff-boundary tests in ≤2-file batches. Every Java class remains ≤250 lines, `CompanionPlayer.java` remains untouched at 145 lines, and protected paths/`client/` are unchanged. Exact-head CI on PR #14 will be reported separately without merging; no measured-TPS, runtime, GameTest or merge claim is made.

## Unreleased long-range, backoff, shore-exit and PERF corrections (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- Prevented long-range horizon waypoints from moving sideways, backward or in loops: candidates must be `16–22` blocks ahead and strictly reduce both horizontal and 3D distance to the player, with lock revalidation and a safe non-looping fallback.
- Preserved the full `30`-tick unreachable backoff across player goal movement `<4` blocks, preventing repeated A* and fallback searches. Active land routes now validate the next one or two nodes with `TerrainContext.canWalkOn` and replan immediately when bridge support is broken.
- Prevented shore-hop velocity from stacking with jumping or rising velocity above `0.15`, capped `SHORE_EXIT` upward velocity at `0.42`, and bypassed aquatic proximity hold for dry-land targets without querying the hold supplier.

### Eklenenler (Added)
- Added automatic `System.nanoTime()` follow-tick telemetry for `totalMs`, `terrainMs`, `astarMs`, `vanillaMs`, `aquaticMs` and `companions`. The existing System Log listener receives the concise `PERF` record every 20 ticks and immediately when tick time exceeds `8.0 ms`.

### Doğrulama (Verification)
- Added focused horizon, backoff/support, shore-exit, dry-target and PERF tests. Changes were committed and pushed in batches of at most two files; every Java class remains ≤250 lines and `CompanionPlayer.java` remains untouched at 145 lines. Protected paths and `client/` isolation are unchanged. Exact-head CI on PR #14 is the compile/unit-test gate and its result is reported separately; no runtime, GameTest, measured-TPS or merge claim is made.

## Unreleased terrain multi-companion stress fixes (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- Staggered new terrain A* and fallback searches by companion ID and server tick, preserving only the initial empty-route spawn exception. Added a `30`-tick unreachable-target backoff for null, empty, or singleton results from both route sources without movement progress; goal changes, progress, and cancellation release the backoff.
- Rejected diagonal gap jumps when both horizontal components are nonzero and `abs(dx) + abs(dz) > 3`, including `(2,0,2)`, while retaining `(2,0,0)`, `(3,0,0)`, `(2,0,1)`, and cardinal gaps.
- Changed ledge takeoff to the inclusive `0.30`-block horizontal window before the directional leading edge and forced sprint for that takeoff without changing airborne or long-gap sprint policy.

### Doğrulama (Verification)
- Added focused terrain tests for tick slots, backoff boundaries, diagonal rejection, ledge takeoff, and sprint forcing. Touched Java classes remain at most 250 lines; `CompanionPlayer` remains untouched at 145 lines and protected paths are unchanged. Exact-head CI on PR #14 is the compile/unit-test gate and its result is reported separately. Local compilation/tests, runtime, GameTest, measured TPS, and merging are not claimed.

## Unreleased aquatic gameplay corrections (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- Restored target-driven surface bobbing for shallow open water, including submerged and jump-apex companions: standing pose, no swimming, required blackboard flags and jumping are enforced until a deep or dry-land target releases bobbing.
- Added low-ceiling 1x1 water-opening alignment, upward-velocity clamping, supported dry-cave `SHORE_EXIT` within 2.5 blocks, forward jumping and a 0.45 final-water-node anti-orbit deadzone.
- Froze body/head yaw for vertical-column steering below the 0.35 horizontal deadzone while preserving bounded vertical ascent/descent and bypassing proximity hold for those columns.
- Changed locked magma oxygen refill from `+8` to `+2` air per tick with the maximum-air cap; cooperative magma and oxygen-threshold policy remain separate.

### Doğrulama (Verification)
- Added focused aquatic boundary tests and updated only permitted aquatic files and project documents in ≤2-file batches. Touched Java classes remain at most 250 lines. Exact-head PR #14 CI is the compile/unit-test gate and its result is reported separately; local runtime, GameTest and merging are not claimed.

## Unreleased follow and magma failure fixes (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- Prevented proximity holding from clearing movement inputs while the companion is airborne or traversing an active terrain gap/ledge jump; normal holding resumes after solid landing and route advancement.
- Rejected ascending pathfinder gap edges with `dy >= 1` and `max(abs(dx), abs(dz)) > 2`, while retaining flat gaps and shorter ascending edges.
- Isolated the earlier magma oxygen trigger to `air <= max(150, requiredAirTicks(dist) + 40)` and changed oxygen approach to forward sprint motion, destination facing and Shift released.
- Preserved crouching, Shift and player-eye facing at the inclusive `0.55` magma lock, and replaced instant full refill with gradual `min(maxAir, air + 2)` refill on eligible locked ticks. Cooperative magma behavior remains separate.

### Doğrulama (Verification)
- Added focused follow, pathfinder and aquatic regression coverage. Code/test head `04bc910` passed PR #14 Actions run `53059503496` / job `164300767408`; final documentation-head CI is checked separately. Local compilation/tests, runtime, GameTest, full entity integration and merging are not claimed.

## Unreleased terrain parkour motion and route pacing (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- Added `TerrainMoveControl` for full-sprint gap takeoff and airborne motion. `GAP_DAMPING` now requires horizontal distance `<=0.45` from the landing center and `y >= landingNode.getY() - 0.15`, preventing gap-interior braking.
- Prevented `VanillaPathfinder` fallback from replacing valid parkour routes or elevated parkour movement. Deferred fallback after a same-tick A* search is reported separately and runs only on a tick without search.
- Added a `16`-tick cooldown for targets more than `20` blocks away, valid/progressing-route refresh suppression, and an expansion-budgeted A* search path to reduce long-range pathfinding work.

### Doğrulama (Verification)
- Added focused terrain tests for sprint/landing boundaries, parkour fallback suppression, distance cooldown, fallback pacing and expansion budgets. Code/test head `af406bc` passed PR #14 Actions run `53056438887` / job `164290752595`; final documentation-head CI is checked separately. Static scope, whitespace, forbidden-name and line-limit audits pass; every Java class is ≤250 lines and `CompanionPlayer.java` remains 145 lines. Local compilation/tests, runtime, GameTest, TPS measurement, full entity integration and merging are not claimed.

## Unreleased aquatic surface-bob and breathing hardening (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- Stabilized surface bobbing when `isInWater()` flickers false by accepting water at the companion's feet or `feet.below()`, while retaining target open-surface depth `[0.0, 2.0)` and inclusive `6.0` horizontal range. Standing/no-swimming pose flags, `shouldSurfaceBobJump(self)` and vertical jump ascent are preserved; proximity hold is bypassed without being queried.
- Added early Water Breathing cancellation for duration `>100` when no valid cooperative magma target applies: air state is cleared and `null` is returned before emergency intent selection. The exemption uses the same valid `coop` target as `MAGMA_COOP`, and cooperative magma/release behavior is unchanged.
- Added focused aquatic regression coverage for fallback water evidence, depth/range boundaries, proximity short-circuiting and the duration `100`/`101` cooperative exception.

### Doğrulama (Verification)
- Static whitespace, scope, forbidden-name and line-limit audits pass across 121 Java sources; every Java class is at most 250 lines and `CompanionPlayer.java` remains 145 lines. Code/test head `d0ba289` passed PR #14 Actions run `53053888647` / job `164282515512`; final documentation-head CI is checked separately. Local compilation/tests, runtime, GameTest, full entity integration and merging are not claimed.

## Unreleased System Log telemetry (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added an optional permanent system log for module execution, blackboard diffs and crash/exception traces. Trace records include server tick, resolved class/method call site, decision and details; throwable chains retain all cause frames.
- Added fourteen-field before/after blackboard snapshots around every module tick, exact changed-field records, original `RuntimeException` rethrow, and hurt msgId/amount/air/pose/position/velocity/input telemetry.
- Added follow/terrain/door transition and five-tick heartbeat records, plus aquatic hazard/air, route, surface-bob, magma, shore, pose, position, velocity and movement-input tracing.
- Raised debug-log retention to 2500 lines and added the synchronized `System Log: ON/OFF` toggle. Added focused core/client tests; no dependency or build-file change.

### Doğrulama (Verification)
- Static whitespace, line-limit and added-line forbidden-name checks passed. Code/test head `90c41a8` passed PR #14 Actions run `53050162651` / job `164270289564`; the documentation-only head is checked separately. Local Java compilation/tests, runtime, GameTest and full entity integration are not claimed.

## Unreleased aquatic surgical hardening follow-up (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added a pure bobbing-cap eligibility helper and truth-table coverage for standing, swimming, shore-exit, Shift and non-bobbing states.
- Added depth-based surface stand/jump using `AquaticEmergencyPolicy.depth(target, access)`: finite target depth `[0.0, 2.0)` within `6.0` horizontal blocks retains standing/no-swimming flags and jump; depth `>=2.0` or no open surface releases jump and resumes 3D underwater routing.
- Added explicit magma-intent release handling that clears Shift/jump and `aiMagmaLock`, releases the shore latch, sets swimming/`Pose.SWIMMING`, and forces one underwater node-following tick.

### Düzeltilenler (Fixed)
- Limited the horizontal bobbing cap to genuine standing surface-bob state; life-vest, air, hazard, shore-exit and magma paths are not reclassified by a nearby surface target. Magma lock keeps priority and vertical velocity, including jump ascent, is preserved.
- Removed generic `HAZARD` side escape for actual magma blocks and downward bubbles; unrelated thermal-hazard detection (lava, fire and cactus) remains bounded, while active magma stays in `MAGMA_OXYGEN`/`MAGMA_COOP`. Aligned magma stand routing and line-of-sight geometry and rejected locks below the destination stand (`f943056`, `d228a48`, `42b0207`).
- Restored the zero-direction rotation guard (`7a9c692`). The direct magma position update now uses public `moveTo(...)` with current yaw/pitch (`2dbcc11`), replacing the protected `reapplyPosition()` call that failed `df6bd3f` CI; lock priority and vertical velocity are unchanged.
- On the first non-magma tick, cleared the post-magma side-step/shift-spin path and restored swimming plus normal 3D underwater node following without changing route limits or cooldowns.

### Sürüm Uyumluluğu (Porting/API)
- Existing route limits, cooldowns, speed caps, MC 1.21.1/Java 21 and official Mojang mappings remain unchanged. The shared `aiMagmaLock` blackboard field/reset is retained; since `42b0207`, `CompanionPlayer.java`, `FollowModule.java`, `client/` and build files are untouched.

### Doğrulama (Verification)
- Static parser, whitespace, scope, `client/` isolation and line-limit checks pass; all 118 Java sources are at most 250 lines and `CompanionPlayer.java` remains 142 lines. Local build command: `gradlew.bat build`.
- Code/test head `3c8f241` passed PR #14 Actions run `53045430382` / job `164254779596` (Build mod and JAR upload); the earlier `df6bd3f` protected-access failure was run `53041643665`. The documentation-only head is checked separately and its exact-head run is reported in the final handoff. Local compilation/tests, runtime, GameTest, full entity integration and merging are not claimed.

## Unreleased aquatic cached magma, direct stands and surface bobbing (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added per-companion 15-tick magma lookup caching, three-candidate/1500-node magma searches, and 10-tick failed/empty/start-only route cooldown with strict `>2.5` movement override and preserved partial/F9 snapshots.
- Added direct-only `magma.above()` stands with terminal downward-bubble permission, `1.5` approach, inclusive `0.55` capture radius and magma-specific `0.35` center pull; direct X/Z locking zeroes horizontal motion/inputs, centered vertical velocity is at most `-0.06`, and crouching plus Shift is protected without jump/sprint, while target-eye facing remains smooth. Added distance-based air budgets, clear one-block surface-air route nodes, and surface bobbing within 6 blocks whenever the companion is in water, including underwater-rising eyes with unclamped jump ascent.

### Düzeltilenler (Fixed)
- Removed side/diagonal magma stands, magma-center/targetless facing, stale distance-based air decisions, and bobbing during emergency or target-underwater node following. Hazard escapes are suppressed during active magma refill or cooperative magma handling. Surface bobbing bypasses proximity hold and jumps while submerged or at fluid height `>=0.15`; normal 4000-node routing, Water Breathing timing, full-air refill and no-destination fallback are preserved; `findAirEscape`/`surfaceAir` remain removed.

### Sürüm Uyumluluğu (Porting/API)
- Changes are limited to aquatic production/tests and the three permitted project records. Protected land/navigation files, `client/`, build files and `CompanionPlayer.java` are unchanged; no dependency was added and Java classes remain ≤250 lines.

### Doğrulama (Verification)
- Focused aquatic regressions and static syntax, whitespace, scope and line-limit checks are included. Exact-head CI on PR #14 is the compile/unit-test gate and its result is reported in the final handoff; local compilation/tests, runtime, GameTest and merging are not claimed.

## Unreleased aquatic surgical motion and continuous routing (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added a strict `0.18` 3D sprint-swim cap while retaining `0.09` far and `0.06` near non-sprint horizontal caps.
- Added 16-block local aquatic routing with 32-block vertical radius, 4000 visited nodes, per-segment 128-block bounds and continuous best-so-far progress for valid starts.
- Added the own-column open-surface life-vest breathing state and exact magma center locking for oxygen and cooperative intents.

### Düzeltilenler (Fixed)
- Removed surface-air escape redirection. Life-vest breathing now requires an open surface in the companion's own column within `2.5` blocks and continues the player route with jumping held until full air; if no air destination exists, normal routing resumes.
- Removed underwater target pose/height/jump mirroring and eliminated magma approach orbiting through damped center motion and a zero-velocity centered state.
- Exhausted and start-only local routes now recalculate toward the original target instead of dropping the F9 route to a stationary fallback; underwater steering uses immediate water-node centers.

### Sürüm Uyumluluğu (Porting/API)
- Changes are limited to aquatic production/tests and the three permitted project records. Protected land/navigation files, `client/`, build files and `CompanionPlayer.java` are unchanged; no dependency was added.

### Doğrulama (Verification)
- Focused aquatic regressions and static syntax, whitespace, scope and line-limit checks are included. Exact-head CI on PR #14 is the compile/unit-test gate. Local compilation/tests, runtime, GameTest and merging are not claimed.

## Unreleased aquatic bounded routing and emergency corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added full step-by-step 3D A* aquatic routes with 24-block horizontal, 32-block vertical and 2000-node limits, clamped distant-goal projection and continuous partial progress.
- Added complete remaining-node F9 publication through `CompanionDebugEvents`, supported one-block dry-tunnel handoff with retained swimming pose, and waypoint-wide underwater center pull.
- Added deep-water surface restrictions and reachable, visible magma oxygen selection within 12 blocks, plus a separate cooperative-magma standing/Shift intent.

### Düzeltilenler (Fixed)
- Removed the direct-route and empty-route target shortcuts; failed routes now hold instead of steering through unvalidated geometry.
- Deep water no longer takes a distant surface trip when neither entity is near the candidate surface. Magma oxygen arrival holds standing plus Shift until full `maxAir`, and Water Breathing recovery no longer clears safely with unknown depth.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1 and Java 21 remain unchanged. No dependency, protected-path or `client/` change was added; all Java classes remain ≤250 lines and `CompanionPlayer.java` remains untouched at 142 lines.

### Doğrulama (Verification)
- Focused aquatic regression tests and static syntax, line-limit, scope and forbidden-name scans were added. Local build command: `gradlew.bat build`; exact-head CI for PR #14 is the compile/unit-test gate and will be reported separately. Local compilation/tests, GameTest, runtime validation and merging are not claimed.

## Unreleased aquatic phase 3 node-centered steering (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added deterministic bounded look-ahead selection for aquatic water-node centers and focused regression coverage for route and motion policies.

### Düzeltilenler (Fixed)
- `AquaticRouteBridge` now retains the active node center by default, using only eligible clear-line look-ahead within `nodeIndex..nodeIndex+2` and preserving shore/tight-turn guards.
- `AquaticMotionController` now steers from the normalized 3D direction with damped off-axis drift and uses proportional underwater vertical velocity `clamp(direction.y * 0.14, -0.16, 0.16)` instead of binary full-cap ascent.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, existing speed caps, swimming pose/jump suppression, shoreline/emergency precedence and `client/` isolation remain unchanged. No dependency or protected-file change was added.

### Doğrulama (Verification)
- Java line-limit and protected-file diff checks passed. Local build command: `gradlew.bat build`; exact-head CI for PR #14 will be reported separately. GameTest, runtime validation and merging are not claimed.

## Unreleased aquatic phase 3 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `AquaticRouteBridge` for bounded aquatic goal routing, emergency-first hazard/air handling, shoreline/proximity handoff, immutable route snapshots and deterministic refresh policy.
- Added `AquaticPoseAndTravel` and `AquaticTravelController`; unified surface/deep-dive pose hysteresis, input/speed caps, travel ascent limiting and the prohibition on `SWIMMING + Jump`.
- Added focused `AquaticRouteBridgeTest` and `AquaticPoseAndTravelTest` coverage and expanded `AquaticContextTest` for feet/below target-water classification.

### Düzeltilenler (Fixed)
- `FollowModule` now routes aquatic goals through the bridge while retaining the current land/terrain/door/ladder pipeline. `CompanionPlayer` uses the new travel hooks.
- `FollowPathEvaluator` uses `AquaticContext.Access` instead of the legacy water graph; `FollowTraversal` and `VanillaPathfinder` use shared target-water classification.
- Applied the explicit 19-production/20-test legacy cleanup allowlist after the rewiring reference audit; the remaining-source legacy-reference scan is empty. Protected terrain, door/ladder, `DebugWorldRenderer`, `client/` and `build.gradle` files remain unchanged.

### Doğrulama (Verification)
- Java classes remain ≤250 lines and `CompanionPlayer` remains ≤150. Local compilation, tests, GameTest and runtime validation are not claimed; exact-head CI is the compile/unit-test gate. PR #14 remains draft and unmerged.

## Unreleased aquatic phase 2 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `AquaticMotionController` as the sole aquatic entity input/pose writer, with emergency precedence, stable surface swimming, supported shoreline exit/hop, deep-dive and ascent limits, strict sprint threshold and near/far horizontal caps.
- Added `AquaticHazardAndAir` for oxygen and Water Breathing hysteresis, bounded air escape, magma/downward-bubble protection and nearest safe horizontal water escape intents.
- Added focused `AquaticMotionControllerTest` and `AquaticHazardAndAirTest` coverage.

### Düzeltilenler (Fixed)
- Enforced `hazard/air → shoreline latch → normal motion` precedence and kept horizontal non-sprint caps independent from vertical dive/ascent limits; hazard and air policy classes return intents rather than writing entity inputs.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings and `client/` isolation remain unchanged. Exactly two Phase 2 production files were added; FollowModule, legacy water/air/magma controllers, terrain, door/ladder, CompanionPlayer and build files were not modified, and no dependency was added.

### Doğrulama (Verification)
- Java line limits and static scope checks passed. Local build command: `gradlew.bat build`; exact-head CI for PR #14 will be reported separately. Phase 3 wiring, runtime validation and merging are not claimed.

## v0.3.0 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added the server-side `navigation.aquatic` Phase 1 context with swim, surface, shoreline, bubble, hazard and swim-box queries, approved 20-TPS movement costs and speed constants.
- Added bounded unified aquatic A* with six-axis water, corner-safe diagonals, same-Y/Y+1 supported shore exits, direct routing, open-surface air escape and horizon-exterior partial fallback.

### Düzeltilenler (Fixed)
- Established one deterministic graph policy for water diagonals and shoreline transitions instead of adding another fragmented controller patch; legacy controllers remain unchanged for later phases.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and `client/` isolation remain unchanged. FollowModule, legacy water, terrain, door/ladder and CompanionPlayer files were not modified; no dependency or build-file change was added.

### Doğrulama (Verification)
- Added `AquaticContextTest` and `AquaticAStarPathfinderTest`; Java line limits and static scope checks are reported separately, and exact-head CI will be reported without merging the open PR.

## Unreleased terrain phase 3 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `TerrainRouteBridge` for immediate support-aware goal resolution, terrain route selection, special-block fallback and gap-edge execution.
- Wired land follow routing through the bridge and added 12-segment parabolic debug arcs for step-ups and qualifying gap jumps.
- Added focused bridge policy and pure arc-geometry tests.

### Düzeltilenler (Fixed)
- Prevented premature gap take-off and added controlled landing damping while retaining ordinary guarded step-up behavior.
- Held active gap route advancement at the grounded take-off block and calibrated policy by gap class: one-block cardinal `dist=2` uses non-sprinting `0.75F` approach/`0.85F` take-off at `0.32`; `dist=3` cardinal and `(2,1)`/`(1,2)`/`(2,2)` diagonal leaps use sprinting `1.0F` approach/take-off at `0.35`; cardinal `dist=4` uses sprinting `1.0F` at `0.42`. Affected leaps retain the `0.65`-block landing radius and `0.55` horizontal-only damping. Added focused bridge policy tests; only the bridge and its test changed in the code batch, and protected systems and Phase 1/2 terrain files remain unchanged.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings and `client/` isolation remain unchanged. Protected water, air, magma, door and ladder systems are untouched; no external dependency or `build.gradle` change was added.

### Doğrulama (Verification)
- All Java classes remain within their line limits, including `FollowModule` and `CompanionPlayer`. Local build command: `gradlew.bat build`; exact-head PR #13 CI is reported separately. PR #13 remains open, draft and unmerged.

## Unreleased terrain phase 2 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `StepAndParkourEvaluator` for cardinal traversal, gap-validated parkour jumps and shoulder-clear multi-block diagonal leaps with tick-based movement costs.
- Added `TerrainAStarPathfinder` with bounded server-side A*, immutable routes and `bestSoFar` partial-progress fallback beyond the local horizon.
- Added focused evaluator and pathfinder unit tests.

### Düzeltilenler (Fixed)
- Rejected obstructed take-off, gap trajectory, landing support and diagonal shoulder positions instead of routing through unsafe terrain.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings and `client/` isolation remain unchanged. Phase 1 and existing follow/controller files are untouched; no external dependency, `build.gradle` change or Phase 3 wiring was added.

### Doğrulama (Verification)
- Both new production classes remain below 250 lines. Local build command: `gradlew.bat build`; exact-head PR #13 CI is reported separately. PR #13 remains open, draft and unmerged, and no local compile or runtime success is claimed by this record.

## Unreleased terrain phase 1 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `TerrainContext` with server-side block-state/AABB queries, tick-based costs, landing damping and edge-lip helpers.
- Added `DiagonalStepEvaluator` with strict either-shoulder clearance at both endpoint heights and signed diagonal edge generation.
- Added focused tests for costs, collision boundaries, physics limits and diagonal shoulder rejection.

### Düzeltilenler (Fixed)
- Blocked shoulder columns now make a diagonal edge unreachable instead of allowing corner-pinch routing.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings and `client/` isolation remain unchanged.

### Doğrulama (Verification)
- Focused JUnit coverage is included. Local build command: `gradlew.bat build`; exact-head CI is reported separately.

## Unreleased surgical follow navigation tuning (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added focused boundary coverage for node advancement, ground-goal depth fallback, parkour maluses, multi-block diagonals and ascending take-off.

### Düzeltilenler (Fixed)
- Increased `FollowModule.NODE_APPROACH_DISTANCE` to `1.10` and the shoreline approach to `0.55`; removed the decreasing-previous-distance rejection from normal and downhill node advancement, relaxed passed-node dot checks to `<= 0.25`, and set land `PASSED_NODE_DISTANCE = 2.0` while preserving underwater thresholds and route guards.
- Made `VanillaPathfinder.resolveGroundGoal` explicitly scan distances `0..3` before the `4..32` fallback, preserved grounded/missing-goal behavior, and raised `MAX_VISITED_NODES` to `2500`.
- Set flat parkour maluses to `1.5F` and ascending maluses to `2.0F` for cardinal and diagonal edges; rejected unit `(±1,±1)` diagonal generation while retaining only the approved multi-block leaps with existing `dy` handling.
- Allowed ascending `edgeJumpLip` take-off at distance `>= 0.05`, while retaining the flat `0.32` lip and current-block exception.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings remain unchanged. No new controller, state machine or wall-pinch helper was added; changed Java classes remain within the 250-line limit, `CompanionPlayer` remains at 142 lines, and `client/` isolation is unchanged.

### Doğrulama (Verification)
- Updated `FollowRouteStateTest`, `FollowParkourTest`, `FollowDiagonalParkourTest` and `VanillaPathfinderTest`, plus `ARCHITECTURE.md` and `TASKS.md`. Local build command: `gradlew.bat build`; exact-head PR #13 CI is reported separately. PR #13 remains draft/open/unmerged, and no GameTest, dedicated-server runtime or live-game validation is claimed.

## Unreleased parkour take-off/landing and stable surface swimming (MC 1.21.1) - 2026-12-27 (superseded by the surgical follow navigation tuning record above)

### Eklenenler (Added)
- Added focused boundary coverage for the revised parkour thresholds and the surface vertical-speed clamp.

### Düzeltilenler (Fixed)
- Lowered grounded take-off lips to `0.32 - 1.0E-9` and diagonal readiness to `0.25 - 1.0E-9`; flat sprint now starts at `dist >= 3`, rising jumps retain sprint, and airborne input within `0.55` blocks of the landing disables sprint and sets `zza=0.25F`.
- Kept `Pose.SWIMMING` jump requests suppressed after pose selection. Dry-target and locked surface swimming now use full moving `zza=1.0F`, no bobbing, and surface `vy` clamped to `[-0.02, 0.02]`; underwater rise and standing shore-exit behavior remain unchanged.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings remain unchanged. All Java classes remain ≤250 lines, `CompanionPlayer` remains ≤150, and `client/` isolation is unchanged.

### Doğrulama (Verification)
- Updated existing focused JUnit sources and ran changed-file brace/whitespace and client-isolation checks. Local build command: `gradlew.bat build`; exact-head PR #13 CI is reported separately. GameTest, dedicated-server runtime and live-game validation are not claimed.

## Unreleased gap-only diagonal parkour and two-tier horizon (MC 1.21.1) - 2026-12-27 (superseded by the parkour/surface tuning record above)

### Eklenenler (Added)
- Added clean-room gap-gated diagonal parkour edges, signed multi-block diagonal leaps with `4.5F`/`5.5F` maluses, shoulder/support/headroom and adjacent-hazard checks, and diagonal bottom-center/sprint/`0.28` forward-progress jump execution.
- Added `MacroHorizonPlanner` with a 4-block/256-node coarse surface scout, 18/128 near/far thresholds, approximately 16-block macro waypoints and 3.5-block/40-tick hysteresis.
- Added bounded local A* routing in `VanillaPathfinder` with 16-block horizontal/`±32` vertical windows, 1500 visited nodes, `bestSoFar` fallback and 3.5-block partial refresh; added `FollowCommandParser` with `followrange` maximum `128.0` and default `32.0`.

### Düzeltilenler (Fixed)
- Rolled back PR #12’s breadcrumb/horizon regressions to the PR #11 baseline before applying the clean architecture; removed `PlayerBreadcrumbTracker`, its test and last-known-target breadcrumb state.
- Prevented ordinary one-block diagonal step-ups from being duplicated as parkour edges while retaining cardinal, water, door and protected route behavior.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings remain unchanged. `CompanionPlayer`, `FollowRouteState`, `FollowSteering`, `client/` isolation and the `64.0` follow-distance limit are preserved; all Java classes remain ≤250 lines and `CompanionPlayer` ≤150.

### Doğrulama (Verification)
- Added focused diagonal, macro-planner and command-limit JUnit sources. Static parser, line-limit, isolation and whitespace checks passed. Local build command: `gradlew.bat build`; exact-head CI, GameTest, dedicated-server runtime, live-game validation and measured TPS-20.0 are not claimed without separate evidence.

## Unreleased diagonal parkour, bounded horizon and breadcrumbs (MC 1.21.1) - 2026-12-27 (superseded by the gap-only/two-tier record above)

### Eklenenler (Added)
- Added signed diagonal parkour edges for flat and ascending movement with `4.5F`/`5.5F` maluses, shoulder/support/headroom checks, adjacent hazard rejection and stateless diagonal edge-jump steering.
- Added `VanillaPathfinder`’s `HORIZON_RADIUS=16`, `MAX_VISITED_NODES=1500`, 15-block interim projection and `3.5`-block partial-route refresh.
- Added `PlayerBreadcrumbTracker` with a bounded 128-entry ring, supported/surface-water recording, companion pruning and bounded furthest-first breadcrumb fallback for elevated or unreachable targets.

### Düzeltilenler (Fixed)
- Distant follows no longer expand A* work with `followRange` values such as `64` or `40000`; partial segments refresh as the companion approaches their last node.
- Elevated players and direct-route failures can use recorded breadcrumbs instead of leaving the companion stuck below S-shaped bridges, turns or pillar routes.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, protected route-state/steering/ground-goal baselines and `client/` isolation remain unchanged. All Java classes remain ≤250 lines and `CompanionPlayer` ≤150.

### Doğrulama (Verification)
- Focused JUnit sources and batch line-limit, isolation, brace and whitespace checks are included. Local build command: `gradlew.bat build`; exact-head CI is required for draft PR #12 and will be reported separately. CI is compile/unit-test evidence only; GameTest, dedicated-server runtime, live-game validation and a measured TPS-20.0 guarantee are not claimed.

## Unreleased stateless cardinal edge-jump bridge (MC 1.21.1) - 2026-12-27 (superseded by the diagonal/horizon/breadcrumb record above)

### Eklenenler (Added)
- Added the stateless `FollowParkour` cardinal graph policy and `FollowTraversal.tickEdgeJump` server-side `W + Sprint + Edge Jump` bridge, with focused coverage in `FollowParkourTest`.
- Added grounded/non-floating cardinal `dist=2..4` edge checks, ascent/flat landing rules, exact maluses, and the `0.45`/`0.70` take-off-lip boundaries.

### Düzeltilenler (Fixed)
- Removed the old `navigation/parkour` source/test packages and their stateful controller, route locks, `aiParkourActive`, and reverse-throttle backsteps; restored the requested `origin/main` swimming/door/ladder/follow baseline.
- Kept route progression, steering and ground-goal resolution on their baseline paths while the bridge runs before node advancement and retains airborne inputs until landing.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, `client/` isolation and the existing API baseline are unchanged. `FollowRouteState`, `FollowSteering` and `VanillaPathfinder.resolveGroundGoal` are unchanged; all Java classes remain ≤250 lines and `CompanionPlayer` ≤150.

### Doğrulama (Verification)
- Focused JUnit sources plus batch line-limit, `CompanionPlayer`, isolation and whitespace checks are included. Local build command: `gradlew.bat build`; exact-head PR #11 CI is the compile/unit-test gate and its result is reported on PR #11. CI is compile/unit-test evidence only; GameTest, dedicated-server runtime and live-game validation are not claimed.

## Unreleased swimming jump and submerged-target corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `FollowShoreExitPolicy.isTargetOnDryLand(ServerLevel, ServerPlayer)` and effective target in-water/underwater helpers, including feet/below `FluidTags.WATER` detection for ceiling-contact targets.
- Added focused regression coverage for SWIMMING jump suppression, submerged-target classification and latch-independent shore-water routing.

### Düzeltilenler (Fixed)
- `FollowWaterInput.allowWaterJump` and all swimming pose writers now forbid `SWIMMING + Jump`; open/deep-water dry-target movement keeps `Pose.SWIMMING`, `setSwimming(true)`, `jumping=false` and moving `zza=1.0F` without bobbing.
- `FollowModule` keeps water routing while feet/below shore water exists, independently of the shore-exit latch. Standing shore exit remains shallow-water armed, with jumping and the `0.42` hop only on actual `horizontalCollision`.
- Water goals, A*, route refresh and water-exit/airborne decisions now use effective target water state, so an overhead block cannot make a submerged player dry and trigger surface/shore acceleration.
- Updated `ARCHITECTURE.md`, `TASKS.md` and this changelog; the earlier shore-contact/ceiling record is retained as superseded history.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, common/server separation and `client/` isolation are unchanged. All Java classes remain ≤250 lines and `CompanionPlayer` remains ≤150 lines. Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Focused JUnit sources and reference/line-limit checks are included. Exact-head CI is required after commit; GameTest, dedicated-server runtime and live-game validation are not claimed by this record.

## Unreleased shore-contact jumping and near-target ceiling corrections (MC 1.21.1) - 2026-12-27 (superseded by the current swimming/submerged-target record above)

### Eklenenler (Added)
- Added focused regression coverage for active shore-climb water routing, the ceiling-ascent distance gate, unknown follow distance and near-target ceiling velocity clamping.

### Düzeltilenler (Fixed)
- `FollowWaterInput.lockedShoreExitInput` now requests jumping only on `horizontalCollision`, instead of continuously hopping through one-block shallow water; standing, non-swimming, level pitch, `zza=1.0F` and the `0.42` contact hop are preserved.
- `FollowModule` treats feet/below shore water as water only while `aiShoreExitActive` is true, keeping `VanillaPathfinder` out of active shore climbs during the step hop.
- Near the bound target (`distance <= followDistance + 2.5`), `FollowWaterCentering` no longer adds the `0.28` ceiling slide or `0.24` corridor speed boosts. Blocked ceilings only clamp positive upward `vy` to `0.0`; horizontal velocity and far-target behavior remain unchanged. Unknown/non-finite follow distance retains ceiling ascent.
- Updated `ARCHITECTURE.md`, `TASKS.md` and this changelog; superseded the earlier shallow-shore record without changing client isolation or Java class limits.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, common/server separation and `client/` isolation are unchanged. All Java classes remain ≤250 lines and `CompanionPlayer` remains ≤150 lines. Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Focused JUnit sources and reference/line-limit checks are included. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed by this record.

## Unreleased shallow shore, dry-target rise and pitch/3D motion corrections (MC 1.21.1) - 2026-12-27 (superseded by the current shore-contact/ceiling record above)

### Eklenenler (Added)
- Added `FollowShoreExitPolicy.isShallowShoreWater` with feet/below water, clear-above and solid-collision checks; shallow in-water dry targets now arm the persistent shore latch immediately.
- Added dry-target deep-water surface swimming with `Pose.SWIMMING`, `setSwimming(true)` and a minimum underwater rise of `vy=0.08` when the requested `followDistance` is at least `2.0` blocks.
- Added focused regression coverage for shallow arming, level locked-shore pose, the `0.42` hop, pitch/distance gating and full-3D near-underwater speed limits.

### Düzeltilenler (Fixed)
- Locked shallow-shore input now writes `STANDING`, `setSwimming(false)`, `aiSwimming=false`, `aiStandingUnderwater=true`, `self.setXRot(0.0F)`, `zza=1.0F` and jumping; horizontal collision applies the `0.42` hop until dry grounded land clears the latch.
- Vertical sprint requires both `abs(pitch)>60.0F` and `distance>followDistance+2.5`; the normal horizontal-speed cone remains `-60..+60`. The old direction-`0.65` policy and obsolete tests/helpers are removed.
- Near underwater non-sprinting motion (`distance<=followDistance+1.5`) clamps the complete 3D velocity magnitude to the target player's current 3D movement magnitude clamped to `0.05..0.09`, preserving knockback, sprint and shore-latch guards.
- Removed superseded forward-ground shore arming helpers and their obsolete test class; updated `ARCHITECTURE.md`, `TASKS.md` and this changelog.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, `client/` isolation, common/server separation and Java class limits are unchanged (`CompanionPlayer` remains ≤150 lines). Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Focused JUnit sources and reference/line-limit checks are included. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed by this record.

## Unreleased shore and underwater movement corrections (MC 1.21.1) - 2026-12-27 (superseded by the current shallow-shore/pitch/3D record above)

### Eklenenler (Added)
- Added focused regression coverage for dry non-grounded target arming, raised shore-step detection, shallow-water feet/below probes, the shore-hop vertical floor, underwater target routing, and horizontal/vertical speed caps.

### Düzeltilenler (Fixed)
- Removed the `target.onGround()` arming requirement, included `ahead.above()` in forward ground detection, and added the `0.42` in-water horizontal-collision hop floor while preserving locked shore-exit inputs.
- Kept the shore-exit latch active through shallow-water `isInWater()` flicker: clearing now requires `targetNull`, `targetInWater`, or `(!inWater && grounded && !inShoreWater)`, with water checked at the companion's feet and the block below.
- Routed `target.isUnderWater()` through controlled underwater movement instead of `surfaceWalkInput`, and capped non-sprinting underwater upward velocity at `0.10` blocks/tick unless the shore latch is active.
- Reduced non-sprinting horizontal water speed to `0.09` blocks/tick and to `0.06` when `distance <= followDistance + 1.5`; the water controller now passes target distance to the final cap.
- Removed the temporary `SHORE` and `SPEED` diagnostics and their blackboard rate-limit state so the console remains clean.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, client/server separation and class-size limits are unchanged (`CompanionPlayer` remains ≤150 lines). Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Focused unit-test sources and parser/static checks are included. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed by this record.

## Historical dead-code audit and temporary trace diagnostics (MC 1.21.1) - 2026-12-27 (superseded)

### Eklenenler (Added)
- Added temporary `SHORE` and `SPEED` diagnostics through `CompanionDebugEvents.log("TRACE", ...)`, using the existing client F9 log listener path without common-to-client imports. Each companion has independent five-server-tick rate limits for the two channels, cleared by blackboard reset.
- Added focused blackboard test source for per-companion/channel rate limiting and reset behavior.

### Düzeltilenler (Fixed)
- Removed only proven unreferenced registry, model-cache and pose helpers, the confirmed-disabled `FollowLadderController`/`FollowLadderProgress` flow and obsolete tests, plus superseded water/traversal/module wrappers. Active route-owned ladder graph/search/descent behavior and movement thresholds are preserved.
- Kept movement, pose and velocity writes unchanged: `SHORE` is a read-only observation before the existing active-latch early return, and `SPEED` is emitted only on the normal post-`travelVanilla` underwater/following path; knockback behavior is unchanged.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, client/server separation and class-size limits are unchanged (`CompanionPlayer` remains ≤150 lines). Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Java parser/reference, line-limit and client-isolation static checks were run. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed by this record.

## Unreleased single-authority water movement corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `FollowShoreExitPolicy` for the boolean shore-exit latch and `FollowWaterMotion` for shared water throttle/final-speed policy, with focused JUnit regression coverage.

### Düzeltilenler (Fixed)
- Replaced the 20-tick shore-exit timer with `CompanionBlackboard.aiShoreExitActive`; arming no longer depends on route emptiness, and grounded dry exit, target water re-entry and reset/cancel clear the latch. Locked input now runs once before pose/route/A* work while the latch remains active; proximity, ascent and centering writers are gated, and reset/cancel clears the latch.
- Preserved strict `distance > followDistance + 2.5` sprinting. Water forward input is `0.55F` without sprint and `1.0F` only with sprint; final non-sprint horizontal velocity is capped to `0.15` blocks/tick without changing direction or vertical velocity.
- Set water `CENTER_PULL` to `0.15` and combined current-axis/next-node centering into one interpolation; the separate ascent pull remains `0.35`.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, client/server separation and class-size limits are unchanged. Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Focused unit-test sources and parser/static checks are included. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed by this record.

## Unreleased shoreline exit and underwater sprint corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added a dry/grounded-target shoreline fallback for empty or exhausted water routes within `4.5` horizontal blocks,
  using forward cardinal/diagonal ground probes instead of a single diagonal dominant direction. Added focused regression tests.

### Düzeltilenler (Fixed)
- The former countdown-based shoreline lock was superseded by `CompanionBlackboard.aiShoreExitActive`; arming no
  longer depends on route emptiness and target water re-entry clears the latch. The single locked-input path suppresses
  periodic route-progress and direct-line/periodic A* recalculation while active.
- Underwater deep-dive sprint now depends only on `distance > followDistance + 2.5`; `directTarget` no longer forces
  sprint at or below that threshold.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, client/server separation and class-size limits are unchanged.
  Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Focused unit-test sources and parser/static checks are included. Exact-head CI is the compile/unit-test gate;
  GameTest, dedicated-server runtime and live-game validation are not claimed by this record.

## Unreleased underwater corridor, downhill and shore-exit corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added underwater ascent look-ahead suppression and a centered water-column corridor with `0.15` tolerance,
  lifted-`0.2` blocked/tight detection, `0.24` horizontal centering/`vy=0` hold, and centered `0.16` ascent.
- Added focused ascent, downhill and boolean shore-exit latch regression test sources.

### Düzeltilenler (Fixed)
- Rising underwater routes no longer look ahead through the active climb column. Root ascent intent recognizes
  rising next nodes and `direction.y>0.05`; corridor activation is limited to rising underwater next nodes or
  ascending air surfacing, while the prior ceiling slide-out and blocked `-0.03` vertical clamp remain intact.
- Downhill travel unconditionally suppresses normal and recovery jumps, uses horizontal approach/passed-node
  progression, and aligns head yaw smoothly with forward body yaw instead of the player's eyes.
- Locked shore exit preserves `STANDING`, jumping and forward input; reset, surface, underwater, swimming-state
  and vanilla pose writers cannot overwrite it while the boolean latch is active. Board/reset/cancel paths clear it.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, client/server separation and class-size limits are unchanged.
  The strict `>3.0` safe-drop threshold and supported-ground/creative-flying surface-lock fixes are preserved.
  Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Focused unit-test sources and parser/static checks are included. Exact-head CI is the compile/unit-test gate;
  GameTest, dedicated-server runtime and live-game validation are not claimed by this record.

## Unreleased ceiling, step-down and surface-pose corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added focused regression coverage for upward intent without an ascent target, air-surfacing target retention,
  eight-neighbor water slide-out, safe-drop thresholds and grounded/flying surface-lock rules.

### Düzeltilenler (Fixed)
- Underwater ceiling handling now probes the lifted `0.2` entity AABB for every upward intent, releases blocked
  vertical velocity to `-0.03`, and slides `0.28` blocks/tick using target → direction → velocity → nearest clear
  water-neighbor fallback without discarding horizontal velocity. `FollowAscentPolicy` retains upward/air-surface targets.
- Safe 1–3 block step-downs no longer trigger the shoreline `0.35` approach guard; the hazard threshold is strictly
  `>3.0`. Safe downhill movement keeps forward input aligned to the active/next node's horizontal projection and can
  advance passed upper nodes instead of spinning backward.
- Surface swimming lock now requires a genuinely dry target on supported ground or creative-flying. Airborne jumps at
  the water surface retain normal pose hysteresis instead of repeatedly switching `SWIMMING` and `STANDING`.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, client/server separation and class-size limits are unchanged.
  Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Focused unit-test sources and parser/static checks are included. Exact-head CI, GameTest and live-game validation
  are not claimed by this record.

## Unreleased four navigation fixes (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added normalized horizontal `moveDirection` pre-contact look-ahead with velocity-only fallback, ahead-edge step probes,
  dry-target swimming lock, stable flying-target surface/ground goals, and focused regression test sources.

### Düzeltilenler (Fixed)
- Pre-contact and close rising steps now force jump without near-target, narrow-passage or low-ceiling suppression while
  retaining the existing sprint policy. The solid-step band is `selfY+0.55..selfY+1.05` with loaded headroom checks.
- A companion in water following a dry target remains locked to `Pose.SWIMMING`, `setSwimming(true)`, `aiSwimming=true`
  and `aiStandingUnderwater=false`; shore exit requires a real supported solid shore or leaving water. Creative-flying
  targets no longer cause air direct-line routing or per-tick direct recalculation.
- Surface follow disables sprint, and `FollowWaterCentering` applies velocity pull only to narrow voxels; open water no
  longer receives an extra `centeredVelocity` pull.
- Upward underwater ceiling handling uses a `0.2` full-AABB lift, clamps blocked `vy<=0`, slides `0.28` blocks/tick toward
  the next open node's horizontal center, and restores upward speed after clearance. Upward graph swim-box/AABB clearance
  remains enforced.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, client/server separation and class-size limits are unchanged.
  Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Focused unit-test sources were added and Java parser/static checks passed. Exact-head CI, GameTest and live-game
  validation are not claimed by this record.

## v0.3.0 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added focused regression coverage for water-state pose gating, pre-contact step-up, ceiling slide-out and
  upward water-node clearance.

### Düzeltilenler (Fixed)
- Underwater swim/walk mirroring now depends only on companion and player water states, preventing land or
  creative-flying players from driving the companion's upright pose while preserving surface water following.
- Land step-up jumps use a `0.85` velocity-direction look-ahead, `<=1.05` step height and clear headroom before
  hitbox contact; the step-up path preserves sprint state without clearing it.
- Upward underwater travel now slides laterally toward the next open node when its bounding box meets a ceiling,
  and reduces upward thrust when horizontal clearance is blocked.
- Upward water graph edges now require full swim-box/entity-AABB horizontal clearance rather than only a clear
  destination center block.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, client/server separation and class-size limits are unchanged.
  Local build command: `gradlew.bat build`. Local build, CI, GameTest and live-game validation are not claimed.

## Unreleased step, pre-jump, proximity-height and ascent-centering corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added bounded rising-node pre-jump lookahead at `1.35` blocks with the existing clearance guard ladder, and
  current-water-voxel horizontal centering for upward swimming, including air surfacing.
- Added focused tests for pre-jump node/range/height boundaries, proximity hold height hysteresis, and ascent
  centering pull, axis, vertical preservation and `direction.y>0.1` threshold.

### Düzeltilenler (Fixed)
- `FollowModule` can pre-jump toward a rising `nodeIndex+1` without bypassing narrow, ceiling, loaded/front/openable,
  edge or downhill guards. The existing two-node rising-ahead behavior remains intact.
- `FollowProximityController.MAX_HEIGHT_DIFFERENCE` is now `0.35`; both hold entry and exit reject targets beyond
  `abs(dy)<=0.35`, while water's 3D hold hysteresis is unchanged.
- `FollowAscentPolicy` applies a `0.35` horizontal pull toward the current water voxel's `x+0.5/z+0.5` axis during
  upward travel without changing vertical rising speed or knockback/water guards.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, `client/` isolation and the ≤250-line/≤150-line class limits are
  unchanged. `WaterVoxelGraph` is unchanged. Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Focused unit tests and static line/client checks are included. Exact-head PR #9 `build` remains the final
  compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed.

## Unreleased rising-node, oxygen-lock and underwater-ceiling corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `FollowWaterCentering.swimmerCenter(pos, ceilingBlocked)` and shared ceiling-aware targets for underwater
  progression, centering and three-node look-ahead. Solid ceilings use `pos.getY()+0.20`; open nodes retain their
  normal center and land nodes retain `getBottomCenter()`.
- Added focused rising-node, collision-recovery, oxygen-lock, magma-boundary and solid-ceiling unit coverage.

### Düzeltilenler (Fixed)
- `FollowAirController.AIR_SURFACE_TRIGGER` is now `45`; an active `board.airSurfacing` lock is held while
  `air < maxAir` and released only when `air >= maxAir`. Water Breathing helper policies remain available, the shared
  magma low-air trigger follows `45`, and magma recovery remains `240`.
- Land and recovery-time node advancement no longer skips a rising node while `self.getY() < next.getY()-0.15`.
  Rising/active and next-two-node height-change routes suppress sprint. `collisionJump` recovery now moves forward
  with jump instead of backward recovery.
- `FollowWaterRoute` and `WaterRouteSteering` use the same ceiling-aware swimmer target as `FollowWaterCentering`.
  The existing water pathfinding behavior and `WaterVoxelGraph` engine are otherwise unchanged.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, `client/` isolation and the ≤250-line/≤150-line class limits are
  unchanged. Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Exact-head PR #9 `build` is the final compile/unit-test gate. GameTest, dedicated-server runtime and live-game
  validation are not claimed.

## Unreleased bounded water, tunnel and oxygen corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added focused coverage for the clamped `eyeY-6..eyeY+18` surface scan band, `1200`-node water A* budget,
  companion swimming-state proxy selection, supported dry-tunnel `WALKABLE` edges, narrow-passage look-ahead
  suppression/centering and full-oxygen recovery.

### Düzeltilenler (Fixed)
- `WaterSurfaceFinder.scan` no longer scans the whole build-height range and its cache refreshes when `eyeY` changes.
- Land pathfinding can use the swimming proxy for in-water, swimming, `Pose.SWIMMING` or `aiTunnelSwimming` states;
  dry one-block tunnels retain supported horizontal `WALKABLE` transitions without changing the water-only engine.
- Narrow/tunnel routes disable three-node look-ahead and center on the next node; swimming narrow passages also
  apply the current-block horizontal axis and next-node full-center pulls.
- Normal air-surfacing recovery now uses the entity's full `maxAir` supply (`AIR_RESUME=300`) instead of the old fixed
  `240` threshold. Water Breathing interruption behavior and the separate magma recovery threshold are preserved.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings, `client/` isolation and the ≤250-line/≤150-line class limits are
  unchanged. Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Exact-head PR #9 `build` is the final compile/unit-test gate. GameTest, dedicated-server runtime and live-game
  validation are not claimed.

## Unreleased narrow-water and debug corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `FollowWaterCentering` for a soft `0.25` full-3D center pull in narrow underwater passages and while
  approaching an active underwater node. Added focused threshold, centered-hold, center-pull, diagonal-side and
  remaining-route unit tests.

### Düzeltilenler (Fixed)
- Underwater node approach/passed thresholds are now `0.35`/`0.85`; blocked next-line transitions cannot cut a
  corner before the current center is within `0.28`, while land thresholds remain unchanged.
- `FollowWaterGraph` rejects diagonal water edges unless both orthogonal side voxels are water and collision-clear.
  The existing `WaterVoxelGraph` water-only engine is preserved.
- Normal and escape water routes publish their remaining node slice every tick through loader-neutral debug events;
  `DebugWorldRenderer` draws route segments at the same `getCenter()` height as its waypoint boxes.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings and `client/` isolation are unchanged. Main classes remain ≤250
  lines and `CompanionPlayer` remains ≤150 lines. Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Final exact-head PR #9 `build` is the compile/unit-test gate. GameTest, dedicated-server runtime and live-game
  validation are not claimed.

## Unreleased water-only 3D A* routing (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `WaterVoxelGraph` and `WaterAStarPathfinder` for ground-free 3D water routing with six axis directions,
  collision-safe horizontal diagonals, 0.6 swimming clearance, `DRAG_DOWN` exclusion and `1.5F` wall-adjacent cost.
- Added `WaterSurfaceFinder` and `WaterRouteSteering` for strict open-surface recovery and three-node pure-pursuit
  steering. Escape candidates are A*-probed; stalled targets are excluded after 15 ticks and blocked searches hand
  control back to player following.
- Added focused graph, hitbox, diagonal, wall-cost, A*, cave/surface, column-ascent and look-ahead unit tests.

### Düzeltilenler (Fixed)
- `FollowWaterRoute` now uses the water-only engine instead of `VanillaPathfinder(true)`; direct open-water lines
  retain the 3D eye/body target while caves and narrow tunnels use node-centered A* steering.
- Open sky alone and water in either of the two surface-air blocks no longer qualify as an open surface. Direct
  ascent requires a continuous clear water column, and failed escape searches release air-recovery locks instead of
  retaining a blocked target.
- Land pathfinding, land rules, the `FollowAscentPolicy` `0.16` rise cap and `client/` isolation are unchanged.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings remain unchanged. Production classes remain ≤250 lines and
  `CompanionPlayer` remains ≤150 lines. Local build command: `gradlew.bat build`.

### Doğrulama (Verification)
- Exact-head PR #9 `build` is the compile/unit-test gate. GameTest, dedicated-server runtime and live-game validation
  are not claimed.

## Unreleased underwater pathfinding corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added horizontal one-block water graph edges and destination-only clearance for vertical water edges;
  supported shore exits retain their two-block clearance and existing hazard filters remain intact.
- Added a swim-only Zombie pathfinding proxy with 0.6-block swimming dimensions, real underwater target
  goal resolution, target-independent 15-tick stalled-route refresh, and centered/full-3D underwater A*
  node progression. Focused unit tests cover graph, evaluator, proxy, goal, progress, route and controller policies.
- Added zero `WATER`/`WATER_BORDER` malus for swim proxies, an explicit 0.6 × 0.6 proxy AABB, and indirect
  open-exit routing through a dedicated water A* route for blocked cave escapes.
- Added `FollowAscentPolicy` for upward ascent/deep-dive/vertical-sprint input and travel limiting, with focused
  policy, input and blackboard-reset tests.

### Düzeltilenler (Fixed)
- Underwater targets now keep their actual block position instead of being redirected to `topWater`; only
  surface swimmers use the top-water goal, while a separate surface query preserves deep-dive depth detection.
- Deep dives follow a valid original A* direction through `next.getCenter()` instead of bypassing the route
  for `targetPos`. Direct target movement remains limited to `next == null` or `directTarget` fallback.
- Land pathfinding, land/shore node progression, damage/knockback, magma protection and downward vertical-sprint
  behavior are unchanged.
- Stalled air escapes now reset and exclude the previous open-surface target only while selecting another 3D
  route; if no alternative exists, the previous goal is retained for retry. Suppression state and its early
  giving-up return are removed, and player-follow fallback preserves air-recovery locks. Underwater movement faces
  the active A* node center with the `1.15` approach and `<2.2` tangent-passed thresholds.
- Prevented blocked cave air escapes from locking on nodes without a clear line by trying the nearest genuine
  open exit with an A* water route. Upward ascent/deep-dive/vertical-sprint paths no longer combine `-90°`, W and
  Jump; rising velocity is capped at `0.16` block/tick before and after `travel()`.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings and `client/` isolation are unchanged. Main classes remain
  ≤250 lines and `CompanionPlayer` remains ≤150 lines. `gradlew.bat build` remains the local build command.

### Doğrulama (Verification)
- Exact-head PR #9 `build` is the compile/unit-test gate for this correction. Focused helper tests cover escape
  target retention, node steering and ascent boundaries; GameTest, dedicated-server runtime and live-game validation
  are not claimed.

## v0.3.0 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Release scope was derived from the actual PR #9 diff from merge-base `ef8b25f`, including the final
  version and documentation changes, not only the closed-cave fix. The complete innovation groups in that diff are:
  - **Ladder and vertical routing:** unified climbable-entry, upward/downward and top-platform graph edges;
    route-owned climbing and controlled descent, 3D vertical progress, ladder air-control handoff, top exits,
    safe-ground selection and ladder/trapdoor continuation.
  - **Doors and trapdoors:** TOP/BOTTOM wooden trapdoor handling, bottom hitbox clearance, own-column scanning,
    rear-barrier checks, active-route interaction and bounded door closing.
  - **Swimming and air:** persistent AI swimming/pose state, water-only vertical graph edges, low-air emergency
    surfacing (`<=90`) with recovery at `>=240`, and depth/duration-based Water Breathing interruption with
    independent surfacing locks.
  - **Water movement and breathing:** deep diving, surface walk/swim and proximity holding, supported shore exits,
    narrow-tunnel pose retention, vertical sprint inputs, fluid-height bobbing (`0.22`), surface hysteresis
    (`3.8`/`5.5`) with a `20`-tick lock, and strict low-ceiling surface detection.
  - **Magma safety:** underwater magma following and safe fallback, Shift/`CROUCHING` protection on approach and
    destination, water/proximity magma fallback, downward-bubble routing and water-scoped crouch retention.
  - **Route and pathfinding:** partial-route refresh near its last node, airborne ground-goal resolution, safer
    route progression/recovery, follow-range maximum `64.0`, and pathfinding range capped at `40.0`.
  - **Air-surface presentation:** soft target head tracking and stable surface/sprint/pose input guards.
- Added collision-free, reachable-only 3D cave breathing exits. `FollowAirEscape` now requires
  `FollowSteering.clearLine(self, pos.getCenter())` and returns `null` when no real open exit is reachable;
  closed-water fallback selection was removed.
- Added player-follow handoff and suppression state for sealed caves, plus focused tests for reachability,
  null selection, flag release, suppression and resume behavior.

### Düzeltilenler (Fixed)
- Hardened environmental knockback and navigation fallback policies: attacker-null/`DROWN`/`HOT_FLOOR` sources skip
  custom knockback recording; cave exits require open surface/sky and clear-line reachability; magma underfoot
  scanning includes feet and preserves swimming pose; direct water targets handle empty/unreachable/stalled/finished
  routes; vertical sprint uses `abs(dy)>0.65` with 90-degree pitch only for fully vertical directions.
- Added focused policy tests for these boundaries and updated `ARCHITECTURE.md`/`TASKS.md`. Final exact-head PR #9
  `build` is compile/unit-test evidence only; local command is `gradlew.bat build`. No GameTest, dedicated-server
  runtime or live-game validation is claimed.
- Sealed underwater caves no longer force the companion into a ceiling/wall fallback. When ascent is impossible
  and no reachable breathing point exists, `FollowAirController` clears both surfacing flags and returns control
  to normal player following; valid ascent/escape, leaving water, or air recovery resumes normal breathing.
- This release also includes the water-navigation corrections: strict low-ceiling surface detection and swimming
  pose retention, fluid-height `0.22` bobbing, `1.35` deep dive, `3.8`/`5.5` surface hysteresis with a `20`-tick
  lock, and magma Shift/`CROUCHING` protection including proximity returns.

### Sürüm Uyumluluğu (Porting/API)
- Version bump: `aicompanion-0.2.0.jar` → `aicompanion-0.3.0.jar` (`mod_version=0.3.0`) for MC 1.21.1/Java 21
  with official Mojang mappings. `client/` isolation and class limits are preserved (`FollowAirController=246`,
  `FollowAirEscape=133`, `CompanionBlackboard=116`, `CompanionPlayer=147`; all classes ≤250 lines).
- Focused unit tests and exact-head PR #9 `build` are compile/unit-test evidence only; no GameTest,
  dedicated-server runtime or live-game validation is claimed.

## Prior live-test water-navigation corrections (MC 1.21.1) - 2026-12-27 (superseded by v0.3.0)

### Eklenenler (Added)
- Added `FollowAirEscape` for 3D cave escape candidate selection and `FollowMagmaProtection` for shared magma
  approach/underfoot protection. Added focused tests for every new threshold, low-ceiling rejection, escape input,
  surface hysteresis/lock, magma approach/underfoot protection and crouch-pose retention.

### Düzeltilenler (Fixed)
- Air surfacing now requires an open surface at the feet or below; low-ceiling air pockets remain `SWIMMING`.
  Escape searches `dy=-4..+2`, `x/z=±12`, prefers open-sky/open-surface/two-open-air water and otherwise nearest
  clear/clearAbove water, while writing `SWIMMING`, Sprint/Ctrl, `zza=1.0F` and target-Y-based vertical speed.
- Surface bobbing uses fluid height `0.22`; deep dive uses `1.35`; surface pose uses `3.8`/`5.5` hysteresis and a
  `20`-tick lock. These values supersede the earlier `0.35`, `0.8`, `4.2`/`4.8` and `10`-tick descriptions below.
- Magma approach and destination retain Shift and `Pose.CROUCHING`; `FollowMagmaController.move` no longer releases
  Shift. `FollowWaterController.tick` and the proximity return path also protect magma underfoot or approach within
  `0.4` blocks above it even when the magma controller is inactive, and the swimming-pose guard preserves crouching
  in water.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings and `client/` isolation are unchanged. All classes remain within
  250 lines and `CompanionPlayer` within 150 (`FollowModule=249`, `FollowWaterController=248`,
  `FollowAirController=217`, `FollowAirEscape=137`, `FollowWaterInput=235`, `FollowMagmaController=202`,
  `FollowMagmaEscape=138`, `FollowMagmaProtection=64`, `CompanionSwimmingPose=108`, `CompanionPlayer=147`).

### Doğrulama (Verification)
- Focused unit tests and all three documentation updates are included. Code head `c9b1b14` passed CI run
  `52549486225` / job `162587772271`; the final documentation head is checked by PR #9 exact-head `build`.
  No GameTest, dedicated-server runtime or live-game validation is claimed.

## Unreleased navigation input and hazard corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added explicit air-ascent and surface input records, strict vertical dive inputs for both directions, downward-bubble
  graph filtering, and a magma escape helper that seeks safe horizontal water while protecting Shift.
- Added focused tests for far/near surface W+jump versus bobbing, both `dy` thresholds and inputs, bubble graph edges,
  magma Shift protection, open-water surface-exit removal and solid-ground shore conditions.

### Düzeltilenler (Fixed)
- Air ascent now writes `SWIMMING`, negative pitch, Sprint+W+Jump. Air-surface bobbing uses only fluid height (`<0.35`
  false, `>=0.35` true); far horizontal targets use W+jump without sprint, near targets use `zza=0` and bobbing.
- Deep-dive input switches at strict `abs(direction.y)>0.25`: downward uses positive pitch, Sprint+W, no jump/Shift;
  upward uses upward look, Sprint+W+Jump. Air `>=240` resumes normal follow/dive.
- Downward bubble columns suppress upward graph edges. Magma/target departure holds Shift on magma or in a downward
  bubble, seeks `magmaPos.above().relative(N/S/E/W)` for the nearest safe water, and releases only after safe water;
  magma escape retains `STANDING`. Open-water vertical air exits are removed and shore exits require supported,
  non-climbable land. The `>4.8` sprint-swim and `<=4.2` standing+bobbing hysteresis is preserved. These corrections
  supersede conflicting earlier bobbing, open-air graph-exit and immediate magma-release entries below.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings and `client/` isolation are unchanged. All classes remain within 250
  lines and `CompanionPlayer` within 150 (`FollowModule=249`, `FollowWaterController=248`, `FollowAirController=239`,
  `FollowWaterInput=235`, `FollowMagmaController=200`, `FollowMagmaEscape=138`, `CompanionPlayer=147`).
  `gradlew.bat build` remains the required local build command.

### Doğrulama (Verification)
- Focused unit tests and all three documentation updates are included. Final PR #9 exact-head `build` is the
  compile/unit-test gate; no GameTest, dedicated-server runtime or live-game validation is claimed.

## Unreleased five water-surface corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added stable top-water goals, clear-line direct surface steering, same-Y/`Y+1` shore graph edges, and
  `FollowWaterRouteProgress` for stalled land-target water routes.
- Added focused tests for the `0.35` bobbing threshold, `0.8` dive depth, `4.2`/`4.8` pose hysteresis,
  `10`-tick pose lock, `6.0` direct-steering limit, graph clearances, `15`-tick/`0.2`-block route refresh and
  immediate land clearing.

### Düzeltilenler (Fixed)
- Surface jumping is disabled below fluid height `0.35` unless the eye-near-water condition applies, allowing natural
  bobbing during standing breathing, waiting and surface walking.
- Deep dive now requires the target to be genuinely at least `0.8` blocks below the real fluid surface. Surface
  sprint-swim is limited to `SWIMMING` beyond horizontal `4.8`; swim-to-standing uses `<=4.2`, standing-to-swim uses
  `>4.8`, and a per-companion `10`-tick pose lock prevents rapid pose flapping.
- A land target with less than `0.2` blocks of progress for `15` ticks resets and recomputes the water route; leaving
  water clears that route immediately.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, official Mojang mappings and `client/` isolation are unchanged. `CompanionPlayer` remains at
  `147` lines; `FollowModule=249`, `FollowWaterController=243`, `FollowWaterInput=175`, `FollowWaterRoute=65` and
  `FollowWaterRouteProgress=35` lines. `gradlew.bat build` remains the required local build command.

### Doğrulama (Verification)
- Item 1–4 exact-head builds passed: `97bf18e`/`52474654387`, `001b12f`/`52475027864`, `ffaca8c`/`52475593062`
  and `90064f4`/`52475873179`. Final PR #9 exact-head `build` is the compile/unit-test gate for this documentation
  head; no GameTest, dedicated-server runtime or live-game validation is claimed. GameTest setup remains subject to
  separate user approval.

## Unreleased live-game stability corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added focused unit coverage for climbable pose overrides, ladder-top support/centered exits, bounding-box corner
  support columns, the `3.5` surface threshold, surface/upper-layer following, underwater `3.0` pose synchronization,
  water/surface sprint gating, magma seating velocity, and soft target tracking.
- Added the shared surface-input and sprint policy helpers while preserving the existing water, air, tunnel, ladder,
  and door behavior outside these requested corrections.

### Düzeltilenler (Fixed)
- Climbable blocks now clear tunnel/swimming flags and force `STANDING`; ladder-top exits use exact node-center x/z
  alignment, and airborne ground goals inspect bounding-box corner support columns.
- Surface walking uses `STANDING + jumping` at horizontal distance `<=3.5` and swimming above `3.5`. Air-surface
  following softly faces the target every tick, follows a non-underwater surface/upper-layer target beyond
  `followDistance` with `zza=1.0F` and `sprint=false`, and resumes diving after the target dives and `airSupply>=240`.
- Underwater walking targets synchronize to `STANDING` only at 3D distance `<=3.0`; farther targets remain `SWIMMING`.
  Water/surface ticks clear sprint whenever the companion is not `SWIMMING`.
- Magma seating no longer zeroes velocity: horizontal velocity is damped by `0.2`, vertical velocity uses
  `Math.min(vy, -0.08)`, and `STANDING + Shift` plus soft target tracking are retained.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. Client isolation and class limits are preserved;
  current limits are `FollowModule=248`, `FollowWaterController=249`, `FollowAirController=243`, and `CompanionPlayer=147`.
  `gradlew.bat build` remains the required local build command.

### Doğrulama (Verification)
- Focused unit tests are included. Code head `48326f9` passed CI run `52472166738` / job `162326202101`; the final
  documentation head is checked by PR #9's exact-head `build` workflow. CI is compile/unit-test evidence only; no local
  GameTest, dedicated-server runtime or live-game validation is claimed. GameTest setup remains subject to separate
  user approval.

## Unreleased magma following and regression coverage (MC 1.21.1) - 2026-12-29

### Eklenenler (Added)
- Added water-only `FollowMagmaController` integration after the air delegate. It handles an underwater target above
  `Blocks.MAGMA_BLOCK` or air `<=150` without Water Breathing, searches the nearest magma within `12` blocks, preserves
  adjacent-empty/same-block fallback with player-block exclusion, and requests `Pose.STANDING` plus Shift on
  `magmaPos.above()`. Target departure with air `>=240` releases Shift and resumes normal following.
- Added focused magma trigger, radius, fallback, player-exclusion and pose tests, plus direct regression coverage for
  Water Breathing lock clearing, nearest clear-head tunnel escape and the horizontal `5.0` surface policy.

### Düzeltilenler (Fixed)
- Preserved the existing `3.0` follow default, underwater pose synchronization, surface breathing `0.0F`/jump/`STANDING`,
  swimming-tunnel `WALKABLE` and `1.5`-block entry, open wooden trapdoor/ladder continuation, and `1.2..2.8` door reach
  policies while adding the regression coverage.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. Client isolation and class limits are preserved;
  `FollowModule` is 246 lines, `FollowAirController` is 236 lines and `CompanionPlayer` is 147 lines.
  `gradlew.bat build` remains the required local build command.

### Doğrulama (Verification)
- Focused unit tests are included. PR #9's exact-head `build` workflow provides compile/unit-test evidence; no local
  GameTest, dedicated-server runtime or live-game validation is claimed. GameTest setup remains subject to separate
  user approval.

## Unreleased deep diving, shore/ladder and range corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added deep diving for underwater targets and lower active water nodes with swimming pose, no jumping and
  `vy = clamp(dy * 0.12, -0.22, 0.22)`. Low air (`<=90`) and the Water Breathing duration/depth policy can suspend
  following. Distant non-underwater targets swim without jumping, with a conditional `vy = 0.06` nudge at eye depth
  `>=0.4`; near targets reset swimming/standing pose and retain normal walk/jump input.
- Added extracted water proximity holding with 3D distance, horizontal damping, no underwater vertical drift, and
  surface swimming reset/jump behavior. Deep-dive sprinting uses the `followDistance + 2.5` threshold; non-underwater
  surface walk/swim uses the horizontal `5.0`-block threshold. The default `followDistance` is now `3.0`.
- Added underwater target pose synchronization and open-surface breathing with pitch `0.0F`, jumping and
  `Pose.STANDING`, instead of the upward `-90` pose or zero-velocity lock.
- Added explicit shore-exit input for non-water/rising active nodes and `waterExit`: standing when clear (or retained
  swimming in a blocked one-block tunnel), `jumping = true`, and `zza = 1.0F`.
- Added narrow-tunnel swimming pose preservation after water ends and swimming-tunnel `WALKABLE` path evaluation.
- Fixed Water Breathing surfacing locks by releasing sufficient-effect interruptions immediately and added horizontal
  escape for blocked eye-above tunnels. Dry one-block route tunnels now retain swimming pose through `FollowTunnelController`.
- Added Water Breathing interruption when remaining duration is at most `(int) Math.ceil(depth) * 8 + 60`, measured to
  the nearest open surface. The reason is tracked separately so the existing `90`/`240` air hysteresis does not cancel
  an active Water Breathing interruption.
- Extended shared wooden trapdoor handling to `Half.TOP` and `Half.BOTTOM` except iron, with `2.5`-block range,
  barrier clearance, the established bottom hitbox exception, and top lower-bound/hitbox checks.
- Open wooden trapdoors now evaluate as walkable and can continue a ladder column when directly supported by a
  climbable block. Door closing is limited to `1.2..2.8` blocks, with tracked blocks forgotten beyond that range.
- Added supported shore exits to the water graph: horizontal `from.relative(dir).above()` destinations must be
  non-water, have solid non-climbable support below and two clear body positions.
- Added clearance-checked ladder-top entrance edges with the shared `0.5F` minimum malus and changed ordinary fall
  malus to `16.0F`. Added own-column scanning for closed non-iron wooden trapdoors at feet, `above()` and `above(2)`
  within `2.5` blocks without head collision.
- Raised `/companion followrange` and targeted follow-range maximum to `64.0`, retaining the `32.0` default. Capped
  pathfinding region/path distances with `effectiveRange = min(followRange, 40.0F)`.

### Düzeltilenler (Fixed)
- Prevented deep-dive and distant surface-follow ticks from requesting jumping or overriding the existing vertical
  velocity outside the conditional surface nudge. Preserved the `2.0`-block partial-route refresh and existing air
  hysteresis.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. Client isolation and Java class limits are preserved;
  `FollowDoorController` remains at or below 250 lines through the separate `FollowTrapdoorScanner` helper.
  `gradlew.bat build` remains the required local build command.

### Doğrulama (Verification)
- Focused water-hold, sprint-threshold, shore-input, narrow-tunnel, Water Breathing, TOP/BOTTOM trapdoor, shore-graph,
  ladder/fall/top-entrance, command and pathfinder tests are included. Earlier code head
  `04406ac49a59f921b2e3f64a3d11721af58fb065` passed CI run `52441163451` / job `162224301337`.
  The final documentation head is checked by PR #9's exact-head `build` workflow. CI is compile/unit-test evidence only;
  GameTest, dedicated-server runtime and in-game validation remain separate.

## Unreleased partial-route refresh and validation (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- `VanillaPathfinder` now refreshes immediately for a non-empty partial route when the companion is within `2.0` blocks
  of its last node, without waiting for `REFRESH_INTERVAL_TICKS`. Reachable and empty routes retain the previous policy.
- Completed the focused ladder/fall, bottom-trapdoor, underwater vertical-node, air-threshold and partial-route test
  coverage, with architecture, task and changelog records.

### Düzeltilenler (Fixed)
- Partial routes near their final node no longer remain stale until the next periodic refresh; ordinary target movement,
  goal changes and the 15-tick refresh behavior are preserved.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. No client code or runtime-only validation claim was added.

### Doğrulama (Verification)
- U4 code head `87bebffcbc963949dbdc00c5c99edcb2cf42f032` passed CI run `52429727761` / job `162185890675`.
  The final documentation head is checked by PR #9's exact-head `build` workflow. CI is compile/unit-test evidence only;
  GameTest, dedicated-server runtime and in-game validation remain separate.

## Unreleased swimming and air navigation (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added real AI swimming with `setSwimming` and `Pose.SWIMMING`, including reset on stopped movement, cancellation and
  water exit. Added water-only same-column `y±1` path graph edges with water-fluid and destination/head clearance checks.
- Added low-air emergency surfacing at `getAirSupply() <= 90`: target following is suspended, upward movement is direct,
  and breathing continues until air supply recovers to `>= 240`.

### Düzeltilenler (Fixed)
- Preserved AI-requested swimming across vanilla entity-tick swimming updates without overriding passenger/flying rules.
- Added focused tests for underwater vertical neighbors, vertical route direction, open-surface clearance and both air
  thresholds; fixed a duplicate-position error in the new graph test setup.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. Client isolation and the `FollowModule` 250-line and
  `CompanionPlayer` 150-line limits are preserved. `gradlew.bat build` remains the required local build command.

### Doğrulama (Verification)
- Code head `0bc39e13f2634b4dcbf55df43ab5f2ed6814b3dd` passed PR #9 CI run `52429464343` / job `162185070389`.
  CI is compile/unit-test evidence only; GameTest, dedicated-server runtime and in-game validation remain separate.

## Unreleased unified ladder graph (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `FollowLadderGraph` to the main `FollowPathEvaluator` neighbor flow: climbable entry, upward/downward ladder
  edges and clearance-checked top-platform horizontal edges use a `0.5F` malus. Ordinary non-ladder drops of at least
  two blocks receive an idempotent `6.0F` malus. Added focused graph, fall-cost and vertical route-progress tests.

### Düzeltilenler (Fixed)
- Closed wooden `Half.BOTTOM` trapdoors can now be operated through `canRouteInteract` despite hitbox intersection,
  within `2.5` blocks of their center and with valid barrier clearance. Climbable blocks, including ladders above a
  trapdoor, count as passable clearance; ordinary door/gate range and hitbox safeguards are unchanged.
- Replaced the separate `FollowLadderController` pathfinder flow in `FollowModule` with direct route-owned climbing and
  controlled descent at `DESCENT_SPEED = -0.15`. Vertical route nodes now use full 3D approach distance and ladder
  movement can cancel air-lock ownership without creating a competing route.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. Vanilla walking neighbors and client isolation are
  preserved; `FollowModule` remains within the 250-line class limit.

### Doğrulama (Verification)
- Focused unit tests and the PR #9 `build` workflow provide compile/unit-test evidence. GameTest, dedicated-server
  runtime and in-game validation remain separate.

## Unreleased airborne, ladder and route safety corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `VanillaPathfinder.resolveGroundGoal(ServerLevel, ServerPlayer)` for airborne, non-water targets: scan at
  most 32 blocks downward for the first collidable support and route to its top. Routing and ladder high-target
  checks use the resolved goal.
- Added focused unit coverage for ground projection, ladder timeout/reset/descent and safe-ground selection,
  passed-node advancement, all three hand-openable block types, closed-block fallback, rear barrier clearance,
  thin-route drop/malus boundaries, and the 3.0-block jump prohibition.

### Düzeltilenler (Fixed)
- Ladder approach, climb and exit now cancel after 30 ticks without progress, or when no platform can be found,
  then return control to normal `VanillaPathfinder` routing. Closed wooden trapdoors above the ladder are opened
  before platform exit. Approach/climb debug frames are published again, failed ladders are ignored for 60 ticks,
  and a nearby second climbable base can be selected to prevent consecutive-ladder locking. Valid platforms retain
  priority, while distinct attached ladders can be entered directly without reattaching to the previous column.
- Passed-node advancement requires a following node, a negative `toCurrent · toNext` dot product and full distance
  `<1.8`. Sprint is suppressed when either of the next two nodes differs in height by more than `0.1`.
- Stair/drop recovery steers to the next node center with jumping enabled; after 10 stationary recovery ticks it
  advances an available node or clears the route.
- Normal one-block front obstacles no longer suppress jumping as false narrow passages. Near-player movement now
  disables flat pre-jump/sprint, while clearance-checked steps and rising nodes can still jump; farther grounded
  routes use automatic sprint-jump. Rising-node look-ahead checks both following nodes (`nodeIndex+1..nodeIndex+2`).
  Rising steps under a two-block ceiling now check the target step's `above()` and `above(2)` clearance instead of
  suppressing the jump because of the origin ceiling. Rising look-ahead also validates the current segment and the
  candidate target before requesting a jump.
- Ladder ascent/exit now opens closed wooden trapdoors at `ladderPos.above()`, `above(2)` and `above(3)` before head
  contact; platform exit opens the front trapdoor and writes forward/jump inputs. Unreachable lower targets use the
  nearest climbable within `followRange`, approach its center and descend under control. If no platform or second
  ladder exists, the failed ladder is blacklisted for 60 ticks and the same column is descended to safe ground.
- Door, fence-gate and trapdoor interactions now verify the rear passage before opening or closing: rear feet/head
  positions for doors/gates and `above()` for trapdoors. Barrier-backed passages are not interacted with.
- Thin routes with side ground drops/gaps greater than `1.5` blocks remain traversable but receive an idempotent
  `3.0F` transition-cost malus, preferring wider safe routes without blocking the only passage.
- Closed hand-openable wooden doors, trapdoors and fence gates use vanilla interaction only on the current/next-two
  route passage window. They open at 1.0–2.2 blocks before entry with a main-hand swing and horizontal-faced
  `BlockHitResult`; only iron doors/trapdoors are excluded. Door-aware routing prefers the shortest passable route,
  with an open-only empty-route fallback and collision-free space above trapdoors. Iron doors/trapdoors and
  obstructed trapdoors remain blocked even when open. Interactions are scoped to the active route segment;
  controller-opened blocks must be entered before they can close, and closing waits for the inflated hitbox to be
  fully clear and the center to be at least 1.2 blocks away. The 3.0-block passage guard suppresses jump/sprint and
  centers movement on the relevant block or route entry.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. Existing shoreline/water/NaN handling, narrow
  passage behavior, recovery, ladder behavior and A1 debug behavior are preserved.

### Doğrulama (Verification)
- Exact-head validation is provided by PR #8's `build` workflow. CI is compile/unit-test evidence only; GameTest,
  dedicated-server runtime and in-game validation remain separate.

## v0.2.1 A-package navigation safety (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added client-tick stale debug-visual removal for missing companion players and empty routes.
- Added open-route-first door pathfinding with an empty-route fallback for closed wooden doors and trapdoors;
  iron doors and trapdoors remain excluded. Added explicit trapdoor evaluation and reused the vanilla door
  interaction controller.
- Added narrow doorway/2×1 center steering with jump, sprint and look-ahead suppression, plus shoreline/turn
  guarding for water or drops greater than one block with `0.35` node advancement.
- Added `FollowLadderController` for nearest climbable-base intermediate routing, centered forward/jump climbing,
  wooden-trapdoor platform exit and immediate post-platform route restart.

### Düzeltilenler (Fixed)
- Recovery near a drop edge or stair/slab now resets the route and aligns forward to the next node center instead
  of requesting backward input. Backward stuck recovery remains unchanged in other situations.
- Preserved the existing OR jump rule, strict `>4.5` sprint threshold, F9 flow, renderer width `7.0F`, forward
  air control, dynamic proximity hysteresis, water-exit height and close-range pitch limits.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. The pathfinder uses verified `Path.canReach()`,
  `PathfindingContext.getBlockState`, trapdoor and ladder APIs. Client rendering remains isolated in `client/`;
  Java classes remain at or below 250 lines and `CompanionPlayer` remains at or below 150 lines.

### Doğrulama (Verification)
- Exact-head code Actions run `52372246379` for `cf00e0a65dbe46662b70be0b90e1a98108070766` passed `build` and
  unit tests, including focused fallback, trapdoor/iron, shoreline/recovery and ladder-height policy tests.
- CI is compile/unit-test evidence only. GameTest, dedicated-server runtime and in-game validation remain separate.

## v0.2.0 realism, safety and door corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added low-ceiling detection at `pos.above(2)` with exact next-node center alignment and unconditional jump/sprint
  suppression in 2×1 entrances. Stair/slab routes now disable sprint, allow jump only for an ascending node, and use
  careful center traversal on flat and descending steps.
- Added `FollowDoorController` for closed non-iron doors and trapdoors. It turns the head, broadcasts the main-hand
  swing with `swing(InteractionHand.MAIN_HAND, true)`, and calls vanilla `BlockState.useWithoutItem` with a
  `BlockHitResult`, preserving the vanilla interaction sound/animation path instead of silently toggling state.
- Added body/path yaw separation from soft head yaw/pitch tracking of the target player's eyes, with an 18-degree
  head step and a ±55° body-relative neck limit.
- Extended `VanillaPathfinder` to `4000` visited nodes, `regionRadius = ceil(followRange + 8)`, and
  `followRange * 1.5F` path distance for long and multi-floor routes.
- Added continuous distant-target swimming when the water route is empty or has one node, retaining `zza = 1.0F`
  and the vanilla `shouldSurface` decision until land.

### Düzeltilenler (Fixed)
- Prevented jump/sprint requests into low ceilings and unsafe stair/slab edges, and stopped companions from remaining
  stuck at a shore merely because their temporary water route was empty.
- Closed wooden doors and trapdoors now use the same server-side interaction path as a player right-click; iron doors
  and trapdoors remain excluded. Existing OR jump behavior, strict `>4.5` sprint threshold, F9 flow, renderer width
  `7.0F`, forward air control, sharp-turn braking, cliff-edge guarding, and separate backward stuck recovery remain.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. The door interaction uses the verified
  `BlockState.useWithoutItem`, `BlockHitResult`, and `LivingEntity.swing` signatures; pathfinding retains the verified
  `PathFinder.findPath` signature. Rendering/screens remain isolated in `client/`; Java classes remain at or below
  250 lines and `CompanionPlayer` remains at or below 150 lines.

### Doğrulama (Verification)
- Exact-head Actions build/test runs passed for `2f26445`/`52349167704`, `d27b8d2`/`52349415595`,
  `60af442`/`52349657697`, `2d537de`/`52349836478`, `9b712b1`/`52350080790`, `a87bf99`/`52350305828`,
  `5e6de03`/`52350548553`, `a038bcc`/`52350798866`, `6b2468f`/`52351022750`, `fd69766`/`52351314232`,
  `21cc100`/`52352023224` (including air-control head tracking), and `4e71653`/`52352704099` (normal head-pitch
  range preservation). Documentation heads are verified separately. CI does not establish GameTest, dedicated-server runtime, or in-game
  approval; those validations remain separate.

> Historical notice: releases below predate the synchronous `VanillaPathfinder` migration. Their deleted
> executor/legacy search/A* pipeline and old movement thresholds are historical notes, not current behavior.

## v0.2.0 follow range, pitch, terrain and water corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added configured follow-distance hysteresis: `enterDistance = max(1.2, board.followDistance)` and
  `exitDistance = enterDistance + 0.7`. The follow-range gate stops and waits outside the configured range and
  resumes through `VanillaPathfinder.update` on re-entry; the pathfinding budget is now `2500` visited nodes.
- Added close-range soft pitch tracking to `FollowRotation.faceTargetSoft`, with an `18.0F` step and a `±45°` clamp.
- Added `HazardEvaluator.isDownhillSlope(self, next)` for lower next nodes and steep descent in the next two support
  columns. Downhill routes suppress both jump and sprint; flat and uphill routes retain their normal policy.
- Added `FollowWaterController` and a swim-enabled `VanillaPathfinder(true)` route for unclimbable shore fallback.
  `WATER_EXIT_MAX_HEIGHT` is now `0.65`; valid exits still use `shouldSurface`.

### Düzeltilenler (Fixed)
- Companions no longer steer directly into an unclimbable one-block shore when no valid water exit exists. Water
  route snapshots are retained instead of being reset every tick, and water-target direct swimming remains as a
  fallback only when the route is unavailable.
- Existing OR jump behavior, the strict `>4.5` sprint threshold, F9 flow, renderer width `7.0F`, forward air control,
  sharp-turn braking, cliff-edge guarding, and the separate backward stuck-recovery input are preserved.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. The water-only pathfinder uses the verified
  `WalkNodeEvaluator.setCanFloat(boolean)` API; the default constructor retains land pathfinding behavior.
- Rendering/screens remain isolated in `client/`; Java classes remain at or below 250 lines and `CompanionPlayer`
  remains at or below 150 lines.

### Doğrulama (Verification)
- Exact-head Actions build/test runs passed for `06bb78e`/`52337500656`, `bae04bd`/`52337749813`,
  `3c36dca`/`52337985258`, `410706c`/`52338229022`, `d817091`/`52338418206`, `fd9d3ae`/`52338658541`,
  `4680c49`/`52338903174`, `3bfb996`/`52339290870`, `74769e5`/`52339579643`, `8086185`/`52339762266`,
  and `0ac6ee5`/`52340155684`. Documentation heads are verified separately.
- CI does not establish GameTest, dedicated-server runtime, or in-game approval; those validations remain separate.

## Unreleased follow steering and cliff-edge safety (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added `FollowSteering` look-ahead target selection across the `nodeIndex..nodeIndex+3` window. Nodes must be
  within `0.1` of the companion's Y and have a collision-clear direct line; the farthest clear node's
  `getBottomCenter()` is used for steering while `nodeIndex` progression remains tied to the next route node.
- Added shortest-wrapped-angle sharp-turn detection. A difference `>25°` disables sprint and multiplies horizontal
  velocity by `0.65` for that tick without changing vertical velocity.
- Added `HazardEvaluator.isNearDropEdge(CompanionPlayer)`, checking forward and left/right support columns one block
  away for ground drops greater than two blocks. On a flat route (`nextY <= selfY + 0.1`), jump and sprint are
  suppressed near the edge; the stateless check restores normal flow after the edge.
- Added unit coverage for look-ahead selection, the strict `>25°` brake boundary and damping, and the `>2`-block
  edge threshold/unknown-support policy.

### Düzeltilenler (Fixed)
- Follow steering can now use a clear same-plane node farther ahead without losing next-node progression. Sharp
  turns no longer sprint, and flat-route cliff edges no longer request jump or sprint while the guard is active.
- Existing OR jump behavior, the strict `>4.5` sprint threshold, direct water steering conditions, F9 flow,
  renderer width `7.0F`, forward air control, and the separate backward stuck-recovery input are preserved.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. Rendering/screens remain isolated in `client/`;
  Java classes remain at or below 250 lines and `CompanionPlayer` remains at or below 150 lines.

### Doğrulama (Verification)
- Exact-head Actions build/test runs passed for implementation/test heads `54ac225`/`52326971936`,
  `792dcda`/`52327212985`, `80d4052`/`52327467899`, `30049d8`/`52327937272`, and `0fad963`/`52328102577`.
  Documentation heads are verified separately; CI does not establish GameTest, dedicated-server runtime, or
  in-game approval.

## v0.2.0 navigation/debug corrections (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Added pure client-side `DebugOverlayState` transitions and `DebugOverlayStateTest` coverage for the F9 flow.
- Added bright route waypoint boxes, an active route-goal/target frame, and a thin companion-eye-to-target-player
  debug line while preserving client/common isolation.

### Düzeltilenler (Fixed)
- Removed reverse-throttle movement from air control; air control and water use forward `zza = 1.0F`. The separate
  stuck recovery backward input remains unchanged.
- General jumping no longer uses `horizontalCollision`: a higher next node OR the `<=1.25`-block step pre-jump
  requests jumping. Sprint now requires target horizontal distance `>4.5`, grounded, non-water, no horizontal
  collision, and active-node vertical difference `<=0.1`; `<=4.5` disables it.
- Water steering uses the direct target vector for horizontal distance `<4.5` or active `waterExit`, with the
  existing `shouldSurface` behavior retained.
- F9 now cycles `HIDDEN -> DEBUG focused -> CONSOLE focused -> HIDDEN unfocused`; double F9 within `400 ms`
  toggles focus on the initial non-hidden overlay while retaining its live HUD, and another double refocuses it.
  Double F9 starting at `HIDDEN` has no special console mode.
- Debug routes now use `ROUTE_WIDTH = 7.0F` with bright magenta/cyan lines and the requested waypoint/target geometry.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings are unchanged. Rendering/screens remain in `client/`; common and
  navigation code do not import client classes. Java classes remain at or below 250 lines and `CompanionPlayer`
  remains at or below 150 lines.

### Doğrulama (Verification)
- Exact-head Actions builds/tests passed for `d784ad8`/`52314727182`, `3e505f4`/`52314935798`,
  `4d6ae2d`/`52315175257`, `4c14bb5`/`52315936809`, `eacdee0`/`52316217717`, `56eb525`/`52316557320`,
  `e9e0712`/`52316738686`, `3684e10`/`52317021891`, `5da5fc1`/`52317188475`, `c693eb3`/`52317876273`,
  and documentation heads `1484307`/`52317523510` and `95b0f92`/`52318072743`.
- CI does not establish GameTest, dedicated-server runtime, or in-game approval; those validations remain separate.

## v0.2.3 universal navigation and debug HUD (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Collision Y bounds captured from `BlockState.getCollisionShape` for universal floor, wall and body-clearance decisions; no block-name wall list.
- 3000-expansion/48-block legacy search, empty-route collider safety lock, close-range hysteresis and soft facing.
- Vanilla water movement, collision-based `WATER_EXIT`, `BlockTags.CLIMBABLE` climbing and persistent F9 debug/console HUD overlays.
- Async pending-state exposure, vertical radius `12`, segment `oy = -6..+6`, and `0.25`-block center/corner LOS with flat standable validation.
- Clipped, width-truncated, scrollable debug/console logs with thin right scrollbars and the exact single/double-F9 focus flow.
- Shared `CompanionBlackboard` air-lock and take-off yaw state.
- `CompanionPathExecutor` with active `pathIndex`, inclusive `±0.65` node-center advancement, next-only start/traverse
  steering, and separate traverse/ascent/descent/parkour policies. A close increasing-distance overshoot (`<1.1`)
  advances only non-last grounded `TRAVERSE` nodes; transition and air-lock guards remain intact.
- Route re-request thresholds (`>3.5` target movement or `>2.5` companion deviation), safe route cancellation,
  and async completion metadata that protects unaccepted routes.
- Direct standable goals through `40` full 3D blocks and standable `24`-block segment candidates beyond that.

### Düzeltilenler (Fixed)
- High collision walls no longer become jump landings; an empty route with a blocked target line cannot cause direct walking or jumping.
- Close-range 360 spinning is stopped with input zeroing, horizontal damping and an 18-degree soft yaw limit.
- Water keeps sprint off and uses `zza=1.0F`; `shouldSurface` holds jump for underwater eyes, water height
  `>0.15`, a detected water exit, or horizontal collision. Higher-target exits use collision geometry above or below water.
- Active executor routes are no longer replaced by fallback look-ahead steering or by an unaccepted async result;
  air-lock ownership is retained through follow interruption until the controller releases it.
- Finished executor routes no longer trigger an `ownsRoute()` input stop. A target beyond
  `FollowProximityController.EXIT_DISTANCE` (`3.2`) requests a replacement route, while flow fallback keeps the
  companion moving around the corner and the 2.5–3.2 hold band no longer causes route requests.
- LOS corner clearance remains `0.48` blocks in the standalone helper, with standable center and corner checks on flat samples.
  `legacy search` no longer uses `smooth()` or any-angle LOS parent relaxation; completed and partial routes retain
  collision-checked graph steps instead of being spliced through walls.
- `alignStart`/`traverse` no longer steer back to the previous node center. Close overshoot advances `pathIndex` only
  for eligible grounded `TRAVERSE` nodes; ASCEND, DESCEND and PARKOUR behavior is preserved. Traverse collision fallback
  still steers to `next.getBottomCenter()` with geometry-checked pre-jump decisions.
- Empty blocked routes wait for the asynchronous search without cancellation; look-ahead is `1.15` and upward active route nodes request jumping.
- Debug geometry uses Minecraft's line buffer source with camera-relative coordinates and complete blend/depth state restoration; F9 focus changes no longer hide the HUD.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21 and official Mojang mappings retained. Inspected APIs include `ClipContext.Block.COLLIDER`, `BlockTags.CLIMBABLE`, `RenderType.lines()` and `LevelRenderer.renderLineBox`.
- `CompanionPlayer.java` remains below 150 lines and every Java class remains at or below 250 lines.

### Doğrulama (Verification)
- Code CI for commit `6f5a8f2`: Actions run `52227741631` / job `161508179416`, build pass (30s), JAR upload successful.
- Code CI for implementation commit `95f9bd5`: Actions run `52233496564` / job `161526427612`, build pass (41s), JAR upload successful.
- Node executor / goal-selection code CI for commit `307c7ce`: Actions run `52237333291` / job `161538568756`, build pass (47s), JAR upload successful.
- Finished-route and corner-clearance correction code CI for commit `9c59a6e`: Actions run `52240177805` / job `161547606268`, build pass (41s), JAR upload successful.
- Graph-only route CI for commit `2f76cc9`: Actions run `52243548646` / job `161558321208`, build pass (42s), JAR upload successful.
- Proximity exit synchronization CI for commit `5bcf1a0`: Actions run `52243705007` / job `161558812322`, build pass (47s), JAR upload successful.
- Corrected node-overshoot CI for commit `1538ba0`: Actions run `52244309232` / job `161560704613`, build pass (36s), JAR upload successful. The initial `f3cf965` run caught only a floating-point boundary assertion in the new test; the test value was corrected.
- Documentation head `6aea3b8`: Actions run `52244557966` / job `161561504775`, build pass (53s), JAR upload successful.
- In-game startup, graph-only corner traversal, node overshoot, water/climbing, parkour, long-range segments, 3D rendering, log scrolling and F9 focus validation remain separate; CI does not establish GameTest, runtime or in-game approval.

## v0.2.2 startup and runtime fixes (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Ayrı `aicompanion.client.mixins.json` ile client-only `PlayerInfoMixin` kaydı korunur.
- Client-tick 64 tick trail, companion hitbox/3-block view ray, renkli route çizimleri ve `3D DEBUG: ON` HUD etiketi.
- `AirControlController` ile take-off yaw kilidi, reverse-throttle hava freni ve landing/water release policy;
  `FollowRotation` ayrıştırması ve air-lock regression testleri.

### Düzeltilenler (Fixed)
- Geniş mixin kök paketi kaldırıldı; ortak mixin'ler `com.povrax.aicompanion.mixin`, client mixin'i
  `com.povrax.aicompanion.client.mixin` altında ayrı config'lerle yüklenir.
- Debug renderer'da depth/blend/depthMask state'i korunur; normal çizgiler 3.0, route'lar 4.0 width ile çizilir.
- Snowball/egg `0.0F` dalında hurt animation, nearby packet, hurt sound, velocity-directed knockback ve
  blackboard kaydı uygulanır; pozitif hasar vanilla yolunda kalır ve i-frame sınırı `>10` olur.
- Zıplama sırasında FollowModule dış yön/input yazmaz; aktif controller sabit yaw + `throttle = -1` uygular.

### Sürüm Uyumluluğu (Porting/API)
- `fabric.mod.json` her iki mixin config'ini de kaydeder; MC 1.21.1 / Java 21 ve Mojang mappings korunur.
- `CompanionPlayer.java` 149 satır, `FollowModule.java` 239 satır, `PreJumpController.java` 242 satırdır.

### Doğrulama (Verification)
- Kod head `f5def17`: Actions run `52220804191` / job `161486046383`, build pass (39s), JAR upload başarılı.
- In-game startup, client model uygulaması, 3D çizim, projectile/knockback ve hava kilidi doğrulaması bekleniyor; runtime tamamlama iddiası yapılmıyor.

## v0.2.1 clean-room navigation (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Exact 20 TPS `AStarMovementCosts` tablosu, `distanceToTicks`, water/climbable/magma cost snapshot'ları.
- Yedi coefficient için ayrı `bestSoFar[i]`, `MIN_IMPROVEMENT` ve coefficient-scaled legacy search score'ları.
- 2–3 blok parkour/ascent, landing safety, wall penalty ve jump decision kontrolleri.
- Tick-based `SprintJumpSimulator`: exact physics constants, speed margins, bonk/fall checks, air brake
  ve 1–2 tick run-up simülasyonu.
- Su için sabit sprint+jump, waterline pitch stabilization, `horizontalSpeed * 5.0` erken dönüş ve
  açık gökyüzünde chest elytra gliding.

### Düzeltilenler (Fixed)
- Unsafe-route geçişinde önceki geçerli direct route'un temizlenmesi ve su dönüşünde overshoot look-ahead.
- `PreJumpController`, simulator safe result'ını ve pending 1–2 tick run-up'ı kullanır; route/input stop'ta
  pending jump iptal edilir. Simulator body collision query'si tam player bounding box'ını kullanır.
- Signed Mojang texture property'si model değişikliğinde yeniden encode edilmiyor; model-only client
  record alanları korunuyor.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, resmi Mojang mappings; yeni navigation sistemleri original clean-room implementasyonudur.
- `CompanionPlayer.java` 149 satır, `FollowModule.java` 250 satır ve diğer yeni Java sınıfları 250 satır sınırının altındadır.

### Doğrulama (Verification)
- Kaynak commit `88d866e`: Actions run `52216903108` / job `161473518975`, gerçek Gradle `build` ve JAR
  upload başarılı (`build pass`, 48s); ilgili JUnit regression testleri derlendi ve CI'dan geçti.
- In-game navigation/water/parkour/simulator/elytra doğrulaması bekleniyor. GameTest ayrı kullanıcı onayı gerektirir;
  runtime tamamlama iddiası yapılmıyor.

## v0.2.1 slim/wide model sync (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- `CompanionModelPreference` ile companion-only `aicompanion:slim` profil tercihi ve `slimModel` state'i.
- Client-only `PlayerInfoMixin`: yalnız `PlayerSkin.Model` değerini SLIM/WIDE yapar; texture, cape,
  elytra ve secure kayıtlarını korur.
- Signed-texture preservation ve read-only metadata parsing için `CompanionModelPreferenceTest`.

### Düzeltilenler (Fixed)
- `changemodel` artık Mojang imzalı `textures` property'sinin `value` ve `signature` verisini
  decode/re-encode veya yeniden yazmaz; model tercihi mevcut PlayerInfo update ile senkronize edilir.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, resmi Mojang mappings; client mixin'i `client` mixin bölümünde kayıtlıdır.

### Doğrulama (Verification)
- Step 4 code commit `62fde5e`: Actions run `52214172730` / job `161464794186`, gerçek Gradle `build`
  ve JAR upload başarılı (`build pass`, 43s). In-game skin/model ve mixin application doğrulaması
  bekleniyor; runtime tamamlama iddiası yapılmıyor.

## v0.2.1 server fall damage (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- `CompanionFallController` ile `travel()` çevresinde başlangıç pozisyonu snapshot'ı ve gerçek hareket delta'sı.
- Canlı server companion için `doCheckFallDamage(dx, dy, dz, onGround())` çağrısı; gerçek ServerPlayer
  move-packet fall-damage yolunun companion karşılığı.
- Live-server guard için `CompanionFallControllerTest`.

### Düzeltilenler (Fixed)
- `ServerPlayer.checkFallDamage()` entity move sırasında boş kaldığı için explicit ikinci hasar çağrısı veya
  suppression kullanılmadı; fall-distance accumulation, landing reset ve damage vanilla yolundan çalışıyor.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, resmi Mojang mappings; `CompanionPlayer.java` 145 satır ve vanilla travel yolu korundu.

### Doğrulama (Verification)
- Commit `9e49f24`: Actions run `52212994790` / job `161460997985`, gerçek Gradle `build` ve JAR upload
  başarılı (`build pass`, 35s). In-game fall-damage doğrulaması bekleniyor. GameTest ayrı kullanıcı onayı
  gerektirir; runtime tamamlama iddiası yapılmıyor.

## v0.2.1 projectile i-frame fix (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- `CompanionDamageController` ile `ThrowableItemProjectile` real-hit gate'i ve geçici vanilla effect suppression.
- Önceki `invulnerableTime == 0` ve başarılı hit koşulunda `invulnerableTime = 20`, `markCompanionHurt()`
  ve tek attacker-directed knockback; aktif i-frame projectile spam'ında hit/knockback efekti yok.
- Clear/active i-frame ve successful/failed hit policy için `CompanionDamageControllerTest`.

### Düzeltilenler (Fixed)
- `super.hurt()` sonrası duplicate projectile knockback ve active-i-frame partial-hit'te hurt marking önlendi.
- Non-projectile vanilla `>10` cooldown branch'i korundu; projectile `20` full-hit sayacı ayrı belgeledi.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, resmi Mojang mappings; `CompanionPlayer.java` 142 satır ve client/core ayrımı korundu.

### Doğrulama (Verification)
- Commit `89cf095`: Actions run `52212548130` / job `161459583227`, gerçek Gradle `build` ve
  JAR upload başarılı (`build pass`, 42s); policy unit testleri build kapsamındaydı.
  In-game projectile spam/knockback doğrulaması bekleniyor. GameTest ayrı onayda;
  runtime tamamlama iddiası yapılmıyor.

## v0.2.1 debug UI / 3D (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Non-pausing `CompanionDebugScreen` ve çift F9 (400 ms) ile açılan translucent `CompanionConsoleScreen`;
  pencere geometrisi screen örnekleri arasında korunur, perde alt kenarından sürüklenebilir.
- Copy/Clear kontrolleri, bounded client log buffer ve `FollowModule`, `legacy pathfinder`,
  `CompanionPlayer` kaynaklı canlı log event'leri.
- Loader-neutral `CompanionDebugEvents` ve client-only `CompanionDebugBridge`; common/navigation
  kodunda client import'u yoktur.
- `WorldRenderEvents.AFTER_TRANSLUCENT` ile kamera-relative companion/player hitbox, rota, trail
  ve view-ray çizimi; player modu client world oyuncularını kullanır.

### Düzeltilenler (Fixed)
- Vanilla `Screen.renderBackground()` blur/menu karartması devre dışı bırakılarak dünya görünürlüğü
  ve non-pausing davranış korunur.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, resmi Mojang mappings ve mevcut Fabric API bağımlılıkları korunur;
  client/core ayrımı ve 250/150 satır sınırları gözetilir.

### Doğrulama (Verification)
- Commit `0400e87`: Actions run `52212160883` / job `161458352636`, gerçek Gradle `build` ve
  JAR upload başarılı (`build pass`, 42s). In-game F9/drag/log/3D doğrulaması bekleniyor;
  GameTest ayrı kullanıcı onayı gerektirir ve runtime tamamlama iddiası yapılmıyor.

## v0.2.1 command + knockback fix (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Unquoted selector ve quoted-name için ayrı JUnit regresyon vakaları eklendi.

### Düzeltilenler (Fixed)
- Anonim `ArgumentType` kaldırıldı; kayıtlı vanilla string argument ve selector literal sibling dalları
  ile `@a/@e/@p/@n/@r/@s`, quoted isim ve filtreli öneriler korundu.
- `CompanionPlayer` vanilla cooldown/i-frame sayacını korur; damage ve `ThrowableItemProjectile`
  isabetlerinde attacker-directed knockback snapshot'ı tutar. `hurtMarked` temizlendikten sonra
  `companionTick()` ve `aiStep()` başında kayıtlı velocity tek seferlik `setDeltaMovement` ile restore edilir.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, resmi Mojang mappings ve client/server ayrımı korunur; loader dependency eklenmedi.

### Doğrulama (Verification)
- Kod revision `6312d42` Actions run `52203608715` / job `161430868392`: `build pass` (31s);
  selector regression testleri geçti.
- In-game login/selector/knockback/i-frame/travel doğrulaması ve ayrı onaylı GameTest hâlâ bekleniyor;
  Phase 2/Phase 3 functional/runtime tamamlama iddiası yapılmıyor.

## v0.2.1 phase 3 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- `legacy voxel cache` ile immutable 2-bit voxel snapshots, `legacy movement graph` ile 3D/parkour transitions.
- `legacy search`/`legacy pathfinder` ile any-angle LOS relaxation, `bestSoFar` ve asynchronous 14–16-block splicing.
- `PurePursuitSteering` ile whiskers/unstuck recovery; `SwarmFlowField` ve 0.8-block `BoidsSeparation`.
- Hybrid navigation `FollowModule` içine bağlandı; vanilla travel, knockback, owner ve water davranışı korunuyor.

### Düzeltilenler (Fixed)
- unsafe direct-route fallback'i hybrid path/flow direction yokken doğrudan hedefe hareket etmiyor.
- CI build step'i compiler ve JUnit failure satırlarını step summary ve Check Run annotations'a yazıyor.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, Fabric ve resmi Mojang mappings korunuyor; ek loader dependency eklenmedi.

### Doğrulama (Verification)
- Phase 3 code CI run `52191519306` / job `161392126996`: `build pass` (43s).
- In-game hybrid path/parkour/swarm doğrulaması bekleniyor; GameTest kurulumu ayrı onayda.

## v0.2.1 follow-up (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Selector target parsing için JUnit regresyon testleri.

### Düzeltilenler (Fixed)
- `/companion` hedef argümanları tırnaksız `@a/@e/@p/@n/@r/@s` girdilerini ve quoted isimleri destekler;
  `@` yazıldığında yalnızca eşleşen selector önerileri listelenir.
- `CompanionPlayer.hurt()` entity kaynaklı ana hedef/sweep ve ilk projectile isabetinde standart knockback
  uygular; önceki i-frame değerini korur ve delta movement'ı mevcut `travel(Vec3.ZERO)` yoluyla kullanır.
- `changemodel wide|slim`, texture URL'sini ve model metadata'sını korurken imzasız texture property'si üretir.
- `PreJumpController` look-ahead değerleri 0.85/4.2 oldu; basamak zıplaması sırasında sprint collision kesintisi uygulanmaz.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1 ve resmi Mojang mappings korunur; hedef parser'ı Brigadier `ArgumentType<String>` kullanır.

### Doğrulama (Verification)
- 1. fazın tamamı Actions run `52187841081` / job `161380299792` ile `build pass` (39s) aldı;
  in-game selector/knockback/model/sprint doğrulaması bekleniyor.

## v0.2.1 corrections (MC 1.21.1) - 2026-12-27

### Düzeltilenler (Fixed)
- `CompanionPlayer.isControlledByLocalInstance()` true döndürür; projectile-specific `hurt()` branch'i
  kaldırıldı. Standart `super.hurt()`, vanilla invulnerability/knockback, spawn `invulnerableTime=0`,
  delta movement ve `super.travel(Vec3.ZERO)` yolu korunur.
- Lokal A* başlangıç merkezli snapshot'lara geçti: yatay/dikey yarıçap 14/5, snapshot bütçesi 25.000,
  node bütçesi 2.000. Uzak hedef için geçerli 12–14-block temporary goal ve en iyi noda kısmi yol kullanılır.
- Su içinde A* update'i atlanır, yol iptal edilir ve takip mesafesi aşılmışsa doğrudan `zza=1.0F` ile
  `setJumping(true)` kullanılarak yüzülür.
- Hedef argümanları `EntityArgument.entities()` yerine `StringArgumentType.word()` ve canlı companion
  adı/`@a`, `@e`, `@p`, `@n`, `@r`, `@s` önerileri kullanır. Manager-based live/owner/`hasPermission(2)`
  filtering; `@a/@e` all, `@p/@n` nearest, `@r` random, `@s` first ve case-insensitive exact name mapping.

### Korunanlar (Retained)
- Asynchronous `ExecutorService` A*, 20 TPS, eight-way/corner-safe movement, water-to-shore climbing,
  one-block pit jumps, 15-tick stuck recovery, pre-jump look-ahead ve 3D follow defaults/max değerleri.
- Owner-UUID rebinding, owner-only `list`, targeted follow, 20-tick kill cleanup ve `changeskin`/`changemodel`;
  companion veya referans gerçek oyuncunun ismi/UUID'si/profile'ı değiştirilmez.

### Doğrulama (Verification)
- PR #5 code revision `24c4093`: Actions run `52176236328` / job `161342807027`, Gradle `build` ve JAR
  upload başarılı (`build pass`, 33s).
- Yerel gerekli komut: `gradlew.bat build`. Sandbox'ta wrapper/Gradle bulunmadığı için yerel çalışma
  yapılamadı (exit 127); gerçek build GitHub Actions'dadır.
- In-game doğrulama bekleniyor. GameTest kurulumu ayrı onayda; EULA veya GameTest source set/registration eklenmedi.

## v0.2.0 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- `mod_version=0.2.0` ile `aicompanion-0.2.0.jar` build çıktısı.
- Knockback velocity/tick state'i, doğal friction/gravity ve hit/collision sprint interruption ile
  düz, açık rota ve target >4.0 blok koşullarında doğal sprint resume.
- MAIN_HAND attack/interaction swing, companion-only non-empty equipment broadcast ve water surfacing.
- `PreJumpController`, hitbox-margin `HazardEvaluator`, budgeted asynchronous `LocalAStarPathfinder`.
- Owner'a ait `/companion followdistance` (default 1.8) ve `/companion followrange` (default 32.0),
  her ikisi için maksimum 32.0; hedef isim/seçici ile toplu kullanım ve 3D mesafe kontrolü.
- `/companion changeskin <hedef> <oyuncu_ismi>` ve `/companion changemodel <hedef> <wide|slim>`;
  companion ismi/UUID'si korunur, yalnızca textures/model görünümü güncellenir.
- EntityArgument tabanlı hedef seçicileri, owner-only `/companion list`, ownership korumalı
  `/companion kill <hedef>` ve 20 tick ölüm/temizleme akışı.
- Genişletilmiş asenkron A* penceresi, 8 yönlü/corner-safe parkur maliyetleri, hızla ölçeklenen
  pre-jump ve 15 tick stuck recovery.
- Knockback, sprint ve follow kararları için JUnit unit testleri.

### Düzeltilenler (Fixed)
- Follow hareketi knockback sırasında horizontal velocity'yi overwrite etmiyor; vanilla `travel()`
  collision, friction, gravity ve wall sliding yolu korunuyor. Mevcut delta movement ezilmez.
- Spawn'da `invulnerableTime=0`; snowball/egg projectile hit'inde knockback ve hurt işareti uygulanır.
- Owner çıkış/giriş veya başka oyuncu varken followTarget owner UUID üzerinden yeniden bağlanır.
- Skin/model değişiminde PlayerInfo ve entity tracking yenilenir; companion ismi/UUID'si değişmez.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, Fabric API `0.102.0+1.21.1`; resmî Mojang mappings korunuyor.

### Doğrulama (Verification)
- Önceki v0.2.0 follow-up kaynakları ECJ 3.39.0/Java 21 named-classpath derlemesini exit 0 ve diagnostic
  olmadan geçti; gerçek JUnit 4.13.2 runner ile 3 unit test geçti. Bu patch'in yeni kaynakları için
  doğrulama GitHub Actions üzerinden yapıldı.
- Yerel `gradlew.bat build` sandbox'ta komut/wrapper bulunmadığı için exit 127 ile çalıştırılamadı;
  gerçek server GameTest de çalıştırılmadı. GameTest kurulumu kullanıcı tarafından ayrı onayda ertelendi.
- PR #4 / Actions run `52172236837`: gerçek Gradle `Build mod` ve `Upload mod JAR` başarılı (48s).
  Artifact `aicompanion-mod`, ID `18001281273`, 58.937 bayt; in-game doğrulama bekleniyor.

## v0.1.1 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Pull request için Gradle CI tetikleyicisi ve `mod_version=0.1.1` ile `aicompanion-0.1.1.jar` build çıktısı.
- `CompanionLifeCycle`, `CompanionNetwork` ve `CompanionSkin` ile sorumluluk ayrımı.

### Düzeltilenler (Fixed)
- Ölüm kaldırım zamanı `MinecraftServer.getTickCount()` ile ölçülüyor; 20 tam server tick sonra `DISCARDED` removal/cleanup path'i çağrılıyor.
- `busyWithCombat` durumdayken pasif takip artık otomatik olarak duruyor.

### Sürüm Uyumluluğu (Porting/API)
- MC 1.21.1, Java 21, Fabric API `0.102.0+1.21.1`; resmî Mojang mappings korunuyor.

### Doğrulama (Verification)
- PR #2 GitHub Actions run `52156080216`: gerçek Gradle build ve mod JAR upload başarılı.
- PR #2'nin önceki HEAD `77777b8` için Actions run `52156337935`: gerçek Gradle build ve mod JAR upload
  başarılıydı.

## v0.1.0 (MC 1.21.1) - 2026-12-27

### Eklenenler (Added)
- Proje iskelesi: Fabric Loom `build.gradle`, `gradle.properties`, `settings.gradle`, `fabric.mod.json`.
- Çekirdek çatı: `CompanionModule` arayüzü, `CompanionBlackboard` (ortak durum), `CompanionManager` (kayıt/arama), `CompanionPlayer` (`ServerPlayer` alt sınıfı + pipeline conductor).
- Pasif takip: `FollowModule` (`navigation/`) — vanilla `travel()`, `followdistance`/`followrange`, doğrulanmış pitch/yaw.
- Spawn güvenliği: `CompanionSpawner` — bağımsız UUID, async Mojang skin/UUID çekimi, owner/name recheck, `PlayerInfoUpdate`→`addNewPlayer` sıralaması, blok-içine-girme kontrolü.
- Yaşam döngüsü: no-socket packet-discarding listener, level `tick()` + explicit `doTick()`, Fabric JOIN late-join PlayerInfo, death/removal cleanup ve `SERVER_STOPPING` registry/entity cleanup.
- Companion-only `PlayerListMixin` ve `CompanionPersistentState`: global player/stats/advancement registries'e companion kaydı yapılmaz; kalıcı dosya/paket side effect'leri engellenir.
- `/companion spawn <isim>` komutu.

### Düzeltilenler (Fixed)
- 1.21.1 `ClientInformation` importları ve `ServerPlayer` constructor imzası düzeltildi.
- Companion için private non-socket connection eklendi; spawn `PlayerList` player kaydı dışında `addNewPlayer` ile yapılıyor.
- Constructor sırasında `PlayerList` stats/advancement map'lerine yazılan companion state'i izole edildi.
- Follow yaw formülü vanilla view/input vektörleriyle düzeltildi (`atan2(-dx, dz)`).
- Async spawn'da owner/name kontrolü, identity-safe registry cleanup ve advancement listener cleanup eklendi.
- Spawn sırasında inventory menu listener/synchronizer initialization'ı eklendi; server stop sırasında tüm companion'lar temizleniyor.
- Global `PlayerList`te olmayan companion'lar için pending chunk queue'su public `dropChunk` API'siyle discard ediliyor.
- Loom 1.7 mixin refmap yapılandırması (`useLegacyMixinAp`) ve unused import temizlendi.
- Ölüm kaldırım zamanı `MinecraftServer.getTickCount()` ile ölçülüyor; 20 tam server tick sonra `DISCARDED` removal/cleanup path'i ekleniyor (in-game doğrulama bekleniyor).
- `busyWithCombat` durumdayken pasif takip artık otomatik olarak duruyor.
- `CompanionSpawner` sorumluluklara göre `CompanionNetwork` ve `CompanionSkin` sınıflarına bölündü; Java sınıfı satır sınırları sağlandı.
- Build mapping'i resmî Mojang mappings'e geçirildi.

### Doğrulama (Verification)
- ECJ 3.39.0/Java 21, named 1.21.1 server + bundled libraries + compile-only Fabric/Mixin stubs ile tüm mod kaynaklarını exit 0 ve diagnostic olmadan derledi.
- Gerçek Fabric API binary, full Gradle build, mod JAR ve in-game runtime testi henüz doğrulanmadı; ayrıntılar `TASKS.md` → "Hâlâ In-Game/Build Doğrulaması Gerekenler".

### Sürüm Uyumluluğu (Porting/API)
- Hedef: MC 1.21.1, Java 21, tek modül Fabric. Mojang mappings ile yazıldı.

## Live-game specification follow-up — 2026-12-27

### Added
- LivingEntity-compatible terrain/aquatic combat navigation with vertical arrival guards and upward parkour prefix retention.
- Dedicated `[COMBAT_XRAY]` and `[COMBAT_DECISION]` file diagnostics during targeting and combat decisions.
- Focused attitude, stance, command parsing, parkour, pickup, eating, death-drop, combat-policy, and logger regression tests.

### Fixed
- Replaced `ALLY/NEUTRAL/ENEMY` with `PASSIVE/NEUTRAL/AGGRESSIVE`; passive spawn defaults and explicit-only owner attacks.
- Clean command insertion with zero `§` characters; colors are tooltip-only.
- Sitting/standing/follow state handling, including visible sitting pose, temporary combat stand, and automatic re-sit.
- Distance-aware idle pickup, full vanilla eating duration, complete death drops/smoke, and facing/LOS-locked smooth combat aiming.

### Verification
- Exact-head GitHub Actions build/unit-test CI is required for the final pushed head; in-game zero-hit combat and runtime traversal remain unverified until separately tested.
