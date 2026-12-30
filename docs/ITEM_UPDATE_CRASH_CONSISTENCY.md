# Item Update Pipeline — crash consistency design

**Status:** technical design proposal; no runtime implementation and no selected persistence backend.  
**Created:** 2026-12-30  
**Base:** `main` at `be0aba44cd39a26bfdfc737ca8c5aae90957114b`.  
**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## 1. Decision to be made

The pipeline must not lose an accepted item-state operation or apply a non-idempotent operation twice after an abrupt server stop.

The difficult boundary is not queue serialization by itself. It is the relationship between:
- the ItemStack's persistent Data Component, saved through the storage owner that currently contains the stack;
- the world/server-owned operation journal, saved independently;
- optional other participants in an operation (for example, an ingredient or Mutagen consumed from another slot).

These are not one transaction merely because all mutations execute on the server thread.

**No source-level evidence currently proves an atomic commit or a durable save barrier across these owners.** Therefore this document does not claim exactly-once behavior or transactional atomicity.

## 2. Verified current baseline

At the current ModuleRPG main:
- `ItemRpgInstanceState` is M0 schema v1 and contains only `schemaVersion` and `itemLevel`.
- `ItemRpgInstanceComponents.ITEM_INSTANCE_STATE` uses a persistent Data Component Codec and a separate network StreamCodec.
- The M0 mutation service prepares and applies narrow in-memory ItemStack/inventory changes; it is not a durable multi-store transaction.
- M1 persistence design assigns portable instance facts to the ItemStack and keeps only identity/lifecycle metadata in the world registry. The queue/journal is a separate proposed owner.

The target-version API audit records:
- `SavedDataType` in NeoForge 26.4.1.5-beta uses the three-argument `(Identifier, Supplier, Codec)` constructor.
- Mutated SavedData must be marked dirty with `setDirty()`.
- `MinecraftServer#getDataStorage()` is server-save scope; `ServerLevel#getDataStorage()` is dimension scope.
- NeoForge posts `LevelEvent.Save` from the ServerLevel save path after its entity-manager auto-save call. This event is not, by itself, evidence that every ItemStack owner and the server SavedData journal have reached durable storage as one checkpoint.

The API audit was source-level. It did not establish write ordering or crash atomicity across player data, chunk/entity data and SavedData. See `NEOFORGE_API_VERIFICATION.md` and its exact NeoForge source commit reference.

### External risk signal requiring reproduction

