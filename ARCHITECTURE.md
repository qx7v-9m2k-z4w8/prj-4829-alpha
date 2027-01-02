# ARCHITECTURE.md — AI Companion Mod

## Batch 4A–5 — threat-only shield and mob tactics — 2026-12-27
- **Batch 4A — shield and combat movement:** `CombatShieldPolicy` now uses zero warmup and threat-only pre-raise for a nearby melee swing/animation or incoming projectile; Witch and magic are exempt. Block, hurt, magic or a ready counter immediately lower the session with its latch. `CombatModule` uses continuous `xxa = ±0.85F` strafing, a two-tick post-strike W-Tap sprint reset and planner sector escape with jumping. Final code/test head `d1cca99301b182d2928e5c2a4ae37b3edbd23597` passed PR #15 run `53264863280`.
- **Batch 4B — mob tactics:** Creeper swell immediately triggers sprint-jump escape in the reverse direction and continues until more than `6.5` blocks after swell/explosion. Skeleton/Pillager incoming arrows and fireworks use perpendicular dodge with `xxa = ±1.0F`; bow/crossbow drawing uses sprint-jump movement. Ravager uses a separate `2.6`-block kite threshold before attacking while the legacy `heavyKite` contract remains intact. Enderman approach is movement-only, with foot-height `minY + 0.35` aim still owned by `CombatHitboxAim` and no second attack path. Witch side-strafes thrown potions, continuously sprint-jumps and cancels healing-potion consumption; Witch/magic shield raising remains exempt.
- **Batch 4B verification:** final head `12941c7a4ac65e82f25f1922a5fa25fef71c0943` passed PR #15 run `53265350204`, including mod-JAR upload. This Batch 5 first commit changes only `ARCHITECTURE.md` and `TASKS.md`; the second commit changes only `CHANGELOG.md` and receives its own exact-head CI check. Remote CI is compile/unit-test evidence only, not independent local Java/Gradle, live-game, GameTest, measured-TPS or zero-hit validation. All Java files remain ≤250 lines, `CompanionPlayer.java` remains ≤150 lines, `client/` and `build.gradle` are unchanged, and PR #15 remains open, draft and unmerged.

## B19–B34 — weighted terrain search and climbable route safety — 2026-12-27
- **Weighted search:** `WeightedAStarPolicy` defines `f=g+1.35h`; both the initial and successor terrain A* queue entries use it. `TerrainAStarPathfinder.MAX_VISITED_NODES` is `6000`, while caller-supplied expansion budgets remain capped and nonpositive budgets return an empty route.
- **Telemetry and zero-node safety:** `AsyncTerrainPlanner` measures worker A* time in `Result.astarNanos`; consuming the result applies it through `DebugLogger.astarElapsed` in the caller/server telemetry thread. Null and zero-node (`nodes=0`) route consumers retain empty-route guards instead of indexing a missing node.
- **Climbables and doorways:** `ClimbableBlockPolicy` recognizes the vanilla climbable tag plus explicit vanilla ladder, scaffolding and vine variants. `TerrainClimbableEvaluator` supplies clearance-checked cardinal/vertical climb edges, shared by terrain search, vanilla ladder routing, snapshots and rear clearance. Hand-openable wooden doors/trapdoors remain route nodes; iron doors and iron trapdoors remain blocked in open and closed states.
- **Coverage and preserved combat scope:** focused regressions cover weighted scoring, expansion budget, asynchronous timing, empty routes, vine climbing and doorway states. B18's single `CombatModule` attack path and existing attack/food/shield/knockback/equipment/navigation priorities are unchanged; Enderman ankle aim remains owned only by `CombatHitboxAim`.
- **Verification:** code/test head `7af54f4e90af32efe0169340264ba4e57e4b214f` passed PR #15 remote Gradle compile/unit-test CI run `53250441365`, including mod-JAR upload. The final documentation head receives a separate exact-head CI check. This is not independent local Java/Gradle, runtime, measured-TPS, GameTest or zero-hit validation. All Java files remain ≤250 lines, `CompanionPlayer.java` remains 149 lines, `client/` and `build.gradle` are unchanged, and PR #15 remains open, draft and unmerged.

## Route continuity, continuous terrain and reactive combat — 2026-12-27
- **Batches 1–4 — route continuity:** `TerrainRouteBridge` keeps the current valid route in the retention buffer while asynchronous A* produces a separate `pendingRoute`; only a valid nonempty candidate replaces it. Partial-route exhaustion continues forward beyond the near-target margin instead of braking. Passed nodes advance by horizontal progress-plane projection (`dot <= 0`) or the inclusive `0.85`-block radius, including the final node. The intermediate `hold | reason=node` brake was removed, and nearby rear steering is guarded by the `1.2`-block test. Shortest-arc yaw and small stair/slab rises preserve sprint; grounded dry land also keeps sprint when shore water makes the entity aquatic.
- **Batches 5–9 — terrain policy:** `TerrainSurfacePolicy` centralizes collision-top heights for enchanting tables (`0.75`), stonecutters (`0.5625`), campfires (`0.4375`), sculk sensors (`0.5`), chests (`0.875`), end portal frames (`0.8125`) and slabs (`0.5`), plus the `0.60` auto-step, `0.60–1.25` early-jump and `>1.25` rejection boundaries. Stair/slab low-step cost is `0.75`, rising one-block jump cost is `2.4`, the open sub-block gap predicate starts at `0.62`, and diagonal shoulders must both be passable. A* retains valid stair-flight transitions instead of rejecting their fractional support rise as a top step.
- **Batches 10–14 — combat:** `CombatShieldPolicy` implements five-tick warmup, inclusive 90-degree view alignment, the `4.2`-block proximity proxy and direct attacker aim. Pre-raise uses own cooldown `<0.85` or generic enemy swing/target-directed signals; only an executed counter-strike at own cooldown `>=0.90` lowers the shield, with float-safe inclusive thresholds. Ready attacks are evaluated before movement and are not suppressed by hurt/knockback, close range, spam hits or blocked path nodes, while valid-target, reach, `35°`, LOS and food-use guards remain. Reactive movement uses `reach - 0.2` inside `5.0` blocks, a seven-block opposite-centroid repath for multiple zombies, and center/rear-left/rear-right probes at `1.2` blocks with high-speed side escape.
- **Coverage and verification:** focused follow, terrain, shield, attack-loop and rear-wall JUnit regressions were added. Code/test head `29b7487` passed PR #15 remote Gradle compile/unit-test CI run `53237414451`. This Batch 15 changes only `ARCHITECTURE.md` and `TASKS.md`; Batch 16 is the separate changelog and final documentation-head CI check. Remote CI is not local Java/Gradle, live-game, GameTest, measured-TPS or zero-hit validation. All Java classes remain ≤250 lines, `CompanionPlayer.java` remains 147 lines, `client/` and `build.gradle` are unchanged, and PR #15 remains open, draft and unmerged.

## 4-Layer Half-Slab & Motion Fluidity Engineering — 2026-12-27
- **Batch 1A/1B — continuous surfaces:** `TerrainContext.surfaceY` uses `pos.getY() + shape.max(Direction.Axis.Y)`; bottom slabs resolve to `+0.5`, top slabs and full blocks to `+1.0`, and stairs use their actual collision height. Partial-support standing nodes, vanilla floor evaluation and fallback airborne-goal resolution carry those heights instead of treating every support as an integer block top. `HalfSlabSurfaceTest` covers fractional shapes and walkable slab/stair nodes.
- **Batch 2A/2B — zero-jump auto-step:** movement uses continuous surface rise, not route-node Y differences. Rises through `0.60` blocks auto-step with `jump = false`; ordinary jumps require a rise strictly above `0.60`, while a valid gap retains its separate takeoff policy. Collision, pre-contact, stair and follow-module jump producers share the gate. `EarlyJumpTest` and the traversal/module regressions cover the inclusive auto-step boundary and continuous-rise cases.
- **Batch 3A/3B — pursuit fluidity:** `FollowSteering` selects a clean same-plane target using a `3.0`-block distance lookahead rather than a node count. Route advancement uses `dot(toCurrent, toNext) <= 0` (including the horizontal downhill plane). Turns strictly above `45°` are sharp; `FollowModule` couples their forward throttle to nonnegative `cos(yawError)` instead of applying the old fixed horizontal damping. `FollowPursuitTest` covers distance, plane, wrapped-angle and throttle boundaries.
- **Batch 3C/3D — records:** this file and `TASKS.md` are updated first; `CHANGELOG.md` is the separate final documentation batch. Final exact-head PR #15 CI is checked after that batch and the final audit. Remote Gradle compile/unit-test CI is not a live-game, GameTest, measured-TPS, zero-hit or merge claim. `client/` and `build.gradle` were not edited in this revision, Java classes remain ≤250 lines, `CompanionPlayer.java` remains ≤150 lines, and PR #15 remains open, draft and unmerged.

## Follow-up: glass parkour, combat policy, diagnostics and equipment sync — 2026-12-27
- **Parkour:** `TerrainContext` accepts full-top collision from every `AbstractGlassBlock` variant without relying on occlusion/light filtering, and the fallback pathfinder preserves those states. `TerrainMoveControl` adds bounded early jumps for rising steps, one-block gaps and approximately 0.6–1.1-block step-ups; `FollowTraversal` permits collision-backed pre-contact jumps and `FollowModule` preserves safe forward/sprint momentum.
- **Combat:** reach uses Pythagorean 3D distance with the existing `reach - 0.15` spacing. Cooldown kite/backpedal is active within 2.4 blocks, sprint-jump is bounded to 3.0–5.5 blocks, downward airborne falls retain critical swings, and ascending airborne targets do not enter parkour routing. Mob threats use nearest-distance selection; nearby enemy players use lowest-current-HP priority with distance as the tie breaker. Swimming/in-water melee remains allowed, while active food consumption blocks melee in both `CombatModule` and `CompanionDamageController`.
- **Shield and aiming:** raised shields hold for at least 10 ticks unless an incoming hit cancels them; mob and real-player attack animation/cooldown states are distinguished. `CombatHitboxAim` uses `ClipContext` and AABB ray candidates, uses a 0.6×0.6×0.6 swimming cube, and can select exposed upper-body points when lower-body rays are blocked.
- **Diagnostics and equipment:** `CombatDebugLogger` emits `[COMBAT_XRAY]` through `CompanionDebugEvents` (the common HUD listener stream) and the dedicated file. Samples include XYZ, yaw/pitch, target HP/name/distance, stance/attitude, decision and stall/block reason, cooldown percentage, shield hold ticks and all movement inputs. Equipment snapshots detect armor/off-hand changes and durability loss, including empty broken stacks; `CompanionPlayer` also synchronizes those slots after incoming hits.
- **Focused coverage:** glass/support/prefix/fallback tests, early-jump tests, combat distance/movement/target tests, shield and attack-gate tests, diagnostics stream/file tests, equipment comparison tests and hitbox geometry/upper-body tests were added. Implementation head before this documentation was `4af6587`; final exact-head CI is checked after the documentation commits. Local Java/Gradle execution was unavailable, so no local build or runtime claim is made. Zero-hit combat and live parkour behavior remain runtime goals, not JUnit/CI proofs. `client/` and `build.gradle` were not edited; every Java class remains ≤250 lines and `CompanionPlayer.java` remains ≤150 lines. PR #15 remains open, draft and unmerged.

## Milestone 2 Phase 2B — attitudes and acrobatic combat — 2026-12-27
- Batch 1A (`CompanionBlackboard.java`, `CompanionDamageController.java`) replaces the old state with `Attitude { ALLY, NEUTRAL, ENEMY }`, adds owner/per-player/forced-target state and UUID-based resolution. The owner remains ALLY except while explicitly targeted; per-player overrides precede the default player attitude. ALLY friendly fire is rejected unless the attacker is the explicit forced target.
- Batches 1B/1C (`CompanionTargets.java`, `CompanionAttitudeCommands.java`, `CompanionCommand.java`, `CompanionPlayer.java`) add sit/stand/state/playerstate/attack/stop commands with name and selector handling. Chat suggestions use viewer-relative `§c`/`§e`/`§a` colors; outgoing and incoming friendly-fire guards share the same attitude policy without changing ownership.
- Batch 2A (`combat/CombatDefenseAndWeapon.java`) inspects universal attack damage, attack speed and entity interaction range attributes. It enforces full cooldown and `reach - 0.15` attack spacing, exposes critical-opening detection, and implements the 1.65-block shield strike window with a roughly 20-tick counter window.
- Batches 3A/3B (`combat/CombatMovementPlanner.java`, `combat/CombatModule.java`, `CompanionPlayer.java`) add priority-8 combat for forced targets, ENEMY auto-aggro within 16 blocks and NEUTRAL retaliation. Eight radial sectors combine threat density with read-only `TerrainContext` support/body-clear probes for pit/dead-end-safe escape, kiting and low-health retreat at `<= 7` HP. The core tick pipeline suspends `FollowModule` while `busyWithCombat` is set; no navigation class was edited.
- Focused tests cover attitude resolution/colors/command registration, universal item attributes, cooldown/reach/shield timing, sector selection, low-health boundaries and fake-terrain pit/dead-end rejection. Test heads `a0c5388`, `7324949` and `4a7a720` passed PR #15 runs `53205406662`, `53205540619` and `53205659577` respectively; the two 4B commits preserve the two-file limit.
- Verification is remote Gradle compile/unit-test CI only. No independent local Java/Gradle execution, runtime, GameTest, measured-TPS, live-game or zero-hit validation is claimed. No `client/`, `build.gradle`, navigation/pathfinding or new Fabric/NeoForge/client imports were added. Every Java class remains ≤250 lines and `CompanionPlayer.java` is 149 lines. PR #15 remains open, draft and unmerged.

## Milestone 2 Phase 2A — companion inventory, survival and equipment — 2026-12-27
- Batch 1A (`CompanionInventoryMenu.java`, `CompanionCommand.java`) adds a server-authoritative `AbstractContainerMenu`/`MenuProvider` bound to the companion's real 36-slot `Inventory`, four armor slots and `OFF_HAND`, plus the owner's 36 slots. Page 1 keeps a live read-only Health/Armor strip, four armor slots and `OFF_HAND`; Page 2 exposes all 36 companion slots. `/companion inv <target>` and `/companion inventory <target>` enforce companion ownership/permission checks and tab completion. Zero-duplication transfers use explicit range/stack-aware moves instead of duplicating through the default quick-move path.
- Batch 2A (`CompanionSurvivalModule.java`, `CompanionPlayer.java`) enables real `FoodData.tick(self)` and natural regeneration while preserving the no-socket `CompanionPacketListener`. Hurt companions with hunger available, or at `foodLevel <= 16`, pause movement briefly and consume the best edible item through `ItemStack.finishUsingItem(level, self)`, so vanilla nutrition, saturation, sounds, container returns (for example stew-to-bowl) and status effects apply natively. Main-inventory stacking includes empty bowls.
- Batch 3A (`CompanionGearManager.java`, `CompanionPlayer.java`) scores weapons/tools/armor/shields through universal `ItemAttributeModifiers`, `ArmorItem`, `ShieldItem` and `DataComponents` without hardcoded item IDs. Melee scoring includes attack damage, attack speed, reach and durability; equipment swaps put the best melee weapon in `MAIN_HAND` and a shield or totem in `OFF_HAND`. Idle pickup requires `!board.busyWithCombat`, `!board.sitting`, `!board.airSurfacing` and no hostile mobs within eight blocks; only then does the companion scan nearby `ItemEntity` drops within six blocks, walk to them and pick them up.
- Batches 4A/4B add focused tests for zero-duplication transfers, best-food selection, empty-bowl consolidation, native food component/container/effect contracts, universal attribute scoring, durability/off-hand choices and idle-only pickup safety flags. Batch 4C records this architecture; Batch 4D is the separate `CHANGELOG.md` update.
- Verification evidence is remote Gradle compile/unit-test CI on PR #15 only. No independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed. Navigation/pathfinding classes, `client/`, `build.gradle` and the no-socket packet listener remain untouched. Every Java class remains at or below 250 lines and `CompanionPlayer.java` remains at or below 150 lines. PR #15 remains open, draft and unmerged.

## Closed doorway routing and exterior enclosure detours — 2026-12-27
- Batch 1A updates `TerrainContext` and `TerrainRouteBridge`: closed and open hand-openable wooden `DoorBlock`s (`door.type().canOpenByHand()`), non-iron `TrapDoorBlock`s and `FenceGateBlock`s are traversable route nodes. Iron doors/trapdoors, transparent blocks and iron bars remain blocked, as do solid stone, cobblestone, wood and glass crossings. Support, headroom, collision and diagonal corner checks remain in force.
- Batch 1B updates `VanillaPathfinder` and its test: the fallback region preserves eligible doorway states and maps iron doorway, transparent and iron-bar states to solid stone. Fallback validation accepts wall-safe exterior detours without weakening support or headroom checks.
- Batch 2 updates the focused terrain test classes. Prefix validation uses complete two-node windows and a four-node minimum. Each window selects an upcoming waypoint for which both transitions strictly reduce squared distance; unpaired trailing nodes are neither emitted nor used as waypoints. Prefix-level repeated/start-node guards reject unsafe backtracking, while valid exterior U-turns may initially increase distance to the player. Tests cover eligible closed doors/gates, rejected iron doorways and walls, the 19-node glass-room closed-door case, a complete back-wall enclosure route through the front closed wooden door, unique-node backtracking truncation, and A* iron-door rejection.
- Code/test head `06bbd8c20b010f45fff04f57cea4d0dae025d6b3` passed PR #14 CI run `53185816012` / job `164699691219`. These are remote Gradle compile/unit-test results only; no independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed. PR #14 remains open, draft and unmerged.
- Batch 3A updates only this file and `TASKS.md`; Batch 3B is the separate `CHANGELOG.md` update. Every Java class remains at or below 250 lines, `CompanionPlayer.java` remains untouched at 145 lines, `client/` isolation is unchanged, and no external dependency was added.
- Static safety follow-up (`60f322f`, `29de9ee`, `29de6c4`, `b06a7fb`, `4bdd983`): `TerrainVoxelSnapshot` retains exact captured `BlockState` metadata for asynchronous planning, including iron, open, and upper-door state. `TerrainContext` limits collision exemption to eligible doorway blocks while retaining headroom and other collision checks. Fallback prefixes use lookahead waypoints, and the existing valid long-U-turn route validation remains unchanged. Final code/test head `4bdd983dc1ce9f8671dfafd2900126d296d6ee90` passed PR #14 CI run `53187500165` / job `164705009686`.

