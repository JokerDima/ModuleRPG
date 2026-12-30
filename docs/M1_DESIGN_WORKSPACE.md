# M1 Identity & Persistence — design workspace

This folder of design work is tracked by two companion contracts:

- [M1 Identity Contract](M1_IDENTITY_CONTRACT.md) — unique identity, server registry, lifecycle, duplicate detection and item operations.
- [M1 Item Instance Persistence Contract](M1_PERSISTENCE_CONTRACT.md) — data ownership, save/load, mutation, synchronization, schema evolution and backup boundary.

Both documents are **working design documents**, not frozen specifications and not evidence of implementation.

## Working method

1. Keep user-confirmed rules separate from recommended baselines and open questions.
2. Resolve the open questions collaboratively before implementation.
3. Verify all Minecraft/NeoForge lifecycle APIs against the exact target version.
4. Update the contracts and decision log after each accepted decision.
5. Keep the registry access strategy independent from the storage backend: support full ACTIVE loading initially and preserve a partial/lazy mode for larger servers; choose the backend only after exact-version evaluation.
5. Only then define the first implementation slice and acceptance tests.

## Current blocker

The M0 Item Instance State prototype has no Instance ID and still has legacy tests/paths allowing state-bearing stacks with count greater than one. It does not implement the D-092 individualized-instance invariant. The M1 implementation must explicitly replace or revise those legacy assumptions.


## Newly captured design topics

- The registry is an identity/lifecycle authority, not a full item event-history database.
- One current RPG state belongs to the ItemStack component; it contains persistent generated facts and mutable progression. No second immutable generation snapshot or per-item change history is required. An original generation-rules identifier/version may be kept for diagnostics only.
- Mastery is optional and, when present, is generated for the item instance at creation and persisted with its total stage count and progress. It is not created/unlocked by a recipe or identification scroll. The deep identification scroll only reveals whether it exists and its current threshold/progress; meaningful-use progression rules and any completion reward remain separate design questions.
- Ordinary rarity and Unique are separate dimensions. Unique adds benefits on top of ordinary rarity; transition constraints and proposed colors are recorded in the identity contract.
- Native Minecraft custom item naming is the initial naming direction; naming does not define identity.
- Rune sockets are universal capacity/placement slots; generated capacity and installed rune placement are persistent instance facts. Rune combinations, rune synergies, elemental interaction matrices and detailed set mechanics are deferred beyond the current M1 task.
- Every balance change applies to all existing RPG items and all future generations; there is no new-items-only mode. World backups and restore are administrator responsibilities; Core does not keep per-item formula history or rollback snapshots.


## Item Update Pipeline — next persistence contract

The request/response update mechanism is tracked separately in [ITEM_UPDATE_PIPELINE_DESIGN.md](ITEM_UPDATE_PIPELINE_DESIGN.md). It builds on the M1 identity and persistence contracts:
- one global active balance revision and one applied revision per Item Instance;
- persistent world-scoped operation queue/journal as the recommended baseline;
- discovery/access adapters are separate from request processing;
- per-item ordered operations and duplicate-delivery protection;
- bounded retry policy and diagnostic blocking after retry exhaustion;
- crash consistency between ItemStack state and world journal is a critical unresolved gate.

The design is not runtime implementation. Do not begin the queue implementation until exact-version lifecycle and crash-recovery behavior are demonstrated by tests.


## Item Update Pipeline — crash consistency gate (2026-12-30)

The next technical gate is documented in [ITEM_UPDATE_CRASH_CONSISTENCY.md](ITEM_UPDATE_CRASH_CONSISTENCY.md). The central issue is independent persistence of ItemStack Data Components and the world/server operation journal. A journal acknowledgement may otherwise become durable before the ItemStack update, losing an accepted mutation.

Three options are compared: (A) SavedData journal + ItemStack receipt, (B) redo journal retaining enough state to repair stale stacks, and (C) transactional canonical store (e.g. SQLite) with ItemStack projection. The provisional investigation order starts with A but does not approve it without an exact save-lifecycle audit and crash-injection proof. If the durability barrier cannot be demonstrated, an explicit B-vs-C architecture decision is required.

No runtime implementation or crash-recovery tests have started. Do not begin the request queue until source-of-truth ownership, acknowledgement durability and receipt compaction are resolved.