A public Mojira report, [MC-314624](https://bugs.mojang.com/browse/MC-314624), is marked **Unconfirmed** and lists Minecraft 26.4.1 as affected. The report describes `/save-all flush` potentially returning before a previous asynchronous SavedData write has finished, due to a pending-write future not being joined when no new dirty entry is scheduled.

This is not treated as a confirmed platform defect or as proof of the exact NeoForge 26.4.1.5-beta behavior. It is, however, directly relevant to the proposed durability-barrier investigation: we must not use a successful `save-all flush` response as proof of durable completion until the issue is reproduced or ruled out against the exact target build. The prototype should include a delayed SavedData write and verify whether the server's flush completion waits for it.

## 3. Required operation model

Regardless of storage backend, the following semantics are recommended:

1. The server assigns a stable operation ID and a per-item monotonically increasing operation sequence.
2. Only one operation for a given Instance UUID may be in flight at a time.
3. Each operation has a typed, versioned payload and an explicit expected predecessor sequence.
4. The operation processor is pure up to commit: it computes a complete candidate state without mutating the live ItemStack.
5. Applying an operation is a state replacement from a validated candidate, not an unguarded repeated delta.
6. The ItemStack carries the last committed per-item sequence (and optionally the last operation ID for diagnostics). It does not carry the entire operation history.
7. A duplicate operation with sequence less than or equal to the ItemStack's committed sequence is a no-op. A sequence gap is deferred and diagnosed; it is never guessed around.
8. The journal does not report a request as durably complete merely because the live in-memory ItemStack was changed.
9. External side effects (consuming another item, charging currency/resources, spawning entities, sending rewards) are not automatically covered by an item-state transaction. They require a separate participant/commit contract and must not be smuggled into a supposedly pure ItemStack operation.

The per-item sequence is distinct from the global balance revision. A balance revision describes which balance rules were applied; the sequence orders all state-changing operations for one item.

## 4. Failure-point analysis for separate ItemStack + journal persistence

Assume a journal record and an ItemStack component are stored independently.

| Failure point | What may be durable after restart | Required recovery |
|---|---|---|
| Before request is durably accepted | Neither request nor mutation | Caller may submit again; acceptance was not confirmed |
| After journal acceptance, before calculation | Pending request only | Process it |
| After calculation, before ItemStack mutation | Pending request only | Recalculate or use a durable prepared result |
| After in-memory ItemStack mutation, before ItemStack save | Journal pending; old ItemStack may be on disk | Reapply from old sequence |
| After ItemStack save, before journal acknowledgement | New ItemStack sequence; journal still pending | Detect sequence/receipt and acknowledge without reapplying |
| After journal acknowledgement, before ItemStack save | Journal says complete; old ItemStack may be on disk | **Potential lost operation** |
| After acknowledgement, before queue compaction | Completion record remains | Safe cleanup only if durable item state is proven |

The sixth row is the decisive gap. A write-ahead record alone does not close it if the journal may be durably acknowledged before the ItemStack's owning storage has durably written the new component.

A receipt in the ItemStack helps recover the fifth row. It does not, by itself, recover the sixth row if the journal has already forgotten the operation.

## 5. Candidate architectures

### Option A — SavedData journal + ItemStack receipt

**Shape**
- World/server-scoped SavedData stores accepted requests, status, per-item ordering and diagnostics.
- ItemStack component stores current facts and last committed per-item sequence.
- On recovery, a pending request is compared with the ItemStack sequence: already applied means acknowledge; predecessor sequence means apply; any other value is a conflict/gap.

**Advantages**
- Fits the existing ownership model and target-version SavedData API.
- No mandatory database dependency.
- Small initial implementation and straightforward GameTest serialization.

**Unresolved blocker**
- It is safe only if the journal cannot durably forget/acknowledge an operation before the ItemStack's new sequence is durable, or if a separate recovery source can reconstruct the lost result.
- A normal server save event must not be assumed to provide this cross-owner durability guarantee.
- Retaining completed request IDs alone is insufficient to repair an old ItemStack if the operation result/payload is no longer available.

**Assessment:** good first prototype candidate, but not approved for production until exact save ordering/barrier is demonstrated. If no reliable barrier exists, Option A must not be described as crash-safe.

### Option B — durable redo journal with retained result/checkpoint

**Shape**
- The journal stores the accepted operation and enough deterministic input/result data to reconstruct the committed state.
- It remains authoritative for recovery until a durable materialization checkpoint is proven.
- On discovery, an ItemStack behind the journal's committed sequence is reconciled forward; an ItemStack at the sequence is already materialized.
- Compaction is permitted only after the checkpoint protocol proves that the carrier state is durable.

**Advantages**
- Can recover a stale ItemStack even if its save lagged behind the journal.
- Supports inaccessible items: the journal can retain a pending reconciliation until the item becomes accessible.

**Costs and unresolved questions**
- To reconstruct arbitrary current state, the journal may need to retain a full resulting state or a replayable operation chain.
- Retaining full per-item state in the journal duplicates the ItemStack source of truth and conflicts with the current hybrid ownership baseline.
- Retaining an unbounded operation chain conflicts with the goal of avoiding a permanent per-item event history.
- A bounded compaction/checkpoint rule still needs a proven durability signal.

**Assessment:** technically viable only with an explicit decision about the journal becoming a temporary or permanent recovery authority and the storage/retention cost.

### Option C — one transactional canonical store for item state + operation journal

**Shape**
- A transactional backend (for example, SQLite) stores the canonical current RPG state for each Instance UUID together with operation sequence/receipts and pending requests.
- One database transaction updates item state and operation status atomically.
- ItemStack Data Component becomes a portable projection/cache. On every ModuleRPG access, its UUID and revision are reconciled against the canonical store before RPG use.
- Database and world save are backed up/restored together.

**Advantages**
- State update, sequence advancement and request acknowledgement can share one database transaction.
- Database uniqueness constraints can help enforce operation IDs and per-item ordering.
- A stale or third-party-held ItemStack can be reconciled when it becomes accessible again.

**Costs**
- Changes the current source-of-truth decision: the database, not the ItemStack, owns canonical current RPG facts.
- Adds dependency packaging, migration, corruption recovery, locking, backup/restore and server lifecycle concerns.
- A database transaction does not make arbitrary external side effects (inventory consumption, entity spawn, other-mod storage) atomic.
- Requires a clear policy when the database is missing, corrupt or restored to a different backup point than the world.

**Assessment:** strongest conventional atomicity boundary for the core item-state mutation, but architecturally more invasive. Do not adopt without explicitly revisiting M1 persistence ownership.

## 6. Recommended investigation order

Do not select a backend by preference alone. Use this sequence:

1. **Save-lifecycle source audit:** inspect the exact Minecraft 26.4.1 / NeoForge 26.4.1.5-beta save path for player data, chunk/entity data, server SavedData and world shutdown. Identify exact write ordering, completion callbacks and what those callbacks actually guarantee.
2. **Minimal Option A prototype:** use a synthetic ItemStack component containing an operation sequence plus one SavedData journal record. Add deterministic crash injection at every boundary in section 4. Test both normal restart and forced process termination where practical.
3. **Prove or reject a durable barrier:** demonstrate that the journal cannot become durably complete before the ItemStack receipt is durable. A clean shutdown test alone is not sufficient; it does not model abrupt termination during writes.
4. If no such barrier exists, compare Option B and Option C with explicit storage, portability, backup and scale costs. Do not silently weaken the crash guarantee.
5. Only after choosing the persistence boundary, freeze request states, receipt retention, compaction and retry semantics.

**Current recommendation:** investigate Option A first because it preserves the agreed architecture and is the smallest falsifiable prototype. Treat it as provisional, not safe by assumption. If the target save lifecycle cannot provide the required ordering/barrier, stop and present the Option B vs Option C trade-off for an explicit architecture decision.

## 7. Crash-injection acceptance matrix

The prototype must expose deterministic test hooks at these points:

- C0: before durable request acceptance;
- C1: after request acceptance, before operation preparation;
- C2: after preparation, before ItemStack mutation;
- C3: after in-memory component mutation, before its owner serializes the stack;
- C4: after ItemStack owner serialization, before journal acknowledgement;
- C5: after journal acknowledgement is requested, during the actual save sequence;
- C6: after acknowledgement is durable, before receipt/queue compaction;
- C7: during recovery, before recovered request status is persisted.

For every restart, assert:
- the item state equals exactly one application of the accepted operation;
- the per-item sequence is neither skipped nor advanced twice;
- the same operation ID is never applied as a second logical mutation;
- pending work is not silently lost;
- no success acknowledgement is reported before the durability contract is met;
- unrelated items and operations are unchanged;
- repeated recovery is itself idempotent.

Also test:
- two ordered operations for one item;
- duplicate delivery of the same operation ID;
- an item not accessible during startup and discovered later;
- an item whose component is older than the journal;
- an item whose sequence is newer than a stale journal record;
- disk-full/write failure and malformed journal data;
- backup restore of the world and all selected persistence files to one consistent point.

A test that only stops the server cleanly is not crash-injection evidence.

## 8. External side effects and request acceptance

The first prototype should mutate only the RPG state of one synthetic item. Do not consume a Mutagen, currency or other inventory resource in that prototype.

Before real Mutagens/upgrades are integrated, define how the operation request and all consumed inputs are accepted together. Otherwise a crash can consume the input without durably accepting the request, or accept the request without consuming the input. That is a separate multi-participant transaction problem and cannot be solved merely by making the ItemStack mutation idempotent.

## 9. Open decisions

- **CC-01:** Is the ItemStack the canonical current-state owner, or may a transactional world database become authoritative?
- **CC-02:** Does exact target-version save lifecycle expose a usable durability barrier for Option A?
- **CC-03:** If no barrier exists, is retaining canonical recovery state in a journal acceptable, or should SQLite be evaluated as the canonical store?
- **CC-04:** What is the allowed retention/compaction policy for completed operation receipts and recovery snapshots?
- **CC-05:** Which future operations have external participants (consumed items/resources, spawned entities, third-party storage) and what atomicity scope do they require?

## 10. Exit criteria

Crash consistency is not closed until:
- exact target-version save lifecycle is source-audited;
- the selected architecture has a stated source of truth;
- all crash points have a deterministic recovery rule;
- duplicate delivery and recovery are idempotent;
- success acknowledgement has a defined durability meaning;
- receipt retention/compaction cannot reintroduce lost or duplicate operations;
- abrupt-restart tests demonstrate the contract;
- backup/restore boundaries are explicit.

Until then, the Item Update Pipeline remains design-only.


## 11. User decision: SQLite is an allowed fallback, not the default

On 2026-12-30 the user confirmed that the persistence architecture should be selected according to what is most reliable and accessible for ordinary single-player users first, and dedicated servers second. SQLite may become the authoritative current-state store if Option A cannot demonstrate the required crash-recovery guarantees.

This authorizes evaluation and, if the evidence warrants it, selection of SQLite; it does not select SQLite in advance. The investigation order remains:

1. Audit the exact target-version save lifecycle.
2. Build and crash-test the smallest Option A prototype.
3. Accept A only if its durability barrier and recovery behavior are demonstrated.
4. If A fails, compare Option B (retained redo/recovery state) and Option C (SQLite canonical store).
5. Select the simplest design that satisfies the same reliability contract and remains easy to install, use, back up and restore in single-player.

The user has also delegated ongoing technical project and repository management to the agent. Product-facing decisions remain collaborative, and tests requiring the user's live Minecraft environment or manual participation remain joint. See [PROJECT_GOVERNANCE.md](PROJECT_GOVERNANCE.md).

No persistence backend has been selected, no runtime implementation is authorized by this note alone, and no crash-injection test result is claimed.


## 12. Target-version save lifecycle audit — 2026-12-30

The first source-audit tranche is recorded in [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).

Confirmed from the pinned NeoForge source commit:

- NeoForge routes SavedData NBT writes through `IOUtilities.atomicWrite`, which writes a temporary file, calls `FileChannel.force(true)`, and then attempts an atomic move (with a replace-existing fallback).
- Chunk serialization/write contains asynchronous stages.
- `LevelEvent.Save` is posted after `entityManager.autoSave()` in the ServerLevel save path; it is not a global durable checkpoint.
- Player data is saved through a separate `PlayerDataStorage` owner.

This improves the understanding of each individual owner but does not prove a cross-owner barrier. The exact vanilla method-body call graph and runtime reproduction of MC-314624 remain open. Option A is therefore still unproven and must not be accepted as crash-safe. The next step is the minimal delayed-write/flush experiment described in the audit document.