## Glass-cell doorway recovery and long-gap sprint jumps — 2026-12-27
- Batch 1 (`d5e632ffc14182f4d384b8fdee245b904cf3b56b`) accepts open door, trapdoor and fence-gate nodes only when their state is open and collision clearance is present. Closed doors, glass and solid crossings remain rejected; diagonal fallback validation retains corner safety. Backoff decisions now distinguish deferred detour attempts and nonempty routes instead of unconditionally holding every empty route.
- Batch 2 (`465b8a8cd9f600eea6b290659b23501aa1296f77`) adds focused scheduler/context regressions, including a synthetic 19-node glass-room detour toward `{x=-43, y=63, z=67}` through a one-block open doorway, closed-door rejection and the inclusive 59/60-tick backoff boundary. This is fixture coverage, not a claim that the original live transition was reproduced.
- Batch 3 (`fe50839f90140a623dfea25bab4c9f7bc5dd11db`) gives active `TERRAIN_GAP` edges with `gapSize >= 2` (two or three empty blocks) a sprinting approach with `zza = 1.0`. Grounded flat and `dy = +1` takeoff uses the inclusive `distanceToTakeoffEdge <= 1.25` window on the approach side; short-gap, rejected-gap and landing policies remain separate.
- Batch 4 updates only this file and `TASKS.md`; Batch 5 is the separate `CHANGELOG.md` update. Every Java class remains at or below 250 lines, `CompanionPlayer.java` remains untouched at 145 lines, `client/` isolation is unchanged, and no external navigation library or dependency was added.
- Verification: Batch 1 exact-head CI run `53175462226` / job `164666935009`, Batch 2 run `53180267874` / job `164682159706`, and Batch 3 run `53180511048` / job `164682926877` passed. These are remote Gradle compile/unit-test results only. No independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed; PR #14 remains open, draft and unmerged.

## Bounded doorway detours and validated fallback prefixes — 2026-12-27
- Batch 1 (`c4f5effaf804ffc95cdefc361d1a7f4a57aa3938`) adds a walled glass-room regression with a front-door U-turn, the exact goal `{x=-45, y=63, z=69}`, more than 15 nodes and at least 20 transitions. Every emitted node and transition is checked for standing support, safe steps and glass exclusion. `TerrainAStarPathfinder.MAX_VISITED_NODES` was already `2500`; the regression did not justify changing that budget. Exact-head PR #14 CI run `53172900256` / job `164658873004` passed.
- Batch 2 (`991f58f84bc10b92d76cb33c1de814c42dcf5708`) separates `VanillaPathfinder.MAX_PARTIAL_ROUTE_NODES=48` from the existing `MAX_VISITED_NODES=2500`. Complete routes retain their full length; an incomplete route emits only its bounded prefix instead of being truncated to a best-so-far node. Tests cover 47/48/49 nodes and a synthetic doorway detour longer than 20 steps. Exact-head CI run `53173116257` / job `164659550866` passed.
- Batch 3 (`07c11f2128fbe09ed59d6720d7619cd77841061e`) makes fallback selection explicit. A complete valid route is preserved. For an incomplete route, `validatedProgressPrefix` accepts only complete two-node waypoint windows with at least four post-start nodes; every transition must pass the existing wall, glass, support and headroom checks and strictly reduce squared distance to that window's waypoint. A U-turn may therefore increase distance to the final goal temporarily while progressing toward the doorway/intermediate waypoint. Invalid or non-progressing input before four nodes is rejected; later invalid input truncates the safe prefix. Exact-head CI run `53173484320` / job `164660713554` passed. The static safety follow-up above supersedes the fixed-waypoint detail with the final lookahead-waypoint rule.
- Batch 4 updates only this file and `TASKS.md`; Batch 5 is the separate `CHANGELOG.md` update. Documentation heads require their own exact-head CI checks. Touched Java classes remain at or below 250 lines, `CompanionPlayer.java` remains untouched at 145 lines, and `client/` isolation is unchanged.
- These are remote compile/unit-test results only. No independent local Java/Gradle execution, runtime, GameTest, measured-TPS or live-game validation is claimed. PR #14 remains open, draft and unmerged.

## Ladder entry/exit and steady aquatic surface policy — 2026-12-27
- Batch 3 (`390e71935ce6348742d1d0c74e91fd40e7ab795f`) adds empty-route rising-goal ladder entry in `FollowModule`, facing the ladder with `zza = 0.98` and jump, plus guarded top exit when the ladder head is absent and a platform/leaves exit is walkable. The two predicate regressions cover entry and the reported `y = 68.7` top-exit case; exact-head PR #14 CI run `53168855508` / job `164646086859` passed.
- Batch 3B (`2b2678342a543efb584ad61c66620f433d66e498`) makes `AquaticMotionController` use the companion's own open-water column for normal, non-diving surface motion. A finite depth `< 2` with the head above water selects `STANDING`; `entity.getAirSupply() < 260` (standard maximum `300`) is the near-surface air fallback when depth is unavailable. A measured depth `>= 2` remains steady `SWIMMING`, and an eye in water does not select standing. Active diving, emergency/shore priority and the existing air `< 140` breathing exception remain separate.
- The shared standing writer clears swimming/sprint/jump inputs and resets surface-pose hysteresis. Normal surface/bob paths no longer request a jump on every tick; the `< 140` breathing path retains its explicit upward/jump handling. Focused tests cover `259` versus `260`, depth `1.99` versus `2.0`, head submersion, invalid depths and the breathing boundary. Final Batch 3B code/test head `2b2678342a543efb584ad61c66620f433d66e498` passed PR #14 CI run `53169750540` / job `164648966012`.
- These are remote compile/unit-test results only. No independent local test execution, runtime, GameTest, measured-TPS or live-game validation is claimed. Batch 4 changes only this file and `TASKS.md`; Batch 5 is the separate `CHANGELOG.md` update. Final documentation-head CI is checked separately, and PR #14 remains open and unmerged.

## Automatic stall x-ray telemetry — 2026-12-27
- This section supersedes conflicting earlier stall/diagnostic entries below; the terrain movement history is retained. No runtime behavior is claimed verified by documentation alone.
- While `FollowModule` is actively following outside a proximity hold, `TerrainMoveControl` keeps an independent five-observation `StallWindow` per companion UUID. A window emits only when squared displacement from its anchor is strictly `< 0.0025` (less than `0.05` blocks); movement at or above that threshold, a non-consecutive tick, or a route/lifecycle reset starts a new window. Emission is rate-limited to at most once per `10` ticks.
- The active route context supplies only `stairStep`, `wallSlide`, `terrainGap`, `followWalk`, `recovery`, or `routeEmpty`. Tracking occurs after the normal follow-route tick and is suppressed for proximity holds and other early-return paths; cancellation, proximity/route resets, air control and ladder handling clear the companion window and branch state.
- `DebugLogger.StallXray` is an immutable snapshot emitted through `CompanionDebugEvents.trace("STALL_XRAY", ...)`. It contains `companion`, exact unrounded `pos` coordinates, `nextNode`, `goal`, `branch`, registry IDs for `frontBlock`, `belowBlock` and `headBlock` (`unloaded` when appropriate), `hColl`, `onGround`, and `inputs(zza, xxa, jump, sprint)`.
- Focused tests cover the fifth observation, the strict displacement boundary, tick gaps, the ten-tick rate limit, the follow/proximity gate, every diagnostic field, listener emission and fractional-coordinate preservation. Touched Java classes remain at or below 250 lines; `client/` isolation and protected companion/aquatic/pathfinding files are unchanged.
- The final documentation head is checked separately on PR #14. PR #14 remains open and unmerged; no runtime, GameTest, measured-TPS, live-game, or merge claim is made.

## Stable water goals, crowded corners and multi-flight stairs — 2026-12-27 (historical, superseded above)
- This section supersedes conflicting earlier water-goal, wall-slide and stair-transition entries below. The reported telemetry was not independently reproduced.
- `TerrainRouteBridge` treats entity water state or water at the target feet/below as a water target and pins its goal Y to `floor(targetY - 0.5)`. Thus `62.6` and `63.1` produce the same water-surface base while dry targets keep normal ground-goal resolution.
- `TerrainMoveControl` requires horizontal collision, no permitted jump, finite `speedSquared <= 0.025` and forward progress `< 0.04` blocks/tick before wall slide. It probes both sides and writes open-side `xxa = ±0.85`, with forward input, jump and sprint disabled; glass-wall corner cutting remains prohibited.
- `TerrainContext` validates stair/full-block support transitions at `dy = -1, 0, +1` with body and headroom checks. `TerrainAStarPathfinder` routes through standable feet nodes and excludes intermediate stair-support nodes, covering ascending and descending `1st Stair -> Platform -> 2nd Stair` routes.
- Valid cardinal stair/platform steps are handled before `TERRAIN_GAP`; the land path faces the next node center with `xxa = 0` and `zza = 0.98`. Entering the next block releases the early return so FollowModule node advancement remains intact.
- Focused regressions cover water bobbing, `0.003..0.015` crowded speed-squared values, exact ascending/descending routes, headroom rejection and non-gap stair steps. Code/test head `4d300e4` passed PR #14 Actions run `53160824394` / job `164620750027`; the final documentation head is checked separately.
- CI is compile/unit-test evidence only. No runtime, GameTest, measured-TPS, live-game, or merge claim is made.

## Stall-gated wall slide and stair landing — 2026-12-27 (historical, superseded above)
- This section supplements the earlier terrain movement records without changing route selection, aquatic control, or the glass-wall corner-cutting prohibition.
- `TerrainMoveControl` permits wall slide only with horizontal collision, no permitted jump, and stalled horizontal motion (`speedSquared <= 0.0025`). It probes both sides of the player bounding box and writes `xxa = +0.75` for an open left side or `xxa = -0.75` for an open right side; forward input is zero and jump/sprint are disabled on that tick.
- For a grounded cardinal one-block stair rise that passes `TerrainContext.canStep` and the stair support/transition checks, `tickEdge` faces the next node and uses `FollowModule.walk` with `zza = 0.98`. The stair throttle helper returns `1.0` outside the grounded stair case, and the existing gap landing damping policy remains separate.
- `TerrainMoveControlTest` covers the wall-slide gate, both open-side signs, the blocked-side result, and the `0.98`/`1.0` stair throttle boundaries. Code/test head `77ce6a3` passed PR #14 Actions run `53154151750` / job `164599858466`.
- The earlier Batch C checks for `0.55` versus `0.5501`, blocked/crowded landings, and genuine rises remain open validation items. Batch 7 updates only this architecture record and `TASKS.md`; Batch 8 keeps `CHANGELOG.md` separate. No runtime, GameTest, measured-TPS, live-game, or merge claim is made.

## Four physical edge-case fixes — 2026-12-27
- This section supersedes conflicting earlier shallow-water, surface-bob, stair-transition and diagonal-step entries below.
- `AquaticMotionController` gates horizontal swimming in shallow pockets on two vertical fluid/open positions plus lateral head clearance. Target water/surface state uses a `0.55`-block deadband and three-sample confirmation so player bobbing cannot flicker swimming poses.
- `TerrainContext.canStep` and `canDiagonalStep` require both signed orthogonal side columns to be loaded and fully passable for diagonal moves. `isStairTransition` recognizes full-block/stair entry and exit without making stairs passable air; `LeavesBlock` remains walkable.
- `TerrainMoveControl` uses those transition checks for safe bottom entry and top exit, and ignores `<= 0.55`-block target vertical bobbing only for elevation-jump decisions while preserving collision, crowding and real stair-rise guards.
- Focused tests cover shallow walls, bobbing hysteresis, diagonal glass corners, stair transitions and threshold boundaries. Exact-head PR #14 CI is reported separately; no new runtime, GameTest, measured-TPS or merge claim is made.

## Four aquatic and terrain safety fixes — 2026-12-27
- This section supersedes conflicting earlier active-diving, surface-target, shoreline and terrain queued-step entries below.
- `AquaticMotionController` requires a genuinely submerged target and `targetY < selfY - 1.8` for `shouldDive`; direction-only steering cannot establish a dive. Surface-target classification is `inWater && !underWater`, separately from the shallow surface-bob depth policy.
- Air supply `< 140` selects surface breathing with `vy >= 0.14`, except for dry targets and the released-magma path; emergency and magma intents retain priority. The shore-hop path retains `vy = 0.42`, horizontal carry of at least `0.16` blocks/tick toward the dry bank, and open `SHORT_GRASS`/`TALL_GRASS` bank checks.
- `TerrainContext` recognizes stairs and bottom slabs as partial walkable support and `BushBlock` vegetation as passable air while retaining loaded, hazard and fluid guards. `LeavesBlock` remains walkable and is not made passable.
- `TerrainMoveControl` limits consecutive stair rises to one cardinal step with takeoff/landing body-clearance and collision checks.
- `TerrainRouteBridge` emits a queued direct advance only while async work is pending and the route is empty. The immediate cardinal step must be loaded, passable, body-clear and supported through `canWalkOn`; glass walls, unsupported positions and invalid destinations are suppressed. Snapshot scheduling and A* policy are unchanged.
- Focused tests cover low air, surface/deep targets, vegetated shoreline carry, stairs, bottom slabs, consecutive steps, leaves and valid/glass/unsupported queued steps. Exact-head PR #14 CI is the compile/unit-test gate; no local Java/Gradle test, runtime, GameTest, measured-TPS or merge claim is made.

## Multi-companion pacing and active aquatic diving — 2026-12-27
- This section supersedes conflicting earlier one-aquatic-search, four-snapshot and surface-bob entries below. `AquaticRouteBridge` now permits at most `4` aquatic A* searches per server tick using a cyclic four-UUID window and per-tick duplicate denial. A denied search is queued; only an empty/exhausted route may use the guarded one-block steering fallback, with loaded-node and line/clearance checks.
- `AsyncTerrainPlanner` remains the sole authoritative terrain snapshot budget, now at most `8` claims per server tick. `TerrainRouteBridge` uses the corresponding eight-UUID cyclic window, removes cancelled owners, and preserves the existing per-companion `(serverTick + entityId) % 4` search slots and `60`-tick unreachable backoff.
- `AquaticMotionController` treats genuinely submerged targets and downward active steering as diving: surface bob is suppressed, underwater pose and bounded vertical speed are used, and dry-land motion remains guarded. Surface-target classification no longer treats an underwater player as a shallow surface target.
- Focused scheduler, queued-step and active-dive regression sources are included. Static parser, whitespace, client-isolation and 250-line checks pass across all `132` Java sources; `CompanionPlayer.java` remains `145` lines. Exact-head PR #14 CI is the compile/unit-test gate. No local Java/Gradle test, runtime, GameTest, measured-TPS or merge claim is made.

## Aquatic global pacing and shoreline hardening — 2026-12-27
- This section supersedes conflicting earlier aquatic search-budget, partial-route and shore-distance entries below.
- `AquaticRouteBridge` keeps an ordered UUID owner registry and cyclic cursor. `claimSearch` permits at most one aquatic A* search per server tick across all companions; reset, no-mode and invalid-goal paths unregister owners, and a backward tick starts a fresh cycle.
- A valid, unexhausted route for the current goal defers refresh for at least `12` ticks. Failed routes retain the `10`-tick failed-route refresh policy, and exhausted routes can continue toward the target subject to the same global budget. Goal changes bypass the active-route cooldown.
- `AquaticAStarPathfinder` caps normal and magma searches at `320` visited nodes. On exhaustion it selects the best discovered node, including open nodes, and reconstructs a contiguous parent route toward the requested target.
- `AquaticMotionController` retains supported dry-land `SHORE_EXIT` arming at finite nonnegative target distances greater than `3.5` blocks; water, grounding and supported-exit checks remain required, while invalid distances and unsupported exits are rejected.
- Focused tests cover cyclic rotation, duplicate denial, the 12-tick boundary, wide-lake/river partial routes, and far supported shoreline exits. Touched Java classes remain ≤250 lines; `CompanionPlayer.java` remains untouched at 145 lines and protected paths/`client/` are unchanged.
- The live target remains `aquaticMs < 1.0 ms` for 100 companions entering water together and requires live verification. Exact-head CI on PR #14 is the compile/test gate and its result is reported separately; no local Java/Gradle test, runtime, GameTest or merge claim is made.

## Follow continuity, safe jumps, and horizon locks — 2026-12-27
- This section supersedes conflicting earlier exact-goal, one-snapshot-per-tick and two-UUID entries. `FollowModule` uses `FollowRangePolicy.MAX_RANGE` (`1000.0`) for its range gate and rejects non-finite distances while retaining the existing water exception.
- `TerrainRouteBridge` keeps a pending async request across small resolved-goal changes only while its submitted goal remains within `6.0` blocks (`goal.distSqr(result.goal()) <= 36.0`). Larger changes cancel it; stale completed results force a fresh search instead of leaving the companion waiting.
- Ordinary step/collision jumps require block-backed solid support or obstacle evidence and body clearance. Entity-only horizontal collisions never qualify; intentional gap takeoff remains in `TerrainMoveControl.tickEdge` with its existing limits.
- `MacroHorizonPlanner` retains a valid locked waypoint only while it remains within an inclusive `45°` cone of the current player direction. Strict progress, arrival and `40`-tick hold checks remain unchanged.
- `AsyncTerrainPlanner` owns the single global budget of `4` snapshot claims per server tick. `TerrainRouteBridge` supplies a round-robin four-UUID cursor and does not maintain a second authoritative budget.

## Fair companion snapshots and 1000-block macro horizon — 2026-12-27
- This section supersedes conflicting earlier `48x24x48`, one-snapshot-per-tick, `128`-block, `22`-block and `±2` surface-scan entries below. `TerrainRouteBridge` keeps an ordered companion-UUID registry and a persistent cursor over cyclic four-UUID turns, while `AsyncTerrainPlanner` enforces at most four snapshot claims per server tick. A missed request does not block later ticks; cancellation and owner/level changes unregister the old owner, and a backward tick starts a fresh cycle without discarding the registry. Existing asynchronous polling, fallback restrictions and `60`-tick backoff remain intact.
- `TerrainVoxelSnapshot` now captures `64x32x64` voxels with origin `center + (-32,-16,-32)`: horizontal inclusive bounds are `[-32,+31]` and vertical bounds are `[-16,+15]`. Out-of-volume positions remain unloaded and collision-safe; workers still receive no live world access.
- `FollowRangePolicy` centralizes `MAX_RANGE = 1000.0`, the `16–20` waypoint band, nearest-first `±4` surface-scan offsets and the separate two-block maximum single-step height rule. `FollowModule`, `MacroHorizonPlanner` and `TerrainRouteBridge` call this policy directly. Macro candidates must still strictly reduce horizontal and 3D distance, reject loop-back/unsafe steps and hold safely beyond range or at unloaded terrain.
- The bridge applies the range policy before goal resolution and uses the shared surface scan for initial-spawn alignment. Focused tests cover 74-companion rotation, snapshot bounds, `256/1000`-block horizons, ground snapping and height rejection. CI is only a compile/build gate; no new runtime, GameTest or measured-TPS claim is made.

## Asynchronous terrain snapshots and global budgets — 2026-12-27
- This section supersedes conflicting earlier synchronous-A*, `30`-tick-backoff and fallback-pacing entries below. `TerrainVoxelSnapshot` captures an immutable `48x24x48` volume on the server thread with packed terrain flags, support/collision data and a snapshot-only `TerrainContext.Access`; workers receive no live `ServerLevel` or world-call capability.
- `AsyncTerrainPlanner` owns two named daemon workers and a bounded queue. Each companion UUID has an `AtomicReference` for its latest completed immutable result, polled without blocking. Its single `globalSnapshotTick` budget permits four snapshot claims per server tick across all companions; other companions poll existing routes or wait.
- `TerrainRouteBridge` applies only current results within the `6.0`-block goal tolerance and revalidates route support. Active routes require at least two nodes and `stallTicks < 8`; movement refresh has a `12`-tick minimum cooldown while requests are in flight. Unreachable backoff is `60` ticks, preserved across `<4`-block goal shifts, and its transition is logged only on entry.
- The existing `VanillaPathfinder` fallback remains on the server thread only after a successful empty asynchronous A* result, with no active parkour/elevated-parkour route and no active backoff. `globalFallbackTick` allows at most one fallback invocation per server tick. Existing goal resolution and support checks remain server-thread operations; this is not a claim that every terrain query is asynchronous.
- Focused snapshot, worker, global-budget, route-activity and fallback-guard tests were added. CI is only a compile/unit-test gate; no `20.0 TPS`, `0.00 ms`, runtime, GameTest or merge guarantee is claimed.

