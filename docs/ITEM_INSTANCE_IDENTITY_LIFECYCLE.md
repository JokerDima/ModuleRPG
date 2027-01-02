# RPG Item Instance Identity Lifecycle — M1 Design

**Status:** M1 registry ledger prototype implemented; local Gradle/GameTest validation passed on 2027-01-02. Creation-path registration and broader lifecycle enforcement remain incomplete. GitHub Actions status was not checked.  
**Baseline commit:** `3374bfa454be5f872255bd184351c20165033ace` (PR #85 feature head, 2027-01-02).  
**Scope:** world-scoped identity lifecycle for eligible RPG Item Instances.

This document separates user-confirmed product invariants from engineering proposals and unresolved decisions. A proposal in this document must not be treated as an implemented behavior or a final product decision.

## 1. Verified baseline

The following behavior is already implemented and manually/automatically verified on the stacked feature branch:

- Eligible RPG gear receives an Item Instance identity represented by a UUIDv7 component.
- Two newly created same-definition Iron Swords received distinct UUIDv7 values:
  - `01a2d674-cfb0-7442-9407-16cfa312d36b`
  - `01a2d674-cfb0-76c5-86a9-d6af82df3200`
- The identity probe validates `count=1` and `maxStackSize=1` before publishing its test items.
- The development-only F6 HUD displays the main-hand item's UUIDv7 or an explicit absent state. The player-facing detailed tooltip intentionally does not expose internal UUIDs.
- The user confirmed that the same observed held item's UUID remained unchanged after fully closing the client, reopening it, and loading the same world.

Evidence boundaries:
- The restart check confirms clean save/close/relaunch/reopen persistence for the observed player-held stack only.
- It does not prove crash recovery, backup/restore behavior, schema migration, duplicate-claim resolution, or a world-scoped registry.
- The two probe swords were confirmed distinct in the original session; the user did not separately report rechecking both after restart.

## 2. Confirmed invariants and existing contracts

1. Only eligible RPG gear may own an RPG Item Instance identity. Ammunition, projectiles, consumables, storage/navigation and utility items remain outside the identity system.
2. One RPG Item Instance represents exactly one physical item: `count=1`, maximum stack size 1.
3. Two independently created instances must receive distinct UUIDv7 values, even when their base item and generated properties are equal.
4. Ordinary movement of an existing item must preserve its identity. Moving between inventory slots, equipment, containers, dropped ItemEntity state and player ownership must not create a new RPG instance.
5. An intentional clone is a new physical instance and must receive a fresh UUIDv7; copying all RPG state verbatim must not silently create a second claimant to the original identity.
6. Destroying the last live representation of an item must not make its identity reusable.
7. The server is authoritative for gameplay and identity lifecycle. Client HUD/debug output is observational only.
8. Internal UUIDs remain diagnostic data, not player-facing tooltip content.
9. User-facing strings and diagnostics require paired RU/EN localization; Russian is the primary review language.

Items 4–6 describe required lifecycle semantics for design. They are not yet fully enforced by runtime code.

## 3. Problem statement

The current UUID component establishes per-instance identity at creation, but a UUID stored on an ItemStack does not by itself establish global uniqueness over time.

Minecraft operations can move, serialize, deserialize, split, copy, transfer, drop, pick up, equip, or destroy ItemStacks. A reliable system must distinguish:
- the same item moving between holders;
- temporary in-memory copies created by API or menu processing;
- a deliberate new item created from an existing item;
- two simultaneously existing physical items that carry the same UUID;
- stale records left by a crash or incomplete lifecycle transition.

A check that merely rejects a UUID already present in a registry is insufficient: normal transfer may temporarily expose both a source and destination representation during one transaction.

## 4. Proposed architecture (baseline for prototype, not final)

### 4.1 Server/world scope

**Proposal:** maintain one authoritative identity registry per Minecraft world, persisted through a versioned world-scoped SavedData record associated with the Overworld.

Rationale:
- Integrated and dedicated servers use the same authoritative server-side lifecycle.
- The registry belongs to the world save, not to a client, player profile, or global process singleton.
- Dimension changes do not create a new identity namespace.
- Independent worlds remain isolated.

Open validation: verify the exact NeoForge 26.4.1.5-beta SavedData lifecycle, dirty marking, save timing and GameTest support before choosing the concrete API.

### 4.2 Registry record model

**Proposed minimum states:**

| State | Meaning | Reuse allowed? |
|---|---|---|
| `ACTIVE` | Identity is allocated to a live RPG Item Instance | No |
| `RETIRED` | Identity is permanently closed; no live instance may legitimately claim it | No |

Do not add an `UNKNOWN`, `PENDING`, or `QUARANTINED` state until a concrete recovery/duplicate-resolution policy requires it.

**Proposed record fields (subject to prototype):**
- UUIDv7 identity;
- lifecycle state;
- registry schema/version metadata;
- optional diagnostic timestamps or transition sequence;
- optional claimant metadata only if a reliable, non-fragile claimant model can be established.

Avoid treating a player UUID, inventory slot, dimension/position, container slot, or ItemEntity runtime ID as permanent item ownership. These are transient location/holder data and can change during legitimate movement.

### 4.3 Claimant and location tracking

**Open design constraint:** a single UUID-to-current-slot pointer is not a safe ownership model. Items move, containers unload, entities despawn, and inventories can be serialized independently.

A claimant index may be useful for diagnostics, but it must not be the sole source of truth unless every lifecycle edge is covered and transitions are transactional.

The first prototype should test whether the registry needs:
- only UUID state (ACTIVE/RETIRED) plus transactional lifecycle hooks; or
- UUID state plus a set of temporary/permanent claimant tokens; or
- a stronger ownership ledger with explicit holder categories.

No location-based claimant format is approved yet.

### 4.4 Lifecycle operations

Define explicit server-side operations before wiring every Minecraft event:

| Operation | Identity effect | Required invariant |
|---|---|---|
| Create new RPG item | Allocate fresh UUID; mark ACTIVE | Never reuse an existing UUID |
| Move / transfer | Preserve UUID | No retirement or reallocation |
| Equip / unequip | Preserve UUID | Equipment is another holder |
| Drop / pickup | Preserve UUID | ItemEntity transition is not a clone |
| Container insert / extract | Preserve UUID | Slot changes do not affect identity |
| Intentional clone | Allocate fresh UUID for clone | Original remains unchanged |
| Destroy / consume / final removal | Retire UUID | Retired identity is never reactivated |
| Load / deserialize | Reconcile existing identity | Loading alone must not mint a new identity |
| Duplicate detected | Quarantine or reject only under an explicit policy | Never silently overwrite or arbitrarily mutate a legitimate source |

Important distinction: a transient Java ItemStack copy used internally by vanilla/NeoForge is not automatically a second physical item. The implementation must identify authoritative lifecycle boundaries rather than count every object reference.

### 4.5 Transaction and persistence model

**Proposal:** identity transitions should be expressed as server-side operations with explicit preconditions and postconditions. A transfer should preserve the identity atomically from the logical perspective; it must not execute as “retire source, then create destination” or “create destination, then reject source” without rollback/recovery semantics.

Persistence must account for:
- save/reload of player inventory;
- save/reload of containers;
- dropped ItemEntities;
- dimension changes;
- orderly shutdown;
- abrupt process termination;
- backup/restore and world copy;
- data migration from worlds created before registry introduction.

The first milestone should not claim crash-safe exactly-once semantics until fault-injection tests prove the chosen persistence protocol.

## 5. Duplicate policy — unresolved

A duplicate means two independently live physical items claim the same UUID. It is not merely two Java references or two serialized observations during one valid transfer.

Before implementing automatic repair, decide:
1. Which representation wins when two claimants are genuinely live?
2. Is the losing item rejected, quarantined, converted to a non-RPG item, or assigned a new identity?
3. What happens when the original claimant is unloaded and cannot be inspected?
4. How are diagnostics exposed to server operators without leaking UUIDs into normal player tooltips?
5. What is the policy for creative-mode duplication, commands, structure/template cloning, backups, and administrators intentionally copying worlds?

**Safe initial recommendation:** detect and report ambiguous duplicate claims in development/test builds; do not silently choose a winner or destroy/re-identify an item in production until the product policy is approved.

## 6. Proposed implementation sequence

### M1.1 — Contract and API prototype
- Inspect the existing identity component, item creation/clone paths, player/container/drop/pickup lifecycle hooks and exact NeoForge APIs.
- Write a lifecycle matrix of all known acquisition, transfer, copy and destruction paths.
- Build a minimal world-scoped registry prototype with versioned serialization.
- Prove save/load and dirty-state behavior in GameTests.

### M1.2 — Creation and transfer integration
- Register newly created RPG instances as ACTIVE.
- Preserve identity across crafting output, inventory movement, equipment, drop/pickup and container transfer.
- Add tests that exercise actual server lifecycle APIs, not only direct component assignment.

### M1.3 — Intentional cloning and retirement
- Identify all intentional clone paths.
- Ensure clone creates a fresh identity and does not mutate the source.
- Define and test final destruction/retirement semantics.

### M1.4 — Duplicate detection and recovery policy
- Add deterministic duplicate detection.
- Implement only the user-approved resolution policy.
- Add restart, crash/fault-injection and migration coverage.

## 7. Acceptance criteria

The registry is not complete until tests establish all of the following:

- New eligible items receive unique UUIDv7 identities and ACTIVE records.
- Ineligible items never receive registry records.
- Ordinary movement through each supported holder preserves UUID and does not create false duplicate reports.
- Intentional cloning produces a distinct UUID while preserving the original item's identity and state.
- Final destruction retires the identity; retired UUIDs are never reused.
- Player, container and dropped-item save/load preserve identities and registry consistency.
- Dimension changes preserve identity.
- Genuine duplicate claims are detected deterministically and resolved only according to an approved policy.
- Malformed or older registry data follows an explicit migration/failure policy without silently resetting identity history.
- RU/EN diagnostics and tests are localized consistently.
- Automated tests cover normal paths and failure boundaries; manual smoke is supplementary.

## 8. Explicitly out of scope for this design checkpoint

- Global cross-world identity or anti-duplication between independent world saves.
- Secure one-time transfer between separate worlds/servers.
- Player RPG Character ID or account-level ownership.
- Production loot probabilities, source-level resolvers, smithing/smelting adapters, or physical chest population.
- Stat Resolver, affix/suffix generation and combat effects.
- A claim that crash-safe identity consistency already exists.

## 9. Decisions required before runtime implementation

| ID | Question | Suggested default |
|---|---|---|
| ID-Q1 | Is identity uniqueness scoped to one world save? | Yes; cross-world copies are independent unless a future transfer feature says otherwise. |
| ID-Q2 | Is a world SavedData registry the preferred store? | Prototype it; verify target NeoForge lifecycle and persistence guarantees first. |
| ID-Q3 | Should duplicate detection initially be diagnostic-only? | Yes, until resolution behavior is approved. |
| ID-Q4 | What should happen to the duplicate claimant? | Leave open; do not silently destroy or re-identify. |
| ID-Q5 | When is an identity retired? | Only when the authoritative server lifecycle proves final removal, not on ordinary transfer or unload. |
| ID-Q6 | Should registry records be retained indefinitely? | Prefer permanent tombstones initially; evaluate save growth and compaction without permitting UUID reuse. |
| ID-Q7 | Which clone mechanisms count as intentional physical duplication? | Enumerate vanilla/NeoForge and ModuleRPG paths before finalizing. |

## 10. Next concrete engineering task

Do not yet wire a registry into gameplay. First perform a focused source audit on the exact feature head:
1. Locate UUID component creation, validation and clone/copy code.
2. Enumerate every existing server-side creation, transfer, drop, pickup, container and destruction path already handled by ModuleRPG.
3. Verify target-version APIs for world SavedData and relevant lifecycle hooks.
4. Produce a code-backed lifecycle matrix with exact classes/methods and missing edges.
5. Use that matrix to finalize the minimal registry API and tests.

This audit is the immediate next step after this design document. It prevents selecting a persistence or claimant model that cannot correctly represent the actual item lifecycle.


## 11. Initial source audit — exact PR #85 feature head

The first code-backed audit was performed against `feature/live-source-loot-tests` at baseline `3374bfa454be5f872255bd184351c20165033ace`. This is a focused audit of the identity/generation/persistence classes listed below, not yet a complete audit of every vanilla/NeoForge lifecycle hook.

### Existing identity implementation

| Area | Exact source | Observed behavior | Lifecycle gap |
|---|---|---|---|
| Data Components | `data/instance/ItemRpgInstanceComponents.java` | `ITEM_INSTANCE_ID` is persistent and network-synchronized; Definition and Item Instance State are also registered. | No registry record or lifecycle state is attached. |
| UUIDv7 value | `data/instance/ItemRpgInstanceId.java` | Validates IETF-variant UUID version 7; creates timestamp-based UUIDv7 with SecureRandom; canonical string codec. | UUID generation is per call; global/world uniqueness is not tracked. |
| Factory | `data/instance/ItemRpgInstanceFactory.java` | `prepareNewInstance` creates a detached count-one stack; `prepareIntentionalClone` copies data but replaces UUID; source is not mutated. | Factory explicitly does not commit registry claims; callers must commit prepared stacks. |
| Crafting | `data/instance/ItemRpgCraftingEventHandler.java` | Converts crafting output, sets identity/Definition/state and max stack 1; extra outputs are inserted or dropped. | No ACTIVE registration, rollback protocol or retirement. |
| Generation | `data/instance/ItemRpgItemGenerationService.java` | Crafting and exact-source generation both use the same factory; no default non-craft rules. | Generated instances are prepared; lifecycle registry is not involved. |
| Loot | `data/instance/ItemRpgSourceLootModifier.java` | Appends prepared RPG instances to actual loot-table output on the server thread. | Loot insertion does not register world identity claims. |
| Existing lifecycle tests | `data/instance/ItemRpgInstanceStatePlayerLifecycleGameTests.java` | Exercises a state-bearing vanilla stack through player drop and pickup. | The fixture uses provisional Item Instance State, not the UUID/Definition components; it does not prove UUID continuity or registry claims. |
| Identity GameTest | `data/instance/ItemRpgInstanceIdentityGameTests.java` | Verifies distinct UUIDs, normal defensive `ItemStack.copy()` preserves identity, explicit clone gets a new UUID, and ItemStack codec round-trip preserves it. | It does not insert items into live world holders or exercise a registry. |
| Inventory transaction | `data/instance/ItemRpgInstanceStateInventoryTransactionService.java` | Has a planned slot transaction and rollback for a narrow synchronous Container API contract. | This transaction changes Item Instance State; it is not a general identity-transfer transaction. |

### Important confirmed implementation details

- Normal `ItemStack.copy()` deliberately preserves the UUID. That is required for defensive/transfer copies, but means raw copying is not an identity-safe physical duplication API.
- An explicit clone API already exists and assigns a new UUID. It is currently a preparation function; a full registry-aware clone commit does not exist.
- The factory prepares detached stacks and its own documentation explicitly excludes world registry claims, duplicate claimant detection and retirement.
- The crafting handler directly applies the prepared identity to the output and may insert/drop additional individualized outputs. These commit points must be included in the future transaction design.
- The loot modifier appends prepared instances to generated loot. A future registry must register these items before they become externally observable, or define a safe staged-claim protocol.

### Persistence API characterization already in the branch

`dev/modulerpg/persistence/SavedDataStorageCharacterizationGameTests.java` provides two relevant tests:

1. `m1_saved_data_storage_round_trip` creates a real `SavedDataStorage`, writes a namespaced `SavedDataType`, then reloads and verifies the value.
2. `m1_saved_data_storage_write_failure_contract` deliberately blocks the data directory with a regular file. It records that the current target implementation clears the dirty flag when collecting the save snapshot, while the asynchronous write failure is logged/swallowed and the future join does not report the IOException to the caller.

**Design consequence:** using vanilla `SavedData` may be a viable storage location, but it does not by itself establish durable identity commits or surfaced write failure. Before relying on it for identity lifecycle, the prototype must define dirty-state recovery, save failure visibility, and what happens if an identity transition is acknowledged before the world data is durably written. Do not claim crash-safe exactly-once behavior from a successful in-memory SavedData round-trip test.

### Revised immediate audit tasks

The next source-audit pass must now focus on exact live-holder transitions:
- crafting output and quick-move mixin commit path;
- loot output insertion and entity death dispatch;
- player inventory/equipment transfers and drop/pickup;
- container/menu transfer, hopper and automation paths;
- ItemEntity merge/despawn/pickup and final removal;
- vanilla/NeoForge clone paths (creative clone, pick-block, commands, structure/template loading and third-party integrations).

For each path, record whether ModuleRPG has a direct hook, whether vanilla preserves ItemStack components, whether two transient copies can coexist, and where a logical transaction can be observed. Unknown/uncovered paths must remain explicitly unsupported rather than being silently assumed safe.


### Additional lifecycle hook audit

The repository tree and mod bootstrap were also checked:

- `ModuleRPG.java` registers the crafting event handler, the source loot modifier, reload/snapshot lifecycles and the existing Item Instance State network/debug infrastructure. It does not currently register a ModuleRPG UUID registry lifecycle, player drop/pickup identity handler, container transfer identity handler, ItemEntity retirement handler or clone handler.
- The only current ModuleRPG mixin source is `mixin/CraftingMenuQuickMoveMixin.java`. It handles crafting result quick-move by preparing individualized detached stacks at method entry, replacing the result slot, and checking the returned moved stack at method return. If the expected identity was not moved, it restores the original result. Extra prepared outputs are then inserted or dropped. This is a narrow crafting commit path, not a general inventory transfer transaction.
- The existing `ItemRpgInstanceStatePlayerLifecycleGameTests` tests `Player.drop` and pickup with an Item Instance State-bearing diamond stack. It does not attach `ITEM_INSTANCE_ID` or `ITEM_DEFINITION_ID`; therefore it cannot be counted as an identity lifecycle test.
- The identity factory GameTest covers codec round-trip and copy/explicit-clone semantics on detached stacks. It does not exercise the clone inside a live inventory or world holder.
- The source tree audit did not find dedicated ModuleRPG hooks for hopper/automation transfer, arbitrary container transfer, equipment movement, ItemEntity despawn/merge/removal or creative/pick-block/structure clone paths. This is a repository-scope finding, not proof that vanilla never copies or transforms ItemStacks on those paths.

### Lifecycle coverage matrix — current evidence

| Path | Current ModuleRPG coverage | Identity continuity proven? |
|---|---|---|
| New item factory | Factory + identity GameTest | Creation only; no registry claim |
| Normal ItemStack defensive copy | Identity GameTest | Component value is preserved on detached copy |
| Explicit clone API | Factory + identity GameTest | Fresh UUID on detached clone; no live commit |
| Normal crafting result | Crafting event handler | Component is attached; no registry |
| Shift-click crafting | CraftingMenuQuickMoveMixin | Narrow prepared-result commit and rollback; no registry |
| Source-aware loot output | Global Loot Modifier + GameTest/manual smoke | Fresh component attached to generated output; no registry |
| Player drop/pickup | State-only lifecycle GameTest | No; UUID/Definition components are not part of the fixture |
| Player/container ordinary transfer | Existing state transaction tests only | No identity transfer contract |
| Equipment, hopper/automation, ItemEntity merge/despawn/final removal | No dedicated ModuleRPG identity hook/test found in this pass | No |
| Creative/pick-block/command/structure clone | No dedicated ModuleRPG identity hook/test found in this pass | No |
| World registry save/load | SavedDataStorage characterization only | No registry exists; only storage API behavior characterized |

**Audit result:** the current code proves per-stack UUID creation and serialization, but identity lifecycle enforcement is not yet present. The highest-risk next task is not adding the registry data class; it is defining authoritative hooks/transaction boundaries for each supported live-holder path. The current crafting quick-move mixin demonstrates why preparation and commit must be treated as separate phases.


## 12. Runtime implementation slice 1 — registry ledger

**Status:** Registry ledger implementation is present on the M1 design branch. Local Gradle validation passed on 2027-01-02; GitHub Actions status was not checked. Gameplay registration and lifecycle integration remain incomplete.

Added:
- `data/instance/ItemRpgInstanceIdentityRegistry.java`
- `data/instance/ItemRpgInstanceIdentityRegistryGameTests.java`

Current behavior:
- The registry is stored through `MinecraftServer.getDataStorage()`, giving one ledger for the current world save shared across dimensions.
- The data format is schema-versioned (`schema_version = 1`) and stores canonical UUIDv7 strings with `active` or `retired` states.
- Access is guarded to the authoritative server thread.
- `registerNew(id)` records a previously unseen identity as ACTIVE; an existing ACTIVE identity returns `ALREADY_ACTIVE`; a RETIRED identity returns `RETIRED_ID`.
- `retire(id)` changes ACTIVE to RETIRED; unknown IDs are not implicitly created; repeated retirement is reported separately.
- Codec validation rejects malformed/non-canonical/non-v7 UUID keys, unknown states and unsupported schema versions.
- Tombstones are retained; there is no UUID reuse or compaction behavior.

GameTests added:
- `m1_item_identity_registry_lifecycle`: registration, duplicate claim, retirement, permanent non-reactivation and unknown-ID behavior.
- `m1_item_identity_registry_codec_round_trip`: ACTIVE/RETIRED serialization round trip and entry count.

### Deliberate current limitations

This is the persistent ledger/API slice, not yet full gameplay enforcement:
- Factory preparation does not register IDs, because it produces detached stacks before the caller's commit point.
- Crafting and loot output paths are not yet wired to registry registration.
- Transfers, equipment, containers, hoppers, ItemEntity pickup/removal and clone entry points are not yet hooked.
- No automatic duplicate claimant resolution exists.
- The existing SavedDataStorage characterization still applies: successful codec/storage round-trip does not prove a write was durably committed, and the known asynchronous write-failure behavior remains unresolved.

Do not describe the runtime as globally duplicate-proof or crash-safe at this stage. The next implementation slice must identify and integrate authoritative creation commit points (crafting and loot first), then add UUID-aware drop/pickup tests before attempting broader transfer and retirement hooks.


## 13. M1.1 implementation handoff — creation commit points and local verification

**Recorded:** 2027-01-02  
**Branch:** `feature/world-item-identity-registry-design`  
**PR:** [#86](https://github.com/JokerDima/ModuleRPG/pull/86)  
**Purpose:** preserve the exact state and findings needed to continue registry integration without repeating the source inspection.

### 13.1 Registry API — inspected implementation

Source: `data/instance/ItemRpgInstanceIdentityRegistry.java`.

- `ItemRpgInstanceIdentityRegistry` extends `SavedData`.
- `TYPE` uses identifier `modulerpg:item_instance_identity_registry` and the target `SavedDataType` codec.
- `get(MinecraftServer)` null-checks the server, enforces `server.isSameThread()`, and obtains the save-scoped instance from `server.getDataStorage().computeIfAbsent(TYPE)`. This is one server-save ledger shared across dimensions.
- Schema version is currently `1`. The codec accepts only that exact schema version.
- Entries are a `LinkedHashMap<String, LifecycleState>`, serialized as canonical UUIDv7 strings with `active` or `retired` values.
- Entry decoding validates every key through `ItemRpgInstanceId.parse` and checks canonical string equality. Invalid UUID text, non-v7 UUIDs, noncanonical keys, unknown states and unsupported schema versions fail codec decoding.
- `registerNew(id)` returns `REGISTERED`, `ALREADY_ACTIVE` or `RETIRED_ID`. A successful new registration sets the SavedData dirty flag.
- `retire(id)` returns `UNKNOWN_ID`, `ALREADY_RETIRED` or `RETIRED`. Only ACTIVE → RETIRED changes data and marks it dirty.
- Retired entries are retained as permanent tombstones. There is no compaction or UUID reuse.
- `stateOf(id)` and `size()` are read helpers.

**Thread-confinement detail:** the class documentation says all access and mutation is server-thread-only, but the inspected code enforces the thread check in the static `get(server)` accessor only. The instance methods themselves do not independently verify the thread. Callers must currently obtain and use the registry on the server thread. Decide whether to add explicit instance-level guards before exposing the API more broadly.

### 13.2 UUIDv7 value contract — inspected implementation

Source: `data/instance/ItemRpgInstanceId.java`.

- `ItemRpgInstanceId` is a record wrapping `java.util.UUID`.
- Construction rejects anything except UUID version 7 with the IETF variant.
- `create()` uses the current Unix epoch millisecond timestamp and `SecureRandom`; the timestamp occupies the high 48 bits and the remaining random bits are not made monotonic within a millisecond.
- `parse(String)` requires canonical UUID text and validates UUIDv7.
- The string `Codec` and network `StreamCodec` both use the canonical string representation.
- This provides UUIDv7 format validation and probabilistic uniqueness; it does not itself enforce world-wide uniqueness. That responsibility belongs to successful registry registration at a real creation commit point.

### 13.3 Ordinary crafting event path — inspected implementation

Source: `data/instance/ItemRpgCraftingEventHandler.java`.

Registration is wired from `ModuleRPG.java` through:

```java
NeoForge.EVENT_BUS.addListener(ItemRpgCraftingEventHandler::onItemCrafted);
```

The handler:
1. Accepts only a `ServerPlayer` on a `ServerLevel`, on the authoritative server thread.
2. Returns if the crafting event's output stack is null or empty.
3. Calls `ItemRpgItemGenerationService.prepareCrafted(...)` using the active Item Definition catalog.
4. Leaves skipped items unchanged. A rejected eligible item is logged and left vanilla.
5. For a prepared result, applies the first prepared instance's UUID, Definition ID and crafted baseline Item Instance State to the event output stack, sets maximum stack size to 1 and count to 1.
6. Inserts each additional prepared instance into the player's inventory; any remainder is dropped into the world.
7. Emits a debug log with the item, instance count and Definition ID.

**Registry gap:** this handler currently does not call `ItemRpgInstanceIdentityRegistry.registerNew`. The primary output and any extra outputs can become observable without ACTIVE ledger entries.

**Commit-boundary requirement:** registration must happen only once the output is actually committed to the cursor/player inventory or successfully spawned as a dropped item. Do not register detached prepared stacks merely because the factory returned them. For additional outputs, `Inventory.add` may consume the supplied stack or leave a remainder; the remainder/drop path must be checked for successful world insertion before treating it as committed.

**Event-timing verification still required:** the source inspection establishes what the handler mutates, but the current GameTests do not prove the event payload is the live cursor stack on an ordinary click. Add an integration test or inspect the exact target-version `ResultSlot.onTake` / event dispatch call chain before relying on that assumption.

### 13.4 Shift-click crafting path — inspected implementation

Source: `mixin/CraftingMenuQuickMoveMixin.java`.  
Mixin configuration: `src/main/resources/modulerpg.mixins.json` is required and lists `CraftingMenuQuickMoveMixin`.

The mixin:
- Injects at the HEAD of `CraftingMenu.quickMoveStack`.
- Handles only result slot index `0`, server-side player execution and the authoritative server thread.
- Calls `prepareCrafted` before vanilla transfers the result.
- Counts empty slots across the 36 player-inventory slots. If fewer empty slots exist than prepared instances, it cancels the quick-move rather than allowing a plain/stackable output to be inserted.
- Saves the original result, remembers the prepared first UUID, stores extra prepared instances, and replaces the result slot with the individualized first stack.
- At RETURN, considers the main output committed only if the returned moved stack is nonempty and carries the expected UUID.
- On a successful main transfer, inserts/drops extra instances and logs the number of instances.
- If the expected output was not moved, restores the original result stack if the result slot still contains the temporary prepared UUID.
- Clears pending mixin state in a `finally` block in the RETURN injection.

**Registry gap:** the mixin does not register the main or extra UUIDs. The correct main-output registration point is after the RETURN-path commit check succeeds. Extra outputs need individual registration only after each one is confirmed inserted or successfully dropped.

**Test gap:** existing generation GameTests exercise `prepareCrafted`, not a real `CraftingMenu.quickMoveStack` call. Existing tests therefore do not prove ordinary-click or shift-click commit behavior, rollback, full-inventory handling or registry registration.

### 13.5 Source-aware loot path — inspected implementation

Source: `data/instance/ItemRpgSourceLootModifier.java`.

- Runs on the server thread and resolves exact configured entity-drop or loot-table rules.
- Uses source level `0` (unavailable); rules need `fixed_source_level` until a real RPG level resolver exists.
- Calls `ItemRpgItemGenerationService.prepareFromSource(...)`.
- On `Prepared`, appends the detached prepared instances to `generatedLoot`.
- It does not currently register UUIDs in the identity registry.
- Its package-private GameTest observer captures before/after loot lists for modifier-invocation tests; the observer is not a registry hook.

**Registry gap:** source-generated loot also becomes part of the loot result without an ACTIVE registry claim. The integration design must identify the authoritative point at which the generated loot is committed to its consumer/world holder. Do not confuse modifier preparation/append with proof that the resulting item was physically spawned or inserted into a container.

### 13.6 Localization and diagnostics

No new player-facing text is required merely to register an identity. Any new user-visible error, warning UI or F6 diagnostic must use paired translation keys in both `ru_ru.json` and `en_us.json`; Russian is the primary language. Internal UUIDs remain in F6 diagnostics, not the detailed player tooltip.

Prefer structured log context for registry outcomes. A fresh factory-generated UUID is expected to return `REGISTERED`; `ALREADY_ACTIVE` or `RETIRED_ID` at a creation commit point indicates an invariant violation and must not be silently treated as success. Avoid logging UUIDs at ordinary INFO level; use an appropriate diagnostic level and keep player-facing text localized.

### 13.7 Local verification — 2027-01-02

The following command was run from the project root on the M1 design branch:

```powershell
.\gradlew.bat clean test runGameTestServer build
```

**Result: BUILD SUCCESSFUL.** The latest reported run completed in 30 seconds; 7 tasks executed and 3 were up-to-date/from cache.

GameTest output:
- 27 named tests discovered; 28 tests including the framework test ran.
- `28 GAME TESTS COMPLETE`.
- `All 28 required tests passed :)`.
- `m1_item_identity_registry_lifecycle` passed.
- `m1_item_identity_registry_codec_round_trip` passed.
- Existing M0/M1 tests also passed.

The run emitted ERROR-level log entries from deliberate negative-path fixtures:
- expected GameTest collection failure in the LKG lifecycle test;
- malformed `item_profile_overrides.json` for LKG fallback coverage;
- `NoSuchFileException` from the deliberately invalid SavedData write-failure fixture.

These were expected test stimuli; the corresponding tests passed and the overall Gradle build succeeded. Do not report them as suite failures.

Test summary path from the latest run:
`run/logs/tests/modulerpg_tests/summary_20270102135221.md`.

A separate command was also run:

```powershell
.\gradlew.bat runSingleplayer --dry-run
```

It returned BUILD SUCCESSFUL. This verifies Gradle task configuration only; it does not launch the game or prove GUI/runtime behavior.

**CI status:** GitHub Actions was not checked as part of this verification. Do not claim CI success from these local results.

### 13.8 Current implementation boundary and next work

At this checkpoint:
- UUIDv7 creation/validation and ItemStack component serialization are implemented.
- The world-save-scoped ACTIVE/RETIRED registry ledger and its codec/lifecycle GameTests are implemented.
- The registry is not yet connected to crafting, quick-move crafting or source-aware loot commit paths.
- No UUID-aware player drop/pickup, equipment, container/hopper, ItemEntity merge/despawn/final-removal or general clone lifecycle integration has been demonstrated.
- Duplicate claimant resolution, crash-safe durability, recovery and migration remain unresolved.
- Local automated tests pass, but actual ordinary-click and shift-click crafting have not yet been manually or automatically verified after registry integration.

Recommended next implementation sequence:
1. Add one narrowly scoped server-side registration/commit helper that validates the candidate stack's UUIDv7 and required RPG-instance invariants, obtains the registry on the server thread, and handles all three `RegistrationResult` outcomes explicitly.
2. Wire ordinary crafting registration at a verified live-output commit point.
3. Wire shift-click registration only after the mixin's expected-UUID commit check succeeds.
4. Register every extra output separately, only after inventory insertion or dropped-entity creation is confirmed.
5. Add GameTests that exercise the actual ordinary and quick-move crafting paths and assert both the live stack UUID and registry ACTIVE state; include rollback/full-inventory cases.
6. Integrate source loot only after its authoritative consumer/spawn commit boundary is identified and tested.
7. Then add UUID-aware drop/pickup and other holder lifecycle coverage. Do not implement retirement on unload, movement or transfer.
8. Keep the duplicate resolution policy and crash-safe claims explicitly out of scope until separately decided and tested.

The next review should begin from the actual current files and target-version APIs. The observations above describe the source snapshots inspected on 2027-01-02; update this section whenever code or test behavior changes.


## 14. M1.1 source inspection — factory, generation preparation and output holders

**Recorded:** 2027-01-02  
**Branch:** `feature/world-item-identity-registry-design`  
**Scope:** exact source snapshots supplied from the local working tree after section 13 was recorded. This section supplements the earlier crafting handoff; it does not claim that registry integration has been implemented.

### 14.1 Factory contract — `data/instance/ItemRpgInstanceFactory.java`

The factory is explicitly a preparation API. It creates detached ItemStacks; callers are responsible for committing the item and any source remainder before exposing the result.

`prepareNewInstance(level, source, definition)`:
- Rejects a null definition, empty source, or mismatch between the registered item ID and the definition's declared item.
- Delegates to the overload that accepts an explicit Definition ID and initial Item Instance State.
- The explicit overload validates server level/thread, source, Definition ID and initial state.
- Rejects a source that already has both identity components, a partial identity, a legacy Item Instance State without identity, a count above max stack size, or an ineligible item.
- Creates a one-count copy, assigns a fresh UUIDv7, Definition ID, initial state and max stack size 1.
- If the source count exceeds one, returns a separate remainder copy with one unit removed. The original source is not mutated.

`prepareIntentionalClone(level, source)`:
- Validates server context and non-empty source.
- Requires both identity components, count 1, max stack size 1 and eligible gear.
- Copies the stack, replaces the UUID with a fresh UUIDv7 (retrying if it equals the source UUID), preserves the other data, and leaves the source unchanged.
- Returns source and clone IDs with the detached clone.

`isValidIndividualizedStack(stack)` currently checks:
- non-null and non-empty;
- count exactly 1;
- max stack size exactly 1;
- presence of Instance UUID and Definition ID components;
- item eligibility.

It does **not** check registry state or whether the UUID has already been claimed. It also does not independently require the Item Instance State component in this predicate.

### 14.2 Generation service contract — `data/instance/ItemRpgItemGenerationService.java`

The service separates preparation from commit:
- `prepareCrafted` validates server context, output and eligibility; skips already individualized stacks; resolves the explicit Item Definition; and prepares one detached count-one instance per output unit.
- Each crafted instance uses `ItemRpgInstanceState.craftedBaseline()` (Level 1, Common, no affix/suffix under the current baseline contract).
- The input crafting output is not mutated.
- `prepareFromSource` requires an exact configured source rule, valid catalogs and random source. It uses `fixed_source_level` when present; otherwise it uses the context level and skips when the effective source level is below 1.
- Source generation applies the configured chance, weighted candidate selection, level offset/clamping and rarity weights, then prepares one detached instance through the same factory.
- Missing exact source rules, unavailable source level and unmet chance are skipped; invalid candidates or unresolved definitions are rejected.
- `Prepared` defensively copies the list and validates every returned stack with `isValidIndividualizedStack`.

**Important boundary:** neither preparation method registers UUIDs. A successful `Prepared` result is not proof of an inventory insertion, world spawn or durable registry claim.

### 14.3 Current crafting GameTest coverage — `ItemRpgItemGenerationGameTests.java`

The supplied test class currently covers preparation behavior:
- `m1_item_crafting_generates_baseline_rpg_gear`: two units of an Iron Sword output produce two count-one stacks with distinct UUIDs, the explicit Iron Sword Definition ID and crafted baseline state; source stack remains unchanged; a later crafting operation receives a fresh UUID.
- `m1_item_crafting_excludes_non_gear_and_resolves_armor`: arrows and apples are skipped; Diamond Helmet resolves its explicit Definition and Common rarity.
- `m1_item_source_policy_generates_configured_item`: validates loot modifier codec shape, exact zombie source rule, configured Iron Sword candidate, fixed level 43 and Mythic rarity; an unconfigured skeleton source is skipped; a rule without fixed level is skipped when source level is unavailable.
- `m1_item_crafting_does_not_reroll_existing_instances`: already individualized gear is skipped rather than assigned another UUID.

These tests call `ItemRpgItemGenerationService.prepareCrafted` / `prepareFromSource`. They do not invoke `ItemRpgCraftingEventHandler`, a real `CraftingMenu` click or shift-click, inventory commit, drop commit or identity registry registration.

### 14.4 Inventory insertion and drop API evidence in the ModuleRPG source tree

The supplied repository search found these production call sites:
- `ItemRpgCraftingEventHandler.java`: `player.getInventory().add(extra)`, followed by `player.drop(extra, false, Prediction.SERVER_ONLY)` if the stack remains non-empty.
- `CraftingMenuQuickMoveMixin.java`: `serverPlayer.getInventory().add(remaining)`, followed by `serverPlayer.drop(remaining, false, Prediction.SERVER_ONLY)` if a remainder remains.

The existing state-only lifecycle GameTest also demonstrates this API shape:
- `ItemEntity dropped = player.drop(toDrop, true, Prediction.SERVER_ONLY)`;
- it asserts that the returned ItemEntity is non-null and its stack is non-empty.

The source-tree search for `ItemEntity`, `addFreshEntity` and `spawnAtLocation` found only that state-only lifecycle GameTest; no other direct spawn/ItemEntity production call sites were found in the searched `src/main/java` tree.

**Useful API observation:** `Player.drop` returns an `ItemEntity` in the existing test usage, so a non-null returned entity with a non-empty stack can be used as evidence that the drop operation produced an entity. Confirm the exact target-version semantics and failure cases before making this the shared commit helper's contract.

**Inventory insertion caution:** `Inventory.add(stack)` is currently used as a mutating operation; the callers inspect whether the argument remains non-empty. Do not register an extra instance solely because `add` was called. Confirm that the stack was fully consumed by inventory insertion, or that its remaining stack was successfully transferred to a spawned ItemEntity. A partial insertion must not lose track of the remainder.

### 14.5 M1.1 integration requirements refined by this inspection

1. Keep factory and generation service preparation-only. Do not put registry registration inside `prepareNewInstance`, `prepareIntentionalClone`, `prepareCrafted` or `prepareFromSource`.
2. Introduce a narrowly scoped server-side commit helper only after confirming the exact target API semantics. It should accept a fully prepared/validated stack and register its UUID only after the stack has a real committed holder.
3. For the primary ordinary-crafting output, first prove that the event's `getCrafting()` stack is the live cursor/output stack at the event dispatch point. Existing preparation tests do not establish this.
4. For shift-click crafting, use the mixin's expected-UUID return check as the candidate main-output commit boundary, then verify the stack is actually present in the player inventory before registering if the target API allows a stronger check.
5. For each additional output, register separately after confirmed full inventory insertion or confirmed successful drop. If inventory insertion partially succeeds, handle the remainder explicitly; do not mark a detached or lost remainder as committed.
6. Treat `ALREADY_ACTIVE` and `RETIRED_ID` as invariant violations for a newly generated UUID; never silently accept either as a normal successful creation.
7. Add integration GameTests for ordinary click, shift-click, insufficient inventory capacity, rollback, extra outputs and ACTIVE registry state. The existing four generation tests remain preparation tests and should stay distinct from commit-path tests.
8. Keep source-loot registration separate until the actual loot consumer's holder/spawn boundary is identified. Appending to `generatedLoot` is still preparation of a loot result, not evidence that the item has been inserted into a container or spawned in the world.
9. Do not implement retirement on transfer, unload or temporary ItemStack copy. Final-removal semantics remain a separate later milestone.

### 14.6 Outstanding source/API checks

Before writing the commit helper or changing handlers, inspect the target NeoForge/Minecraft 26.4.1.5-beta mapped source or compiled signatures for:
- `Inventory.add(ItemStack)`: return type, partial-insertion behavior and mutation contract;
- `Player.drop(ItemStack, boolean, Prediction)`: return type, null/failure behavior, and whether the passed stack is consumed only on successful spawn;
- `ResultSlot.onTake(Player, ItemStack)` and the exact `PlayerEvent.ItemCraftedEvent` dispatch order for ordinary click and quick-move;
- `CraftingMenu.quickMoveStack` return semantics and whether the returned stack is a copy of the actual committed stack.

Do not infer these contracts solely from method names or the current call sites. Once confirmed, record the exact target-version behavior and add tests for the relevant success/failure cases.

**Checkpoint conclusion:** the factory/generation layer is correctly shaped as detached preparation, but no production creation path currently registers its UUID in the world ledger. The next code change should be based on verified holder-commit semantics, not a speculative registration call immediately after preparation.

## 15. M1.2 exact-version API audit — crafting, inventory and drop commit boundaries

**Recorded:** 2027-01-02  
**Branch:** `feature/world-item-identity-registry-design`  
**Target:** Minecraft merged sources and NeoForge `26.4.1.5-beta` source JARs present in the local Gradle cache.  
**Scope:** source-level confirmation of inventory insertion, crafting event order and dropped-entity insertion. This is documentation only; no gameplay code or registry integration was changed.

### 15.1 Inventory insertion — `Inventory.add(ItemStack)`

The exact target-version `Inventory.add(ItemStack)` delegates to `add(-1, itemStack)` and mutates the supplied stack while inserting it.

- The inventory insertion path can move only part of a stack; the input stack's count is updated to the remaining count.
- The boolean return indicates that the count decreased / some insertion occurred. It must not be treated as proof that the entire input stack was inserted.
- The insertion implementation creates destination stacks in inventory slots and grows them as items are added.
- The creative/infinite-materials branch can set the input count to zero and return true without the normal insertion proof.

For an individualized RPG item (`count=1`, `maxStackSize=1`), callers should still verify that the expected UUID is present in an actual player inventory slot after `add`. Do not register an instance merely because `Inventory.add` returned true or because the supplied stack became empty.

### 15.2 Ordinary crafting — `AbstractContainerMenu.doClick()` and `ResultSlot.onTake()`

The exact ordinary `PICKUP` path in `AbstractContainerMenu.doClick()` is:

1. Obtain the result slot's stack.
2. Call `slot.tryRemove(...)`.
3. Put the returned `itemsTaken` stack into the player's carried slot via `setCarried(itemsTaken)`.
4. Call `slot.onTake(player, itemsTaken)`.

For the crafting result, `ResultSlot.onTake()` calls `checkTakeAchievements(carried)` before consuming/replacing the crafting-grid inputs. When `removeCount > 0`, `checkTakeAchievements()` calls `EventHooks.firePlayerCraftingEvent(player, carried, craftSlots)`.

`EventHooks.firePlayerCraftingEvent()` synchronously posts `PlayerEvent.ItemCraftedEvent`. The event stores the supplied stack reference directly; `getCrafting()` returns that same reference.

**Confirmed:** at ordinary crafting event dispatch, the output stack has already been assigned to the player's carried slot, and the event payload is the same object as that carried stack.

**Important timing qualification:** the event is dispatched inside `ResultSlot.onTake()`, before that method finishes processing crafting ingredients and remaining items, and before the enclosing `AbstractContainerMenu.doClick()` returns. The event is therefore the correct place to individualize the live output, but it is not the most conservative point for final registry registration. For a completed-click registration hook, run after the enclosing menu click returns and verify that the carried stack still contains the expected UUID.

### 15.3 Shift-click crafting — `CraftingMenu.quickMoveStack()`

The exact quick-move path has different event payload semantics:

- `CraftingMenu.quickMoveStack()` creates `clicked` as a copy of the result stack before transferring items.
- It attempts the inventory transfer with `moveItemStackTo(...)`.
- After the transfer attempt it calls `slot.onQuickCraft(stack, clicked)`.
- `Slot.onQuickCraft(picked, original)` calculates the moved count and invokes the result slot's protected `onQuickCraft(original, count)`.
- `ResultSlot.onQuickCraft()` calls `checkTakeAchievements(picked)`, which dispatches the crafting event with that original copied stack.

**Confirmed:** for shift-click, `ItemCraftedEvent.getCrafting()` is the copied pre-transfer stack, not the actual destination inventory stack. The event occurs after the transfer attempt, but its payload is not evidence that the UUID is held by the inventory.

The `quickMoveStack()` method returns its `clicked` copy, not the actual stack object stored in the destination inventory. Consequently, the return value and the event payload are insufficient as sole commit evidence.

For the main output, the quick-move RETURN hook must verify the expected UUID in a real player inventory slot before registering it. This matches the existing mixin's expected-UUID transaction design, but registry registration and actual menu-path GameTests remain unimplemented.

### 15.4 Player drop — event acceptance versus level insertion

The exact target-version call chain is:

- `Player.drop(...)` delegates to `CommonHooks.onPlayerTossEvent(...)`.
- `CommonHooks.onPlayerTossEvent()` temporarily captures drops while calling `dropWithoutEvent(...)`.
- If no `ItemEntity` was produced, the method returns `null`.
- It posts `ItemTossEvent`; if the event is canceled, it returns `null`.
- On the logical server, it calls `player.level().addFreshEntity(event.getEntity())`.
- It then returns `event.getEntity()`.

The hook does **not** inspect the boolean result of `addFreshEntity()`. Thus, a non-null result from `Player.drop()` establishes that an item entity was created and the toss event was not canceled, but does not alone prove that the level accepted the entity.

The exact server insertion implementation provides a stronger signal:

- `ServerLevel.addFreshEntity(entity)` returns `addEntity(entity)`.
- `ServerLevel.addEntity(entity)` returns false if the entity is already removed.
- Otherwise it calls `entityManager.addNewEntity(entity)`.
- On successful insertion it calls `entity.onAddedToLevel()` and returns true; on rejection it returns false.
- NeoForge's `Entity.isAddedToLevel()` returns the entity's corresponding state flag. `onAddedToLevel()` sets it true and `onRemovedFromLevel()` resets it false.

**Confirmed world-insertion witness:** immediately after the server-side `Player.drop()` call, require a non-null returned `ItemEntity` and `isAddedToLevel() == true`; also verify that its current item stack still carries the UUID being committed. A canceled toss returns null, and a rejected level insertion leaves the returned entity without the added-to-level flag.

`Entity.spawnAtLocation()` also calls `addFreshEntity()` without checking its boolean result when drops are not being captured, and returns the created entity. When `captureDrops` is active, it stores the entity in the capture collection instead of adding it to the level. Therefore, a non-null result from `spawnAtLocation()` is not a general proof of world insertion either; check the added-to-level state at the actual commit boundary.

### 15.5 Resulting registration boundaries and remaining work

| Path | Candidate holder-commit verification | Registry status |
|---|---|---|
| Ordinary crafting output | After the enclosing menu click returns, verify the expected UUID is still on the player's carried stack. The crafting event itself is the individualization point, not the conservative final-registration point. | Not integrated |
| Shift-click main output | At the quick-move RETURN path, verify the expected UUID in an actual player inventory slot. Do not rely only on the returned copied stack. | Not integrated |
| Extra output inserted into inventory | Verify the expected UUID in an actual inventory slot after insertion. Handle any uninserted remainder separately. | Not integrated |
| Extra output dropped into world | Require non-null `ItemEntity`, `isAddedToLevel()`, and matching UUID on the entity's current item stack. | Not integrated |
| Source-generated loot | Still requires identifying the actual consumer boundary (inventory/container insertion or world entity insertion); appending to `generatedLoot` is not that commit. | Not integrated |

Additional requirements:

- Keep `ItemRpgInstanceFactory` and `ItemRpgItemGenerationService` preparation-only.
- Register each independently created UUID only after its own holder commit is confirmed.
- Never interpret a copied event payload, a detached prepared stack, a successful partial inventory insertion, or a non-null but unadded ItemEntity as a committed identity.
- Do not retire identities on transfer, unload, temporary stack copies or ordinary drop/pickup transitions.
- Add integration GameTests for ordinary click, shift-click, inventory insertion, canceled toss and rejected entity insertion before claiming runtime lifecycle coverage.
- This source audit does not establish crash-safe exactly-once persistence, duplicate claimant resolution, or complete coverage of containers, hoppers, loot consumers, pickup, merge and final destruction.

**Checkpoint conclusion:** the exact target-version APIs now identify usable holder-verification signals for the inspected crafting, inventory and player-drop paths. Registry registration remains unimplemented; the next code change should use these verified postconditions and add tests around the real holder transitions.

## 16. M1.2 exact-version API audit — ItemEntity pickup, merge and removal

**Recorded:** 2027-01-02  
**Branch:** `feature/world-item-identity-registry-design`  
**Target:** local Minecraft merged sources and NeoForge `26.4.1.5-beta` source JAR.  
**Scope:** server-side `ItemEntity.playerTouch()`, NeoForge pickup events, ItemEntity merge and removal behavior. This is source documentation only; no gameplay code or registry integration was changed.

### 16.1 Pickup event contract

NeoForge `ItemEntityPickupEvent` has a shared base carrying the colliding `Player` and `ItemEntity`.

- `Pre` is fired on the logical server before inventory insertion.
- `Pre.setCanPickup(TriState)` can explicitly permit or deny pickup. `DEFAULT` leaves the normal pickup-delay and target-owner rules in effect.
- `TriState.TRUE` bypasses the normal pickup-delay and target-owner checks; `TriState.FALSE` stops processing.
- `Post` is fired only if some amount was accepted by the inventory insertion path.
- `Post.getOriginalStack()` returns a copy of the pre-insertion stack.
- `Post.getCurrentStack()` returns the live remaining stack held by the ItemEntity.
- The event documentation permits modifying the stored stack through `getItemEntity().getItem()`, but explicitly warns event handlers not to call `ItemEntity.setItem()` during the event because that has undefined behavior.

Both pickup events are server-side lifecycle notifications, not client-side authority.

### 16.2 Exact `ItemEntity.playerTouch(Player)` order

The inspected target implementation performs the following operations on the logical server:

1. Reads the live ItemEntity stack, item type and original count.
2. Fires `EventHooks.fireItemPickupPre(this, player)` and obtains the event's `TriState`.
3. Returns immediately when pickup is explicitly denied.
4. Copies the original ItemStack for the Post event.
5. Applies either the explicit-allow override or the normal pickup-delay/target-owner conditions, then calls `player.getInventory().add(itemStack)`.
6. When that insertion call returns true, fires `ItemEntityPickupEvent.Post`.
7. Computes the actual moved count as `originalCopy.getCount() - itemStack.getCount()`.
8. Calls `player.take(this, orgCount)`.
9. If the ItemEntity's live stack is empty, discards the ItemEntity and then restores the moved count on the now-detached stack reference.
10. Awards the pickup statistic and calls `player.onItemPickup(this)`.

The Post event is therefore after the inventory insertion attempt and before `player.take()` and the full-stack discard step. It fires when at least part of the stack was picked up; it does not mean the entire entity stack was transferred.

The source also confirms that `Inventory.add` is a mutating operation. Its boolean result is not a general all-items-inserted guarantee. The actual moved count is computed from the before/after stack counts.

### 16.3 Identity consequences for RPG Item Instances

Eligible RPG Item Instances are individualized as `count=1` and `maxStackSize=1`.

- On a complete successful pickup, the destination inventory receives the existing stack data and UUID; the ItemEntity is then discarded because its remaining stack is empty.
- On a partial pickup of a general stack, the ItemEntity remains with its remainder and Post still fires. This must not be interpreted as a new RPG instance being created.
- For an individualized count-one RPG item, pickup should be all-or-nothing in ordinary survival inventory handling, but any commit-sensitive code must verify the expected UUID in an actual inventory slot rather than trust the boolean return or event alone.
- Pickup is a holder transfer. It must not mint a new UUID, call `registerNew` for an already active UUID, or retire the UUID when the source ItemEntity is discarded.
- A pickup handler must not infer the final transfer result solely from `ItemEntityPickupEvent.Post.getOriginalStack()`; that accessor returns a copy of the original stack, while `getCurrentStack()` is the live remaining entity stack.
- Any future transfer consistency check should compare the expected UUID in the destination inventory with the source entity's pre-pickup identity and account for partial insertion.

### 16.4 ItemEntity merging

The inspected `ItemEntity` implementation periodically calls `mergeWithNeighbours()` on the server when the entity is considered mergeable.

The merge eligibility predicate requires:
- the entity to be alive;
- no infinite pickup delay;
- no infinite age;
- age below the vanilla lifetime threshold;
- the stack count to be strictly less than its maximum stack size.

The stack-pair merge check also rejects a merge when the combined count would exceed the destination stack's maximum, and otherwise requires `ItemStack.isSameItemSameComponents(...)`.

For an individualized RPG stack with `count=1` and `maxStackSize=1`, the entity fails the first mergeability condition because `count < maxStackSize` is false. Two such RPG ItemEntities therefore do not merge through this vanilla path, even if their item and components compare equal.

When a general stack merge does occur, vanilla creates/sets the destination stack with the summed count, shrinks the source stack and discards the source ItemEntity when its stack becomes empty. That is a stack consolidation operation, not evidence that an RPG identity should be retired or newly registered. The individualized RPG invariant currently prevents this path for valid RPG instances.

### 16.5 ItemEntity removal paths observed

The inspected source contains several removal paths:

- Empty stack during `tick()`: `discard()`.
- Lifespan expiration after the NeoForge item-expiry hook: `discard()` if the item is still expired.
- Empty stack after player pickup: `discard()`.
- Fully consumed source ItemEntity during merge: `discard()`.
- Lethal damage: calls `Item.onDestroyed(itemEntity, damageSource)`, then `discard()`.
- Empty or missing stack during entity data load: `discard()`.

These paths do not share one item-instance lifecycle callback in the inspected `ItemEntity` implementation. In particular, ordinary `discard()` is not sufficient proof that an identity has been permanently destroyed: it also occurs on successful pickup and merge-source consolidation.

The lethal-damage path has an explicit item destruction callback before discard. Expiration and empty-stack removal do not call that same callback in the inspected method.

**Retirement remains unresolved:** do not wire registry retirement directly to generic ItemEntity discard/removal. A future retirement design must distinguish successful transfer, merge consolidation, actual destruction, expiration, administrative removal and other causes, and must prove no other live holder remains before retiring an identity.

### 16.6 Player pickup notification

The inspected `ServerPlayer.take(Entity, int)` override delegates to `super.take(entity, orgCount)` and then calls `containerMenu.broadcastChanges()`.

The `Player.java` source search did not locate the superclass implementation of `take`; its inherited implementation is therefore not characterized in this checkpoint. The server override establishes that menu synchronization occurs after the superclass pickup notification, but no additional identity/registry behavior is inferred from this call.

### 16.7 Updated lifecycle matrix

| Transition | Exact observed behavior | Identity effect required by ModuleRPG | Registry integration |
|---|---|---|---|
| ItemEntity → player inventory, full pickup | Inventory insertion; Post event; `player.take`; source entity discarded | Preserve UUID; no new registration or retirement | Not integrated |
| ItemEntity → player inventory, partial pickup | Remainder remains in ItemEntity; Post event still fires | Preserve identity of the actual transferred item; do not treat Post as full pickup | Not integrated |
| ItemEntity → ItemEntity merge | Source stack shrinks; empty source entity discarded | Valid individualized RPG items are ineligible for this merge path | Not integrated |
| ItemEntity expiration | Expiry hook, then discard if still expired | Retirement policy unresolved; generic discard must not retire | Not integrated |
| ItemEntity destroyed by damage | Item destruction callback, then discard | Candidate final-destruction signal, but holder/registry policy still required | Not integrated |
| ItemEntity has empty stack | Discard | Usually follows transfer/consumption; not sufficient alone to retire | Not integrated |

### 16.8 Remaining audit requirements

Before registry lifecycle implementation, continue checking:
- the inherited `Player/LivingEntity.take` implementation and any relevant pickup side effects;
- container and menu transfers involving ItemEntity or individualized stacks;
- hopper/automation insertion and extraction;
- entity unload/reload and ItemStack persistence in ItemEntity;
- all paths that destroy or consume an RPG instance outside ItemEntity damage;
- whether any mod hooks can change an individualized stack's count or max stack size during pickup.

Add integration tests for full pickup, rejected Pre pickup, explicit forced pickup, partial pickup behavior, and identity preservation across ItemEntity save/load. Tests must inspect the actual destination inventory UUID and retained entity UUID/state, not only event payloads.

**Checkpoint conclusion:** the exact target API confirms that pickup is a server-side inventory transfer with explicit Pre/Post events. Full pickup discards the source entity after insertion; this is not identity retirement. Vanilla ItemEntity merging is naturally excluded for valid individualized RPG stacks. Generic ItemEntity discard remains an unsafe retirement hook.
