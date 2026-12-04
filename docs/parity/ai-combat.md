# AI and combat parity

Search/open only when the task touches this domain. Status codes: see `INDEX.md`.

## AI

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Follow owner | `EntityAIShipFollowOwner` → `ShipFollowOwnerGoal` | PC | A: core guards, leash block, legacy formation pickup distance; M: same-/cross-dimension lifecycle and safe teleport; Owner resolution is now same-level only and teleport uses the shared safety gate |
| Sit / wait | `EntityAIShipSit` → `ShipSitGoal` | PC | A: sit start/tick/stop match legacy (clear path and targets each tick); read-only audit, not compiled or checked in game |
| Flee | `EntityAIShipFlee` → `ShipFleeGoal` / `ShipBrain` PANIC mirror | PC | A: health/owner-distance/sit/leash/grudge activation guards; M: failed-path teleport with config on/off and mounted ship; Restored legacy cooldown, distance, same-level and teleport gates |
| Guarding | `EntityAIShipGuarding` → `ShipGuardingGoal` | PC | A: formation markers to owner (4 on move, 6 every 16 ticks), guard-position teleport via `EntityHelper.teleportShipToPos`, dimension mismatch resets guard like legacy (`GuardDim` now real id via `EntityHelper.getGuardDimensionId`); old saves hold 0, so non-overworld guards are dropped once; not compiled or checked in game |
| Wander | `EntityAIShipWander` → `ShipWanderGoal` | PC | M: random movement while idle and suppression during crane/fishing; Uses `DefaultRandomPos` and restores crane/fishing guards |
| Floating | `EntityAIShipFloating` → `ShipFloatingGoal` | PC | A: depth tiers, suppression conditions and `isInGuardPosition` match legacy; movement feel still needs an in-game check |
| Pick item | `EntityAIShipPickItem` → `ShipPickItemGoal` | PC | A: fishing-hook block, ship voice, exp gain, dead item drop, target clear on stop; scan period stays `% 15` (earlier deliberate commit); Goal blocking interactions still unchecked |
| Revenge target | `EntityAIShipRevengeTarget` → `ShipRevengeTargetGoal` | PC | A: revenge time/target handling matches legacy; read-only audit |
| Range target | `EntityAIShipRangeTarget` → `ShipRangeTargetGoal` | DIFF | Deliberate repo changes kept: scan every 5 ticks, nearest target instead of random top-3, search box `inflate(r, 2r, 2r)` (b1821a3), target cleared in `stop()` (d43c3cd); `Math.round` range instead of legacy truncation (initial port) |
| Fuel-driven selector lifecycle | legacy `BasicEntityShip` fuel/task refresh → deferred refresh in `BasicEntityShip.aiStep` | PC | A: Selector refresh GameTest passes; M: exhaust/refuel during active combat; Fuel changes apply at the next safe server AI boundary; running Goals are stopped before replacement |
| Watch closest | `EntityAIShipWatchClosest` → vanilla/custom look Goal in current ship setup | PC | A: ship `LookAtPlayerGoal(4, 0.06)` with NoFuel block and hostile rate 0.1 match legacy priorities/values; Diff: legacy also skipped riding/invisible target players and ships riding a ship, vanilla goal only handles invisibility; vanilla `RandomLookAroundGoal`/`LookAtPlayerGoal` use LOOK(+MOVE) flags where legacy used none |
| Look idle | `EntityAIShipLookIdle` → current look-around behavior | PC | A: vanilla `RandomLookAroundGoal` (0.02 chance, 20-40 ticks) with NoFuel block; same flag difference as Watch closest |
| Open door | `EntityAIShipOpenDoor` → `ShipOpenDoorGoal` | PC | A: path-point door/gate search with body-sized box, wooden doors only, 30-tick open time, gates face away with open/close sounds; not compiled or checked in game |
| Mount / aircraft AI lists | legacy `BasicEntityMount.setAIList` / `BasicEntityAirplane.setAIList` → `BasicEntityMount.setAIList` / `BasicEntityAirplane.setAIList` | PC | A: mount gets Guarding 1, FollowOwner 2, Melee 12, OpenDoor 21, Floating 22, Wander 25 (12/7/0.8) as legacy, aircraft gets OpenDoor 11; Diff kept: repo-specific follow-host and attack goals on mounts (GameTests), the attack goal moved to priority 3; not compiled or checked in game |

## Combat

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Ranged attack | `EntityAIShipRangeAttack` → `ShipRangeAttackGoal` | IP | A: Compile/build + regression suite; M: UseMelee chase + cannon animation/particles; Restored legacy strict range boundary, 32-tick pursuit refresh, 64-tick combat-parameter refresh, and attacker/target feedback; movement feel and LOS timing still need in-game verification Audit vs legacy: repo-owned diffs kept (Math.max(5/10) delay clamp, stricter continue); not changed. |
| Melee/collide attack | `EntityAIShipAttackOnCollide` → `ShipAttackOnCollideGoal` | NA | Audit vs legacy: timing, range (width²·16) and 32-tick path refresh match; legacy attack-counter stall (`--delay == 0`) intentionally not ported |
| Skill attack | `EntityAIShipSkillAttack` → `ShipSkillAttackGoal` | IP | Goal logic matches legacy (audit); A: compile + full GameTest regression; M: visually verify Tatsuta charge/spin/beam timing and damage; Restored Tatsuta's legacy multi-phase heavy attack and final beam lifecycle |
| Attack result text | `ParticleHelper.spawnAttackTextParticle` / `ParticleTexts` → same symbols | PC | A: Compile + texture hash comparison; M: inspect Miss/Critical/Double/Triple/Dodge at normal and near-camera distances; Restored the legacy server-side packet condition; texture and world-space quad dimensions match legacy, so close-camera scaling was not altered |

## Carrier

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Carrier attack | `EntityAIShipCarrierAttack` → `ShipCarrierAttackGoal` | IP | A: Hostile carrier GoalSelector launch GameTest passes; M: visually confirm Akagi/Kaga launch timing and positioning; Restored legacy strict range boundary, 32-tick pursuit refresh, 64-tick combat-parameter refresh, hostile 10/10 effective aircraft stock, launch height, and Akagi/Kaga carrier Goal Audit vs legacy: repo-owned diffs kept (continue re-checks ammo each tick); distance now recomputed every tick (legacy stale-distSq defect not ported). |

## Aircraft

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Aircraft attack | `EntityAIShipAircraftAttack` → `ShipAircraftAttackGoal` | IP | A: Compile + hostile carrier launch GameTest; M: launch target retention, 16-tick retarget cadence, return-to-host behavior; Preserves the launch target across selector rebuild, scans every 16 ticks, and falls back to the live host target Audit vs legacy: repo-owned diffs kept (no 20-tick launch grace, feet-based range, 16-tick-gated stop() movement, no path-based continue); not changed. |