## Long-range, backoff, shore-exit and PERF corrections — 2026-12-27
- `MacroHorizonPlanner` accepts only forward horizon candidates in the `16–22` block band. Both horizontal and full 3D distance to the player must strictly decrease; backward, sideways and loop-back candidates are rejected, and an existing lock is revalidated as the player or companion moves. If no safe forward candidate exists, the planner holds instead of inventing a reverse waypoint.
- `TerrainRouteBridge` preserves the original failed goal and the full `30`-tick unreachable backoff while `goal.distManhattan(lastFailedGoal) < 4`; minor player movement cannot trigger another A* or fallback search. The next one or two active land-route nodes are checked with `TerrainContext.canWalkOn`, and broken support clears the route and forces immediate replanning.
- `AquaticMotionController` chooses either the vanilla shore jump or the collision hop, never both, and does not apply the `0.42` hop while rising faster than `0.15`. `SHORE_EXIT` upward velocity is capped at `0.42`. `AquaticRouteBridge` suppresses proximity hold without querying its supplier when an aquatic companion has a dry-land target, allowing narrow cave exits to continue routing.
- `navigation/DebugLogger.java` collects `System.nanoTime()` measurements around the complete follow tick, terrain route, A*, fallback and aquatic route. `FollowModule` closes every tick through `finally`, including early returns and exceptions. The existing `CompanionDebugEvents` System Log listener receives `PERF | totalMs=... | terrainMs=... | astarMs=... | vanillaMs=... | aquaticMs=... | companions=...` every 20 server ticks and immediately when accumulated tick time exceeds `8.0 ms`.
- Focused tests cover horizon direction/distance, backoff boundaries, broken support, shore velocity and dry-target short-circuiting, plus PERF formatting, companion counts and emission thresholds. Every Java class remains at most 250 lines; `CompanionPlayer.java` remains untouched at 145 lines and protected paths and `client/` isolation are unchanged. Exact-head CI on PR #14 is the compile/unit-test gate and its result is reported separately; no runtime, GameTest, measured-TPS or merge claim is made.

## Terrain multi-companion stress fixes — 2026-12-27
- `TerrainRouteBridge` paces new A* and fallback searches with the per-companion `(serverTick + entityId) % 4 == 0` slot; only the initial empty-route spawn search bypasses the slot. Null, empty, or singleton A* and fallback results activate a `30`-tick unreachable-target backoff only when no movement progress occurred; goal changes, progress, and cancellation release it.
- `TerrainAStarPathfinder` rejects diagonal gap edges when both horizontal components are nonzero and `abs(dx) + abs(dz) > 3`; `(2,0,2)` is rejected while `(2,0,0)`, `(3,0,0)`, and `(2,0,1)` remain eligible. Cardinal gaps remain supported.
- Ledge takeoff uses an inclusive `0.30`-block horizontal window before the directional leading edge. `TerrainMoveControl` forces sprint for that takeoff and retains the existing airborne and long-gap sprint policy.
- Focused tests cover companion slots, backoff boundaries, diagonal filtering, and ledge/sprint boundaries. Touched Java classes remain at most 250 lines; `CompanionPlayer` remains untouched at 145 lines and client isolation is unchanged. Exact-head CI on PR #14 is the compile/unit-test gate and its result is reported separately. No local build, runtime, GameTest, measured TPS, or merge claim is made.

## Aquatic gameplay corrections — 2026-12-27
- This section supersedes conflicting earlier surface-bob, underwater-node, vertical-facing and `+8` magma-refill entries below.
- Surface bobbing is target-driven for finite open-surface depth in `[0.0, 2.0)` and horizontal distance `<=6.0`, including submerged and jump-apex companions. The bob writer forces `Pose.STANDING`, no swimming, `aiSwimming=false`, `aiStandingUnderwater=true` and `setJumping(true)`; standing/bob flags retain the state until a `>=2.0`-deep or dry-land target releases it.
- A water node with a non-passable block above uses a floor-level `node.getY()+0.06` steering target. Upward velocity is clamped to zero above `node.getY()+0.12`; final water nodes use a `0.45` horizontal anti-orbit deadzone. Grounded dry cave targets within `2.5` blocks on a supported water exit arm `SHORE_EXIT` with jumping and forward drive.
- Horizontal steering/look vectors with squared distance `<0.1225` freeze body/head yaw instead of recomputing an unstable horizontal angle, while vertical steering retains the bounded `±0.16` motion. Proximity hold is bypassed for these vertical columns.
- Locked magma oxygen refill is now `min(maxAir, air + 2)` per tick. Focused aquatic tests cover the new boundaries; every touched Java class remains at most 250 lines. Exact-head CI on PR #14 is the compile/unit-test gate and its result is reported separately; no runtime, GameTest or merge claim is made.

## Follow and magma failure fixes — 2026-12-27
- This section supersedes conflicting earlier proximity, ascending-gap and magma-oxygen entries below.
- `FollowModule` invokes proximity hold only while grounded and outside an active terrain gap/ledge jump. The supplier is short-circuited while airborne or on an active gap, so inputs are not cleared until solid landing and route advancement.
- `TerrainAStarPathfinder` rejects merged edges when `dy >= 1` and `max(abs(dx), abs(dz)) > 2`; flat gaps and shorter ascending edges remain eligible.
- Magma-only oxygen selection uses `air <= max(150, requiredAirTicks(dist) + 40)` without changing ordinary surface/life-vest thresholds.
- `MAGMA_OXYGEN` approaches the destination with forward sprint input, sprint-swim velocity limiting, destination facing and Shift released. The inclusive `0.55` lock restores crouching, Shift and player-eye facing; eligible locked ticks refill by `min(maxAir, air + 2)` instead of instant full refill. `MAGMA_COOP` remains separate.
- Focused follow, pathfinder and aquatic tests cover the new boundaries. Code/test head `04bc910` passed PR #14 Actions run `53059503496` / job `164300767408`; final documentation-head CI is checked separately. No local build, runtime, GameTest, full entity integration or merge is claimed.

## Terrain parkour motion and route pacing — 2026-12-27
- This section supersedes conflicting earlier terrain gap and fallback entries below.
- `TerrainMoveControl` owns gap-edge movement. Short gaps sprint in the `<=0.9` takeoff window and every gap edge sprints while airborne. `GAP_DAMPING` requires horizontal distance `<=0.45` from the landing node center and `y >= landingNode.getY() - 0.15`; gap-interior velocity is not damped.
- `TerrainRouteBridge` suppresses `VanillaPathfinder` fallback for valid parkour routes and elevated parkour support with at least two deep-drop sides. Other water and special-block fallback behavior remains intact. A fallback deferred by a same-tick search is reported as `fallback-deferred`, not `fallback`.
- Replanning uses a `16`-tick cooldown for targets more than `20` blocks away and suppresses target-movement-only refreshes for valid progressing far routes. `TerrainAStarPathfinder` accepts an expansion budget; the bridge permits one search per tick and defers fallback until a tick without search.
- Focused tests cover takeoff sprint, landing-center damping, parkour fallback suppression, distance cooldown, fallback pacing and expansion budgets. Code/test head `af406bc` passed PR #14 Actions run `53056438887` / job `164290752595`; final documentation-head CI is checked separately. Local compilation/tests, runtime, GameTest, full entity integration, TPS measurement and merging are not claimed.

## Aquatic surface-bob and breathing hardening — 2026-12-27
- This section supersedes conflicting earlier surface-bob and Water Breathing entries below.
- `AquaticMotionController.shouldSurfaceBob(...)` accepts water at the companion's feet or `feet.below()` as a fallback when `isInWater()` flickers false. The target must be in water with finite open-surface depth in `[0.0, 2.0)` and horizontal distance `<=6.0`; depth `>=2.0`, no open surface, excessive range, or a dry-land target releases the bob.
- The bob writer retains `Pose.STANDING`, `setSwimming(false)`, `aiSwimming=false`, `aiStandingUnderwater=true`, and `setJumping(shouldSurfaceBobJump(self))`; vertical jump ascent is preserved. `AquaticRouteBridge` bypasses proximity hold without invoking its supplier and synchronizes the bob flags.
- `AquaticHazardAndAir.tick` clears air state and returns `null` for Water Breathing duration `>100` when no valid cooperative magma target applies. The exemption is tied to the same valid `coop` target used for `MAGMA_COOP`; cooperative magma handling and magma release code are unchanged.
- Focused tests cover fallback water evidence, depth/range edges, proximity short-circuiting, and duration `100`/`101` with the cooperative exception. Code/test head `d0ba289` passed PR #14 Actions run `53053888647` / job `164282515512`; the final documentation-head CI is checked separately. Local compilation/tests, runtime, GameTest, full entity integration and merging are not claimed.

## System Log telemetry — 2026-12-27
- `CompanionDebugEvents` owns the optional system-log gate, loader-neutral tick supplier, StackWalker call-site resolution, transition/heartbeat records, and complete throwable/cause formatting. Trace records use `[T=<tick>] [<classPath>#<method>] <decision> | <details>`.
- `CompanionSystemLog` wraps every module tick with before/after snapshots of the fourteen blackboard state fields. Changed fields produce exact `[BLACKBOARD_DIFF]` records; an uncaught module `RuntimeException` is traced with its full chain and rethrown as the same instance. Hurt records include source msgId, amount, air, pose, position, velocity and movement inputs.
- `CompanionDebugLog` retains the newest 2500 lines. `CompanionDebugScreen` provides the `System Log: ON/OFF` toggle and synchronizes the three public volatile gates; the existing debug listener registration is reused.
- Follow, terrain, door and aquatic controllers emit immediate transition/event records and five-tick heartbeats. Aquatic records include hazard/air intents, route mode/goal/node/depth, surface bob, magma lock/release, shore exit, pose, position, velocity and inputs. No dependency or build-file change is part of this telemetry.
- Focused tests cover call-site/format, exception chains, blackboard diffs, module crash rethrow, 2500-line retention and toggle synchronization. Java class limits remain enforced.

## Aquatic surgical hardening follow-up — 2026-12-27
- This section supersedes conflicting earlier aquatic routing, surface-air, hazard and underwater-pose entries below.
- `AquaticRouteBridge` retains the existing route limits and cooldowns; `f943056` aligns magma stand bottom-center routing and separate line-of-sight centers without changing progression or refresh policy.
- `AquaticMotionController` (`d228a48`, `2dbcc11`) requires position Y at or above the stand before the inclusive `0.55` horizontal lock. Direct X/Z locking retains downward `-0.06` velocity, crouching and Shift, and uses public `moveTo(...)` with the current yaw/pitch for position synchronization. The earlier protected `reapplyPosition()` call was corrected after CI. The zero/invalid/non-node horizontal-less facing guard is retained (`7a9c692`); no route, speed or cooldown limit changed.
- `AquaticHazardAndAir` excludes actual magma blocks and downward bubbles from generic `Kind.HAZARD` side escape. Unrelated thermal hazards (lava, fire and cactus) retain bounded escape behavior; active magma remains handled only by `MAGMA_OXYGEN` and `MAGMA_COOP`.
- `AquaticMotionController` tracks magma-intent release. On the first non-magma tick it clears Shift/jump and `aiMagmaLock`, releases the shore latch, sets swimming/`Pose.SWIMMING`, and forces one 3D underwater node-following tick before normal policy resumes; no magma side-step or spin escape is generated.
- Surface bobbing uses `AquaticEmergencyPolicy.depth(target, access)`: with the companion in water, target in water, horizontal distance at most `6.0` and finite depth in `[0.0, 2.0)`, it preserves standing/no-swimming flags and jumps while submerged or at fluid height `>=0.15`. At depth `>=2.0` or no open surface, jump is released and route, hold and node selection use the same underwater classification.
- `AquaticPoseAndTravel` (`5bb0755`) applies the horizontal bobbing cap only for a surface-bob predicate with a standing, non-swimming, non-shore-exit and non-Shift state. Magma lock remains the first velocity policy; `capBobbing` preserves vertical velocity, including jump ascent.
- The existing `CompanionBlackboard.aiMagmaLock` shared-state field and reset are retained for cross-module lock visibility. Since `42b0207`, this follow-up has not modified `CompanionPlayer.java`, `FollowModule.java`, `client/`, or build files.
- Static parser, whitespace, scope and line-limit checks cover 118 Java sources with a maximum of 250 lines; `CompanionPlayer.java` remains 142 lines. Code/test head `3c8f241` passed PR #14 Actions run `53045430382` / job `164254779596` (Build mod and JAR upload). The documentation-only head is checked separately and its exact-head run is reported in the final handoff. Local compilation/tests, runtime, GameTest, full entity integration and merging are not claimed.

## Aquatic surgical motion and continuous routing — 2026-12-27
- This section supersedes conflicting earlier aquatic routing, surface-air and underwater-pose entries below.
- Aquatic A* retains `MAX_VISITED_NODES=4000` for normal routing. Per-companion/dimension magma lookups are cached for 15 ticks; only the three closest line-of-sight candidates are route-tested with `MAGMA_MAX_VISITED_NODES=1500` and `MAGMA_CANDIDATE_LIMIT=3`.
- `AquaticRouteBridge` throttles empty, partial/failed and start-only recalculation to at least 10 ticks. Target movement strictly greater than 2.5 blocks overrides cooldown; partial routes and remaining F9 snapshots are retained while waiting, and valid exhausted segments still continue toward the original target.
- Cooperative and oxygen magma stands are restricted to `magma.above()` with no side/diagonal fallback. Downward-bubble columns are permitted only for that direct magma terminal stand, in both target validation and candidates.
- Magma locking uses a `1.5` approach distance, inclusive horizontal `0.55` capture radius and magma-specific `0.35` center pull. Hazard escapes are suppressed during active magma refill or cooperative magma handling, including the target bubble column. At capture, X/Z lock directly to the magma block's horizontal center, horizontal velocity and inputs are zero, vertical velocity is at most `-0.06`, the pose is crouching, Shift is enabled, and jump/sprint are disabled. A present target is faced smoothly at its eye position; magma-center facing and targetless invented facing are removed.
- Air selection uses `requiredAirTicks(dist)=clamp(ceil(dist*10.0)+50,45,240)` and triggers at `airSupply<=requiredAirTicks(dist)`. The current 3D eye distance is recomputed while the destination is cached. The nearest reachable line-of-sight magma and the same-column open-surface alternative at most 2.5 blocks above are compared; Water Breathing depth timing, refill to `maxAir`, and normal routing without a destination are preserved. `findAirEscape`/`surfaceAir` remain removed.
- Surface bobbing applies whenever the companion is in water and a water-surface target is within 6 horizontal blocks, including while the companion's eyes are underwater and rising. It bypasses proximity hold, preserves standing/no-swimming pose and blackboard flags, and jumps while submerged or when fluid height is at least `0.15`; emergency handling retains priority. Surface-target routes may include a clear one-block `waterSurface.above()` air node, and bobbing preserves unclamped jump ascent instead of applying the `[-0.02, 0.02]` clamp. A target that becomes underwater exits bobbing and restores underwater 3D node following.
- Focused aquatic regressions and static syntax, line-limit and scope checks are included. Exact-head CI on PR #14 is the compile/unit-test gate; local compilation/tests, runtime, GameTest and merging are not claimed.

## Aquatic bounded routing, deep-water refill and cooperative magma — 2026-12-27
- `AquaticAStarPathfinder` and `AquaticRouteBridge` use full step-by-step 3D A* routes instead of the former direct-route shortcut. The limits are `HORIZONTAL_RADIUS=24`, `VERTICAL_RADIUS=32` and `MAX_VISITED_NODES=2000`; exterior goals are projected to a clamped boundary goal and `bestSoFar` reconstructs continuous partial progress toward the player.
- Every remaining route node is published through `CompanionDebugEvents` for the existing F9 renderer. Failed or exhausted routes hold instead of falling back to a direct target shortcut.
- Supported dry exits accept clear feet with solid support, including one-block-tall dry tunnels. The aquatic handoff retains `Pose.SWIMMING`, `setSwimming(true)` and `jumping=false` in the tunnel.
- Deep-water surface refill is allowed only when the companion or target is within `3.0` vertical blocks of the candidate open surface. Otherwise low air (`<=45`) or insufficient Water Breathing uses only reachable, visible magma within `12` blocks: `MAGMA_BLOCK`, two clear water blocks above it and `clearLine` from the companion eye to `magmaPos.above()`.
- Magma oxygen arrival holds `Pose.STANDING` plus Shift until `airSupply >= maxAir`. Cooperative magma following is a separate `MAGMA_COOP` intent: a standing/crouching underwater target suppresses flight from its adjacent magma, and the companion approaches a clear standing column with standing plus Shift. Underwater waypoints receive center-pull alignment throughout motion.
- Focused aquatic tests cover routes, projection, dry tunnels, surface/magma policy and waypoint helpers. Static syntax, line-limit and scope audits pass; every Java class is ≤250 lines and `CompanionPlayer.java` remains untouched at 142 lines. Local compilation, tests, GameTest, runtime validation and merging are not claimed; exact-head CI on PR #14 is the compile/unit-test gate.

## Aquatic Phase 3 — Node-centered steering follow-up — 2026-12-27
- `AquaticRouteBridge` keeps the active water-node center as its baseline steering target and, only for eligible non-shore/non-tight-turn segments, selects the farthest clear-line look-ahead water-node center within `nodeIndex..nodeIndex+2`. Existing route progression, goal resolution and emergency/shore ordering are unchanged.
- `AquaticMotionController` derives desired horizontal velocity from the normalized 3D vector toward the selected node center and damps the off-axis component to 20% before the existing horizontal cap. Underwater vertical speed now uses `clamp(direction.y * 0.14, -0.16, 0.16)` instead of the binary full-cap ascent.
- The near/far non-sprint caps (`0.06`/`0.09`), swimming pose and jump suppression, shoreline/emergency precedence and `client/` isolation remain intact. Focused coverage was added to `AquaticMotionControllerTest` and `AquaticRouteBridgeTest`; exact-head CI is reported separately, with no GameTest, runtime or merge claim.

