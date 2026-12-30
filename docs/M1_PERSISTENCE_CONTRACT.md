# M1 Item Instance Persistence Contract — design workspace

**Status:** проектный рабочий документ; не frozen specification и не runtime implementation.  
**Created:** 2026-12-30  
**Base:** `main` at `08dbcc6f1f8378a0c2b602ebd0960e87b3a1cdcf`.  
**Platform:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## 1. Purpose

Specify how individualized RPG Item Instance facts survive normal gameplay, serialization, orderly shutdown/restart and supported schema evolution. This document is paired with `M1_IDENTITY_CONTRACT.md`.

The project scope is normal processing and preservation during operation. It does not attempt to protect against administrator rollback, arbitrary world-file editing, hostile mods or every possible crash window.

## 2. Confirmed direction

- Instance ID and persistent facts follow the item through ordinary movement and save/load.
- The server is authoritative for mutations and confirms accepted results to clients.
- Clients submit action intent, not authoritative replacement state.
- Constant polling is not required; state changes are event/action driven.
- Orderly shutdown/restart must restore the same identity and facts.
- A backup restore returns the world, item stacks, registry and generator state to the same backup point. Events after that point are not replayed or reconciled.
- Vanilla durability and other vanilla-owned properties should remain in their native Minecraft components unless a concrete RPG requirement proves duplication necessary.
- Generated facts are rolled once and persisted; ordinary load/reload does not reroll them.

## 3. Proposed data ownership baseline

### 3.1 ItemStack-owned facts

Recommended: persist portable instance facts on the ItemStack using a typed Data Component. Candidate fields (not a final schema):
- schema version;
- Instance ID;
- Definition ID;
- generation outcome/facts (exact generated values, selected affixes and other rolled facts);
- item level/progression facts where required;
- optional original generation-rules identifier/version for diagnostics only; it must not be a runtime formula selector or a recovery/rollback mechanism.

Do not persist values that are deterministically derived from stable inputs unless cache/version requirements justify it. Do not duplicate vanilla durability.

### 3.2 Server/world-owned registry

Recommended: a world-scoped persistent registry stores only what is needed to:
- ensure server-issued IDs are not reissued;
- track ACTIVE vs RETIRED lifecycle;
- coordinate legitimate ownership/transfer transitions;
- detect independently active duplicate claimants;
- expose diagnostics.

It should not become a second full copy of every item's generated properties. Exact registry record schema and storage API are open.

### 3.3 Runtime memory

An in-memory index/cache may accelerate lookups and event processing. It is derived from persisted world data and must not become a competing source of truth. Cache invalidation and server lifecycle ownership must be explicit.

**Agreed design direction:** the registry abstraction must support both (a) full loading of ACTIVE IDs into memory and (b) partial/lazy access through a bounded cache plus indexed persistent lookups. These are access strategies over one logical registry, not different identity models. The initial implementation is expected to use full ACTIVE loading because single-player/local worlds are the primary scenario; partial/lazy access is retained as a future mode for large dedicated servers. This does not define a numeric threshold or require both modes in the first implementation.

RETIRED records remain persistent and must be consulted when minting/checking a candidate new ID, but need not all be loaded into memory for routine validation of an already-active item. Storage backend remains open: SQLite, Minecraft/NeoForge SavedData, and categorized files must be compared against exact target-version lifecycle, dependency packaging, transactional behavior, backup/restore and scale before selection.

## 4. Persistence invariants

1. ItemStack serialization preserves Instance ID and all required persistent facts.
2. Registry serialization preserves ID lifecycle state and any generator state required by the chosen algorithm.
3. Both are owned by the same world/save boundary for the stated rollback model.
4. Successful server-side mutation updates the authoritative ItemStack and relevant registry metadata as one defined operation.
5. Client synchronization is a projection of server state, not a second persistence authority.
6. Unknown newer schemas are not silently rewritten by older code.
7. Failed decode/migration does not silently produce a newly generated item or a different identity.
8. Missing RPG component means an ordinary vanilla item unless a trusted creation boundary says otherwise.
9. A count-one invariant is validated for every individualized instance.
10. Serialization, network representation and schema versioning are separately specified; do not assume the current M0 network codec automatically supports a future M1 schema.

