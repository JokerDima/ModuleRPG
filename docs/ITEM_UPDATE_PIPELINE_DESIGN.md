# Item Update Pipeline — design and test plan

**Status:** проектный контракт; не runtime implementation. Подтверждённые правила отделены от технического baseline и открытых вопросов.  
**Created:** 2026-12-30  
**Base:** `main` at `fc053c9b6206dd8936845d449da4adb1f3b0704a`.  
**Platform target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## 1. Purpose

Define one reusable, server-authoritative mechanism for requesting, applying, acknowledging, retrying and diagnosing changes to an RPG Item Instance.

The first consumer is global balance rebalance. Future consumers may include mutagens, upgrades, restoration and other state-changing mechanics. These consumers must not each invent a separate persistence, retry and duplicate-delivery mechanism.

This document does not claim that the pipeline, UUID identity, global balance revision or world queue already exists in runtime code.

## 2. Confirmed product rules

1. Every individualized RPG Item Instance has its own UUID and is represented by an ItemStack with count one (D-092). Moving, saving, loading and transferring the same logical item preserve its UUID. An intentional new clone is a new instance with a new UUID.
2. Every balance change is global: all existing RPG Item Instances and all future generations use the active balance. There is no new-items-only scope or administrator-selectable scope (D-115).
3. Each item stores only one current applied balance revision. It does not store a list of balance revisions it has passed.
4. The balance system has one global current revision/identifier. The per-item applied revision is compared with it.
5. A balance change must be applied to an existing item before ModuleRPG uses that item's RPG characteristics.
6. A universal request/response mechanism is preferred so balance changes and future state mutations (including Mutagens) can use the same pipeline.
7. The intended coverage includes every ModuleRPG item regardless of storage location, including third-party mod storage. Immediate processing cannot be promised while a third-party mod keeps an item in storage that exposes no usable access/integration. When the item becomes accessible to ModuleRPG, it must be checked before ModuleRPG uses its RPG characteristics.
8. On a transient update failure, old characteristics may continue to be used temporarily. After the configured retry budget is exhausted, the item remains present and recoverable, but ModuleRPG RPG interactions with it are blocked until recovery/diagnosis.
9. Duplicate active claimants for one UUID are a conflict. Do not silently choose a winner, reroll, mint a replacement ID or destroy either copy. Block RPG operations for the conflicting claimants and expose diagnostics.
10. In single-player/local worlds, initial discovery and update processing should begin as the world is brought up; newly discovered items are also checked. An initial load may be more expensive, with subsequent operation becoming incremental.
11. On a server, an administrator can initiate a balance update through a controlled command; restarting/reloading the world is also an accepted operational path. Exact command syntax and live-reload safety remain open.
12. The administrator (or the single-player world owner) is responsible for a world backup before a balance change and for restoring it if the change must be rolled back. Core does not keep per-item balance snapshots or formula history (D-114/D-115).

## 3. Conceptual components

### 3.1 Global balance descriptor

One authoritative global balance revision identifies the currently active balance rules. It is not split into per-stat or per-formula revisions.

The exact representation (integer counter, stable content hash, or another immutable revision identifier), publication rules and persistence format are open. Schema versions are separate from balance revisions.

A new revision is published only when the new balance rules are validated and activated. The revision must not be advanced merely because an update request was queued.

### 3.2 Item Instance state

The ItemStack-owned current state is expected to include:
- stable Instance UUID;
- current persisted RPG facts and mutable progression;
- one current applied balance revision;
- the schema version required to decode/migrate that state.

No complete immutable generation snapshot, per-item formula history or list of previous applied balance revisions is stored.

The applied revision is advanced only after the corresponding balance transformation has been successfully committed according to the eventual persistence protocol.

### 3.3 Discovery and access adapters

Discovery is separate from request processing.

Discovery/access adapters report an ItemStack and its current UUID to the pipeline when the stack is encountered through supported Minecraft lifecycle points or an integration. The processor itself must not depend on whether the item came from a player inventory, container, entity, dropped-item entity, chunk or third-party storage.