## Aquatic Phase 3 — 2026-12-27
- `AquaticRouteBridge` is the aquatic entry point: hazard/air emergency intents precede the supported shore latch, proximity hold and bounded `AquaticAStarPathfinder` route steering. Goals distinguish underwater, top-water and dry/airborne targets; refresh uses 15 ticks, 2.5-block target movement and stalled-progress detection.
- `AquaticMotionController` owns aquatic entity motion while `AquaticPoseAndTravel` owns surface/deep-dive pose hysteresis, input caps and swimming-jump suppression. `AquaticTravelController` applies the ascent cap around vanilla travel. `FollowModule` delegates aquatic work to the bridge and retains the existing land/terrain/door/ladder route pipeline; `CompanionPlayer` uses the new travel hooks.
- `FollowPathEvaluator` now implements `AquaticContext.Access` for the remaining land evaluator contract instead of the legacy water graph. `FollowTraversal` and `VanillaPathfinder` share the context's feet/below target-water classification. After the rewiring reference audit, the explicit 19-production/20-test legacy cleanup allowlist was applied; no protected terrain, door/ladder, renderer, client or build file was included.
- Focused coverage: `AquaticRouteBridgeTest`, `AquaticPoseAndTravelTest` and the expanded `AquaticContextTest`. All Java classes remain ≤250 lines and `CompanionPlayer` ≤150. Protected terrain, door/ladder, `DebugWorldRenderer`, `client/` and `build.gradle` files are unchanged. Local compilation, tests, GameTest and runtime validation are not claimed; exact-head CI is the compile/unit-test gate and PR #14 remains draft/unmerged.

## Aquatic Phase 2 — 2026-12-27
- `AquaticMotionController` — the sole aquatic entity input/pose writer. It gives hazard/air intents priority over the supported shoreline latch and normal motion; keeps level dry-target surface swimming at `Pose.SWIMMING`, `jumping=false` and `vy` in `[-0.02, 0.02]`; applies the standing collision-only shoreline hop; and separates horizontal non-sprint caps (`0.06` near/`0.09` far) from deep-dive and `0.16` upward-ascent limits.
- `AquaticHazardAndAir` — returns hazard/air intents without writing entity inputs. It owns low-air (`<=45`) and full-supply recovery, depth-based Water Breathing interruption, bounded `findAirEscape` routing, and magma/downward-bubble approach/underfoot crouch/Shift protection with nearest safe horizontal water escapes.
- Added focused `AquaticMotionControllerTest` and `AquaticHazardAndAirTest`. Phase 3 wiring remains later work; FollowModule, legacy water/air/magma controllers, terrain, door/ladder, CompanionPlayer and client files are unchanged. Exact-head CI is reported separately; no merge or runtime validation is claimed.

## Aquatic Phase 1 — 2026-12-27
- `AquaticContext` — server-side water, surface, shoreline, bubble, hazard and swim-box queries with 20-TPS costs (`SWIM_ONE_BLOCK_COST = 20.0 / 2.20`, `SPRINT_SWIM_COST = 20.0 / 5.612`), wall/shore penalties and `0.09`/`0.06`/`0.16` speed constants.
- `AquaticAStarPathfinder` — bounded deterministic 3D A* (`MAX_VISITED_NODES=1500`, `HORIZONTAL_RADIUS=16`, `VERTICAL_RADIUS=24`) unifying six-axis water, corner-safe diagonals and same-Y/Y+1 supported shore exits; includes clear-line direct routing, bounded open-surface air escape and horizon-exterior `bestSoFar` fallback.
- Added focused `AquaticContextTest` and `AquaticAStarPathfinderTest`; no FollowModule, legacy water, terrain, door/ladder, CompanionPlayer or client file was changed. Phase 1 does not wire the new engine into legacy controllers.

## Terrain Phase 3 — 2026-12-27
- `TerrainRouteBridge` — immediate hitbox-corner goal resolution, bounded terrain-route selection with vanilla fallback for special blocks, debug route publication and guarded gap-edge execution.
- `FollowModule` delegates land route updates and terrain gap execution to the bridge while retaining its existing door, ladder, narrow-passage, downhill and proximity paths. `DebugWorldRenderer` draws qualifying step/gap segments as 12-segment orange parabolic arcs and leaves flat walking segments straight.
- Added `TerrainRouteBridgeTest` and `DebugWorldRendererTest`. Protected water/air/magma/door/ladder systems and Phase 1/2 terrain files are unchanged; all Java classes remain within their line caps. Exact-head PR #13 CI is reported separately.
- Surgical gap policy — retained the grounded active-gap advance guard. One-block cardinal `dist=2` uses non-sprinting `0.75F` approach and `0.85F` take-off at `0.32`; `dist=3` cardinal and `(2,1)`/`(1,2)`/`(2,2)` diagonal leaps use sprinting `1.0F` approach/take-off at `0.35`; cardinal `dist=4` uses sprinting `1.0F` at `0.42`. Affected leaps retain the `0.65`-block landing radius and `0.55` horizontal-only damping; protected systems and Phase 1/2 terrain files are untouched.

## Terrain Phase 2 — 2026-12-27
- `StepAndParkourEvaluator` — cardinal one-block traverse/ascend/descend edges, gap-validated cardinal jumps at `dist=2..4`, and signed multi-block diagonal leaps with take-off, trajectory, landing-support and shoulder checks.
- `TerrainAStarPathfinder` — deterministic server-side bounded A* over `TerrainContext`, `DiagonalStepEvaluator` and `StepAndParkourEvaluator`, with `MAX_VISITED_NODES=2500`, `HORIZON_RADIUS=16`, `VERTICAL_RADIUS=32`, immutable routes and `bestSoFar` fallback for goals beyond the local horizon.
- Added focused evaluator and pathfinder tests. Phase 1, existing `Follow*` classes, `CompanionPlayer` and `client/` remain unchanged; Phase 3 wiring is not included. Both new production classes remain below 250 lines. Exact-head CI is reported separately.

## Terrain Phase 1 — 2026-12-27
- `TerrainContext` — server-side block-state and AABB queries, tick-based costs, landing damping and edge-lip helpers.
- `DiagonalStepEvaluator` — signed diagonal edges with strict either-shoulder feet/head clearance at both endpoint heights.
- Focused coverage: `TerrainContextTest` and `DiagonalStepEvaluatorTest`; existing follow controllers and `client/` isolation are unchanged.

Tek modül Fabric modu; MC 1.21.1 kaynakları resmî **Mojang mappings** ile yazılır.
`CompanionPlayer` bir **orkestra şefidir**: içinde iş mantığı yoktur,
yalnızca `CompanionModule` zincirini sırayla çalıştırır. Modüller birbirini doğrudan çağırmaz;
çakışmaları önlemek için `CompanionBlackboard` üzerinden haberleşir.

> **Surgical follow navigation tuning (2026-12-27; current):** `FollowModule.NODE_APPROACH_DISTANCE` is `1.10` and the shoreline approach is `0.55`; `FollowRouteState` advances within the approach distance without requiring a decreasing previous distance, uses passed-node dot `<= 0.25` and land `PASSED_NODE_DISTANCE = 2.0`, while underwater `0.35`/`0.85`/`0.28` thresholds and route guards remain. `VanillaPathfinder.resolveGroundGoal` scans distances `0..3` before the `4..32` fallback and preserves grounded/missing-goal returns; `MAX_VISITED_NODES = 2500`. `FollowParkour` uses flat `1.5F` and ascending `2.0F` maluses for cardinal and multi-block diagonal edges, rejecting unit `(±1,±1)` generation while retaining `(±2,±1)`, `(±1,±2)` and `(±2,±2)` with existing `dy` handling. `FollowTraversal.edgeJumpLip` permits ascending take-off at `distance >= 0.05`, retains the flat `0.32` lip and current-block exception. Updated `FollowRouteStateTest`, `FollowParkourTest`, `FollowDiagonalParkourTest` and `VanillaPathfinderTest`; no new controller or state machine was added; client isolation and Java line caps are unchanged. Local build command: `gradlew.bat build`; exact-head CI for draft PR #13 is reported separately and PR #13 remains unmerged.
>
> **Gap-only diagonal parkour and two-tier macro/local routing (2026-12-27; superseded by the surgical follow navigation tuning record above):** PR #12’s breadcrumb/horizon patch was rolled back to the PR #11 baseline before clean-room changes. `FollowParkour` preserves the cardinal graph and adds gap-gated unit diagonals plus `(±2,±1)`, `(±1,±2)` and `(±2,±2)` edges with `4.5F`/`5.5F` maluses, landing support, take-off/shoulder/landing headroom and adjacent hazard checks; `FollowTraversal` uses bottom-center aim, diagonal sprint with airborne landing damping, grounded `0.25` forward-progress jumping, `0.32` grounded take-off lips, `dist >= 3` sprinting and `0.55`-block airborne landing damping. `MacroHorizonPlanner` supplies the 4-block/256-node coarse surface scout, 18/128 near/far thresholds, approximately 16-block waypoint and 3.5-block/40-tick hysteresis; `VanillaPathfinder` supplies 16-block horizontal/`±32` vertical local A*, a 1500-node budget, `bestSoFar` fallback and 3.5-block partial refresh. `FollowCommandParser` caps `followrange` at `128.0` (default `32.0`) while retaining the `64.0` follow-distance limit. Breadcrumb tracker and last-known-target state are removed. Focused JUnit sources and static parser/line/isolation checks are included; compile, unit-test, GameTest, runtime and TPS success are not claimed without exact-head evidence. Local build command: `gradlew.bat build`; exact-head CI is reported separately for draft PR #13.
>
> **Diagonal parkour, bounded horizon and breadcrumbs (2026-12-27; superseded):** `FollowParkour` adds signed `(±1,±1)`, `(±2,±1)`, `(±1,±2)` and `(±2,±2)` edges for `dy=0` (`4.5F`) and `dy=+1` (`5.5F`), with both shoulder columns clear at feet through `+2` (and `+3` for ascent), destination support/headroom and adjacent lava/fire/magma/cactus rejection. `FollowTraversal.tickEdgeJump` recognizes diagonal route edges, faces `next.getBottomCenter()`, sprints at horizontal distance `>=2.2` or ascent, and jumps only on grounded normalized forward progress `>=0.35`; no diagonal route lock, phase or reverse-throttle backstep is retained. `VanillaPathfinder` caps region/path distance and A* work at `HORIZON_RADIUS=16` and `MAX_VISITED_NODES=1500` independently of `followRange`, projects distant goals to a 15-block interim segment, and refreshes partial segments within `PARTIAL_ROUTE_REFRESH_DISTANCE=3.5`. `PlayerBreadcrumbTracker` keeps a bounded 128-entry ring, records supported/surface-water movement at `>=1.5` blocks, prunes crumbs within `1.5` blocks of the companion, and supplies furthest-first reachable candidates within the horizon for vertical (`>=3`) or unreachable-direct-route fallback; fallback is capped at four breadcrumb candidate attempts, each retaining the bounded door fallback. Focused tests cover graph offsets, shoulder/hazard rules, movement thresholds, horizon projection and tracker boundaries. All Java classes remain ≤250 lines, `CompanionPlayer` ≤150 and `client/` isolation is unchanged. The intended TPS result is `20.0`, but no measured TPS guarantee, GameTest, dedicated-server runtime or live-game validation is claimed. Local build command: `gradlew.bat build`; exact-head CI is required for draft PR #12 and will be reported separately.
>
> **Stateless cardinal edge-jump bridge (2026-12-27; superseded by the diagonal/horizon/breadcrumb record above):** The old `navigation/parkour` controller/graph packages and all `aiParkourActive`, route-lock, backstep and elevated-goal changes are removed; the swimming/door/ladder/follow files are again the `origin/main` baseline. `FollowParkour` adds only grounded, non-floating cardinal N/S/E/W edges for `dist=2..4`, with adjacent air/floor/hazard and headroom checks, ascent/flat landing rules and `3.5F`/`4.5F` maluses. `FollowTraversal.tickEdgeJump`, called before route advancement in `FollowModule.tickRoute`, is stateless: it faces `next.getBottomCenter()`, holds `zza=1.0F`, sprints only for `dist>=4` or ascent, applies the `0.45`/`0.70` take-off-lip rules, and maintains inputs while airborne until landing. No route lock, reverse throttle, `FollowRouteState`, `FollowSteering`, or `VanillaPathfinder.resolveGroundGoal` change is present. Focused tests are in `FollowParkourTest`; line limits and `client/` isolation are preserved. Local build command: `gradlew.bat build`; exact-head PR #11 CI is the compile/unit-test gate. GameTest, dedicated-server runtime and live-game validation are not claimed.
>
> **Swimming jump and submerged-target corrections (2026-12-27; current):** `FollowWaterInput.allowWaterJump` suppresses every jump request while the companion has `Pose.SWIMMING`; water, dry-target surface, proximity, air-surface, tunnel and retained/mirrored swimming pose writers clear jump after selecting that pose. Open/deep water toward a genuinely dry target keeps `Pose.SWIMMING`, `setSwimming(true)`, `jumping=false` and forward `zza=1.0F` while moving, without surface bobbing. Dry-target and locked surface swimming clamp surface `vy` to `[-0.02, 0.02]`; jump writes occur only after pose selection and remain suppressed for `Pose.SWIMMING`, while standing shore exit is unchanged. `FollowShoreExitPolicy.isTargetOnDryLand` requires a non-null target with neither water flag nor feet/below `FluidTags.WATER`; effective in-water/underwater helpers prevent ceiling-contact targets from arming dry-target surface or shore acceleration. `FollowModule.shouldUseWaterRoute` now keeps the water route whenever feet/below shore water exists, independently of the shore-exit latch, and `FollowWaterController.isCompanionInWater` uses the same water context. Standing shore exit remains armed only by `isShallowShoreWater`; jumping and the `0.42` hop require actual `horizontalCollision`. Water goals, A*, route refresh and water-exit/airborne decisions use the effective target state. Focused tests cover jump suppression, ceiling/feet-water truth tables and shore-water routing. All Java classes remain ≤250 lines and `CompanionPlayer` ≤150; `client/` isolation is unchanged. Local build command: `gradlew.bat build`; exact-head CI is required after commit, with no GameTest, dedicated-server runtime or live-game validation claimed by this edit.
>
> **Shore-contact jumping and near-target ceiling corrections (2026-12-27; superseded by the current swimming/submerged-target record above):** `FollowWaterInput.lockedShoreExitInput` requests jumping only when `horizontalCollision` is true, while retaining `STANDING`, non-swimming, level pitch, `zza=1.0F` and the `0.42` hop floor on contact. `FollowModule.shouldUseWaterRoute` treats feet/below `FluidTags.WATER` as water only while `aiShoreExitActive` is true, keeping active shore climbs out of `VanillaPathfinder` during the hop. `FollowAscentPolicy.shouldApplyCeilingAscent(distance, followDistance)` applies ceiling ascent only beyond `followDistance + 2.5` (and for unknown/non-finite follow distance). Near the bound target, `FollowWaterCentering` suppresses the `0.28` ceiling slide and `0.24` corridor boosts; a blocked ceiling only clamps positive upward `vy` to `0.0`, preserving horizontal velocity. Far-target ceiling/corridor behavior and existing guards remain. Focused tests cover the route truth table, distance boundaries and near-target velocity clamp. All Java classes remain ≤250 lines and `CompanionPlayer` ≤150; client isolation is unchanged. Local build command: `gradlew.bat build`; exact-head CI is the compile/unit-test gate, with no GameTest, dedicated-server runtime or live-game validation claimed by this edit.
>
> **Shallow shore, dry-target rise and pitch/3D motion corrections (2026-12-27; superseded by the current shore-contact/ceiling record above):** `FollowShoreExitPolicy.isShallowShoreWater` detects water at feet or below, no water above, and a nonempty collision shape below. For an in-water companion with a non-null dry target, this immediately arms `aiShoreExitActive`; the locked input writes `STANDING`, non-swimming, `aiStandingUnderwater=true`, level pitch, `zza=1.0F`, jumping and a `0.42` horizontal-collision hop until dry grounded land clears the latch. In non-shallow water with `followDistance >= 2.0`, a dry target keeps `SWIMMING` and applies at least `vy=0.08` while underwater. Vertical sprint now requires both `abs(pitch)>60.0F` and `distance>followDistance+2.5`; the inclusive `-60..+60` pitch band stays on the normal horizontal path. Near underwater non-sprinting motion clamps the full 3D vector to the target player's current 3D speed clamped to `0.05..0.09`, while knockback, sprint and shore-latch guards remain. Superseded forward-ground arming and direction-`0.65` vertical-sprint helpers/tests are removed. Client isolation and all Java line limits remain unchanged.
>
> **Shore and underwater movement corrections (2026-12-27; superseded by the current shallow-shore/pitch/3D record above):** The temporary `SHORE` and `SPEED` diagnostics and their rate-limit state remain removed. `FollowShoreExitPolicy.prepare` arms for a non-null dry, non-flying target without requiring `target.onGround()`, using `waterExit` or the `<=4.5` forward-ground fallback; `hasGroundTowardTarget` checks `ahead.above()`, `ahead`, and `ahead.below()`. `shouldClear` clears only for `targetNull`, `targetInWater`, or `(!inWater && grounded && !inShoreWater)`, with `inShoreWater` detected by `FluidTags.WATER` at the companion's feet or the block below; shallow-water flicker therefore cannot return control to `VanillaPathfinder`. `lockedShoreExitInput` retains `STANDING`, non-swimming, jumping and `zza=1.0F`, and applies the `0.42` hop floor on in-water horizontal collision. `FollowWaterController` routes `deepTarget || target.isUnderWater() || directTarget` through controlled underwater movement, avoiding `surfaceWalkInput` for standing underwater targets. `FollowWaterMotion` retains the `0.09`/`0.06` horizontal caps and caps non-sprinting underwater upward velocity at `0.10` unless the shore latch is active. Client isolation, the strict sprint threshold and existing movement/pose guards remain. Focused tests cover these policies; exact-head CI is the compile/unit-test gate, while GameTest, dedicated-server runtime and live-game validation are not claimed.

