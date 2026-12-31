# Item Archetype Catalog

**Status:** implemented and verified on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25. CI passed 14/14 required GameTests, and the Windows singleplayer startup log confirmed 98 classified items.  
**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## Purpose

The catalog classifies registered Minecraft items for later RPG systems. It separates an item's broad roles from the capabilities that its vanilla implementation already provides.

Classification is explicit and data-driven. It does not infer a class from an item's display name or damage value, and it does not replace the Minecraft item.

## Data contract

The registry Data Map is `modulerpg:item_archetype`, stored at:

```text
data/modulerpg/data_maps/item/item_archetype.json
```

Each entry contains:
- `family`: a namespaced family identifier, such as `modulerpg:spear`;
- `roles`: one or more broad roles;
- `capabilities`: zero or more machine-readable behavior flags.

Example:

```json
{
  "family": "modulerpg:axe",
  "roles": ["melee_weapon", "tool"],
  "capabilities": ["melee_attack", "mining", "shield_disruption"]
}
```

A single item may have multiple roles. Axes are both melee weapons and tools; a trident is both a melee weapon and a throwable. Families use namespaced identifiers so additional mods and datapacks can define their own family names without editing Java code. Roles and capabilities use the current typed Core vocabulary and reject unknown or duplicate values during codec validation.

### Roles

| Role | Meaning |
|---|---|
| `melee_weapon` | Direct-contact weapon |
| `ranged_weapon` | Bow-like or crossbow-like ranged weapon |
| `tool` | Mining, terrain, harvesting or utility tool |
| `ammunition` | Item consumed/used as weapon ammunition |
| `throwable` | Item used as a thrown projectile |
| `defense` | Defensive equipment |
| `utility` | General-purpose utility item |
| `navigation` | Navigation, time or observation instrument |
| `transport` | Item used to control or lead mounts/entities |
| `storage` | Item whose primary function includes storing contents |

### Capabilities

The initial vocabulary includes melee/ranged/projectile attacks, spear charge and extended reach, axe shield disruption, mace smash attacks, crossbow ammunition, dispenser projectiles, mining/digging/tilling, shearing, brushing, fishing, ignition, entity/mount control and naming, timekeeping, zoom, signaling, bucket contents, bundle partial-stack storage and blocking.

These are descriptors for future systems. A capability flag alone does not add a new attack, range, stat modifier, interaction or projectile behavior.

## Built-in 26.4.1 coverage

The built-in datapack currently contains **98 item entries** from the requested vanilla equipment and utility set:

- **23 melee weapons:** seven swords, seven spears, seven axes, mace and trident;
- **2 ranged weapons:** bow and crossbow;
- **32 tools:** 7 axes, 7 pickaxes, 7 shovels, 7 hoes, shears, brush, fishing rod and flint-and-steel;
- **4 ammunition items:** arrow, spectral arrow, tipped arrow and firework rocket;
- **6 throwable items:** wind charge, snowball, egg, splash potion, lingering potion and trident;
- **1 defensive item:** shield;
- **11 bucket variants:** empty, water, lava, milk, powder snow and six mob buckets;
- **17 storage items:** bundle and its 16 color variants.

Some counts intentionally overlap because roles are multi-valued. For example, axes contribute to both melee-weapon and tool totals; the trident contributes to both melee-weapon and throwable totals.

## Runtime publication

`ItemRpgItemArchetypeSnapshotLifecycle` scans the registered item registry through each item's registry holder and reads `modulerpg:item_archetype`. It publishes an immutable, deterministically ordered, revisioned snapshot per active `MinecraftServer`:
- initial publication occurs on `ServerStartedEvent`;
- later server data reloads publish the next revision;
- a failed snapshot build retains the last-known-good snapshot;
- stop clears that server's snapshot.

The snapshot API supports lookup by item ID, listing IDs by role and listing IDs by capability. Items without an archetype remain unclassified and continue to behave as vanilla items.

## Verification

The implementation adds:
- JVM Codec tests for multi-role round-trip, optional capabilities, unknown IDs, empty roles and duplicate values;
- a NeoForge GameTest that checks the loaded catalog, axe multi-role behavior, spear reach/charge, mace smash, trident throw behavior, ranged weapons, tiered tools, buckets and bundles.

Verification completed: GitHub Actions passed `clean test runGameTestServer build` with 14/14 required GameTests, including `m0_item_archetype_catalog_snapshot`. The Windows `runSingleplayer` startup also published revision 1 with 98 classified items. The snapshot was republished with all 98 entries after subsequent resource reloads.

## Explicit non-goals of this slice

This catalog does **not**:
- change vanilla attack damage, attack speed, reach, durability, mining speed or shield behavior;
- generate RPG items or assign Item Instance State;
- implement weapon formulas, player stats, combat resolution, loot, rarity, affixes or progression;
- automatically classify every third-party item, entity or enchantment.

The next gameplay step should consume these typed roles/capabilities in a reviewed profile/formula design, rather than silently assigning speculative balance numbers here.