A UUID is an identity key, not a locator. A global UUID registry cannot by itself find an ItemStack hidden in an inaccessible file or opaque third-party data structure.

Do not force-load every chunk solely to discover items unless later measurements and an explicit policy justify it. Full coverage of opaque third-party storage is impossible without cooperation from that storage owner; the pre-use check remains mandatory at every ModuleRPG RPG-operation boundary.

### 3.4 Request queue and operation processor

Recommended baseline: one persistent world-scoped queue/operation journal, independent of the ItemStack's portable current state.

A request record is expected to carry enough information to recover and diagnose an operation:
- stable request/operation ID;
- target Instance UUID;
- operation kind and schema/version;
- typed, validated operation parameters or a durable reference to them;
- creation/order metadata;
- processing status;
- attempt count and next eligible attempt time;
- last failure code and concise diagnostic context;
- completion/acknowledgement information sufficient to prevent duplicate application.

This is a conceptual field list, not a frozen Java record or JSON schema. Avoid untyped `Map<String,Object>` runtime payloads. Operation payloads must be typed and versioned.

Potential statuses include queued, processing/prepared, applied/awaiting-acknowledgement, completed and failed/blocked. Exact state machine is open until crash recovery is proven.

### 3.5 Response and diagnostics

A successful response means the operation was committed and the pipeline can safely recognize it as completed. A request being dequeued or calculation finishing in memory is not success.

A failed response records a stable diagnostic reason, not merely a free-form log string. Repeated identical failures should be rate-limited/coalesced in logs while retaining actionable diagnostics.

The item itself does not carry the history of every update. The world queue/journal may retain bounded operation/diagnostic metadata needed for retry, duplicate suppression and recovery. Its retention/compaction policy is open.

## 4. Operation ordering and composition

1. Mutations targeting the same Instance UUID are serialized; two operations must not concurrently overwrite one another.
2. Personal operations (e.g. a Mutagen) preserve their accepted order unless a specific operation contract explicitly proves safe reordering.
3. Re-delivery of the same operation ID must not apply the operation twice.
4. Repeated global balance requests may be coalesced to the latest active global revision, provided this does not discard an intervening personal mutation or change the final semantics.
5. A balance update must recalculate derived/effective values from the one current persisted instance state and the currently active rules. It must not silently reroll generated facts, erase progression, change identity or pin an old formula.
6. Two operations may be merged only when their contracts prove that the resulting state is equivalent to sequential execution. Do not assume that all requests are safely mergeable.
7. A request for a missing/inaccessible item remains pending or moves to a diagnosable deferred state; it must not be marked completed merely because discovery did not find the item.

## 5. Retry and item availability policy

### Confirmed direction

- Use a small bounded number of attempts (the intended range is two or three, not an unbounded retry loop).
- Space retries with a configurable delay; the suggested initial interval is approximately 3–5 minutes.
- Avoid repeated log spam.
- Once the retry budget is exhausted, keep the item recoverable but block ModuleRPG RPG interactions until a successful retry or explicit administrative recovery.
- Old characteristics may be used during the transient retry period before the retry budget is exhausted.

### Baseline requiring implementation verification

- Initial proposal: three attempts total, counting the first attempt; exact interpretation of the two-or-three attempt range remains configurable.
- Retry timing should be persisted as a due timestamp or equivalent so server restarts do not reset the retry budget or trigger an immediate retry storm.
- Ordinary Minecraft movement, pickup/drop, container transfer and save operations should remain possible while RPG interactions are blocked. This is a recommended recovery-friendly interpretation of "the item remains available"; if an operation itself invokes RPG characteristics, it is subject to the pre-use gate.
- Manual retry/repair should be possible after the underlying cause is corrected.

## 6. Startup and administrative processing

### Single-player / integrated server

- Start initial discovery/processing as the world becomes available.
- Process known/accessed items and newly encountered items.
- Expect the first pass to be more expensive; use bounded work per tick/batch to avoid a long single-thread stall.
- Do not blindly force-load the entire world. Distinguish "known and accessible" from "not yet discovered in an unloaded or opaque store."
- Keep the event-driven pre-use validation active after the initial pass.

