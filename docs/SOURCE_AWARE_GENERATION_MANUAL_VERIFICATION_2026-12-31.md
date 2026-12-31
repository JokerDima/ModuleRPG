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
| Craft arrows | No RPG tooltip; arrows remain vanilla/stackable |
| Hold Ctrl / Alt over RPG gear | Detail and vanilla tooltip modes switch as intended |

## Not confirmed by this run

- Shift-click while the player inventory has no free slots.
- Shift-click crafting of helmets and pickaxes.
- Manual inspection that all generated UUIDs are pairwise distinct.
- Non-craft source generation from an actual mob drop or loot-table chest.
- Visual confirmation of the revised RU/EN mode-hint wording after rebuilding with this commit.

## Automated evidence boundary

The source-aware branch head before this documentation/localization checkpoint was `c06197d68d6c14317576579f202e50b11f529596`. Its GitHub Actions validation was recorded in PR #82: Java 25, `clean test runGameTestServer build`, 25/25 required GameTests, `runSingleplayer --dry-run` and JAR artifact upload. These CI checks do not execute the interactive crafting/tooltip sequence above.

The source-rule catalog currently reports zero active rules and zero diagnostics in the tested world. This is expected: no default non-craft probabilities are enabled. The loot adapter still requires an explicit `fixed_source_level` until ModuleRPG has creature/player RPG-level resolvers.

## Acceptance status

The normal and Shift-click baseline craft paths are manually confirmed for iron swords and iron boots. This does not close the full-inventory safeguard test or the broader non-craft generation acceptance. Keep PR #82 Draft until the remaining required checks and its stacked dependency are resolved.