> **Single-authority water movement corrections (2026-12-27; superseded by the current shallow-shore/pitch/3D record above):** `CompanionBlackboard.aiShoreExitActive` is the only shore-exit latch state and is cleared by board reset and reset/cancel paths. For an in-water companion, `FollowShoreExitPolicy` accepts a non-null dry, non-flying target whether or not it is currently grounded; `waterExit` or horizontal distance `<=4.5` with a successful forward `hasGroundTowardTarget` probe arms the latch regardless of route emptiness. It clears only for a missing/water target or a grounded companion outside water with no `FluidTags.WATER` at feet or below. `FollowModule` prepares the latch before proximity; `FollowWaterController.tick` then performs one locked-input call and returns before `syncPose`, route refresh, or A* while active. `FollowWaterInput.lockedShoreExitInput` is the sole locked-shore-exit input writer of `STANDING`, `setSwimming(false)`, jumping and `zza=1.0F`; its in-water horizontal-collision path raises low vertical velocity to `0.42`, while pose/reset, proximity, ascent and centering writers remain gated.
>
> - `FollowShoreExitPolicy` — shallow-water detection, latch arming/clearing and locked shore policy shared by controller and tests.
> - `FollowWaterMotion` — shared `0.55F` non-sprint/`1.0F` sprint throttle and final horizontal/near-underwater 3D caps.
>
> The strict sprint threshold remains `distance > followDistance + 2.5`. `FollowWaterMotion` caps non-sprinting horizontal velocity to `0.09` blocks/tick, or `0.06` when `distance <= followDistance + 1.5`, while preserving horizontal direction and downward/lower vertical velocity after centering, corridor/ascent writes and travel hooks; non-sprinting underwater upward velocity is additionally capped to `0.10` unless `aiShoreExitActive` is true. Knockback still yields. Existing no-argument travel/air hooks use the bound follow-target distance, and the water controller passes its target distance explicitly. `FollowWaterCentering.CENTER_PULL` is `0.15`, and `narrowCenterVelocity` combines the current-axis and next-node corrections before one interpolation; the separate ascent pull remains `0.35`. Focused JUnit and parser/static checks cover these policies. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed.
>
> **Shoreline exit and underwater sprint corrections (2026-12-27; superseded by the single-authority record above):** The former route-empty fallback and countdown lock are obsolete. Dry grounded arming now uses `canWaterExit` or the `<=4.5` forward-ground probe regardless of route state; target water re-entry clears the latch. The strict underwater sprint threshold remains `distance > followDistance + 2.5`. Focused tests cover these policies. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed.
>
> **Underwater corridor, downhill and shore-exit corrections (2026-12-27; supersedes the direction threshold in Problems 5–7):** `WaterRouteSteering.LOOK_AHEAD_NODES` remains `3`. Underwater ascent suppresses look-ahead when the active node is above `BlockPos.containing(selfPos)` or any node in the inclusive `nodeIndex..min(size-1,nodeIndex+3)` window rises above the active node; `centerNext` then targets only the active underwater `nodeCenter`.
>
> Root ascent intent recognizes a rising next node, `direction.y>0.05`, `airSurfacing`, and the existing velocity/controlled-ascent intent. Corridor activation is narrower: a rising underwater `next`, or `airSurfacing` with an ascending direction above `0.05`. The corridor uses the current clear water column, or the directly-above climb column. With offset `>0.15` and the blocked/tight full-AABB probe lifted `0.2`, it writes horizontal velocity toward the column center at `0.24` blocks/tick and `vy=0`; once within `0.15` and collision-free, it writes `vy=0.16` while correcting/locking horizontal motion to that column; a blocked centered probe retains the prior `-0.03` vertical clamp. The prior `0.28` ceiling slide-out, strict `>3.0` safe-drop threshold, and supported-ground/creative-flying surface-lock rules remain intact.
>
> Downhill movement from `HazardEvaluator.isDownhillSlope(self,next)` unconditionally suppresses `preContactStepJump`, `forcedRisingStep`, `currentJump`, `risingAhead`, `preJump`, and recovery jumps. Downhill current-node progression uses horizontal approach distance and immediately advances on a following node when horizontal `toCurrent · toNext < 0`. Safe descent uses `FollowRotation.faceDownhill`: body yaw follows the descent and head yaw makes bounded shortest-arc steps toward that body yaw, never the player's eyes.
>
> The former countdown-based shore-exit lock was removed. `CompanionBlackboard.aiShoreExitActive` is cleared by board/reset/cancel paths, and the locked-input and pose guards are defined by the single-authority record above. Focused unit sources and parser/static checks cover these policies. Exact-head CI is the compile/unit-test gate; GameTest, dedicated-server runtime and live-game validation are not claimed.

> **Problems 5–7 navigation corrections (2026-12-27; supersedes the earlier ceiling and dry-target summaries):** Ascent
> ceiling handling now runs for every in-water upward intent: `direction.y>0.01`, `velocity.y>0.01`, `aiControlledAscent`,
> or `airSurfacing`, including a null `aiAscentTarget`. The full entity AABB is lifted `0.2`; a blocked probe releases
> `vy` to `min(vy,-0.03)`. Horizontal fallback is target → direction → velocity, then the nearest of eight cardinal/
> diagonal water neighbors whose lifted AABB is collision-free; the slide component is `0.28` blocks/tick and existing
> horizontal velocity is retained. `FollowAscentPolicy` retains the ascent target during air surfacing/upward motion,
> while land and knockback resets remain intact.
>
> `HazardEvaluator.isNearWaterOrDrop` now treats only drops `>3.0` as shoreline hazards (water and unknown support remain
> conservative). Safe downhill movement (`downhill && !edgeGuard`) faces the horizontal projection of the active/next
> downhill node, keeps `zza=1.0F`, and avoids sharp-turn damping/early input clearing; passed upper nodes may advance
> through `FollowRouteState` instead of causing a backward spin. Surface swimming lock now requires a dry target that is
> `onGround()` or creative-flying; an airborne water-surface jump keeps the normal surface pose hysteresis. Focused unit
> tests and parser/static checks are included. Exact-head CI, GameTest and live-game validation are not claimed by this record.

> **Four navigation fixes (2026-12-27; supersedes the earlier velocity/ceiling summary):** `FollowTraversal.canPreContactStepJump(self, moveDirection)`
> uses normalized horizontal steering ×`0.85`; velocity is only the fallback when steering horizontal distance squared is
> `<=1.0E-6`. It checks `BlockPos.containing(ahead)` and the ahead-edge `relative(facing)` block, requires a solid top in
> `selfY+0.55..selfY+1.05`, and requires loaded, collision-free `above()`/`above(2)`. `FollowModule.tickRoute` forces jump
> for that probe or a rising next node within `1.35`, without near-target/narrow/low-ceiling suppression; sprint policy is unchanged.
> A dry target (`self.isInWater() && !target.isInWater()`) locks `Pose.SWIMMING`, `setSwimming(true)`, `aiSwimming=true` and
> `aiStandingUnderwater=false`; locked movement avoids surface-walk/reset pose writes, and shore exit requires a real supported
> solid shore or `!self.isInWater()`. Creative-flying targets use the nearest surface below/ground goal instead of air direct-line
> routing or per-tick direct recalculation. Surface follow (`!deepTarget && !directTarget`) disables sprint, and water centering
> pulls velocity only for `narrow == true`; open water adds no `centeredVelocity`. Upward ceiling handling probes the full AABB
> lifted `0.2`, clamps blocked `vy<=0`, slides `0.28` blocks/tick toward the next open node's horizontal center, and restores upward
> speed after clearance without losing horizontal velocity. Upward graph full swim-box/AABB clearance is retained. Focused unit-test
> sources and parser/static checks are included; CI, GameTest and live-game validation are not claimed here.

> **Step, pre-jump, proximity-height and ascent-centering corrections (2026-12-27):** `FollowModule` can pre-jump
> only when `nodeIndex+1` is rising and its horizontal bottom-center distance is `<=1.35`; the single-node
> `FollowJumpClearance.hasClearRisingAhead(..., nodeIndex+1)` check retains loaded/front/openable, narrow and ceiling
> guards, while edge/downhill guards remain active. `FollowProximityController.MAX_HEIGHT_DIFFERENCE` is `0.35`, and
> both hold entry and exit require `abs(dy)<=0.35`; water's 3D hold hysteresis is unchanged.
>
> During upward water travel (`direction.y>0.1`, including air surfacing), `FollowAscentPolicy` applies a `0.35`
> horizontal pull toward the current water voxel's `x+0.5/z+0.5` axis without changing vertical rising speed or
> knockback/water guards. Focused tests cover the `1.35`, `0.35`, current-voxel centering and threshold boundaries.
> `WaterVoxelGraph` and `client/` isolation are unchanged. Exact-head PR #9 `build` remains the compile/unit-test
> gate; GameTest, dedicated-server runtime and live-game validation are not claimed.

> **Rising-node, oxygen-lock and underwater-ceiling corrections (2026-12-27; supersedes conflicting historical air-surface descriptions below):** `FollowAirController` starts normal
> low-air surfacing at `45` and keeps an active `board.airSurfacing` lock until `air >= maxAir`; Water Breathing
> helper policies remain separate, and magma recovery retains `240` while its shared low-air trigger follows `45`.
> `FollowRouteState` guards land progression while `self.getY() < next.getY()-0.15`, including recovery progression;
> `FollowModule` suppresses sprint on rising/height-change routes and uses forward+jump for `collisionJump` recovery.
> `FollowWaterCentering.swimmerCenter(pos, ceilingBlocked)` uses `pos.getY()+0.20` beneath a solid ceiling and the
> normal center height otherwise. `FollowWaterRoute` and `WaterRouteSteering` share that target for progression,
> centering and look-ahead; land bottom centers, `WaterVoxelGraph`, and `client/` isolation are unchanged. Focused
> unit tests cover these policies. Exact-head PR #9 `build` is the compile/unit-test gate; no GameTest,
> dedicated-server runtime or live-game validation is claimed.

> **Bounded water, tunnel and oxygen corrections (2026-12-27):** `WaterSurfaceFinder.scan` searches only the clamped
> `max(minBuildHeight, eyeY-6)` through `min(maxBuildHeight-1, eyeY+18)` band, and its cache key includes `eyeY`.
> `WaterAStarPathfinder.MAX_VISITED_NODES` is `1200`. `VanillaPathfinder.proxy` selects `FollowPathfindingProxy` and
> calls `prepare(proxy, true)` for water pathfinding or whenever the companion is in water, swimming, in
> `Pose.SWIMMING`, or has `aiTunnelSwimming`, including land pathfinding. `FollowPathEvaluator` adds supported
> horizontal `WALKABLE` dry-tunnel edges only for a swimming pose with clear feet, blocked head and solid support.
> `WaterRouteSteering` and `FollowModule` disable the three-node look-ahead for a narrow/tunnel current or next node
> or `aiTunnelSwimming`, steering only to the next node center. `FollowWaterCentering` applies the swimming-pose
> narrow-passage current-block `x+0.5/z+0.5` axis pull and the next node's full 3D center pull. `FollowAirController`
> uses `AIR_RESUME=300`, reads `maxAir=self.getMaxAirSupply()` each tick, and checks normal air-surfacing recovery
> with `air >= maxAir`; the existing Water Breathing interruption policy is retained. Magma recovery keeps its
> established `240` threshold. Focused tests cover the scan band/budget, proxy states, dry tunnel geometry,
> look-ahead suppression/centering and full-oxygen boundaries. Exact-head PR #9 `build` remains the compile/unit-test
> gate; GameTest, dedicated-server runtime and live-game validation are not claimed.

> **Live-test narrow-water and debug corrections (2026-12-27):** `FollowRouteState` now uses underwater approach `0.35` and tangent-passed `<0.85`; land `0.75`/`1.8` remains unchanged. `FollowWaterRoute.advanceNode` holds a blocked next-line transition until the current underwater center is within `0.28`. `FollowWaterCentering` applies a `0.25` full-3D velocity pull toward the active underwater node center in narrow passages/approach, while direct fallback, shore exits and land steering remain unchanged.
>
> `FollowWaterGraph` rejects diagonal water edges unless both orthogonal side voxels satisfy `waterAt && clearAt`; `WaterVoxelGraph` retains its existing loaded-water, 0.6-clearance and safe-diagonal implementation. Normal and escape water routes publish `route.subList(nodeIndex, route.size())` every tick through loader-neutral `CompanionDebugEvents`; `DebugWorldRenderer` remains in `client/` and draws route segments between `getCenter()` waypoints. Focused tests cover thresholds, centered hold, center pull, diagonal side clearance and remaining-route slicing. All main classes remain ≤250 lines, `CompanionPlayer` ≤150, and no navigation class imports client code. Final exact-head PR #9 `build` is compile/unit-test evidence only; no GameTest/runtime/live-game approval is claimed.

> **Water-only 3D A* routing (2026-12-27; supersedes conflicting historical water-surface entries):** The swim route
> no longer uses `VanillaPathfinder(true)`, its evaluator, or a `Zombie` proxy. Direct open-water movement uses the
> player's 3D eye/body line; blocked cave and tunnel movement uses water-only A* with wall-aware costs.
>
> - `WaterVoxelGraph` — loaded water nodes, 0.6 swimming clearance, six axes, safe diagonals, `DRAG_DOWN` exclusion and wall cost.
> - `WaterAStarPathfinder` — ground-free 3D A*, direct-line state, safe snapping and route refresh.
> - `WaterSurfaceFinder` — strict top-water surfaces and continuous-column ascent validation.
> - `WaterRouteSteering` — three-node pure-pursuit look-ahead over node centers.
>
> A surface requires water at the candidate and below it, no water in either block above, and two collision-free air
> blocks. Escape candidates are probed with A*; a stalled target is excluded after 15 ticks and alternatives are tried.
> If all candidates are blocked, air locks are released and normal player following resumes without retaining the old
> target. `FollowAscentPolicy` keeps its `0.16` block/tick rise cap. `VanillaPathfinder`, land rules and `client/` are
> unchanged. Focused JUnit coverage is compile/unit-test evidence only; no GameTest or live-game validation is claimed.

> **Current hazard/navigation hardening (2026-12-27; supersedes conflicting historical entries):** Damage handling
> skips custom knockback/recording for attacker-null sources and `DROWN`/`HOT_FLOOR`, while preserving hurt lifecycle
> bookkeeping. Cave escape selection requires an open surface or open sky plus `FollowSteering.clearLine`; two open
> air blocks and closed-water fallback do not qualify. Magma fallback uses an AABB scan (`inflate(0.25,0.5,0.25)`
> followed by `expandTowards(0,-0.5,0)`), treats feet/below magma as underfoot only at non-positive height, and keeps
> swimming pose rather than forcing crouch for a swimming companion. The controller retains its 1.5-block approach
> and destination Shift/crouch policy, with low-air trigger shared with the air controller (`45`) and reachable-open-
> surface priority. Water direct-target fallback requires distance beyond `followDistance` and an empty, unreachable,
> stalled or finished route; it bypasses shore exit and requests swimming. Vertical sprint uses strict `abs(dy)>0.65`
> and reserves ±90-degree pitch for fully vertical directions. Knockback yields inputs but resets swimming only on
> land. Focused tests cover these pure policy boundaries; exact-head CI is compile/unit-test evidence only, not
> GameTest, dedicated-server runtime or live-game validation. The 1.21.1 mapping signatures used here include
> `DamageSource.is(ResourceKey)`, `DamageTypes.DROWN`/`HOT_FLOOR`, `AABB.inflate`/`expandTowards` and `Vec3` 3D
> distance/direction methods. Local build command: `gradlew.bat build`.

> **Live-test anchor/orbit/ascent corrections (2026-12-27):** `FollowWaterGraph` now exposes an upward air
> edge only from a genuine `openSurfaceAt` water block with two clear blocks above; sealed cave pockets remain
> excluded. The existing downward-bubble and shore-clearance policies are unchanged. Escape movement now checks
> `FollowWaterRouteProgress` every recovery tick; a stalled route is reset and the previous open-surface target is
> excluded only while selecting an alternative. If none exists, that target remains the escape goal and is retried.
> Suppression state and its early giving-up return are removed; player-follow fallback preserves air-recovery locks.
> Underwater deep-dive and escape movement now use `FollowRotation.faceNode` for direct node-centered yaw/pitch;
> player-eye soft facing is removed from the air controller and remains in proximity holding. Underwater node
> approach is `1.15` and tangent-passed distance is `<2.2`, while land retains `0.75`/`1.8`.
> `FollowAscentPolicy` owns upward ascent/deep-dive/vertical-sprint input and travel limiting: vertical forward
> input and jump are removed, sprint is disabled, node pitch is restored after a level-look physics step, and
> rising velocity is capped at `0.16` before and after `travel()`. Downward vertical-sprint, land, knockback and
> magma paths are unchanged. Focused helper tests cover these policies; no runtime success is claimed.

> **Remaining live-test underwater fixes (2026-12-27):** The swim proxy now receives zero malus for
> `PathType.WATER` and `PathType.WATER_BORDER` only in float mode, preserving the previous malus on land.
> `FollowPathfindingProxy.prepare` refreshes dimensions before explicitly rebuilding the swimming AABB from
> the 0.6-block dimensions and the proxy position. Focused tests cover the malus policy and AABB extents.
> `FollowAirEscape.select` now prefers the nearest direct clear-line open exit, then falls back to the nearest
> genuine open exit in the existing ±12-block/`dy=-4..+2` volume. `FollowAirController` uses a dedicated
> `FollowWaterRoute` A* direction for that indirect target and retains the previous escape goal when no alternative exists.
> The earlier `0.26`/`-90` pitch/jump ascent description is superseded by `FollowAscentPolicy` above. Focused
> input and velocity helper tests are included; no GameTest or live-game validation is claimed.

> **Underwater pathfinding fidelity (2026-12-27):** `FollowWaterGraph` adds same-Y water-to-water edges
> when both endpoints contain water and the destination feet position is collision-free; vertical water edges
> use the same destination clearance rule. The `clear(to.above())` requirement remains only for supported
> `isShoreTransition` edges, and the existing downward-bubble/open-surface filters are preserved.
> `FollowPathEvaluator` classifies clear water as `PathType.WATER` only in float mode while retaining the
> existing tunnel and closed-door policy order. `VanillaPathfinder` uses the ordinary `Zombie` for land
> pathfinding; only its swim-enabled proxy uses `SWIMMING` and a 0.6-block-high dimensions override.
> `FollowWaterGoal.resolve` returns the real `target.blockPosition()` for an underwater target, while only
> `target.isInWater() && !target.isUnderWater()` selects a top-water goal. A separate `surfaceGoal` keeps
> deep-dive surface-depth calculation independent of that path goal. `FollowWaterRouteProgress` applies the
> 15-tick/`distanceSqr < 0.04` stalled-route refresh to both land and underwater targets.
> `FollowWaterRoute` uses block centers for underwater nodes and full 3D `0.75`-block approach checks;
> land/shore progression remains unchanged. During a deep dive, a valid original A* direction follows
> `next.getCenter()`, while direct `targetPos` movement is reserved for `next == null` or `directTarget`.
> Focused unit tests cover these policies. Final exact-head PR #9 `build` is compile/unit-test evidence only,
> not GameTest, dedicated-server runtime or live-game validation. All main classes remain ≤250 lines,
> `CompanionPlayer` remains ≤150 lines, and `client/` isolation is unchanged.

