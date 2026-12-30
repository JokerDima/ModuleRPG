# Item Update Pipeline — target-version save lifecycle audit

**Date:** 2026-12-30  
**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25  
**NeoForge source baseline:** `827c61cfc12318b2618280233699b9c28a8983be` (the exact source commit already pinned in `NEOFORGE_API_VERIFICATION.md`).  
**ModuleRPG baseline:** `main` at `5008763f71ed57faf40e881a773226c0dc6c1315`.  
**Status:** source-level audit in progress; no runtime crash test has been run; no persistence backend selected.

## 1. Executive result

The audit confirms that the candidate participants in Option A are persisted by **different owners and different write paths**:

- ItemStacks are serialized by whichever owner currently contains them (player data, chunk/container/entity data, etc.).
- A server-scoped SavedData journal is serialized by the server's `SavedDataStorage`.
- Chunk/entity saving includes asynchronous work.
- SavedData has a separate asynchronous write path; the reported 26.4.1 behavior specifically concerns an outstanding write future. The precise completion behavior still requires exact-runtime reproduction.

NeoForge improves the resilience of an individual SavedData file write with a temporary-file replacement helper. That is useful, but it does **not** create a transaction with a player or chunk file.

**Current conclusion:** source inspection has not established a supported, cross-owner durability barrier that Option A can use for its acknowledgement protocol. A normal save event or a successful-looking flush response is not sufficient evidence. Option A remains a prototype candidate, not an accepted crash-safe design.

## 2. Evidence from the exact NeoForge source baseline

### 2.1 SavedData write path

At pinned NeoForge commit `827c61cfc12318b2618280233699b9c28a8983be`:

- `patches/net/minecraft/world/level/storage/SavedDataStorage.java.patch` changes the vanilla `tryWrite` call from direct `NbtIo.writeCompressed(tag, path)` to `IOUtilities.writeNbtCompressed(tag, path)`.
- `src/main/java/net/neoforged/neoforge/common/IOUtilities.java` implements that helper through `atomicWrite`.
- `atomicWrite` creates a temporary file in the target directory, writes through a `FileChannel`, calls `channel.force(true)`, closes the channel, then attempts `Files.move(..., ATOMIC_MOVE)`; if atomic move is unsupported it falls back to `Files.move(..., REPLACE_EXISTING)`.
- The NeoForge patch does not replace the SavedData scheduling algorithm itself. The reported Minecraft 26.4.1 issue specifically names `scheduleSave()` and `pendingWriteFuture`; this audit does not infer that `saveAndJoin()` reliably joins every earlier write.

**What this proves:** an individual NeoForge SavedData file write has a temporary-file replacement strategy and requests a file-channel force before replacement.

**What it does not prove:** that a caller has joined the latest outstanding write; that the containing directory entry is power-loss durable on every filesystem; that another persistence owner has saved its data; or that two owners commit atomically.

### 2.2 Server and level save hooks

The exact NeoForge patch `patches/net/minecraft/server/level/ServerLevel.java.patch` places `LevelEvent.Save` immediately after the existing `entityManager.autoSave()` call in the level save path.

This event is therefore a notification associated with a level save path. It is not a global transaction-complete callback and does not establish that player data, chunk data and server-scoped SavedData have all completed durable writes.

The same pinned `ServerLevel.java.patch` does not replace the underlying vanilla save implementation in that hunk; the hook's placement is directly visible in the patch.

### 2.3 Chunk/entity storage

The exact NeoForge patch `patches/net/minecraft/server/level/ChunkMap.java.patch` shows the chunk save path:

1. create a `SerializableChunkData` snapshot;
2. post `ChunkDataEvent.Save`;
3. encode the snapshot asynchronously with `CompletableFuture.supplyAsync(..., Util.backgroundExecutor())`;
4. pass the encoded result into the chunk write path and attach asynchronous completion/error handling.

This is enough to establish that the chunk path contains asynchronous stages. It does not establish a shared completion barrier with server SavedData or player files.

### 2.4 Player data

The exact NeoForge patch `patches/net/minecraft/server/players/PlayerList.java.patch` shows the player-save call path remains based on `this.playerIo.save(player)`; NeoForge only adds a guard for an early-disconnected player in the shown save method. Player data is therefore another distinct persistence owner, not part of the server SavedData file.

