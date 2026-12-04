# UI and interaction parity

Search/open only when the task touches this domain. Status codes: see `INDEX.md`.

## GUI

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Ship inventory GUI | legacy GUI → `GuiShipInventory` | PC | Audit vs legacy mc-1.12.2 GuiShipInventory/ContainerShipInventory: layout (6 equip @144, 6x3 slots @8,18, player inv @132/190), shift-click routing and 3 pages match; fixed `getInventoryPageSize()` returning the current page instead of drum-unlocked pages (pages 1/2 were unreachable in GUI and AI item search was clipped); upstream ShipInventoryHandler/CapaInventoryExtend (level/type/icon slot counts, hand slots) is an unfinished WIP in legacy (TODOs, entity lacks the accessors) so it is not ported; uncompiled; M: equip 1/2 drums and switch pages |
| Formation | legacy GUI → `GuiFormation` | PC | A: menu-context authorization GameTests; M: client-side layout and all formation controls; Server rejects formation mutations unless the player has a live formation menu opened from a held pointer |
| Small shipyard | legacy GUI → `GuiSmallShipyard` | PC | Audit vs legacy mc-1.12.2: recipe math and build flow match; failed equip roll gives ammo containers; loop build now uses the recorded recipe (NBT `BuildRecord`, recorded on the loop button, consumes the record each cycle); lava tank (2000 mB, NBT `LavaTank`, capability) added; uncompiled; M: loop build with spare materials, pipe lava in. Intentional difference: repo rolls the ship at build time, legacy hands out an unrolled egg; GUI tank bar not drawn |
| Large shipyard | legacy GUI → `GuiLargeShipyard` | IP | Audit vs legacy: recipe math, limits and fuel cost match; ship eggs now recycle into stock and Kaitai items follow the legacy table. Now matches legacy: stock moves into the build bin on +/- (cancel returns it), loop builds re-take materials, one input item per tick, instant material from any slot, release mode (invMode 1) outputs blocks/items; old saves migrate on load (BuildMatsMoved flag); uncompiled. lava tank (2000 mB, fill-only, 40 mB→800 fuel, NBT `LavaTank`) and item fuel from any slot added; open: GUI tank bar, grudge-heavy block NBT stock |
| Desk | legacy GUI → `GuiDesk` | PC | A: protected desk-operation GameTests; M: radar/book client flow; Desk mutations require the matching live menu and held desk item |
| Crane | legacy GUI → `GuiCrane` | PC | A: compile + full GameTest regression; M: visually inspect NOT markers and transfer behavior; Restored persistent per-slot exclusion filters and docked-ship name display |
| Vol Core | legacy GUI → `GuiVolCore` | PC | Audit vs legacy: effect rewritten (6 block range, liquid heal for out-of-combat ships, fire hazard to non-ships, 256-tick emotes); client particle and lava fuel not rechecked; uncompiled |
| Recipe paper | legacy GUI → `GuiRecipePaper` | PC | A: compile + full GameTest regression; M: client click/close/reopen flow; Item use opens its menu, ghost recipe/result persist, and right-click clears a pattern slot |

## Interaction

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Pointer / owner commands | legacy item/input flow → `PointerItem`, input/network handlers | PC | A: pointer menu/authorization GameTests; M: client sprint-hotbar shortcuts and wall occlusion; Server validates held pointer, mode, range, LOS, world bounds and menu context, while synchronizing all six pointer modes |
| Fishing | legacy ship fishing behavior → current `EntityShipFishingHook` flow | PC | Audit vs legacy: TaskHelper flow matches; hook entity rewritten to legacy passive lifecycle (fishHook cleared on removal, no duplicate loot); uncompiled; M: cast/wait/loot cycle and wander resumes after a catch |
| Mount/riding | legacy mount flow → current mount entities/input | PC | A: mount input movement/validation/lease GameTests; M: summon visuals and sustained client steering; Restored eight Hime mount factories and a server-side ridden-movement fallback when vanilla travel makes no progress |

## Audio/Visual

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Emotion / reaction feedback | legacy packets/sounds/render state → current packets/sounds/emotion helpers | PC | Audit vs legacy ReactionHandler: `applyEmotesReaction` restored to legacy dispatch (type 0-6 chances/cooldowns → reaction* particle emotes, previously dead code behind a plain face switch); eat/full-food/kaitai emotes follow legacy InteractHelper (particle sets + shock AOE); uncompiled; M: caress/eat/command/idle/attack emotes visible; unchanged: legacy command case-1 fallthrough quirk not reproduced |