> **v0.3.0 closed-cave navigation correction (historical, superseded by the live-test corrections above):** `FollowAirEscape.find(CompanionPlayer, BlockPos)`
> passes `FollowSteering.clearLine(self, pos.getCenter())` into a two-predicate `select`; only genuine open exits that
> are also collision-free/reachable are selected, and otherwise it returns `null`. The nearest-water and sealed-ceiling
> fallbacks are removed. In `FollowAirController.tick`, suppression remains active only while underwater, recovery has
> not reached the normal air threshold, ascent is invalid, and no reachable exit exists. In that state both surfacing
> flags are cleared and the controller returns `false`, allowing player following with `Ctrl+W`; reaching an exit,
> ascending, air recovery, or leaving water releases suppression. Blackboard reset clears it. Focused tests cover
> blocked clear-line candidates, null selection, flag clearing/false return, suppression and recovery. Version is
> `0.3.0` (`aicompanion-0.3.0.jar`). Current code limits were checked before commit: `FollowAirController=246`,
> `FollowAirEscape=133`, `CompanionBlackboard=116`, `CompanionPlayer=147`; all classes ≤250 and `client/` isolation
> unchanged. CI is compile/unit-test evidence only, not GameTest, dedicated-server runtime or live-game validation.
>
> **Prior live-test water-navigation corrections (historical):** The four reported live-test failures are
> addressed together: low-ceiling cave escapes, surface bobbing during oxygen refill, surface pose oscillation and
> magma sneak/crouching protection. Air surfacing requires `isOpenSurface(level, feet)` or
> `isOpenSurface(level, feet.below())`; a low-ceiling air pocket without either remains `Pose.SWIMMING`.
> Escape candidates cover `dy=-4..+2` and `x/z=±12`, prefer the nearest water with open sky/open surface or two
> open air blocks, and otherwise use the nearest `clear && clearAbove` water. Escape writes `SWIMMING`, Sprint/Ctrl,
> `zza=1.0F` and target-Y-based `divingVerticalSpeed`; it does not stop by writing `Vec3.ZERO`.
> Surface bobbing uses `SURFACE_BOB_FLUID_HEIGHT=0.22` (`>=0.22` jump, below false). Deep dive uses `1.35`;
> surface hysteresis uses `SURFACE_STAND_DISTANCE=3.8`, `SURFACE_SWIM_DISTANCE=5.5`, and a `20`-tick pose lock.
> `FollowMagmaProtection` holds Shift and `Pose.CROUCHING` during the `1.5`-block magma approach and at the
> destination; `FollowMagmaController.move` never calls `setShiftKeyDown(false)`. Independently of that controller,
> `FollowWaterController.tick` and the proximity return path apply the fallback after their final pose writes for
> magma underfoot or approach within `0.4` blocks above it. `CompanionSwimmingPose` preserves the requested crouching pose in water during vanilla swimming updates.
> Focused tests cover these thresholds, low-ceiling rejection, 3D escape/sprint input, hysteresis/lock and magma
> approach/underfoot protection. Current line counts are `FollowModule=249`, `FollowWaterController=248`,
> `FollowAirController=217`, `FollowAirEscape=137`, `FollowWaterInput=235`, `FollowMagmaController=202`,
> `FollowMagmaEscape=138`, `FollowMagmaProtection=64`, `CompanionSwimmingPose=108`, and `CompanionPlayer=147`;
> all classes remain within 250 lines, `CompanionPlayer` within 150, and `client/` isolation is unchanged.
> Earlier N/W/S/M threshold and pose descriptions below are historical where they conflict. Code head `c9b1b14`
> passed CI run `52549486225` / job `162587772271`; the final documentation head is checked by PR #9 exact-head
> `build`. CI is compile/unit-test evidence only, not GameTest, dedicated-server runtime or live-game validation.

> **Navigation input and hazard corrections (historical, superseded by the live-test correction above):** Air ascent writes `SWIMMING`, `-90` pitch,
> Sprint+W+Jump. Air-surface breathing uses `STANDING`; bobbing depends only on fluid height (`<0.35` no jump,
> `>=0.35` jump). Horizontal target distance `>followDistance` uses W+jump with `sprint=false`; near targets use
> `zza=0` and bobbing, and air `>=240` resumes normal diving. Deep-dive input switches at strict
> `abs(direction.y)>0.25`: downward uses `SWIMMING`, positive pitch, Sprint+W, no jump/Shift; upward uses `SWIMMING`,
> upward look, Sprint+W+Jump. Downward bubble columns suppress upward graph edges, including pre-existing neighbors.
> Magma/target departure keeps Shift while on magma or in a downward bubble, seeks the nearest safe horizontal water
> at `magmaPos.above().relative(N/S/E/W)`, and releases Shift only after safe water; on magma the escape retains
> `STANDING`. Open-water vertical air exits are removed; shore exits require horizontal same-Y/`Y+1` supported
> non-climbable land. The `>4.8` sprint-swim and `<=4.2` standing+bobbing hysteresis remains. Focused tests cover
> these inputs, thresholds, graph edges, magma Shift protection and shore support. Current line counts are
> `FollowModule=249`, `FollowWaterController=248`, `FollowAirController=239`, `FollowWaterInput=235`,
> `FollowMagmaController=200`, `FollowMagmaEscape=138`, and `CompanionPlayer=147`; all classes remain within 250
> lines and `CompanionPlayer` within 150. These rules supersede the earlier eye-contact bobbing, open-air graph exit
> and immediate magma-release descriptions below. Final exact-head CI is compile/unit-test evidence only, not
> GameTest, dedicated-server runtime or live-game approval.

> **Güncel durum — 2026-12-27:** A-package navigation/debug corrections and the airborne/route follow-up are
> implemented on PR #9. `VanillaPathfinder` resolves airborne targets to ground and uses door-aware shortest-route
> selection with an open-only empty-route fallback. `FollowModule` combines narrow-passage/shoreline center steering,
> bounded recovery and direct route-owned ladder movement; the disabled legacy controller and its progress state were removed.
> `FollowLadderGraph` supplies clearance-checked ladder entries, vertical edges and top-platform exits in the main graph,
> while `FollowRouteState` and `FollowNarrowPassage` own focused progression and passage policies.
> `FollowPathEvaluator` excludes iron doors/trapdoors and obstructed trapdoors in both routing passes.
> The old executor/legacy search/A*, `>4.0` sprint / collision-jump and speed-scaled water look-ahead descriptions
> below are historical records; use the current navigation rules for behavior.

> **Live-game stability follow-up (2026-12-27):** Climbable blocks now force `STANDING` and clear tunnel/swimming
> flags in both swimming-pose owners. Ladder-top support accepts a clear position above a climbable block when no
> trapdoor occupies that position, and ladder exits use exact node-center x/z alignment. Airborne ground goals also
> inspect support columns touched by the target bounding-box corners, preventing cliff-bottom goal jumps.
> The surface walk threshold is now horizontal `3.5` (`<=3.5`: `STANDING + jumping`; `>3.5`: swimming), superseding
> the earlier `5.0` policy. At the air surface, the companion keeps `STANDING + jumping`, softly faces the target
> every tick, and follows a non-underwater surface/upper-layer target beyond `followDistance` with `zza=1.0F` and
> `sprint=false`. After the target dives, normal diving resumes when `airSupply>=240`. Underwater `STANDING`
> synchronization requires 3D distance `<=3.0`, while farther targets retain `SWIMMING`; whenever the companion is
> in water or at the surface and is not `SWIMMING`, sprint is cleared. Magma seating damps horizontal velocity to
> `0.2`, clamps vertical velocity with `Math.min(vy, -0.08)`, retains `STANDING + Shift`, and softly tracks the
> target every active tick. Focused tests cover these policies and the shared eye-delta look calculation. Current
> line counts are `FollowModule=248`, `FollowWaterController=249`, `FollowAirController=243`, and `CompanionPlayer=147`.
> Final exact-head CI is compile/unit-test evidence only, not GameTest or live-game approval.

> **Five water-surface corrections (historical, superseded by the live-test correction above):** Natural bobbing disables jumping below fluid height
> `0.35` and enables it at `>=0.35` or eye-near-water contact in proximity, waiting/breathing and surface walking.
> Deep diving requires `surfaceY - target.getY() >= 0.8`, using the real top-fluid height.
> Surface pose uses swim-to-standing at horizontal `<=4.2`, standing-to-swim at `>4.8`, sprint-swim only in
> `SWIMMING` beyond `4.8`, and a `10`-tick per-companion pose lock. The water graph accepts same-Y and `Y+1` shore
> transitions with water/support/two-clear-block checks. A land target with less than `0.2` blocks of progress for
> `15` ticks resets and recomputes the water route; leaving water clears it immediately. These rules supersede the
> earlier `3.5`/`5.0` surface thresholds and underwater-only deep-dive descriptions below.
> `FollowWaterGoal.java` resolves the stable top-water goal; `FollowWaterRoute.java` owns the water snapshot and
> progression; `FollowWaterRouteProgress.java` detects the `15`-tick/`0.2`-block stalled-route window.
> Focused tests cover the thresholds, graph edges, pose lock and route refresh. Current line counts are
> `FollowModule=249`, `FollowWaterController=243`, `FollowWaterInput=175`, `FollowWaterRoute=65`,
> `FollowWaterRouteProgress=35`, and `CompanionPlayer=147`. PR #9's exact-head `build` workflow is compile/unit-test
> evidence only; GameTest, dedicated-server runtime and live-game validation remain separate.

> **Magma follow-up (historical, superseded by the live-test correction above):** `FollowMagmaController` is water-only and runs after the air delegate in
> `FollowModule`. It triggers for an underwater target above `Blocks.MAGMA_BLOCK`, or at air `<=150` without Water
> Breathing; searches the nearest magma within `12` blocks; preserves adjacent-empty/same-block selection while
> excluding the companion player block; and uses `Pose.STANDING` plus Shift on `magmaPos.above()`. Shift is released
> and normal following resumes when the target leaves the magma and air is `>=240`.
> Focused tests also cover the `3.0` follow default, horizontal `5.0` surface threshold, underwater pose mirroring,
> surface breathing pitch/jump/pose, Water Breathing lock clearing, nearest clear-head tunnel escape, `WALKABLE`
> swimming tunnels, the `1.5`-block tunnel entry, open wooden trapdoors, ladder continuation and `1.2..2.8` door reach.
> `FollowModule` remains at 246 lines, `FollowAirController` at 236 and `CompanionPlayer` at 147. Final exact-head CI
> is compile/unit-test evidence only; GameTest, dedicated-server runtime and in-game validation remain separate.

> **U3 swimming/air (2026-12-27):** Water following now uses real `setSwimming` and `Pose.SWIMMING`, resets the
> pose when movement stops or the companion leaves water, except that a collision-blocked one-block tunnel retains
> the swimming pose until the head is clear. It adds water-only `y±1` graph edges with fluid and destination/head
> clearance checks. At air supply `<=90`, target following is suspended for direct upward
> surfacing; breathing continues until air supply `>=240`. Code/tests passed CI run `52429464343` / job
> `162185070389`; this is not GameTest, dedicated-server runtime or in-game approval.

> **U4 partial-route refresh (2026-12-27):** `VanillaPathfinder` now refreshes immediately when the current route is
> partial (`!routeReachable && !route.isEmpty()`) and the companion is within `2.0` blocks of its last node. This bypasses
> only the periodic refresh wait; target movement, goal changes and the existing `REFRESH_INTERVAL_TICKS` policy remain.
> Code/tests passed CI run `52429727761` / job `162185890675`.

> **U6 deep diving/surface swimming (2026-12-27):** `FollowWaterController` gives an underwater target or a lower
> active water node priority over ordinary surfacing, writes swimming pose with jumping disabled and uses 3D direction
> with `vy = clamp(dy * 0.12, -0.22, 0.22)`. A non-water/rising active node or `waterExit` instead takes the explicit
> shore-exit policy. The existing low-air controller (`airSupply <= 90`) and the Water Breathing duration/depth policy
> can suspend following. For other targets, distances beyond `followDistance + 2.5` use
> swimming without jumping and a `0.06` upward nudge only when the eye is at least `0.4` below the surface; nearer
> targets reset the swimming pose and retain normal walk/jump input. Code/tests passed CI run `52440351089` /
> job `162221593069`; runtime validation remains separate.

> **U7 navigation follow-up (2026-12-27):** `FollowWaterGraph` adds supported horizontal shore exits in addition to
> vertical water edges. `FollowLadderGraph` uses `FALL_MALUS = 16.0F` and adds clearance-checked ladder-top entrances
> with the existing `0.5F` malus. `FollowTrapdoorScanner` extends route ticking to the companion's feet, head and
> above-two column for closed wooden TOP/BOTTOM trapdoors within `2.5` blocks, with head, hitbox and rear-clearance
> policy checks. `followrange` now accepts
> `64.0` while its default remains `32.0`; pathfinding uses `effectiveRange = min(followRange, 40.0F)` for region and
> path distances, retaining the `2.0`-block partial-route refresh. Focused tests cover these policies; code head
> `04406ac` passed CI `52441163451` / job `162224301337`. This is not GameTest, dedicated-server runtime or in-game
> approval.

> **Proximity/water/tunnel/trapdoor follow-up (2026-12-27):** `FollowProximityController` uses full 3D distance for
> water holding, damps horizontal motion, removes underwater vertical drift, and resets swimming/requests jumping only
> on the surface. `FollowWaterController` gives a non-water or rising active route node (or `waterExit`) priority for a
> shore exit; `FollowWaterInput` then writes standing (unless a blocked one-block tunnel requires swimming), jumping and
> forward input. Deep-dive and non-underwater sprint thresholds remain `followDistance + 2.5`. `CompanionSwimmingPose`
> preserves swimming while the block above has collision, and `FollowPathEvaluator` marks that swimming tunnel
> `WALKABLE`. Water Breathing can suspend following when its remaining duration is at most
> `(int) Math.ceil(depth) * 8 + 60`, using the nearest open surface. Its reason is tracked separately from low-air
> surfacing, so the existing `90`/`240` air hysteresis is unchanged and does not cancel an active Water Breathing interruption.
> `FollowTrapdoorPolicy` covers closed non-iron wooden TOP and BOTTOM trapdoors, shared `2.5`-block range, rear
> clearance and the established bottom hitbox exception plus the top `1.0`-block/hitbox rules. Focused pure policy tests
> cover these boundaries; final exact-head CI is required. CI is compile/unit-test evidence only, not GameTest,
> dedicated-server runtime or in-game approval.

> **Surface/pose follow-up (2026-12-27):** `followDistance` defaults to `3.0`. For non-underwater targets,
> `FollowWaterInput.surfaceWalkInput` uses standing plus jumping at horizontal distance `<=5.0`, while greater
> distances retain swimming; deep-dive sprinting still uses `followDistance + 2.5`. Underwater target pose is mirrored,
> with `aiStandingUnderwater` preventing vanilla from immediately restoring automatic swimming. Open-surface air
> breathing uses pitch `0.0F`, jumping and `Pose.STANDING` instead of the upward `-90` pose or a zero-velocity lock.
> Focused default, threshold, pose and breathing-input tests are included; exact-head CI is required.

> **Underwater tunnel follow-up (2026-12-27):** sufficient Water Breathing duration releases an existing surfacing
> lock immediately instead of waiting for low-air recovery. A blocked eye-above tunnel uses a nearest same-level
> water candidate with clear feet/head for horizontal escape instead of zero velocity. `FollowPathEvaluator` accepts
> one-block tunnels when the mob is in water or swimming; `FollowTunnelController` preserves that pose on dry route
> sections and starts it within `1.5` blocks of the entrance. Focused unlock, escape, path and tunnel-entry tests are
> included; exact-head CI is required.

> **Trapdoor/door-reach follow-up (2026-12-27):** open hand-openable wooden trapdoors evaluate as `WALKABLE`.
> An open wooden trapdoor with `BlockTags.CLIMBABLE` directly below is also a ladder-column continuation in
> `FollowLadderGraph`; closed, iron, or unsupported trapdoors retain their ordinary policy. `FollowDoorReach` limits
> closing to `1.2..2.8` blocks with the existing hitbox guard, and `FollowDoorController` forgets tracked blocks once
> the companion is beyond `2.8`, preventing remote closing. Focused path, ladder and reach tests are included; exact-head
> CI is required.

## Paket Yapısı
```
com.povrax.aicompanion
├── AiCompanionMod.java          # komut, JOIN senkronizasyonu ve tick olayları
├── core
│   ├── CompanionPlayer.java     # ServerPlayer alt sınıfı + pipeline conductor
│   ├── CompanionModule.java     # modül arayüzü: tick(blackboard, player)
│   ├── CompanionBlackboard.java # ortak durum (busyWithCombat, state, hedef, ...)
│   ├── CompanionManager.java    # isim/UUID kaydı ve AI pipeline
│   ├── CompanionLifeCycle.java # hasar/ölüm durumu ve kesin server-tick kaldırımı
│   ├── CompanionPersistentState.java # companion-only stats/advancements
│   ├── CompanionDamageController.java # projectile real-hit/i-frame gate and effect suppression
│   ├── CompanionFallController.java # server-player fall-damage movement bridge
│   ├── CompanionModelPreference.java # loader-neutral slim preference and read-only texture metadata
│   ├── CompanionSwimmingPose.java # narrow-tunnel swimming retention and standing policy
│   └── CompanionDebugEvents.java # loader-neutral log/frame events; no client imports
├── client
│   ├── AiCompanionClientMod.java # F9 keybinding + AFTER_TRANSLUCENT registration
│   ├── CompanionDebugScreen.java # persistent, non-pausing draggable debug window
│   ├── CompanionConsoleScreen.java # double-F9 translucent curtain + Copy/Clear
│   ├── CompanionDebugLog.java # bounded thread-safe client log buffer
│   ├── CompanionLogView.java # shared bottom-anchored log scrolling calculations
│   ├── CompanionDebugBridge.java # immutable client snapshots and 64-point trails
│   ├── DebugKeyHandler.java # single/double-F9 state machine (400 ms)
│   ├── DebugOverlayState.java # pure client-side F9 transition values
│   ├── DebugWorldRenderer.java # camera-relative routes, waypoints, targets and trails
│   └── mixin
│       └── PlayerInfoMixin.java # client-only PlayerSkin model override
├── spawn
│   ├── CompanionSpawner.java    # async spawn, profil senkronizasyonu ve yaşam döngüsü
│   ├── CompanionNetwork.java    # private no-socket connection ve packet-discarding listener
│   ├── CompanionSkin.java       # Mojang profil/texture lookup + appearance-only updates
│   ├── CompanionAppearance.java # PlayerInfo remove/update ve entity re-tracking
│   └── CompanionEquipment.java  # companion-only non-empty equipment packet broadcast
├── navigation
│   ├── FollowModule.java        # synchronous route ownership and every movement input
│   ├── FollowSteering.java      # same-plane look-ahead, wrapped-yaw brake and separation
│   ├── FollowDoorController.java # vanilla door/trapdoor/fence-gate interaction and range policy
│   ├── FollowDoorReach.java       # bounded 1.2..2.8 block closing and remote-reach guard
│   ├── FollowTrapdoorScanner.java # own-column closed wooden trapdoor scan and head-clearance guard
│   ├── FollowTrapdoorPolicy.java  # shared TOP/BOTTOM range, hitbox and passability policy
│   ├── FollowBarrierClearance.java # rear feet/head or trapdoor-above passage guard
│   ├── FollowWaterController.java # swim-enabled water routes, real swimming pose and air delegate
│   ├── FollowWaterInput.java      # pure water/shore input policies and output values
│   ├── FollowShoreExitPolicy.java # boolean shore-exit latch and forward-ground arming policy
│   ├── FollowWaterMotion.java     # water throttle and final non-sprint horizontal cap
│   ├── FollowAscentPolicy.java    # upward swimming input and pre/post-travel 0.16 velocity guard
│   ├── FollowTunnelController.java # dry/wet one-block tunnel pose and entry policy
│   ├── FollowAirController.java   # low-air/Water Breathing surfacing and breathing hysteresis
│   ├── FollowWaterGraph.java      # horizontal/vertical water edges and supported shore exits with clearance checks
│   ├── FollowLadderGraph.java     # main-graph ladder entries, vertical/top edges and fall malus
│   ├── FollowLadderSearch.java    # active trapdoor positions for route-owned ladder movement
│   ├── FollowLadderDescent.java   # active controlled horizontal/descent velocity policy
│   ├── FollowNarrowPassage.java   # 3.0-block block/2×1 center and jump/sprint guard
│   ├── FollowJumpClearance.java   # target-step two-block clearance for rising steps
│   ├── FollowThinRoute.java       # side-drop/gap detection and idempotent thin-route malus
│   ├── FollowRouteState.java      # passed-node, sprint-height and bounded recovery policy
│   ├── FollowPathEvaluator.java # hand-openable door/trapdoor/fence-gate policy and clearance checks
│   ├── VanillaPathfinder.java   # ground projection, vanilla PathFinder and immutable route snapshots
│   ├── FollowPathfindingProxy.java # swim-only 0.6-block Zombie proxy dimensions; land keeps vanilla proxy
│   ├── AirControlController.java # take-off yaw/air-lock state only; no movement inputs
│   ├── FollowProximityController.java # close-range hysteresis and damping
│   ├── FollowParkour.java      # stateless grounded cardinal edge-jump graph edges
│   ├── FollowTraversal.java     # water exit/climb, direct shore steering and edge-jump inputs
│   ├── FollowRotation.java      # bounded follow yaw/pitch rotation
│   ├── HazardEvaluator.java     # hitbox-margin hazard/drop checks
│   └── BoidsSeparation.java     # 0.8-block horizontal swarm separation
├── command
│   ├── CompanionCommand.java    # spawn, appearance, follow, list ve kill komutları
│   └── CompanionTargets.java    # kayıtlı string target + selector çözümü + filtreli öneriler
└── mixin
    ├── PlayerListMixin.java     # global PlayerList stats/advancement kayıtlarını atlar
    └── LivingEntityMixin.java   # companion equipment broadcast yolunu replace eder
```