The exact ordering and completion contract of the vanilla player write implementation still needs inspection against the resolved Minecraft 26.4.1 runtime sources. This audit does not infer it from older Minecraft versions.

### 2.5 Server-level SavedData scope

The exact target API exposes `MinecraftServer#getDataStorage()` for server-save-scoped SavedData and `ServerLevel#getDataStorage()` for dimension-scoped SavedData. A world-wide ModuleRPG journal belongs in server scope, but its scope does not make it transactionally coupled to player or chunk storage.

## 3. The `/save-all flush` report

Mojira [MC-314624](https://bugs.mojang.com/browse/MC-314624) reports a possible Minecraft 26.4.1 case where `/save-all flush` can return while a previous asynchronous SavedData write remains pending. The issue is marked **Unconfirmed**.

The report's proposed mechanism concerns `SavedDataStorage.scheduleSave()`: dirty entries may already have been collected, and a later call with no newly dirty entries may return a completed future rather than joining the earlier `pendingWriteFuture`.

This is a high-relevance risk signal, not proof that the target NeoForge build exhibits the bug. We must reproduce or rule it out on the exact runtime before treating `save-all flush` or a shutdown path as an acknowledgement barrier.

## 4. What is and is not established

| Claim | Audit status |
|---|---|
| Server journal and ItemStack owner are distinct persistence domains | Confirmed |
| NeoForge SavedData writes use temp-file replacement and `FileChannel.force(true)` before move | Confirmed from exact NeoForge source commit |
| Chunk save path includes asynchronous encode/write stages | Confirmed from exact NeoForge source patch |
| `LevelEvent.Save` is a cross-owner durable checkpoint | Not established; event placement does not provide this guarantee |
| Player, chunk/entity and server SavedData writes complete in a single ordered transaction | Not established |
| `save-all flush` always joins every earlier SavedData write in 26.4.1.5-beta | Not established; MC-314624 is unconfirmed and requires reproduction |
| A clean shutdown proves abrupt-crash recovery | False; it does not exercise interruption between independent writes |
| Option A is crash-safe | Not established |

## 5. Next falsifiable experiment

The next step is a minimal runtime harness, not production pipeline implementation.

1. Create a synthetic ItemStack component with a monotonically increasing test sequence.
2. Create one server-scoped SavedData journal record for the same synthetic operation.
3. Add test-only latches around the SavedData write and the actual owner save completion points. The harness must be able to pause an asynchronous write without blocking the server thread.
4. Reproduce the MC-314624 schedule: start a SavedData write, leave no new dirty entries, then invoke the exact flush path and observe whether it waits for the original future.
5. Separately delay the ItemStack-owning write (player owner first; chunk/container owner in a later test) and compare observed completion/acknowledgement ordering.
6. Terminate the test process at controlled boundaries and inspect the files after restart. Record the exact runtime version, filesystem/OS and crash point.

Required outcomes:
- identify a documented/observable completion signal for each owner;
- determine whether the target save/flush path joins the already pending SavedData future;
- establish whether there is any safe order for acknowledging and compacting the journal;
- otherwise reject A's current acknowledgement scheme and proceed to B-vs-C architecture comparison.

A GameTest can verify serialization and in-process state-machine behavior, but a real abrupt process-termination test is needed for the storage boundary. The first test tranche should not consume a Mutagen or involve other inventory side effects.

## 6. Limits and follow-up source work

The audit is intentionally conservative. The exact vanilla implementation bodies for `MinecraftServer.saveEverything/saveAllChunks`, `PlayerDataStorage.save`, `EntityStorage` and the full `SavedDataStorage.scheduleSave/saveAndJoin` call graph still need to be inspected from the resolved Minecraft 26.4.1 sources/runtime artifact. Public Javadocs confirm member existence, not method-body ordering. The NeoForge source patch proves only NeoForge modifications and their placement.

Until that remaining source inspection and the runtime experiment are complete, do not claim a durable cross-owner barrier and do not select A as production-safe.

## 7. Source references

- [Pinned NeoForge source commit](https://github.com/neoforged/NeoForge/tree/827c61cfc12318b2618280233699b9c28a8983be)
- [SavedDataStorage patch](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/patches/net/minecraft/world/level/storage/SavedDataStorage.java.patch)
- [ServerLevel patch](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/patches/net/minecraft/server/level/ServerLevel.java.patch)
- [ChunkMap patch](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/patches/net/minecraft/server/level/ChunkMap.java.patch)
- [PlayerList patch](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/patches/net/minecraft/server/players/PlayerList.java.patch)
- [IOUtilities.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/common/IOUtilities.java)
- [Mojira MC-314624 — Unconfirmed](https://bugs.mojang.com/browse/MC-314624)


## 8. Exact vanilla source acquisition route discovered

The official NeoForm tag `v26.4.1-1` resolves to commit `fd68c702096a2a8bfc168a23b73ed31e5a038070` (message: Update to 26.4.1). The pinned NeoForge source commit's `gradle.properties` confirms Minecraft 26.4.1, NeoForm version 1 and Java 25.

ModuleRPG's ModDevGradle `2.0.151` exposes `createMinecraftArtifacts`, whose configured source output is under `build/moddev/artifacts`; the expected NeoForge source archive suffix is `-sources.jar`. The NeoFormRuntime cache defaults to `%USERPROFILE%\.gradle\caches\neoformruntime`.

The exact extraction instructions and seven required class paths are recorded in [NEOFORM_EXACT_SOURCE_ACQUISITION.md](NEOFORM_EXACT_SOURCE_ACQUISITION.md). The generated local archive has not yet been received or inspected. Therefore no vanilla method-body conclusions are added at this stage.


## 9. Evidence provenance correction — 2026-12-30

The user pasted the complete NeoForge IOUtilities.java source; that implementation was directly reviewed. The user also pasted console output confirming that two ZIP archives of vanilla source files were extracted locally. The ZIP archives themselves were not attached, so their contents were not independently available for line-by-line review in this session.

Earlier conversational claims about vanilla method bodies must therefore remain provisional pending direct inspection. This applies in particular to SavedDataStorage.scheduleSave/saveAndJoin, MinecraftServer.saveEverything/saveAllChunks, ChunkMap, IOWorker, RegionFile, PlayerDataStorage and EntityStorage. Do not cite those claims as independently source-verified until the files are attached.

The supplied IOUtilities.atomicWrite implementation is directly confirmed to: create a temporary sibling file; write through a FileChannel-backed stream; call channel.force(true); close the channel; attempt ATOMIC_MOVE; fall back to REPLACE_EXISTING if atomic move is unsupported; and attempt temporary-file cleanup before rethrowing errors. The supplied method contains no explicit parent-directory fsync. It protects one file replacement, not a multi-owner transaction. Its temp cleanup deletes abandoned temp files rather than replaying them. Do not infer universal power-loss durability from this sequence.

Evidence table:
- IOUtilities.atomicWrite: directly reviewed from user-pasted source.
- Vanilla SavedDataStorage/MC-314624 behavior: provisional; archive not attached.
- Vanilla server save order and ChunkMap/IOWorker/RegionFile behavior: provisional; archive not attached.
- PlayerDataStorage error propagation: provisional; archive not attached.
- Cross-owner durable barrier: not demonstrated.
- Option A crash safety: not demonstrated; no backend selected.

The exact source inputs and staged experiment plan are recorded in [ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md](ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md).

## 10. Next experiment design gate

Do not add production persistence code or test hooks until the vanilla source archives are attached and the exact call graph is reviewed. Then identify a deterministic async-write seam that does not block the server thread. Use a controlled writer/latch on the worker path, not timing sleeps.

Stages:
1. Source review and test-seam selection.
2. In-process delayed-write test: pending write, no-new-dirty flush, future completion/failure propagation, queued write ordering and file contents.
3. Two-owner test: synthetic ItemStack receipt plus journal record; hold each owner independently; restart and verify operation ID, sequence and logical state.
4. Abrupt termination of a child test server using a disposable world; preserve the world and inspect recovery in a fresh process.

Acceptance requires no lost accepted operation, no duplicate logical application, no sequence gap, deterministic/idempotent recovery, observable participant failures and a precise acknowledgement durability meaning. Clean shutdown alone is not crash-injection evidence.

No harness, runtime hook, crash test or backend selection exists yet.
