# Source-specific RPG item generation rules

**Status:** rule codec, strict loader, immutable catalog, server-side generation service and a Global Loot Modifier adapter for exact loot-table/entity-drop sources are implemented in the source-aware generation branch. Container, smithing and smelting adapters are not yet connected. No built-in non-craft probabilities are enabled.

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

## Current implementation boundary

Implemented:
- typed rule and source-context models;
- strict datapack resource loader and immutable per-server-resource rule catalog;
- source-rule exact matching, chance roll, weighted candidate selection, level offset/clamping and weighted ordinary rarity selection;
- unit tests for rule codec/validation/duplicate source selectors and a GameTest for a configured source rule.

Not implemented yet:
- actual event adapters for loot table results, mob drops, container population, smithing and smelting;
- a default source level resolver for all source kinds;
- affix/suffix definitions and generation, set/rune/effect generation or combat-stat resolution;
- a world-scoped identity registry, duplicate-claim reconciliation and complete crash-safe item lifecycle.

The Global Loot Modifier runs for loot table output. It only acts when an exact source rule exists and the rule can resolve an item level through fixed_source_level or a supplied contextual RPG level. Missing rules and unavailable levels leave the original loot untouched. This prevents a generic rule from being applied to the wrong source or from inventing a level.