## 5. Mutation and synchronization model

Proposed flow:
1. Client sends an intent identifying the requested operation and enough observed context to reject stale requests.
2. Server resolves the actual current ItemStack from the authoritative player/menu/container state.
3. Server validates Instance ID, schema, count-one invariant, operation permission, costs and preconditions.
4. Server computes the mutation on a detached/prepared state.
5. Server commits the authoritative state and required registry transition.
6. Server sends/causes the normal synchronized authoritative result.
7. Client displays the confirmed state.

Not every vanilla change needs a custom RPG mutation packet. Vanilla durability should use vanilla synchronization. Custom synchronization is needed only for RPG-owned state not already synchronized by ItemStack component mechanics.

Revision counters or optimistic concurrency tokens may be useful for stale action rejection, but their location, width and semantics remain open. Avoid adding polling or sending full state for unrelated vanilla changes.

## 6. Schema evolution and invalid data

The current M0 schema v1 has strict Codec behavior but no migration engine or recovery contract. M1 must specify:
- supported schema versions and explicit migration chain;
- exact behavior for missing required fields, malformed values and unsupported future versions;
- whether unknown extension payloads are preserved opaquely;
- safe handling/quarantine of malformed RPG state without deleting or rewriting the underlying vanilla item;
- diagnostics with stable error codes and enough context for administrators;
- when migration is committed and how original data is protected until migration succeeds;
- compatibility between persistent Codec and network codec.

Proposed baseline:
- never reroll to repair a decode error;
- never mint a replacement Instance ID merely because data is malformed;
- never silently downgrade unknown future schema;
- preserve the vanilla carrier and isolate the invalid RPG layer where the platform permits;
- migration is explicit, validated and versioned.

Exact raw-payload preservation cannot be promised until the actual Minecraft/NeoForge serialization path is tested.

## 7. Backup and crash boundaries

### Backup restore

A restored backup is authoritative. The world is expected to restore:
- ItemStacks and their components;
- ACTIVE/RETIRED registry;
- generator state if persisted;
- any related world-scoped metadata.

ModuleRPG does not retain post-backup history to merge forward into the restored world. If an item created after the backup disappears, it may be generated again through ordinary gameplay. This is accepted within the stated scope. Balance-change backups and world restoration are the administrator's operational responsibility; Core does not provide a separate per-item balance rollback mechanism.

### Orderly shutdown/restart

Before a normal server stop completes, Minecraft's normal save lifecycle should persist item data and registry data. After restart, the same IDs and facts must be present. This must be proven with dedicated-server restart tests for the actual implementation.

### Abrupt failure

The project does not promise recovery beyond what the underlying Minecraft save system persists. The design should avoid introducing unnecessary multi-file transaction boundaries. Exact crash consistency is not a primary project goal, but creation ordering must avoid knowingly publishing an unregistered item during normal operation.

## 8. Open questions

1. Exact registry persistence backend and ownership lifecycle in NeoForge 26.4.1.5-beta (SQLite vs SavedData; categorized files remain an alternative to assess, not a selected design).
2. Exact schema layout and which facts belong on ItemStack vs registry.
3. Migration policy and unknown future schema behavior.
4. Invalid-state quarantine UX and whether the vanilla carrier remains usable.
5. Revision token semantics for concurrent/stale operations.
6. Whether generator state is persisted and what monotonicity guarantee is actually needed.
7. Exact network codec strategy for the richer state.
8. How registry transitions coordinate with crafting, disassembly, destruction and transfer.
9. What evidence/scale criteria should trigger a switch from full ACTIVE loading to partial/lazy access.

## 9. Design exit criteria

Before implementation:
- all persistent facts have owners and stable types;
- registry schema and lifecycle are specified;
- save/load and restart behavior is specified;
- backup rollback assumptions are explicit;
- migration/unknown-schema/error policy is specified;
- server mutation and client sync boundaries are specified;
- exact target-version APIs and test strategy are verified.


