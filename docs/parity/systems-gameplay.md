# Systems and gameplay parity

Search/open only when the task touches this domain. Status codes: see `INDEX.md`.

## Network

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Entity sync | legacy S2C sync → `S2CEntitySyncPacket` | PC | Audit vs legacy S2CEntitySync: ship/attrs/flags/riders/pos/rot/motion/buffmap/UID covered; added missing login SyncSystem_Config (ring ability thresholds → client, new packet id 81, no existing layout changed); host id of fishing hook via entity data; AttackTime handled by client particle path (ParticleHelper) instead of a packet; uncompiled; M: dedicated-server ring flight/fog with non-default config |
| GUI sync/input | legacy GUI packets → current GUI packets | PC | Audit vs legacy C2SGUIPackets/C2SInputPackets/S2CGUIPackets: every button/sync id matches (ShipBtn…Desk_FuncSync, SyncPlayerProp*, SyncGUI_*, Request_*); not ported: MorphBtn/MorphBtn2/MorphGUI (player morph feature absent, needs a product decision); uncompiled |

## Gameplay

| Feature | Legacy → current | St | Evidence / remaining |
|---|---|---|---|
| Config-driven behavior | legacy configs → `ConfigHandler` / current config | PC | Audit vs legacy ConfigHandler: scalar and array defaults match except expGain (heavy 5, heavy air 10) and limitShipAttrs caps (0.95), now aligned; existing config files keep saved values. Not ported: Item_Grudge/LightAmmo/HeavyAmmo, Max_Damage_Player (hard-coded 59), Slots_*_ByLevel configs |
| Team/faction targeting | legacy Team/Target helpers → current `TeamData`, `TargetHelper` | PC | Audit vs legacy: TeamHelper and TargetHelper logic match. DIFF: EntityAbyssMissile is a plain Entity (legacy EntityLiving), so AA ships cannot target missiles; needs entity base-class change, not done |
| World/resource progression | legacy worldgen/loot → current worldgen/loot/datagen | PC | Audit vs legacy ShinColleWorldGen/ChestLootTable/ConfigLoot defaults: inject tables existed but nothing applied them to vanilla chests → added `shincolle:inject_table` global loot modifiers per chest (village blacksmith → weaponsmith, 3 stronghold tables) and rewrote tables to legacy defaults (rolls 1..N/2+1, 80%/70% book/ring, specific eggs via ShipClass/BuildType NBT, abyssium/polymetal blocks); ore Y uniform 3-49, size 6, ocean x3; uncompiled/datagen not re-run (generated JSON hand-written to match); unchanged: equip entries use type 0 (legacy random meta), config-file loot (`ConfigLoot`) not ported; M: open each chest type, check ocean ore density |