Mixin resources: `aicompanion.mixins.json` common mixin'leri, `aicompanion.client.mixins.json`
ise yalnızca client `PlayerInfoMixin`'i kendi paketinde kaydeder.

## Sınıf Sorumlulukları (1 satır)
- **AiCompanionMod** — komutu, gerçek oyuncunun JOIN profil senkronizasyonunu ve tick hook'larını kaydeder.
- **CompanionDebugEvents** — Common/navigation kodu client sınıfı import etmeden log ve immutable frame event'leri yayınlar; client yalnız consumer kaydeder.
- **AiCompanionClientMod / DebugKeyHandler / DebugOverlayState** — Client-only F9 state machine and pure transitions.
  A single F9 cycles `HIDDEN -> DEBUG focused -> CONSOLE focused -> HIDDEN unfocused`. A double F9 within `400 ms`
  toggles focus on the gesture's initial non-hidden overlay; unfocused live HUD remains visible with `focused=false`
  and `minecraft.setScreen(null)`, and another double refocuses it. A double starting at `HIDDEN` has no console mode.
  `[X]`/focused `ESC` fully hides the overlay.
- **CompanionDebugScreen / CompanionConsoleScreen / CompanionLogView** — Non-pausing draggable/resizable windows
  with `[X]` controls and persistent unfocused HUD layers. Both log views use scissor clipping,
  `font.plainSubstrByWidth(...)` truncation, bottom-relative `scrollOffset`, wheel scrolling and a thin right scrollbar;
  offset zero keeps new logs at the bottom.
- **CompanionDebugBridge / DebugWorldRenderer** — Client-only immutable snapshot and client-tick 64 tick trail copy;
  camera-relative hitbox, route, trail and view-ray drawing uses `bufferSource()`, `RenderType.lines()` and
  `LevelRenderer.renderLineBox`, followed by `endBatch(RenderType.lines())`. Routes use `ROUTE_WIDTH = 7.0F` with
  bright magenta/cyan lines, white waypoint boxes at every route `BlockPos.getCenter()`, a bright yellow active-goal
  frame, and a thin companion-eye-to-target-player line. Blend/depth/line-width state is restored; player mode uses
  the local player.
- **CompanionModule** — `tick(blackboard, player)` sözleşmesi; her modül tek yetenek.
- **CompanionBlackboard** — Modüller arası paylaşılan durum (busyWithCombat, state, target, followRange…).
- **CompanionManager** — Companion'ları isim/UUID ile tutar ve AI pipeline'ını çalıştırır.
- **CompanionLifeCycle** — Hasar işaretini, ölüm kilidini ve 20 server-tick'lik kaldırım zamanlamasını yönetir.
- **CompanionPlayer** — `ServerPlayer` alt sınıfı; her AI tick'inde modülleri sırayla çağırır.
- **CompanionDamageController** — `ThrowableItemProjectile` için önceki i-frame `>10` ise reddeder; `<=10` ise
  positive-damage vanilla yolunu korur. `Player.hurt()`'un reddettiği `0.0F` snowball/egg dalında yalnız hurt
  animation, nearby packet, `PLAYER_HURT` sound, velocity-directed knockback ve blackboard kaydı uygulanır.
  Non-projectile vanilla cooldown branch'i değişmez.
- **CompanionFallController** — `travel()` etrafında başlangıç pozisyonunu snapshot'lar ve canlı server
  companion için gerçek hareket delta'sıyla `doCheckFallDamage(...)` çağrısı yapar. `ServerPlayer.checkFallDamage()`
  entity move sırasında boş olduğu için fall-distance accumulation, landing reset ve damage aynı vanilla
  server-player yolundan geçer; explicit ikinci hasar çağrısı yoktur.
- **CompanionModelPreference** — `aicompanion:slim` profil tercihini loader-safe biçimde okur/yazar ve
  Mojang texture metadata'sını yalnızca okur; imzalı texture `value`/`signature` alanlarını değiştirmez.
- **PlayerInfoMixin** — Client-only `PlayerInfo.getSkin()` dönüşünde yalnız `PlayerSkin.Model` değerini
  SLIM/WIDE yapar; texture, cape, elytra ve secure kayıtlarını aynı record alanlarıyla korur.
- **CompanionPersistentState** — Companion için kalıcı dosya yazmayan stats/advancement nesneleri üretir.
- **PlayerListMixin** — Yalnızca `CompanionPlayer` için global stats/advancement map kayıtlarını atlar; gerçek oyuncularda vanilla davranışı değişmez.
- **CompanionSpawner** — Async spawn'ı, profil senkronizasyonunu, blok çarpışmasını ve cleanup'i orchestrate eder.
- **CompanionNetwork** — Private no-socket connection ve companion'a adreslenen paketleri discard eden listener'ı yönetir.
- **CompanionSkin** — Bağımsız UUID profili hazırlar; `changemodel` yalnız companion tercihini günceller,
  imzalı texture property'sini byte-for-byte korur; isim/UUID ve gerçek oyuncu profili değiştirmez.
- **CompanionAppearance** — Appearance değişiminde aynı dimension'daki gerçek viewer'lara PlayerInfo remove/update gönderir ve entity tracking'i yeniler.
- **FollowWaterCentering / FollowWaterRoute / WaterRouteSteering** — Share ceiling-aware swimmer targets for underwater progression, centering and look-ahead; solid ceilings use `pos.getY()+0.20`.
- **FollowRouteState** — Owns approach/passed-node decisions, rising-node holds, next-two-node sprint height checks, collision-recovery policy and bounded stuck/recovery state.
- **FollowLadderSearch / FollowLadderDescent** — Active trapdoor positions and controlled descent velocity for route-owned ladder movement; the disabled controller/progress state is removed.
- **FollowNarrowPassage** — Finds the exact openable block or next-two-node 2×1 entry requiring centered no-jump/no-sprint movement.
- **FollowModule / VanillaPathfinder** — `FollowModule` owns the synchronous route, `nodeIndex`, proximity holding,
  stuck recovery and movement inputs. `resolveGroundGoal` scans at most 32 blocks below an airborne, non-water
  target for the first collidable support and routes to its top; the same resolved goal drives ladder height checks.
  The pathfinder starts with `setCanOpenDoors(true)` for the shortest passable route and retries with `false` only
  when that route is empty.
  Approach advancement retains `0.75` (`0.35` at shore); passed-node overshoot requires a following node, negative
  `toCurrent · toNext`, and full distance `<1.8`. Narrow passages and shore/turn guards use exact block/node centers.
  Stair/drop and `collisionJump` recovery force forward input and `jumping=true`; rising-node holds also block
  recovery-time advancement. After 10 stationary recovery ticks it advances an available next node or clears the
  route, while other backward recovery remains unchanged.
- **FollowSteering** — Selects the farthest same-plane, collision-clear node in the `nodeIndex..nodeIndex+3`
  window and uses its `getBottomCenter()` for steering without advancing `nodeIndex`; the active/next node still
  owns progression and jump/sprint vertical checks. Requested-yaw differences use the shortest wrapped angle;
  `>25°` disables sprint and multiplies horizontal velocity by `0.65` while preserving vertical velocity.
- **FollowDoorController / FollowTrapdoorScanner** — Scans `nodeIndex..nodeIndex+2` route passages for closed
  hand-openable wooden `DoorBlock`, `TrapDoorBlock` and `FenceGateBlock` instances. Before route candidates, it also
  scans `self.blockPosition()`, `above()` and `above(2)` for closed non-iron wooden TOP/BOTTOM trapdoors within `2.5`
  blocks when the eye-to-top head box does not intersect the candidate, and applies the same trapdoor hitbox/range and
  rear-clearance policy. Ordinary interactions open at 1.0–2.2 blocks before entry, outside the block hitbox. Closed
  wooden `Half.BOTTOM` trapdoors retain the established exception: `canRouteInteract` ignores hitbox intersection and
  accepts a center distance up to `2.5` blocks. TOP trapdoors use the `1.0`-block lower bound and hitbox check with the
  same `2.5`-block maximum, while still requiring `FollowBarrierClearance`. It
  normalizes an upper door half to its lower half, faces the block, calls
  `swing(InteractionHand.MAIN_HAND, true)`, and invokes vanilla `BlockState.useWithoutItem` with a horizontal-faced
  `BlockHitResult`. Candidates are limited to the active route segment, and only blocks opened by this controller
  are tracked for closing. A tracked block must first be entered; after the inflated (`0.2`) hitbox is fully clear
  and the block center is at least 1.2 blocks away, it turns back and closes it. `FollowBarrierClearance` also
  requires clear rear feet/head positions for doors/gates or clear `above()` for trapdoors before every opening or
  closing; climbable blocks count as passable clearance, including ladder-above. Route direction selects the rear side.
  Ladder trapdoor interaction uses the same shared trapdoor policy through the direct close-range path;
  no client class or silent state-only toggle is used.
- **FollowPathEvaluator / VanillaPathfinder door routing** — `FollowPathEvaluator` explicitly maps closed
  hand-openable wooden doors, trapdoors and fence gates to `WALKABLE_DOOR` in the door-aware pass. Iron doors and
  trapdoors remain blocked, and a closed trapdoor is blocked when `pos.above()` has collision unless it is climbable.
  When already swimming, a collision-free `pos` with collision at `pos.above()` is instead `WALKABLE` so a preserved
  swimming pose can traverse a one-block tunnel after water ends. The pathfinder tries
  this door-aware route first and retains an open-only retry for an empty route. A non-empty partial route refreshes
  immediately when the companion is within `2.0` blocks of its last node, without waiting for the 15-tick interval.
  `FollowPathEvaluator.getNeighbors`
  also gives traversable nodes with side ground drops/gaps greater than `1.5` a `3.0F` transition-cost malus via
  `FollowThinRoute`; max aggregation prevents repeated visits from accumulating it, and negative/blocked nodes stay
  unchanged. `FollowDoorController` performs `swing(MAIN_HAND, true)` and vanilla `useWithoutItem` interaction for
  the resulting route nodes.
- **FollowLadderGraph / FollowPathEvaluator** — Adds horizontal entry to climbable blocks, `y+1`/`y-1` ladder edges,
  clearance-checked top-platform horizontal edges and horizontal ladder-top entrances to the same vanilla neighbor
  array. A top entrance requires the horizontal destination's `below()` to be climbable and two clear body positions.
  Ladder and top-entrance edges use a `0.5F` minimum cost malus; ordinary non-ladder neighbors dropping at least two
  blocks receive an idempotent `16.0F` malus. Body clearance accepts climbable blocks and operable wooden TOP/BOTTOM
  trapdoors, while blocked/iron/obstructed passages remain excluded.
- **FollowModule direct ladder movement** — The main route owns ladder steps; `FollowModule` calls its direct climb
  writer and, while attached, writes horizontal centering plus `DESCENT_SPEED = -0.15` downward velocity without jumping.
  Vertical route nodes use full 3D approach distance so they cannot be skipped by horizontal node advancement. The disabled
  `FollowLadderController` and `FollowLadderProgress` state are removed; `FollowLadderSearch` and `FollowLadderDescent`
  remain active helper/policy code, not a competing route owner.
- **FollowWaterController / FollowWaterInput / FollowAirController** — Own water route snapshots and node progression.
  `FollowShoreExitPolicy` arms and clears the boolean shore-exit latch before proximity; while active, the controller
  calls `lockedShoreExitInput` once before pose/route/A* work. Normal underwater movement uses the shared `0.55F`/`1.0F`
  throttle and final `0.15` non-sprint horizontal cap. Deep dives retain `vy = clamp(dy * 0.12, -0.22, 0.22)` and the
  strict `distance > followDistance + 2.5` sprint threshold.
  Stopping, cancellation and leaving water clear the AI swimming flag, subject to the narrow-tunnel pose exception.
  `FollowAirController` retains its `<=90`/`>=240` hysteresis and collision-clear upward surfacing; while underwater,
  Water Breathing also suspends following when remaining duration is at most `(int) Math.ceil(depth) * 8 + 60`, where
  depth is measured to the nearest open surface. `FollowWaterGraph` adds same-column `y±1` water edges and horizontal
  `from.relative(dir).above()` shore exits only for a non-water destination with solid non-climbable support below and
  two clear body positions; land pathfinding does not add water edges. CI run `52429464343` / job `162185070389`
  covers the earlier focused tests; U7 code head `04406ac` passed CI `52441163451` / job `162224301337`.
- **FollowProximityController / FollowRotation** — Uses `enterDistance = max(1.2, board.followDistance)` and
  `exitDistance = enterDistance + 0.7`; water holding uses full 3D distance with the same exit hysteresis, damps
  horizontal motion and removes underwater vertical drift. Surface holding resets swimming and requests jumping, while
  underwater holding does not. Route body yaw follows the path through `setYRot`/`yBodyRot`; head yaw/pitch
  softly tracks the target player's eyes with 18-degree steps and a ±55° body-relative neck limit. Air control keeps
  the locked body yaw and forward input while applying the same head tracking. Normal route/air head pitch keeps the
  previous ±90° limit with an 18-degree soft step; close-range pitch retains its 18-degree step and ±45° clamp.
- **HazardEvaluator edge/shore/downhill policy** — `isNearDropEdge(CompanionPlayer)` checks the forward and left/right support
  columns one block away for drops greater than two blocks. On a flat route (`nextY <= selfY + 0.1`), a nearby
  edge suppresses jump and sprint; the check is stateless, so normal movement resumes after the edge.
  `isNearWaterOrDrop(self)` applies the stricter `>1.0`-block drop threshold and water detection to the same
  forward/left/right columns. While it is active, look-ahead and separation are disabled, steering uses only
  `next.getBottomCenter()`, and its approach distance narrows to `0.35`; passed-node overshoot uses the common
  dot-product/distance rule. `isDownhillSlope(self, next)` also detects a
  lower next node or a `>1.5`-block descent in the next two support columns; downhill movement suppresses both
  jump and sprint while flat and uphill routes keep their normal policy.
- **AirControlController** — Stores take-off yaw and air-lock state only. `FollowModule.applyAirControl` writes forward
  `zza = 1.0F`; there is no reverse-throttle/air-brake input path. The separate stuck `recover` backward input is
  unchanged except near a drop edge or stair/slab, where recovery aligns forward to the next center with jumping
  enabled and applies the 10-tick progression guard. Direct ladder movement cancels the air lock while the main route
  owns the climb/exit step.
- **FollowParkour** — Stateless grounded/non-floating cardinal graph edges with explicit clearance, landing and malus rules.
- **FollowTraversal** — Water exit/climb, stateless edge-jump inputs and elytra decisions remain here. `WATER_EXIT_MAX_HEIGHT` is `0.65`, so only
  reachable level/half-step shores count as `waterExit`. Direct `targetPos.subtract(selfPos)` steering remains for a
  valid exit and the water-target fallback when horizontal target distance is `<4.5`; the no-exit shore route is owned
  by `FollowWaterController`. Deep-dive and far-surface modes disable jumping; near targets retain normal walk/jump
  input and the existing `shouldSurface` policy.
- **FollowJumpClearance / FollowTraversal safety policies** — `hasLowCeiling` checks collision at `pos.above(2)` for
  flat routes. For a rising or collision step, `FollowJumpClearance` ignores the origin ceiling and requires clear
  `targetStep.above()` and `targetStep.above(2)` instead; collision steps use the same target-clearance check. Low
  ceilings still use exact next-node center steering and disable jump/sprint when the target is not clear. Ordinary
  solid one-block front obstacles are not narrow passages.
  `FollowNarrowPassage` recognizes hand-openable doors, trapdoors and fence gates within 3.0 blocks and checks the
  next two route nodes for collision-backed 2×1 entries. These routes disable look-ahead, jump and sprint and steer
  directly to the relevant block/node `x + 0.5, z + 0.5` center. Stair/slab support disables sprint and normally
  permits jump only for an ascending node, except for a clearance-checked collision step.
- **FollowModule jump/sprint policy** — `FollowTraversal` owns target-aware jump policy. Within
  `followDistance + 2.5` horizontal blocks, flat pre-jump and sprint are disabled; a higher node or a collision step
  whose top is within `selfY + 1.25` and has body clearance can still jump. Farther grounded routes use automatic
  sprint-jump. The current next node is checked by `shouldJump`; either of the following two nodes
  (`nodeIndex+1..nodeIndex+2`) within 1.5 blocks can request a rising-node jump only after the current segment and
  candidate target clearance pass. Rising targets ignore the origin ceiling and use their own two-block clearance.
  Sprint also
  requires grounded, non-water, no horizontal collision and a flat next node; edge, downhill, narrow-passage and
  low-ceiling guards retain priority.
  `VanillaPathfinder` uses a `4000`-node budget, `regionRadius = ceil(min(followRange, 40.0F) + 8)` and
  `min(followRange, 40.0F) * 1.5F` path distance, with an optional swim-enabled constructor for water routes.
- **FollowProximityController / FollowRotation / HazardEvaluator / BoidsSeparation** — Retain close-range hold/damping,
  bounded facing, hazard/drop checks and 0.8-block horizontal separation respectively.
- **CompanionEquipment / LivingEntityMixin** — Boş equipment değişikliği için packet göndermez; companion armor/hand değişikliklerini aynı dimension'daki gerçek viewer'lara broadcast eder.
- **CompanionTargets** — Anonim `ArgumentType` yerine kayıtlı `StringArgumentType.string()` girdisi ve selector tablosuyla tırnaksız `@a/@e/@p/@n/@r/@s`, quoted isim ve ownership/permission filtreli çözüm/öneri sağlar.
- **CompanionCommand** — Spawn, hedefli follow/kill, `changeskin`, `changemodel wide|slim` ve yalnızca kendi companion'larını gösteren `list` komutlarını sağlar; selector literal'ları target argument'ın sibling'idir.