## 3.4 Mutable RPG state, mastery and history boundary

The ItemStack component is expected to carry the **current** RPG-owned state of the same instance, not a full event log. Candidate mutable fields include generated values, ordinary rarity, Unique status, affixes/suffixes, item-level progression, optional mastery state and other RPG progression. The final schema and field ownership remain open.

An item's state may change repeatedly during play due to generation/build changes, level progression, wear and other mechanics. These state changes do not mint a new Instance ID while the logical item remains the same. Mastery is an optional scale; Unique items do not receive it. If present, its generated total stage count (sampled once from configurable min..max) and current progress are persistent instance facts. The deep identification scroll reveals the existing presence/absence, total and progress; it does not create or reroll them.

Mastery progression mutates the existing instance and preserves its UUID. Filling mastery stages does not itself increase item parameters. Any completion reward is a separate design rule and must not be confused with the progression scale. Its effects must respect the rarity/Unique model documented in the identity contract.

A chronological history of rarity changes, upgrades, ownership or other events is not required for the first implementation. Do not store a full per-item event history in the identity registry. The registry stores identity/lifecycle facts needed for uniqueness and validation; current mutable gameplay state belongs to the ItemStack component. Optional diagnostic/creation metadata may be added only for a concrete need. An original generation-rules identifier/version, if retained, is diagnostic only; Core does not keep a second immutable generation snapshot, per-item formula history or item-level rollback data.

## 3.5 Rarity and Unique state persistence considerations

Ordinary rarity and Unique status are separate dimensions. Unique adds benefits to the ordinary rarity outcome; it does not replace that rarity. The persisted current state must retain enough information to reproduce the same effective values after save/load without rerolling. The design must decide whether it needs both the rarity before Unique evaluation and the resulting ordinary rarity as separate facts, plus an explicit Unique flag/status. Exact schema, budgets, multipliers and probability tables remain open; see the identity contract.

Minecraft's native custom item name should be preferred for player-assigned names in the initial design. Naming is not identity and does not replace UUID. Persistent instance state will need to represent the selected item category/rarity, generated rune-slot count where applicable, and optional Mastery total/progress. Runic is incompatible with Magical and Unique and does not receive Mastery. Magical/Enchanted is compatible with Unique; Unique eligibility begins at ordinary rarity Rare or higher. Exact display-color composition remains unresolved.

## 3.6 Rune sockets and installed rune state

For an item definition/instance that supports rune sockets, persistent instance state must distinguish:
- generated socket capacity for this particular instance;
- which rune, if any, is installed in each occupied socket position.

All sockets are universal and have no socket-specific type, element or specialization. A socket position is placement data; the slot itself adds no rune-type restriction. The generated capacity is not interchangeable with the number of installed runes and must not be rerolled on load. The exact field schema and installation/removal transaction rules remain open.

This persistence requirement does not define rune-combination effects. Effects triggered by the co-presence or sequence of runes, rune synergies, elemental interaction/amplification matrices and the set system are deferred to separate design stages. M1 must preserve the facts needed for future rules without inventing those rules now.

## 3.7 Global balance changes and persisted facts

Every balance change has global scope: it applies to all existing RPG Item Instances and all future generations. There is no new-items-only mode and no administrator-selectable scope. Existing instances must use the currently active balance/formula rules after the change; derived values are recalculated from the one current persisted instance state and those active rules.

This does not authorize silently rerolling an item's individual generated facts, replacing its identity, or erasing mutable progression. The original generation-rules identifier/version, if stored, is diagnostic metadata only and must not pin an old formula. Old formula implementations are not required to remain available. If a future rule/schema change cannot interpret an existing persisted fact, the required migration or compatibility behavior must be designed explicitly; it must not be solved by silently selecting the old formula or rerolling the item.

The administrator is responsible for a world backup before a balance change and for restoring that backup if necessary. Core does not provide per-item rollback snapshots or formula history. The technical process that discovers and updates every instance across online/offline player inventories, containers, entities, unloaded world data and mod-owned storage remains an open design task.
