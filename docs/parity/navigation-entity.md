# Navigation and entity parity

Search/open only when the task touches this domain. Status codes: see `INDEX.md`.

## Navigation

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Ship path navigation | `ShipPathNavigate` → `ShipNavigation` | IP | A: 70/48 search range by host type, legacy stuck check + push (32-tick check, 100-tick drop); Diff kept: vanilla waypoint reach test (3D, vanilla radius) instead of legacy XZ-only reach, vanilla `canUpdatePath`, no 40-tick start delay; entity-target `moveTo(Entity)` now uses `ShipPathFinderCore` like coordinate paths; M: motion feel and stuck push need an in-game check |
| Path finder | `ShipPathFinder` → `ShipPathFinderCore` / vanilla `PathFinder` integration | IP | A: start node at body box corner, closed gates passable, target-distance + walked-length range rules (far targets now give no path like legacy), waterlogged blocks with collision blocked (modern); legacy `getPathType` quirks kept (door/gate cells count as open, lily pad blocked); not compiled or checked in game |
| Move helper/control | `ShipMoveHelper` → `ShipMoveControl` | PC | A: representative friendly/hostile forward-intent/speed, hostile water displacement, and dynamic Levitation ascent GameTests; M: owner pursuit on land/water/air and formation speed across hull archetypes; Restored normalized forward input, hostile shared water travel, and runtime flight-state checks; formation speed (team min MOV + formation MOV buff, mounts follow host) and land step-up jump restored in audit, uncompiled |

## Entity

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Owner/taming interaction | legacy `BasicEntityShip` and helpers → current `BasicEntityShip` / `TamableAnimal` | PC | Audit vs legacy: interaction order matches; training book now plays ship level-up sound. Kept repo baseline diffs: owner-only bucket/kit/book, name tag consumed |
| Ship persistent state | legacy ship NBT/capability state → `CapaShipSavedValues` / current entity state | NA | — |
| Inventory | legacy ship inventory capability/container → current `CapaShipInventory` / `ContainerShipInventory` | NA | — |
