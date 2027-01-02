# Source-specific RPG item generation rules

**Status:** rule codec, strict loader, immutable catalog, server-side generation service, crafting-grid pickup, pre-transfer Shift-click handling and exact-source Global Loot Modifier are implemented. The live-table GameTest passed within 26/26 required GameTests on runtime/test commit 3cfe3b28; CI also passed on later documentation head cc7af77 (run #240). The user confirmed actual zombie-kill and two loot-table smoke checks on 2027-01-02, including vanilla-loot preservation and an unrelated-table negative control. Physical chest BlockEntity population outside the loot-table result path, smithing and smelting adapters are not connected. No built-in non-craft probabilities are enabled.

## Purpose

Crafting is a separate guaranteed baseline (D-128): eligible crafted gear becomes a level-1 Common RPG Item Instance without affix or suffix.

For every other acquisition source, generation is opt-in. The generator only acts when the exact source has an active rule. No matching rule means no RPG item is generated.

## Resource layout

Place a rule at:

```text
data/<namespace>/item_generation_rules/<path>.json
```

The stable rule ID must match its resource location (namespace plus path below `item_generation_rules/`). For example:

```text
data/examplemod/item_generation_rules/zombie.json
```

must declare `id: "examplemod:zombie"`.

## Rule schema

Example configuration (illustrative only; it is not enabled by default):

```json
{
  "id": "examplemod:zombie",
  "source_kind": "entity_drop",
  "source_id": "minecraft:zombie",
  "chance": 0.12,
  "candidates": [
    {
      "item": "minecraft:iron_sword",
      "weight": 10.0
    },
    {
      "item": "minecraft:diamond_sword",
      "weight": 1.0
    }
  ],
  "item_level": {
    "minimum": 1,
    "maximum": 99,
    "source_level_offset_min": -2,
    "source_level_offset_max": 3,
    "fixed_source_level": 20
  },
  "rarity_weights": [
    {
      "rarity": "common",
      "weight": 80.0
    },
    {
      "rarity": "uncommon",
      "weight": 15.0
    },
    {
      "rarity": "rare",
      "weight": 5.0
    }
  ]
}
```

All weights are relative, not percentages; they are normalized by their total. `chance` is a probability from 0 to 1. The item level is calculated from a source level plus a uniformly selected integer offset, then clamped to the configured minimum and maximum. When `fixed_source_level` is present, that explicit configured level is used instead of a contextual level. Without a fixed value, the acquisition adapter must provide a valid RPG source level; otherwise the attempt is skipped. The exact candidate list and rarity distribution are entirely data-driven.

Supported source kinds currently declared by the rule contract:
- `loot_table` — an exact loot table identifier;
- `entity_drop` — an exact entity type identifier;
- `container` — an exact container/block source identifier;
- `smithing` — a smithing result source;
- `smelting` — a furnace/smelting result source.

The acquisition adapter supplies the source level when a real RPG level input exists. The loot adapter currently cannot resolve player-character or creature RPG levels because those runtime level systems are not yet available. Loot/entity rules therefore need `fixed_source_level` at this stage. The adapter does not substitute Minecraft XP levels, mob health, or arbitrary defaults.

## Validation and safety

The loader rejects malformed or duplicate-key JSON, unknown/missing fields, invalid chance/weights, duplicate candidates or rarities, invalid level ranges, mismatched rule IDs, unregistered candidate items and duplicate rules that target the same source selector.

At generation time the service additionally verifies that the selected candidate is eligible RPG gear and has an explicit RPG Definition mapping. Ammo, projectiles, consumables, storage and utility items are never individualized by a source rule. A rule with a bad candidate is rejected rather than quietly converting an ineligible item or inventing a Definition ID.

Every generated RPG item receives:
- a fresh UUIDv7 and the explicitly resolved RPG Definition ID;
- Item Level and ordinary rarity chosen by the active source rule;
- count=1 and max stack size=1.

The selected item, level and rarity are persisted in the ItemStack's current Item Instance State. Reloading resources or reading a tooltip does not reroll the item.

## Manual client smoke — 2026-12-31

The user confirmed the following integrated-client checks on the source-aware branch:

- Single-click crafting of an iron sword created a level-1 Common RPG instance. The displayed profile inputs were base damage 6.0 and attack speed 1.6; durability was 250/250.
- Three iron swords crafted in separate operations each received Item Level 1.
- Shift-click crafting produced five iron swords with RPG tooltips and Item Level 1.
- Iron boots crafted with both normal pickup (one item) and Shift-click (five items) received RPG tooltips and Item Level 1.
- Crafted arrows remained ordinary stackable items without an RPG tooltip.
- Ctrl and Alt switched the tooltip modes as intended; the rebuilt Russian hint displayed `Alt — Прочее`.
- Shift-click filling was continued until the player inventory was full; further transfer stopped, ingredients remained, and already-created boots retained RPG tooltip/level 1 when dropped.
- Crafting also produced RPG windows and Item Level 1 for an iron pickaxe, shovel and axe.

This is developer-provided manual evidence, not an automated assertion. Helmet-specific Shift-click crafting and direct UUID inspection remain separate checks. The live mob/loot-table integration is now manually verified; see [SOURCE_AWARE_LOOT_TESTING.md](SOURCE_AWARE_LOOT_TESTING.md). An English-client visual smoke is deliberately deferred. The exact crafting record is [SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md](SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md).

## Live loot pipeline verification

The GameTest invokes the real registered Global Loot Modifier through the normal LootTable.getRandomItems(LootParams, seed) path for the vanilla zombie and simple-dungeon tables. A package-private observer captures original and modified loot during the same doApply call, avoiding assumptions that repeated simple-dungeon rolls are identical despite the table's random_sequence. It checks exact entity/table matching, preservation of vanilla items, one appended RPG stack and restores the temporary rule snapshot and observer. CI passed on runtime/test commit 3cfe3b28; documentation head cc7af77 passed in run #240; latest audit/identity-probe head 351e242 passed in run #241. The user also completed the disposable-world zombie kill, simple-dungeon loot table and unrelated-table negative control on 2027-01-02. The fixture lives under test-fixtures/live-source-loot-pack and is not part of production data resources. Physical chest BlockEntity population remains outside scope. See [SOURCE_AWARE_LOOT_TESTING.md](SOURCE_AWARE_LOOT_TESTING.md).

## Current implementation boundary

Implemented:
- typed rule and source-context models;
- strict datapack resource loader and immutable per-server-resource rule catalog;
- exact source-rule matching, chance roll, weighted candidate selection, level offset/clamping and weighted ordinary rarity selection;
- registered NeoForge Global Loot Modifier for exact entity-type drops and exact queried loot-table IDs;
- entity-type rules take precedence; if none exists, the adapter checks the exact loot-table rule. It adds generated RPG gear to the loot result without changing original drops;
- the loot adapter supplies sourceLevel=0 because no RPG character/creature level resolver exists yet. A matching rule must therefore declare fixed_source_level. The generator skips otherwise, before consuming chance/weight RNG;
- GameTests cover rule generation, the missing-rule path, missing source level and the loot-modifier codec inside NeoForge runtime.

Not implemented yet:
- container population adapters outside loot-table generation, smithing and smelting;
- RPG character/creature source-level resolvers for loot/entity drops;
- affix/suffix definitions and generation, set/rune/effect generation or combat-stat resolution;
- a world-scoped identity registry, duplicate-claim reconciliation and complete crash-safe item lifecycle.

The Global Loot Modifier is registered through NeoForge's modifier serializer registry and defined by `data/modulerpg/loot_modifiers/item_generation.json`. On the target NeoForge 26.4 API, each modifier is loaded from its own JSON resource and sorted by the configured priority; the legacy aggregate index file is not used. It only acts when an exact entity type or loot-table source rule exists and its level input is resolvable through `fixed_source_level`. Missing rules and unavailable levels leave the original loot untouched. The adapter does not substitute Minecraft XP levels, mob health, or arbitrary defaults.
