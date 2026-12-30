# Source audit — 2026-12-30

**Audited revision:** `405e1a1fc620d32b50d82ca51eac084545a72128` (current `main`, merge commit PR #57).  
**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.  
**Audit type:** read-only source and documentation reconciliation. No source was built or executed during this audit.

## 1. Executive result

The repository has a coherent M0 foundation, but it does not yet contain a production RPG item generation/runtime pipeline. Three independent data paths exist:

1. NeoForge Item Data Maps → per-server effective Item Profile snapshot → optional world-scoped override patch.
2. Datapack Item Definition resources → retained server-resource-generation catalog.
3. ItemStack Data Component → provisional Item Instance State v1, with controlled development mutation and synchronization probes.

These paths are not joined into a generated RPG item lifecycle. The Definition catalog has no gameplay consumer; the Item Profile snapshot has no combat/attribute consumer; Item Instance State has no Definition ID, unique Instance ID, generated facts, rarity, affixes or gameplay effect.

No Formula Engine, Stat Resolver, dependency graph, generated-item generator, production rebalance processor, Mastery, Identification, Echo, elemental interaction, synergy or monster-modifier generator exists in the audited source tree.

## 2. Source findings

### 2.1 Bootstrap and runtime ownership

- `ModuleRPG` registers the Data Map type, ItemStack Data Component, network payload handler, server reload listener, profile lifecycle hooks and opt-in network smoke command.
- The item-definition reload listener is retained by a `ReloadableServerResources` generation. Its result is retrieved through that generation's listener key; no process-global Definition catalog is introduced.
- Item Profile snapshots are stored per `MinecraftServer` in `RevisionedSnapshotStore`; publication is atomic per owner key and failed snapshot construction leaves the previous value in place.
- These are separate ownership/lifecycle mechanisms. Do not silently unify them before specifying reload, scope and precedence contracts.

### 2.2 Item Profile and world overrides

- `ItemRpgProfile` currently contains only `baseDamage` and `attackSpeed`.
- Codec and constructor reject non-finite values; base damage must be non-negative and attack speed strictly positive.
- Effective profiles are collected from the Item registry's Item Data Maps and keyed by Minecraft Item ID.
- World override file: `<world>/data/modulerpg/item_profile_overrides.json`, schema v1.
- Missing patch fields inherit; null, empty patches and unknown fields are invalid. Structural document failure rejects the candidate; bad records are isolated with diagnostics. A failed candidate does not replace the previous snapshot.
- No source provenance is invented. The current effective-value API does not provide a reliable winning resource/pack identity.
- No consumer applying these values to vanilla attributes, combat or generated RPG item stats was found in the audited code paths. This remains a data-loading/publication prototype.

### 2.3 Item Definition catalog

- `ItemRpgDefinition` is a typed record of `RpgDefinitionId`, `RegistryObjectId` and embedded `ItemRpgProfile`.
- The current embedded profile is still the minimal two-field profile; it is not the future generated-stat schema.
- Resource directory is `item_definitions`; resource path must match the semantic Definition ID. Root fields and profile fields are strict.
- The loader rejects duplicate JSON keys, malformed/trailing JSON, unknown/missing fields, path/Definition-ID mismatch and duplicate semantic IDs. Duplicate semantic IDs reject all colliding definitions; unresolved Item registry references are isolated per resource.
- Catalog entries are sorted and published as an immutable result for one server resource generation.
- No ItemStack assignment, Definition resolver or gameplay consumer exists. Multiple RPG Definition IDs can refer to one Minecraft Item type; this does not create per-stack identity.

### 2.4 Item Instance State v1

- The persistent Data Component contains only `schemaVersion` and provisional positive `itemLevel`.
- The persistent Codec requires exact integers and rejects unsupported schema versions. There is no migration engine, unknown-schema quarantine/recovery or raw-payload preservation contract.
- The network StreamCodec currently sends only item level and implicitly assumes schema v1. A schema change requires an explicit wire-format/version change.
- Item level does not affect gameplay or balance.
- No Definition ID, Instance ID, generation seed, stored generated stats, rarity, quality, affixes, suffixes, effects, provenance or rules-version pin is stored.

### 2.5 Server authority, mutation and transaction boundaries

- Public mutation entry points check for a valid server player/server level and owning server thread.
- Container requests carry a menu slot and observed level only. The server resolves the sender, active menu, backing container and slot, rejects player-inventory slots for this container action, checks state and stale observed level, and computes the resulting level server-side.
- The network action handler and client commands are gated by `modulerpg.enableNetworkSmokeTests`; this is a development smoke path, not a production gameplay action API.
- Inventory mutation prepares detached stacks, plans placement before writes, verifies committed contents and attempts rollback. The implementation comment explicitly limits atomicity guarantees to synchronous slot-based/restorable containers; arbitrary third-party Container implementations are not guaranteed fully atomic.
- Existing evidence does not establish resistance to malicious packet forgery, creative-mode injection or every third-party inventory implementation.

### 2.6 D-092 and the current prototype — important migration boundary

The current design decision D-092 says that every individualized RPG Item Instance has its own `ItemStack count = 1`; distinct instances never merge even when all generated/effective properties match. Ordinary non-individualized vanilla stacks retain normal stackability.

The current M0 Item Instance State prototype is not yet an individualized RPG Item Instance: it has no Instance ID. Its source and GameTests intentionally support state-bearing stacks with count greater than one, split one item for a level mutation, and merge component-compatible state-bearing stacks. For example, current GameTests create state-bearing diamond stacks with counts 4 or 5 and assert those legacy stack/split/merge behaviors.

This is not evidence that D-092 is implemented. It is a pre-identity prototype behavior that must not be copied as the M1 production identity contract. Before introducing Instance ID or calling an ItemStack an individualized RPG item:

1. Replace or explicitly supersede prototype tests that expect individualized state-bearing stacks to have count > 1 or merge.
2. Make all production creation paths produce count-one instances.
3. Define copy/clone semantics: intentional new clone gets a new Instance ID; ordinary movement, save/load and transfer preserve the same ID.
4. Ensure different IDs cannot merge even when every other field is equal.
5. Prevent split/merge operations from duplicating or combining individualized identities; define behavior for vanilla operations and third-party containers.
6. Test all creation, copy, split, merge, crafting, container, drop/pickup, save/load and network paths.

Do not retroactively label the current prototype component as a fully individualized item.

## 3. Test and evidence boundary

The source tree contains:
- JUnit tests for Definition IDs/codecs/catalog loader, Item Profile codecs/overrides/snapshot store and Item Instance State persistent/network codecs.
- 12 named ModuleRPG GameTests across Item Profile/Data Map lifecycle, world overrides, ItemStack state lifecycle, mutation, inventory transactions and player lifecycle.
- Separate event-based client synchronization tests and opt-in two-client network smoke commands.

The recorded successful local verification remains historical evidence tied to the exact PR #52 tested code head and its recorded merge history. It is not a fresh run against audited main `405e1a1`. No Gradle build, unit tests, GameTests or manual runtime smoke were executed as part of this source audit. GitHub reports zero check runs and zero status entries for the audited merge commit; no CI success is claimed.

## 4. Architecture status matrix

| Area | Audited status |
|---|---|
| Bootstrap / NeoForge integration | Implemented |
| Item Data Map profile loading | Implemented |
| Per-server immutable profile snapshot | Implemented |
| World-scoped profile overrides v1 | Implemented |
| Datapack Item Definition loader/catalog | Implemented |
| Definition → ItemStack assignment | Not implemented |
| Item Profile → combat/attributes consumer | Not implemented |
| Item Instance State v1 Data Component | Implemented prototype |
| Server-authoritative development mutation/sync probes | Implemented narrow development slice |
| Unique Instance ID and D-092 enforcement | Not implemented |
| Full generated RPG item schema | Not implemented |
| Formula Engine / Stat Resolver / dependency graph | Not implemented |
| Rarity / Quality / Affix / Suffix / Effects | Design only |
| Mastery / Identification / Echo / Mutagens | Design only |
| Elemental interactions / control resistance / synergies | Design only |
| Monster modifier generator | Design only |
| Rebalance Change Request / migration workflow | Design only |

## 5. Recommended next implementation sequence

Do not start by implementing a broad Formula Engine. The immediate blocker is the persisted identity/data contract.

1. **M1 identity and instance contract:** finalize Definition/Profile/Instance responsibilities; define Instance ID uniqueness scope; count-one invariant; clone/copy/split/merge semantics; persistence and recovery.
2. **Generated facts contract:** define which values are rolled once and persisted, which values are derived, generation version/seed role, and how existing items remain stable across algorithm changes.
3. **Typed stat and numeric generation contract:** define units/domains, interval versus sampled value versus per-hit roll, strategies `CENTERED_RANGE`, `FIXED_RANGE`, `RANGE_OFFSET`, rounding and overflow.
4. **Resolver/formula boundary:** only after persisted facts and typed inputs are stable, define Formula Engine inputs/outputs and Stat Resolver ownership without duplicating evaluators.
5. **Vertical runtime slice:** implement one complete generated item path with persistence, reload, clone safety, stack invariants, server authority, tests and diagnostics before expanding rarity/affixes/effects.

## 6. Required documentation reconciliation

The current main merge is PR #57 at `405e1a1fc620d32b50d82ca51eac084545a72128`. Earlier references to PR #55 and #56 remain historical and must retain their own merge SHAs. This audit is read-only and does not change runtime code or claim fresh test execution.