## Önemli Tasarım Kararları
- Companion global **`PlayerList.players` / `playersByUUID`'a eklenmez**. `ServerLevel.addNewPlayer(...)`
  entity manager, chunk tracking ve level player collection'ını kullanır; gerçek oyuncu oturumu oluşturmaz.
- `ServerPlayer` süper constructor'ı stats ve advancements için `PlayerList` çağırır. Bu iki metoda
  `PlayerListMixin` HEAD enjeksiyonu yapılır; companion için global private map'lere yazılmaz.
  `CompanionPersistentState` boş bir `ServerAdvancementManager` ve companion-specific, hiçbir zaman
  oluşturulmayan dosya yolları kullanır; stats/advancement save, award/revoke ve flush işlemlerini devre dışı bırakır.
  Sonradan yapılan lookup'lar `ServerPlayer.getStats()/getAdvancements()` ile aynı nesneleri döndürür.
- Spawn sırası: mevcut gerçek viewer'lara `ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(...)`
  → `ServerLevel.addNewPlayer(...)` → `CompanionManager.register(...)`.
- Companion'ın private `DiscardConnection` ve `CompanionPacketListener` sınıfları yalnızca public
  vanilla metotlarını override eder. Netty channel'a, private alanlara veya Forge-only `channel()`
  accessor'ına erişilmez; companion'a adreslenen paketler discard edilir.
- Tick ayrımı bytecode ile doğrulandı: `Player.isAlwaysTicking()` true olduğu için level entity callback'leri
  `ServerPlayer.tick()` çağırır. `END_SERVER_TICK` hook'unda private listener ayrıca `doTick()` çağırır;
  ardından AI pipeline çalışır. Gerçek oyuncunun keep-alive ve movement anti-cheat'i çalıştırılmaz.
- `ServerPlayConnectionEvents.JOIN`, Fabric API source ve vanilla `placeNewPlayer` sırası incelendiğinde
  player-abilities paketi construction sırasında, global/level player registration'dan önce çalışır.
  Hook yalnızca joining player'a canlı companion PlayerInfo paketleri gönderir.
- `CompanionLifeCycle` ölüm anında public `MinecraftServer.getTickCount()` değerini kaydeder.
  `END_SERVER_TICK` hook'u `CompanionSpawner.serverTick` üzerinden her tick'te bir kez çağrı yapar;
  20 tam server tick sonra entity `removePlayerImmediately(..., DISCARDED)` ile silinir. Vanilla
  `LivingEntity.tickDeath()` bu `ServerPlayer` subclass'ında reliable bir hook değildir; explicit path kullanılır.
- Aynı cleanup path'i advancement listener'larını kapatır, `ClientboundPlayerInfoRemovePacket` gönderir
  ve manager kaydını identity-safe şekilde temizler; removed/disconnected companion'lar da temizlenir.
- `SERVER_STOPPING` hook'u dünyalar hâlâ varken aynı cleanup path'ini tüm companion'lara uygular;
  böylece integrated-server restart'ında registry'de companion kalmaz.
- Spawn sırasında private listener kurulduktan sonra vanilla'nın `initInventoryMenu()` çağrısı da
  container listener/synchronizer bağlantısını kurmak için uygulanır.
- Companion global `PlayerList`te olmadığı için vanilla'nın chunk-sender drain'i ona işlemez;
  listener tick'inde mevcut `ChunkTrackingView` içindeki pending chunk'lar `dropChunk` ile
  discard edilir. Client batch/ack sahtekarlığı veya reflection kullanılmaz.
- Bağımsız random UUID zorunludur. Kopyalanan signed texture'ların bu UUID ile klient tarafından
  kabul edileceği iddia edilmez; skin rendering in-game test gerektirir.
- Async skin lookup'ından sonra owner'ın hâlâ canlı olduğu ve ismin hâlâ serbest olduğu yeniden kontrol edilir.
- Follow yaw'ı vanilla `Entity.calculateViewVector` ile eşleşir: yatay forward `(-sin(yaw), cos(yaw))`,
  hedefe bakış `atan2(-dx, dz)`; pitch `-atan2(dy, horizontalDistance)`.
- `CompanionBlackboard` her companion için `knockbackVelocity` ve `knockbackTicks` tutar. `CompanionDamageController`
  entity kaynaklı ana hedef/sweep ve önceki i-frame'i sıfır olan başarılı ilk `ThrowableItemProjectile` isabetinde
  standart knockback uygular; delta movement'ı blackboard'a snapshot'lar. Aktif i-frame projectile spam'ı
  vanilla partial-hit veya custom hit/knockback efekti üretmez. Counter pozitifken `FollowModule` input yazmaz.
  `travel()` yalnızca AI input vektörünü sıfırlar ve vanilla `super.travel(Vec3.ZERO)` üzerinden friction,
  gravity, collision ve wall sliding'i çalıştırır; knockback delta'sını her tick yeniden uygulamaz.
  Non-projectile vanilla cooldown sayacı (`>10` eşiği) korunur; projectile real hit full-hit sayacı `20`'dir.
  Bu iki değer aynı davranış iddiası değildir. `hurtMarked` temizlendikten sonra `companionTick()`/`aiStep()`
  başında kayıtlı velocity yalnızca bir kez `setDeltaMovement` ile restore edilir.
- `CompanionFallController`, vanilla `travel()` sonrasında `doCheckFallDamage(dx, dy, dz, onGround())`
  çağırır; gerçek oyuncunun move packet handler'ındaki server-player fall path'ini taklit eder. Böylece
  `fallDistance` birikimi, block `fallOn()`/`causeFallDamage()` ve landing reset'i vanilla kurallarıyla
  çalışır. `ServerPlayer.checkFallDamage()` entity move sırasında boş kaldığı için aynı inişte ikinci
  automatic hasar çağrısı oluşmaz.
- Sprint interruption collision/hit yollarında korunur. Aktif route varken Follow modülü yalnızca target yatay
  mesafesi `>4.5`, grounded, su içinde değil, horizontal collision yok ve active-node dikey farkı `<=0.1` iken
  `setSprinting(true)` çağırır; `<=4.5` sprint'i kapatır.
- `FollowModule`, `HazardEvaluator` ve `VanillaPathfinder` hareketi `setPos()` ile teleport etmez; hareket vanilla
  player tick/`travel()` collision ve wall-slide yolundan geçer. Vanilla pathfinder synchronous çalışır ve immutable
  route snapshot'ları yayınlar.
- Companion su içindeyken su route snapshot'ı kullanılır. Derin dalış ve uzak yüzey yüzüşünde jumping kapalıdır;
  yakın hedefte veya `waterExit` aktifken normal walk/jump ve mevcut `shouldSurface` davranışı korunur.
- Equipment packet'ı companion'a ait private listener'a değil, aynı dimension ve 64 blok tracking range
  içindeki gerçek `ServerPlayer` viewer'lara gönderilir. Empty change map'i packet üretmez.
- `/companion followdistance` varsayılanı 3.0, `/companion followrange` varsayılanı 32.0'dır; ikisi
  de maksimum 64.0'ı Brigadier ile sınırlar ve 3D mesafeyle çalışır. Pathfinding araması 40.0 blokla sınırlıdır. Hedefli formlar kayıtlı string
  argument ve canlı companion adı/seçici önerileri kullanır; unquoted selector'lar sibling literal
  dallarıyla parse edilir. `@a/@e` tüm izinli companion'ları, `@p/@n` en yakınını, `@r` rastgele birini,
  `@s` ilkini seçer; diğer girdi büyük/küçük harf duyarsız tam isimdir. Değiştirme işlemleri owner UUID'si
  veya `source.hasPermission(2)` kontrolünden geçer.
- `changeskin` yalnızca Mojang/online player textures property'sini kopyalar; kaynak skin'in model
  metadata'sı salt-okunur olarak tercihe çevrilir. `changemodel` texture JSON'unu decode/re-encode
  etmez; yalnız `aicompanion:slim` unsigned profil property'sini ve companion'ın `slimModel` alanını
  günceller. Existing PlayerInfo remove/update paketi bu property'yi client'a taşır; client mixin'i
  yalnız model alanını değiştirir. Her iki yol da companion'ın adını ve UUID'sini korur.
- FollowModule, owner UUID'sini `PlayerList.getPlayer(ownerUuid)` ile her tick yeniden çözümler;
  owner geri döndüğünde followTarget otomatik olarak yeniden bağlanır.
- Aktif `FollowModule` rotası synchronous `VanillaPathfinder` snapshot'ından gelir; route değiştiğinde `nodeIndex`
  sıfırlanır ve cross-level route reset uygulanır. Node ilerlemesi mevcut `0.75` approach/overshoot kurallarını kullanır.
  Su, tırmanma, knockback ve air-lock dalları input önceliklerini korur; runtime/in-game doğrulaması ayrıdır.

## Doğrulama Durumu
- The current A-package head is validated by the exact-head `build` workflow on PR #8. It includes the two-pass
  door/trapdoor/fence-gate evaluator, narrow/shore steering, forward recovery and ladder controller. Focused unit
  tests cover ground projection, ladder timeout/reset, passed-node progression, openable block types and the 3.0-block
  passage boundary. CI is compile/unit-test evidence only; no GameTest, dedicated-server runtime or in-game behavioral
  approval is claimed.
- Güncel navigation/debug code head'leri: `d784ad8` run `52314727182`, `3e505f4` run `52314935798`,
  `4d6ae2d` run `52315175257`, `4c14bb5` run `52315936809`, `eacdee0` run `52316217717`,
  `56eb525` run `52316557320`, `e9e0712` run `52316738686`, `3684e10` run `52317021891`,
  `5da5fc1` run `52317188475` ve `c693eb3` run `52317876273`; her biri exact-head Actions `build`/`test` başarılıydı.
- Follow look-ahead/edge-safety head'leri: `54ac225` run `52326971936`, `792dcda` run `52327212985`,
  `80d4052` run `52327467899`, `30049d8` run `52327937272` ve `0fad963` run `52328102577`;
  her biri exact-head Actions `build`/`test` başarılıydı.
- Follow range/pitch/terrain/water head'leri: `06bb78e`/`52337500656`, `bae04bd`/`52337749813`,
  `3c36dca`/`52337985258`, `410706c`/`52338229022`, `d817091`/`52338418206`, `fd9d3ae`/`52338658541`,
  `4680c49`/`52338903174`, `3bfb996`/`52339290870`, `74769e5`/`52339579643`, `8086185`/`52339762266`,
  `0ac6ee5`/`52340155684`, `b3dac47`/`52340447131`, `48d703d`/`52340632467`, `01dd098`/`52340956658`,
  ve `5d33619`/`52341094983`; her biri exact-head Actions `build`/`test` başarılıydı. Son downhill kuralı current ground’a göre iki forward
  kolondaki `>1.5` alçalmayı denetler; komşu forward kolonlar arası ayrı bir eşik uygulamaz.
- Realism/safety/door/path/water code heads: `2f26445`/`52349167704`, `d27b8d2`/`52349415595`,
  `60af442`/`52349657697`, `2d537de`/`52349836478`, `9b712b1`/`52350080790`, `a87bf99`/`52350305828`,
  `5e6de03`/`52350548553`, `a038bcc`/`52350798866`, `6b2468f`/`52351022750`, `fd69766`/`52351314232`,
  `21cc100`/`52352023224`, ve `4e71653`/`52352704099`;
  her biri exact-head Actions `build`/`test` başarılıydı. `79fa993`/`52341271373` previous clean baseline de doğrulandı.
  Documentation-only heads ayrıca exact-head CI'da doğrulanır.
- CI yalnız derleme/unit test kanıtıdır; in-game, dedicated-server runtime veya GameTest onayı değildir.
- Aşağıdaki eski graph/executor kayıtları tarihseldir; kaldırılan sınıfların güncel mimariyi temsil ettiğini göstermez.
- Graph-only route `2f76cc9`: Actions run `52243548646` / job `161558321208`, build pass (42s).
- Proximity exit synchronization `5bcf1a0`: Actions run `52243705007` / job `161558812322`, build pass (47s).
- Corrected node-overshoot revision `1538ba0`: Actions run `52244309232` / job `161560704613`, build pass (36s).
  The initial `f3cf965` run exposed only a floating-point boundary assertion in the new test; that test value was corrected.
- Node executor / goal-selection code revision `307c7ce`: Actions run `52237333291` / job `161538568756`,
  gerçek Gradle `build` ve JAR upload başarılı (`build pass`, 47s). In-game node traversal, water surfacing,
  parkour and long-range segment validation remain separate; no runtime completion is claimed from CI alone.
- Finished-route and corner-clearance correction `9c59a6e`: Actions run `52240177805` / job `161547606268`,
  `build pass` (41s), JAR upload successful. In-game Sphagetti corner traversal remains a separate validation item.
- Resmî 1.21.1 server JAR ve Mojang mappings SHA-1 değerleri doğrulandı; ilgili sınıfların bytecode'u incelendi.
- Düzeltilmiş mapping/remapper 6.148 sınıfı hatasız işledi. Önceki follow-up production kaynakları,
  ECJ 3.39.0/Java 21 ile named server + bundled libraries + compile-only Fabric/Mixin stubs kullanılarak
  exit 0 ve diagnostic olmadan derlendi. Bu gerçek Fabric/Gradle build veya runtime testi değildir.
- `src/test/java` unit testleri de derlendi; gerçek JUnit 4.13.2 runner ile **3 test geçti**.
  Kapsam: knockback counter/reset/default değerleri ve sprint'in strict >4.0, collision, safe-route,
  flat-route koşulları. Bu unit testler in-game GameTest'in yerini tutmaz.
- Loom 1.7 source'ü `useLegacyMixinAp = true` + `defaultRefmapName` gereksinimini doğruladı;
  `aicompanion.mixins.json` ve `fabric.mod.json` mixin config'i içerir.
- v0.2.1 follow-up 1. fazın tamamı Actions run `52187841081` / job `161380299792` ile `build pass` (39s)
  aldı; in-game selector/knockback/model/sprint doğrulaması bekleniyor.
- Güncel command/knockback revision `6312d42` Actions run `52203608715` / job `161430868392` ile
  `build pass` (31s) aldı; selector regression testleri geçti. In-game login/selector/knockback/i-frame/travel
  doğrulaması ve ayrı onaylı GameTest hâlâ bekleniyor.
- PR #4 HEAD `60a9b0f` için GitHub Actions run `52172236837` gerçek Gradle build ve JAR upload ile başarılıydı
  (48s). Artifact `aicompanion-mod`, ID `18001281273`, 58.937 bayttır. In-game ve GameTest doğrulaması bekleniyor.
- PR #5 code revision `24c4093` için Actions run `52176236328` / job `161342807027`: Gradle `build` ve JAR upload başarılı (`build pass`, 33s).
- Yerel gerekli komut `gradlew.bat build`; bu sandbox'ta wrapper/Gradle bulunmadığı için çalıştırılamadı.
  Gerçek server GameTest kurulumu kullanıcı tarafından ayrı onayda ertelendi; EULA veya ayrı gametest
  source set eklenmedi.
- Projectile Step 2 revision `89cf095`: Actions run `52212548130` / job `161459583227` ile gerçek
  Gradle `build` ve JAR upload başarılı (`build pass`, 42s); policy unit testleri build kapsamındaydı.
  In-game projectile spam/knockback ve ayrı onaylı GameTest hâlâ bekleniyor.
- Fall-damage correction `9e49f24`: Actions run `52212994790` / job `161460997985` ile gerçek Gradle
  `build` ve JAR upload başarılı (`build pass`, 35s). In-game fall-damage doğrulaması ve ayrı onaylı
  GameTest hâlâ bekleniyor; runtime tamamlama iddiası yapılmıyor.
- Step 4 code revision `62fde5e`: Actions run `52214172730` / job `161464794186` ile gerçek Gradle
  `build` ve JAR upload başarılı (`build pass`, 43s). In-game slim/wide, signed-texture ve client
  mixin application doğrulaması bekleniyor; runtime tamamlama iddiası yapılmıyor.
- Debug UI/3D revision `0400e87`: Actions run `52212160883` / job `161458352636` ile gerçek
  Gradle `build` ve JAR upload başarılı (`build pass`, 42s). In-game F9/drag/log/3D doğrulaması
  ve ayrı onaylı GameTest hâlâ bekleniyor; runtime tamamlama iddiası yapılmıyor.
- In-game kontrol listesi: mixin application/refmap, spawn sırasında null-channel/queue hatası,
  takip ve inventory tick'i, late join, ölüm/removal cleanup, copied skin rendering, knockback friction/
  gravity, sprint interruption/resume, equipment packets, water surfacing, pre-jump, look-ahead target choice,
  sharp-turn braking, cliff-edge/downhill suppression and recovery, configured follow range/distance, ceiling and
  stair/slab centering, vanilla door/trapdoor interaction, body/head tracking, long-range stair routes, continuous
  swim-enabled shore routing, soft pitch, hazard/drop avoidance ve async pathfinding.

## Live-game specification follow-up — 2026-12-27

### Attitude, stance and command architecture
- `CompanionBlackboard.Attitude` is now `PASSIVE`, `NEUTRAL`, `AGGRESSIVE`; both mob and player baselines start at `PASSIVE` on spawn/reset.
- `CompanionStance` owns the pure sit/stand/follow state transitions and the visible `Pose.SITTING`/upright combat-stand latch. Sitting remains latched while `busyWithCombat` temporarily stands the companion, then restores the sitting pose automatically.
- `/companion sit`, `stand`, and `follow` accept companion names and unquoted `@a/@e/@p/@n/@r/@s` selectors. Owner attacks require an explicit `/companion attack` order; automatic target selection excludes the owner.
- `CompanionTargets` inserts only formatting-free companion names. `ChatFormatting` is used solely for the Brigadier tooltip `Component`, never in the suggested/inserted string.

### Navigation and combat architecture
- `FollowRouteSafety` suppresses proximity arrival whenever `abs(targetY-selfY) >= 1.0`, including the aquatic route. `TerrainRoutePrefix` preserves validated `dy=+1` step/gap edges without disabling ordinary support/headroom checks.
- `NavigationEntityTarget` and `AquaticEntityTarget` adapt ground/aquatic queries to `LivingEntity`; `FollowModule.tickCombat` routes `combatTarget`, not the owner, through terrain and aquatic controllers.
- Combat uses full-cooldown/max-reach engagement above 7.0 HP, low-HP retreat only at `<=7.0`, smooth yaw/pitch aiming, a 25-degree facing gate plus line-of-sight, and dedicated `[COMBAT_XRAY]`/`[COMBAT_DECISION]` file telemetry.
- Idle pickup uses smooth drop looking, sprint only beyond 4.0 blocks, and `zza=0.65`/no sprint at or below 4.0. Eating uses MAIN_HAND `startUsingItem`, the full vanilla use duration/remaining ticks, and vanilla finish only after completion. Death drops and clears main inventory, armor, and off-hand before broadcasting entity event 60.

### Verification boundary
- Focused JUnit tests cover deterministic attitude/stance, selector, parkour, pickup, eating preparation, death-drop, combat-policy, and logger contracts.
- CI proves compilation and unit tests only. Zero-hit combat, exact parkour timing, live pose visibility, and full 3D chase still require in-game/server validation; no runtime success is claimed here.
