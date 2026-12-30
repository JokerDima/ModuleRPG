# M1 Identity Contract — design workspace

**Status:** проектный рабочий документ; не frozen contract и не runtime implementation.  
**Created:** 2026-12-30  
**Base:** `main` at `08dbcc6f1f8378a0c2b602ebd0960e87b3a1cdcf` (PR #58 merge).  
**Platform:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

> Этот документ переносит в репозиторий текущие согласованные правила и вопросы из обсуждения. Статус каждого пункта указан явно. Открытые вопросы нельзя молча превращать в требования реализации.

## 1. Purpose and scope

Define identity and lifecycle semantics for individualized RPG Item Instances before implementing M1. The goal is correct identity, state preservation and server-authoritative processing during normal gameplay and orderly server restart. This is not a Minecraft server backup, anti-cheat or arbitrary third-party-mod containment project.

In scope:
- Instance ID creation and uniqueness scope;
- server authority and registry responsibilities;
- ItemStack count-one and no-merge invariant;
- copy/clone/split/merge and lifecycle transitions;
- load-time and operation-time validation;
- duplicate detection and conflict handling;
- destruction/retirement;
- diagnostics and acceptance tests.

Out of scope:
- absolute prevention of duplication through arbitrary commands, creative tools, world editors, hostile mods or direct save-file manipulation;
- backup orchestration and recovery of events after a restored backup;
- full generated-stat schema, Formula Engine, combat and balance;
- cross-server transfer unless separately specified.

## 2. Terms

- **Minecraft Item:** registered item type.
- **ItemStack:** Minecraft carrier of item type, count and components.
- **RPG Definition:** data describing what may be generated.
- **RPG Item Instance:** one individualized generated item with a distinct identity and persistent facts.
- **Instance ID:** server-issued identifier of one RPG Item Instance.
- **Active registry:** world-scoped server record of currently active/known Instance IDs and the minimum metadata needed for validation.
- **Retired ID:** an ID whose instance was deliberately destroyed/consumed/disassembled and must not be reissued.
- **Duplicate/conflict:** two independently existing item carriers claim the same Instance ID, outside a recognized atomic transfer/copy lifecycle.

## 3. Confirmed user rules

The following are direct user decisions and must be preserved:

1. Every individualized RPG Item Instance has its own identity.
2. Every individualized RPG Item Instance is represented by an ItemStack with `count = 1`.
3. Two different individualized instances never stack, even if all generated/effective properties are identical.
4. Ordinary movement, ownership changes and serialization preserve the same Instance ID.
5. A genuinely new item instance, including an intentional clone, receives a new Instance ID.
6. Item Definition describes what may be generated; Item Instance stores the exact generated outcome. Generation is not silently rerun during ordinary load or transfer.
7. The server is authoritative. A client requests an action; it does not authoritatively assign or change identity or persisted facts.
8. Constant polling of every item is not desired. Prefer event-driven checks and checks at meaningful operation boundaries.
9. Normal orderly shutdown/restart must preserve item identity and state.
10. A world backup restore is an administrator-controlled rollback boundary. ModuleRPG does not reconcile post-backup events into the restored world. Registry and item data are expected to roll back together as part of the same world backup.
11. Instance ID uniqueness is scoped to one Minecraft world. Each world has its own registry and identity domain, even when several worlds are hosted by one server. Core does not define cross-world or cross-server item transfer; such transfer may be implemented separately, potentially by another mod.

## 4. Proposed technical baseline (not yet frozen)

### 4.1 ID format and generator

**User decision: UUIDv7 is accepted as the Instance ID format.** The logical server is the only authority allowed to generate Instance IDs.

Rationale:
- its timestamp component gives useful time ordering and can help with diagnostics/auditing of instance creation;
- its random component provides a very large identifier space and makes accidental collisions extraordinarily unlikely;
- it avoids inventing a custom timestamp-plus-counter identifier format.

Security boundary:
- UUIDv7 is an identifier, not an authenticity proof or anti-copy mechanism. Copying an ItemStack also copies its UUID; the world registry and server-side lifecycle/claim validation must detect conflicting live claimants.
- The timestamp is useful metadata, not proof of when or where an item was legitimately created. Do not rely on it to prevent forgery or duplication.
- Do not add a custom persisted counter solely to make UUIDv7 a security mechanism. Any monotonic generator policy is a separate implementation choice.

Confirmed generator policy:
- Use ordinary UUIDv7 generation; strict monotonic ordering is not required, including for multiple IDs created within the same millisecond.
- Do not add a custom sequence/counter or persist generator state solely to enforce chronological ordering.
- If the registry later needs an explicit registration sequence for diagnostics or ordering, model that as registry metadata; it is separate from Instance ID identity and is not assumed to exist automatically.

Still open:
- exact UUIDv7 generator implementation/API available on Java 25 and project dependency policy;
- exact semantics when a complete world save is copied or cloned by an administrator (each resulting world is an independent identity domain; cross-world portability is out of scope for Core).

### 4.2 Registry purpose

Confirmed scope: one registry per Minecraft world. Worlds hosted by the same server remain independent identity domains. Recommended registry states:

- `ACTIVE`: ID is assigned to an existing/known instance; store only metadata required for lifecycle and conflict checks.
- `RETIRED`: ID has been permanently consumed/destroyed/disassembled; do not issue it again.

The registry is not intended to duplicate every generated property. The ItemStack remains the carrier of portable instance facts. Registry metadata and persistence mechanism must be chosen after examining exact NeoForge/Minecraft APIs and save lifecycle.

### 4.2.1 Access strategy — agreed design direction, implementation details open

The registry must expose one logical interface to gameplay code and support two access strategies without changing identity/lifecycle rules:

- **Full ACTIVE load:** load all ACTIVE IDs and the minimum validation metadata into an in-memory index when the world becomes available. This is the preferred initial operating mode because single-player/local worlds are the primary project scenario and frequent identity checks should avoid disk I/O.
- **Partial/lazy access:** keep a bounded in-memory cache/index and resolve non-cached IDs through the persistent store. This remains a supported future mode for large dedicated servers.

The two strategies are alternatives behind the same registry interface, not separate identity systems. RETIRED IDs remain persistent and must be checked when issuing a new ID; they do not need to be loaded wholesale into memory for ordinary ACTIVE-item validation. The implementation must prevent a new UUID from colliding with either state.

This is an agreed architectural direction, not a commitment to implement both modes immediately. The first implementation is expected to use full ACTIVE loading unless target-version measurements or lifecycle constraints show a concrete problem. No arbitrary item-count threshold is defined yet; do not invent one before profiling.

Storage remains undecided. SQLite and Minecraft/NeoForge world-persistent mechanisms such as SavedData are candidates to compare against exact 26.4.1.5-beta lifecycle, dependency packaging, transaction/crash behavior, backup/restore, and expected scale. Separate category files are not selected at this stage.

Retirement policy is not fully settled. Keeping a compact retired-ID tombstone avoids reissuing an ID while a stale copy might remain in an unloaded chunk/container. Whether tombstones can ever be compacted is open. Do not silently delete retired IDs merely because the item is not currently loaded.

### 4.3 Creation transaction

Proposed ordering:
1. Server validates the creation request and all generation inputs.
2. Server generates a candidate ID.
3. Server checks that it is not present in ACTIVE or RETIRED.
4. Server reserves/registers the ID before exposing the item.
5. Server constructs the count-one ItemStack and its persistent facts.
6. Server publishes the item through a controlled destination operation.
7. If publication fails, apply a defined compensation/retirement policy; never expose an unregistered item or reuse an ambiguous ID.

Exact atomicity and crash behavior need design against Minecraft save boundaries. A crash between reservation and publication may leave an orphan reservation; this is safer than reusing an ID but needs an admin/diagnostic policy.

### 4.4 Validation and performance

Recommended event-driven validation points:
- server-side creation;
- item load/rehydration when an owning container/chunk/entity becomes active;
- entry into a controlled inventory/container transaction where identity matters;
- every RPG mutation/action that reads or changes instance facts;
- explicit clone/craft/disassembly/destruction operations.

Do not continuously scan every inventory or perform disk I/O per item move. Use an in-memory index backed by world persistence; keep mutations on the owning server thread.

Important: loading the same serialized stack through a legitimate transfer or temporary lifecycle overlap must not automatically be treated as a duplicate. Validation needs a defined ownership/transfer protocol and must distinguish one logical item moving between carriers from two independently live copies.

A load-time observation is not automatically proof of a duplicate. The design must define when a carrier becomes an independently active claimant and how unload/removal/transfer releases or changes the prior claim.

### 4.5 Duplicate handling

Confirmed direction: duplicate identities must not be allowed to participate as two independent RPG instances.

Proposed safe behavior:
- record a diagnostic conflict with Instance ID and available location/context;
- deny RPG mutations, upgrades, trades or other identity-sensitive operations on conflicting claimants;
- do not silently reroll stats, assign a low/default state, or choose an arbitrary claimant as original;
- keep ordinary vanilla behavior intact as far as technically possible;
- provide an administrator resolution path later.

Open: quarantine both claimants versus deny only identity-sensitive actions while retaining vanilla item behavior; how to identify both locations if one is unloaded; whether a conflict can be resolved automatically when one claimant is proven to be a transient transfer copy. Do not destroy either item automatically.

### 4.6 Retirement

When an item is legitimately destroyed, consumed, or disassembled with no surviving RPG instance:
- remove it from ACTIVE;
- record its ID as RETIRED (recommended baseline);
- do not permit that ID to be issued again.

Operations that transform an item into another item must explicitly specify whether they preserve identity, retire the old identity and mint a new one, or produce multiple new instances. No generic assumption is allowed.

## 5. Lifecycle matrix — initial design

| Operation | Identity rule | Status / unresolved point |
|---|---|---|
| Server generation | Server mints new ID; count=1 | Confirmed direction; transaction details open |
| Save/load same world | Preserve ID and facts | Confirmed |
| Orderly server restart | Preserve ID and registry state | Confirmed |
| Move between player slots | Preserve ID | Confirmed |
| Player ↔ chest/container | Preserve ID | Confirmed; exact transfer event hooks open |
| Drop ↔ pickup | Preserve ID | Confirmed |
| Dimension change | Preserve ID | Confirmed direction; implementation path to verify |
| Player death / keepInventory / drop | Preserve ID for the surviving item | Exact vanilla paths to test |
| Split individualized stack | Invalid because count must remain 1 | Confirmed invariant |
| Merge two RPG instances | Forbidden, regardless of equal stats | Confirmed |
| Copy via explicit game mechanic | New independent ID | Confirmed |
| Raw ItemStack copy used internally for transaction/rollback | Must not mint a new identity | Technical distinction to define |
| Crafting consumes one or more instances | Recipe-specific identity outcome | Open |
| Disassembly | Retire consumed input ID(s); output identity policy per recipe | Open |
| Durability reaches zero / item breaks | Retire if the instance is truly destroyed | Confirm exact break lifecycle and component semantics |
| Trade / ownership transfer | Preserve ID | Confirmed direction |
| Loot generation | Server mints ID at instance creation | Confirmed direction; generation boundary open |
| Creative/commands/third-party copy | Not guaranteed universally; detect/block where controlled | Scope limitation |
| Backup restore | Restore item and registry to same backup point; no forward reconciliation | Confirmed user scope |
| Multiple worlds on one server | Each world uses its own registry and identity domain | Confirmed; no shared cross-world registry |
| Cross-world/server transfer | Not provided by Core | Confirmed scope boundary; separate integration/mod may define it |

## 6. Relationship to existing M0

The current M0 Item Instance State v1 is provisional and does not implement this contract:
- it has no Instance ID;
- existing prototype/GameTests include state-bearing stacks with count greater than one;
- legacy split/merge behavior must not be treated as M1 acceptance criteria.

M1 must revise or replace those tests for individualized instances. Preserve vanilla stack behavior for non-individualized items.

Current source audit also found no production Definition assignment or generated-item lifecycle. M1 identity work must not assume these already exist.

## 7. Open design questions (must be resolved before implementation)

1. Which UUIDv7 generator implementation/API is available on Java 25 and allowed by project dependency policy?
2. Which persistent storage backend should own ACTIVE/RETIRED records (compare SQLite with Minecraft/NeoForge SavedData and, if still justified, categorized files)?
3. What constitutes an independently active claimant, and how does a controlled transfer avoid false duplicate detection?
4. Which operations preserve identity versus retire/mint IDs (crafting, repair, upgrade, disassembly, transformations)?
5. What happens when an item breaks due to vanilla durability?
6. What is the user-visible/admin behavior for a confirmed duplicate?
7. Can retired tombstones ever be compacted, and under what proof?
8. How are internal defensive ItemStack copies distinguished from intentional gameplay clones?
9. What exact load events and hooks exist for player inventory, block containers, item entities, entity equipment and third-party containers?
10. What configuration/measurement criteria, if any, should trigger switching from full ACTIVE loading to partial/lazy access?

## 8. Acceptance criteria for the design (not implementation)

The contract is ready for implementation only when:
- identity and uniqueness scope are explicit;
- creation/registration ordering and failure behavior are explicit;
- transfer vs duplicate semantics are explicit;
- lifecycle matrix has no ambiguous operation in the first implementation slice;
- persistence and migration behavior are specified in the companion persistence contract;
- conflict behavior does not corrupt vanilla items;
- exact target-version APIs and event coverage have been verified;
- tests are specified for count-one, no-merge, save/restart, movement, clone, duplicate detection and conflict handling.

## 9. Evidence and references

- `docs/SOURCE_AUDIT_2026-12-30.md` — current-main source audit and M0 limitations.
- `docs/ITEM_INSTANCE_STATE.md` — historical/provisional M0 Item Instance State contract; parts of its older stack identity recommendation are superseded for individualized instances by D-092 and this design work.
- `docs/ITEM_INSTANCE_GENERATION_MODEL.md` — generated-item baseline and D-092.
- `docs/RPG_SYSTEMS_MASTER_DESIGN.md` — consolidated RPG design.
- `docs/NEOFORGE_API_VERIFICATION.md` — exact-version API evidence (must be rechecked for M1 lifecycle hooks).


## 4.7 Identity vs mutable instance state vs optional history — agreed direction

The registry is not an event-sourcing system and must not become a full history of every item's gameplay changes. Keep three concepts separate:

- **Identity:** the stable Instance ID. It identifies the same individualized item over its lifetime.
- **Current instance state:** the exact current RPG-owned facts carried by the ItemStack's persistent Data Component (subject to the final schema): generated values, rarity, affixes/suffixes, item-level progression, mastery state and other mutable RPG properties.
- **History/audit log:** a chronological record of changes such as when rarity changed, who upgraded the item, or which owner held it. This is not required for the first implementation and must not be added to the core registry without a concrete gameplay/administrative requirement.

The registry's ACTIVE/RETIRED lifecycle data is not an item event history. It exists to protect identity uniqueness and lifecycle validation. Minimal creation/diagnostic metadata may be considered separately if a concrete use is established; it is not a requirement to preserve a full timeline.

### Mutable state and stable identity

An RPG Item Instance may change repeatedly during gameplay: generation/build outcomes may differ, item level may improve its values, wear/durability may change, and progression or other mechanics may modify its current state. Such changes do not by themselves create a new item instance. The Instance ID remains unchanged while the same logical item continues to exist.

Mastery is an optional item progression scale: not every item receives it. When present, its total number of stages is generated once for that instance from a configurable integer min..max range (for example, 5..7 yields 5, 6 or 7 stages; 10..10 always yields 10). The generated total and current progress are persistent instance facts. Mastery advances independently of Item Level and does not itself increase item parameters while stages are being filled. Unique items do not receive a Mastery scale. The expensive/deep identification scroll reveals whether Mastery exists and, if present, its total stages and current progress; identification does not create or reroll it.

Mastery progression is a mutation of the existing instance, not a replacement instance. The UUID is preserved. Filling Mastery stages does not itself increase item parameters. Any later reward/unlock associated with completion is a separate design rule and must not silently reroll the item's prior generated outcome.

### Creation completion boundary

Recommended baseline: treat first-time instance creation as one logical server-authoritative operation. Generate the ID and complete all mandatory initial state (including required rarity-derived budget/multipliers and generated properties) before publishing the item to a player/world destination. Do not expose a partially initialized RPG instance and resume random generation later during ordinary load. Exact transaction/crash compensation remains open and must be reconciled with the persistence design.

## 4.8 Rarity, Unique status and presentation — design rules captured from user

The ordinary rarity ladder and the Unique status are separate dimensions:

- Ordinary rarity: Common, Uncommon, Rare, Mythic, Legendary.
- Unique: an additional status/quality that grants benefits on top of the base rarity's benefits; it is not a replacement rarity tier and must not erase the rarity from which the item was evaluated.

The rarity associated with the item before it becomes Unique is its **base rarity** for the Unique outcome. Unique generation determines/retains a resulting ordinary rarity under constrained transitions, then adds Unique-specific benefits. The exact formulas, budgets, multipliers and probability values are not yet specified.

User-confirmed transition constraints and probability intent:

- An Uncommon item may become Rare, Mythic or Legendary when evaluated for Unique; Rare is more likely than the other outcomes.
- A Rare item may remain Rare, become Mythic or Legendary; remaining Rare is the most likely outcome, with lower chances for Mythic and still lower chances for Legendary.
- A Mythic item is most likely to remain Mythic; it may become Legendary at a comparatively small chance. The user described this Legendary chance as approximately comparable to the Rare/Legendary or Uncommon/Rare-type step-up chance; exact relative weights remain open.
- A Legendary item remains Legendary and receives the additional Unique status/benefits.
- Unique benefits are additive to the benefits derived from the resulting/base ordinary rarity.
- Becoming Unique must not weaken an already Mythic or Legendary item merely because it acquired the Unique status.

The ordinary rarity outcome must be considered when determining its budget and rarity multipliers. The item must retain the relevant base/result rarity information needed to calculate its ordinary and Unique bonuses without rerolling on load. Whether both source rarity and resulting rarity need separate persisted fields is an open schema question; do not discard the source rarity before the design is settled.

### Rarity colors (user-proposed presentation mapping)

| Classification | Display color | Status |
|---|---|---|
| Common | Gray | User-provided mapping |
| Uncommon | Green | User-provided mapping |
| Rare | Blue | User-provided mapping |
| Mythic | Purple | User-provided mapping |
| Legendary | Gold/yellow | User-provided mapping |
| Unique status | Red | Additional status color; exact UI composition with base rarity color is open |
| Magical / Enchanted | Does not change ordinary rarity color | Mana-consuming item category with a separate word pool; compatible with Unique, which requires ordinary rarity Rare or higher |
| Runic | Not decided | Separate rarity/development category; color has not been confirmed |

Unique's red presentation must not erase the item's underlying ordinary rarity data. The UI may need to communicate both dimensions (for example, a red Unique marker/name treatment while retaining rarity in tooltip/details); exact presentation is open. Magical/Enchanted and Runic are now distinguished as separate item classifications: Runic is explicitly incompatible with Magical and Unique and does not receive Mastery; Magical/Enchanted is compatible with Unique, which requires ordinary rarity Rare or higher. Magical/Enchanted is an additional item category/trait that can coexist with an ordinary rarity; it can also coexist with Unique. The Runic display color remains open.

## 4.9 Item categories, word pools and rune sockets

The following distinctions are confirmed:

- Ordinary rarity ladder: Common, Uncommon, Rare, Mythic, Legendary.
- Ordinary-rarity items use the ordinary affix/suffix word category.
- Magical/Enchanted items use a separate affix/suffix word category. Using the magical properties of such an item consumes mana in addition to stamina and any other applicable resources. Magical and Unique may coexist; Unique eligibility begins at ordinary rarity Rare or higher.
- Runic is a separate rarity/development category. A Runic item receives no ordinary affixes/suffixes, cannot be Magical, and cannot be Unique. Its progression is through runes and rune sockets.
- Ordinary non-Runic items generally have no more than two rune sockets. Runic items have a configurable generated socket count, default range 3..7. The count is a category-internal value/rarity signal; it is not the number of runes already installed.
- All rune sockets are universal. A socket has no intrinsic rune type, element or specialization; it defines capacity and a position for an installed rune only.
- The instance must preserve its generated socket capacity and the identity/position of installed runes. Exact installation/removal permissions and the persistent schema remain to be specified; no rune-combination behavior is implied by this contract.
- Rune-combination rules based on co-presence or sequence, rune synergies, and the elemental interaction matrix are deferred to later design work. Detailed set-system design is outside the current M1 identity/persistence task; existing high-level set principles are not changed by this scope boundary.
- Runic items do not receive Mastery. Their separate progression branch is determined by starting values, item level and installed runes.

## 4.10 User-named items

Use Minecraft's native custom item name/anvil naming capability rather than inventing a separate naming subsystem for the first implementation, unless a concrete limitation is found. User naming is cosmetic/presentation data and does not create, replace or authenticate an Instance ID. An unnamed item is still a fully individualized RPG instance. The exact rule for when renaming is unlocked or encouraged is not decided.


### Explicitly unresolved eligibility boundary

The user-described Unique rarity-transition examples begin at Uncommon. Whether Common items can become Unique at all, and if so whether they can only remain Common or can advance to Uncommon, has not been specified. Do not infer eligibility or a transition table for Common items.


## Current instance state and generation provenance

An RPG Item Instance has one current persisted state. Do not create a second immutable copy of the complete item as it existed immediately after generation, and do not maintain a per-item history of previous states or formula results. The current state contains the generated facts that must persist, together with mutable progression and installed modifications.

An original generation-rules identifier/version may be retained as compact diagnostic metadata to help explain the item's origin. It is not used by runtime calculations, restoration, rollback or formula selection; retaining it does not require old formula implementations to remain available. Every balance change applies globally to all existing instances and future generations; there is no administrator-selectable new-only scope. World backups before balance changes and restore from those backups are administrator responsibilities, not an item-core feature.