### Dedicated server

- Provide an administrator-controlled operation to activate a new balance revision and enqueue/mark affected items for update.
- World restart/startup is another supported processing opportunity.
- Exact live activation boundary, command permissions, progress reporting and whether a datapack reload is sufficient remain open.
- Processing is incremental; items in unloaded chunks or offline player data are handled when safely accessible, unless a separately verified storage scanner can process them without loading gameplay objects.

### Diagnostics

The future administrative view should distinguish at least:
- current global balance revision;
- number of discovered/known instances;
- updated/completed;
- queued/deferred;
- retry scheduled;
- failed/blocked;
- UUID conflicts;
- inaccessible/unscanned coverage where measurable.

Counters must be explicitly scoped; "all items updated" must never be reported if opaque or unloaded storage remains unexamined.

## 7. Crash consistency and idempotency — critical open design

The ItemStack component and world/server-owned operation journal are persisted by different Minecraft storage owners. They are not one atomic transaction merely because both are mutated on the server thread.

The critical unresolved window is: the journal durably acknowledges an operation while the ItemStack's owning storage has not yet durably saved the new component. A receipt in the ItemStack can help recover the opposite window (item saved, journal still pending), but cannot recover an old ItemStack after the journal has forgotten the operation.

A dedicated design analysis is maintained in [ITEM_UPDATE_CRASH_CONSISTENCY.md](ITEM_UPDATE_CRASH_CONSISTENCY.md). It compares:
- Option A: SavedData journal + ItemStack receipt/sequence;
- Option B: redo journal retaining enough result/replay data to reconcile stale ItemStacks;
- Option C: one transactional canonical store for current item state + operation journal (for example SQLite), with the ItemStack as a portable projection.

**Current recommendation:** investigate Option A first as the smallest falsifiable prototype, but do not assume it is crash-safe. Audit exact target-version save ordering and prove a durability barrier with crash injection. If no usable barrier exists, stop and explicitly choose between Option B and Option C; do not silently weaken the guarantee or claim cross-store atomicity.

Recommended backend-independent semantics:
- stable operation ID and monotonically increasing per-item operation sequence;
- one in-flight operation per Instance UUID;
- typed/versioned payload and expected predecessor sequence;
- pure preparation followed by guarded state replacement;
- ItemStack stores its last committed sequence, not a full operation history;
- duplicate sequence is a no-op; sequence gap is deferred/diagnosed;
- no durable success acknowledgement before the selected durability contract is met.

