## Follow-up verification — 2027-01-02

This file preserves the original 2026-12-31 crafting observations. Subsequent checks are recorded separately:

- Live source-aware mob/loot-table smoke passed: an actual zombie kill added Iron Sword Level 43 Mythic without removing rotten flesh; minecraft:chests/simple_dungeon added Diamond Helmet Level 27 Rare while retaining the reported vanilla loot; minecraft:chests/abandoned_mineshaft remained vanilla-only. The fixture datapack was disabled and /reload published zero source rules and zero diagnostics. Details: [SOURCE_AWARE_LOOT_TESTING.md](SOURCE_AWARE_LOOT_TESTING.md).
- Russian real-client tooltip check passed with /modulerpg gearprobe: Iron Sword and Diamond Helmet Level 43 Common, Ctrl detailed view, Alt vanilla view. /modulerpg syncprobe produced a Nether Star without an RPG tooltip. English-client visual validation is intentionally deferred.
- Automated ItemRpgInstanceIdentityGameTests.creationAndClone checks two same-base Iron Sword instances have different UUIDs. The user also executed `/modulerpg identityprobe` successfully in the integrated development client: two Level 1 Common Iron Swords received distinct UUIDv7 values (`01a2d674-cfb0-7442-9407-16cfa312d36b` and `01a2d674-cfb0-76c5-86a9-d6af82df3200`); the command validated count=1/maxStackSize=1 for both. This verifies fresh identity creation, not save/reload persistence.

---

# Source-aware item generation — manual verification

**Date:** 2026-12-31  
**Branch:** `feature/source-aware-item-generation`  
**Minecraft:** 26.4.1  
**NeoForge:** 26.4.1.5-beta  
**Java:** 25

This record contains developer-provided observations from the integrated singleplayer client. It is not a substitute for CI or a complete identity/inventory test.

## Confirmed

| Scenario | Observed result |
|---|---|
| Craft one iron sword with normal pickup | RPG tooltip; Item Level 1; Common rarity |
| Inspect iron sword profile and durability | Base damage 6.0; attack speed 1.6; durability 250/250 |
| Craft three iron swords in separate operations | Each received Item Level 1 |
| Shift-click craft five iron swords | All five received RPG tooltips and Item Level 1 |
| Craft one iron boots item with normal pickup | RPG tooltip and Item Level 1 |
| Shift-click craft five iron boots | All five received RPG tooltips and Item Level 1 |
| Fill the player inventory with Shift-click crafted iron boots | No further boots could be transferred once inventory capacity was reached; crafting ingredients remained available |
| Drop already-created boots after crafting | Dropped boots retained their RPG tooltip and Item Level 1 |
| Craft an iron pickaxe | RPG tooltip and Item Level 1 |
| Craft an iron shovel | RPG tooltip and Item Level 1 |
| Craft an iron axe | RPG tooltip and Item Level 1 |
| Craft arrows | No RPG tooltip; arrows remain vanilla/stackable |
| Hold Ctrl / Alt over RPG gear | Detail and vanilla tooltip modes switch as intended |

## Not confirmed by this run

- Shift-click crafting of helmets.
- Explicit manual inspection that all generated UUIDs are pairwise distinct.
- Non-craft source generation from an actual mob drop or loot-table chest.
- Separate visual smoke of the English tooltip wording in an English-language client.

## Automated evidence boundary

The source-aware branch head before this documentation/localization checkpoint was `c06197d68d6c14317576579f202e50b11f529596`. Its GitHub Actions validation was recorded in PR #82: Java 25, `clean test runGameTestServer build`, 25/25 required GameTests, `runSingleplayer --dry-run` and JAR artifact upload. These CI checks do not execute the interactive crafting/tooltip sequence above.

The source-rule catalog currently reports zero active rules and zero diagnostics in the tested world. This is expected: no default non-craft probabilities are enabled. The loot adapter still requires an explicit `fixed_source_level` until ModuleRPG has creature/player RPG-level resolvers.

## Acceptance status

The normal and Shift-click baseline craft paths are manually confirmed for iron swords and iron boots; normal crafting is also confirmed for an iron pickaxe, shovel and axe. The full-inventory boundary was exercised: transfer stopped when the inventory was full, ingredients remained available, and dropped generated boots retained their RPG data. Explicit UUID pairwise inspection and the broader non-craft generation acceptance remain open. The user also confirmed the revised Russian tooltip label in the rebuilt client. Keep PR #82 Draft until the stacked dependency and remaining source-generation checks are resolved.