External side effects (consuming a Mutagen/resource, spawning an entity or changing another mod's storage) are outside a one-ItemStack transaction and need a separate multi-participant acceptance/commit contract.

**Status:** no backend selected, no crash-recovery prototype exists, and no pipeline runtime tests have been written or run.

## 8. UUID conflicts

When two independently active ItemStacks claim the same Instance UUID:
- detect and report the conflict;
- do not select an original based on load order, timestamp or location;
- do not silently rewrite either UUID;
- do not destroy either item;
- block RPG operations for all known conflicting claimants until diagnosis/resolution;
- preserve ordinary recovery/movement where possible.

Exact claimant tracking, unloaded duplicate detection, conflict resolution workflow and registry persistence are part of the identity contract and remain to be implemented/tested.

## 9. Compatibility with existing M1 decisions

- D-092: count-one identity; distinct UUIDs never stack or merge.
- D-103: identity registry is not a full event-history database.
- D-104: ordinary state changes preserve the same UUID.
- D-114: one current item state; no immutable generation snapshot or per-item formula history.
- D-115: every balance change affects all existing and future RPG instances; no new-only scope.
- Existing generated facts and mutable progression must survive balance recalculation unless an explicit future operation contract says otherwise.

This pipeline does not replace the identity registry. The registry tracks identity/lifecycle and duplicate claims; the queue tracks pending operations and their processing/diagnostic state.

## 10. Test strategy and acceptance criteria

Tests must be introduced in layers. The current M0 Item Instance State is a provisional prototype without UUID and is not a valid implementation target for the final pipeline contract.

### Layer A — pure JVM contract tests

Before Minecraft integration, test:
- request creation and validation;
- typed operation payload/version validation;
- stable per-item ordering;
- duplicate request ID suppression;
- global balance request coalescing without crossing personal mutation ordering;
- bounded retry count and retry due-time calculation;
- terminal blocked state after retry exhaustion;
- stable diagnostic codes and log coalescing;
- queue serialization/reload;
- deterministic operation planning with no mutation of source state before commit.

### Layer B — Minecraft/NeoForge GameTests

After UUID-bearing count-one instances exist, test:
- UUID and applied balance revision survive ItemStack codec/save-load;
- non-RPG vanilla stacks are ignored by the pipeline;
- a stale item is updated on first discovery;
- an item is updated before an RPG operation reads its characteristics;
- update failure temporarily permits old characteristics, then blocks RPG operations after retry exhaustion;
- movement/drop/pickup/container transfer preserve UUID and do not bypass the pre-use gate;
- distinct UUIDs never merge, even when all other components match;
- duplicate UUID claimants are both blocked and neither is destroyed;
- queued requests survive world save/restart;
- repeated delivery does not apply a Mutagen or other operation twice;
- two operations for one item execute in defined order;
- initial world processing is bounded and does not force-load every chunk.

### Layer C — dedicated-server and storage integration tests

Verify:
- admin balance activation and processing command;
- offline player inventory handling;
- unloaded chunk/container behavior;
- dropped item and entity inventory behavior;
- restart during queued/retrying operations;
- third-party storage with an explicit adapter;
- third-party opaque storage without an adapter: no false claim of immediate discovery, but pre-use validation when the item re-enters ModuleRPG-accessible gameplay.

### Current test boundary

Existing M0 JUnit/GameTests cover profile/data loading, provisional ItemStack state, narrow mutation/transactions, player lifecycle and sync probes. They do not test UUID identity, global balance revisions, update requests, retries, idempotency, cross-save crash recovery or third-party storage discovery. Existing legacy stack/split/merge tests must be revised when D-092 identity is implemented; they are not evidence for the final contract.

No new runtime tests are claimed by this document.

## 11. Open technical questions

1. Exact balance revision representation and activation/publish boundary.
2. Exact persistent queue/journal backend and its lifecycle in NeoForge 26.4.1.5-beta.
3. Crash-safe commit/acknowledgement protocol across ItemStack and world-owned data; see [ITEM_UPDATE_CRASH_CONSISTENCY.md](ITEM_UPDATE_CRASH_CONSISTENCY.md) for architecture options and crash-point matrix.
4. Completed request receipt retention and safe compaction without losing duplicate suppression.
5. Exact typed payload/versioning model and operation registry.
6. Which global balance operations can be coalesced and which require ordered intermediate execution.
7. Exact retry count semantics (two or three total attempts) and delay/backoff policy.
8. Precise meaning of "available but interaction blocked" for vanilla interactions that indirectly trigger RPG behavior.
9. Exact discovery hooks for player/offline-player data, chunks, block entities, entities and dropped items.
10. Third-party adapter API and safe fallback for opaque storage.
11. Admin command, permissions, preview/activation, progress and cancellation semantics.
12. Whether single-player initial processing may scan persisted data without loading all chunks, and the measurable limits of that approach.

## 12. Exit criteria before runtime implementation

- Confirmed product rules and technical baseline are separately labeled.
- Exact NeoForge APIs and lifecycle are verified against 26.4.1.5-beta source.
- Persistent queue and item-state ownership are specified.
- Crash recovery/idempotency protocol is demonstrated by a prototype.
- Operation ordering/coalescing semantics are testable.
- Retry and availability behavior is precise.
- Discovery coverage and unsupported opaque-storage boundary are explicit.
- Unit, GameTest and dedicated-server acceptance cases are mapped to implementation slices.
- Documentation, roadmap, testing plan and verification evidence are synchronized.

Until these criteria are met, the pipeline remains design-only.
