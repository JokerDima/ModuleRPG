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

The directly supplied `PlayerDataStorage.java` body is now reviewed in section 18. Its `save()` method performs synchronous temp-file serialization and replacement calls, but catches `Exception` and only logs a warning; it returns no result to `PlayerList`. The method has no explicit `FileChannel.force()` call, and the internals of `NbtIo.writeCompressed` / `Util.safeReplaceFile` have not been independently reviewed here. Therefore method return is not proof of durable player-file persistence.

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

The direct source review now covers all seven classes in the current sequential handoff: `MinecraftServer`, `ChunkMap`, `ServerLevel`, `PlayerList`, `SavedDataStorage`, `PlayerDataStorage` and `EntityStorage`. The source bodies were pasted in chat; the generated source JAR archive has not been attached or independently fingerprinted.

Source review establishes control flow and exception handling, not runtime timing, crash windows or filesystem durability. In particular, the internals of `NbtIo.writeCompressed` and `Util.safeReplaceFile`, `PersistentEntitySectionManager` integration with `EntityStorage`, player stats/advancement writer contracts, and the shutdown disconnect callback still need verification. Exact-runtime delayed-write, injected-I/O-failure and abrupt-process-termination tests remain mandatory.

Until those source checks and runtime experiments are complete, do not claim a durable cross-owner barrier and do not select Option A as production-safe.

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

The exact extraction instructions and seven required class paths are recorded in [NEOFORM_EXACT_SOURCE_ACQUISITION.md](NEOFORM_EXACT_SOURCE_ACQUISITION.md). All seven requested class bodies have now been pasted and directly reviewed in the current sequence. The generated local archive itself has not been received, attached or independently fingerprinted, so these are direct reviews of the pasted bodies rather than archive verification.


## 9. Evidence provenance correction — updated 2026-12-31

The user pasted the complete NeoForge `IOUtilities.java` body and the vanilla storage/orchestration class bodies in chat. Direct method-body review has now been completed for `ServerChunkCache`, `IOWorker`, `RecreatingSimpleRegionStorage`, `RegionFile`, `RegionFileStorage`, `MinecraftServer`, `ChunkMap`, `ServerLevel`, `PlayerList`, `SavedDataStorage`, `PlayerDataStorage` and `EntityStorage`. All seven classes in the current sequential handoff have now been reviewed from user-pasted bodies.

The generated source archive was not attached and its hash was not independently checked. Findings are therefore direct review of user-pasted source bodies, not independent source-JAR verification.

The supplied `IOUtilities.atomicWrite` implementation is directly confirmed to create a temporary sibling file, write through a `FileChannel`-backed stream, call `channel.force(true)`, close the channel, attempt `ATOMIC_MOVE`, fall back to `REPLACE_EXISTING` if atomic move is unsupported, and attempt temporary-file cleanup before rethrowing errors. The supplied method contains no explicit parent-directory fsync. It protects one file replacement, not a multi-owner transaction. Its temp cleanup deletes abandoned temp files rather than replaying them. Do not infer universal power-loss durability from this sequence.

Current source evidence status:
- `IOUtilities.atomicWrite`: directly reviewed from user-pasted NeoForge source.
- `SavedDataStorage`: directly reviewed; empty-dirty future bypass, swallowed write `IOException`, pre-write dirty clearing and close behavior established at source level.
- `MinecraftServer`, `ChunkMap`, `ServerLevel`: directly reviewed in the current sequential handoff.
- `PlayerList` and `PlayerDataStorage`: directly reviewed; player NBT, stats and advancements remain independent persistence participants; player-file exceptions are swallowed by `PlayerDataStorage.save()`.
- `EntityStorage`: directly reviewed in the current handoff; async entity writes, local synchronization, per-entity serialization omission and empty-marker retry risk are documented in section 19.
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


## 11. Direct review of vanilla chunk-storage source supplied by the user — 2026-12-30

The user supplied complete source bodies for `ServerChunkCache`, `IOWorker`, `RecreatingSimpleRegionStorage`, `RegionFile` and `RegionFileStorage`. The following statements are confirmed from those pasted method bodies for the target source artifact; they do not establish power-loss behavior beyond the code's explicit synchronization calls.

### 11.1 Dimension SavedData is separate from chunk storage

`ServerChunkCache` constructs a `SavedDataStorage` rooted at the dimension's `data` directory and separately constructs `ChunkMap`. Its `save(boolean flushStorage)` calls `runDistanceManagerUpdates()` and then `chunkMap.saveAllChunks(flushStorage)`. Its `close()` calls `save(true)`, then closes the dimension `SavedDataStorage`, light engine and chunk map.

This confirms the existence of distinct chunk and dimension SavedData participants. It does not establish the complete server-wide save ordering; that requires `MinecraftServer`, `ChunkMap` and `SavedDataStorage` bodies.

### 11.2 IOWorker synchronization semantics

`IOWorker.store` schedules a foreground task that updates/creates a `PendingStore` per chunk and returns that store's result future. Actual writes are scheduled as background work by `tellStorePending()` and executed by `runStore`, which completes the per-chunk result normally or exceptionally.

`IOWorker.synchronize(flush)` first schedules a task on the same consecutive executor which collects the result futures currently in `pendingWrites`, waits for them with `CompletableFuture.allOf`, and then:
- with `flush=true`, schedules a further task that calls `storage.flush()`;
- with `flush=false`, schedules a no-op completion task.

This is a meaningful per-IOWorker barrier for writes represented in its pending map at the synchronization snapshot, and the returned future reflects failed chunk-write futures through `allOf`. It is not a barrier across other IOWorkers, player files or SavedDataStorage. It also does not by itself prove that external `.mcc` files receive an explicit force.

### 11.3 RegionFile internal chunk write path

For a normal in-region chunk, `RegionFile.write` allocates sectors, writes the chunk bytes to the region file, updates the in-memory location/timestamp header and writes the header. When `syncWrites=true`, the region `FileChannel` is opened with `DSYNC`; otherwise explicit `force(true)` occurs through `RegionFile.flush()` or `close()`.

The code orders the chunk payload write before the location header update. The actual crash guarantees still depend on channel mode, filesystem and storage behavior; source order alone is not a universal durability proof.

### 11.4 Oversized external chunk write path — newly identified risk

For an oversized chunk, `RegionFile.write` creates an external-file temporary path, writes the payload (after the five-byte chunk header) through a new `FileChannel`, closes it, and returns a commit callback that moves the temp file to the final `.mcc` path using `REPLACE_EXISTING`.

The caller then writes an external stub into the `.mca` region file, updates and writes the region header, and only after that runs the commit callback which moves the temporary external file into place.

Two concrete concerns follow directly from this order:
- A crash after the region header points to the external chunk but before the move callback completes can leave the region referencing a missing or stale `.mcc` file.
- The external temporary file channel is not explicitly forced, and `RegionFile.flush()` forces the `.mca` channel only; it does not enumerate or force external `.mcc` files.

These are source-level crash-window risks, not yet reproduced failures. The `syncWrites=true` DSYNC option applies to the region `.mca` channel shown here, not to the separately opened external temp-file channel.

### 11.5 RecreatingSimpleRegionStorage

Its `close()` calls `super.close()`, closes its separate write worker, then deletes the configured write folder if it exists. This is a specialized recreating storage path; it should not be conflated with the normal world chunk write path without tracing its actual call sites.

### 11.6 Revised evidence table

| Claim | Status |
|---|---|
| `ServerChunkCache.save(true)` delegates to `ChunkMap.saveAllChunks(true)` | Directly reviewed from supplied source |
| Dimension SavedDataStorage is distinct from ChunkMap chunk storage | Directly reviewed |
| `IOWorker.synchronize(true)` waits pending per-worker writes then calls RegionFileStorage.flush | Directly reviewed |
| Failed pending chunk writes can complete the synchronize future exceptionally | Directly reviewed from `allOf` and result completion |
| Normal region chunk bytes are written before the region header | Directly reviewed |
| Oversized external chunk final move occurs after the region header write | Directly reviewed |
| External `.mcc` temp file is explicitly forced before move | Not present in supplied method |
| RegionFile.flush forces external `.mcc` files | Not present in supplied method |
| Full MinecraftServer/ChunkMap/SavedDataStorage/player/entity global barrier | Still not established |
| Option A crash safety | Still not established; no runtime test |

## 12. Remaining source review and next experiment gate

The complete seven-class sequential handoff is now directly reviewed: `MinecraftServer.java` (section 13), `ChunkMap.java` (section 14), `ServerLevel.java` (section 15), `PlayerList.java` (section 16), `SavedDataStorage.java` (section 17), `PlayerDataStorage.java` (section 18) and `EntityStorage.java` (section 19).

The next source-review tasks are ancillary integration, not missing files from this seven-class batch: inspect `PersistentEntitySectionManager.saveAll()` / `autoSave()` / `close()` and `SimpleRegionStorage.close()`; inspect `ServerGamePacketListenerImpl.disconnectForShutdown()` / disconnect callbacks because `PlayerList.removeAllForShutdown()` may trigger ordinary player removal/save; verify `Util.safeReplaceFile` and the exact `NbtIo.writeCompressed` implementation; and trace POI internals/call sites for `RecreatingSimpleRegionStorage` as needed. The oversized `.mcc` path remains a separate crash-test case. Do not add production hooks until a deterministic source-grounded test seam is selected.

Source bodies are pasted in chat; the generated source JAR itself has not been attached or independently fingerprinted. Exact runtime timing, injected failure and crash-recovery behavior remain untested.

## 13. Direct review of `MinecraftServer.java` supplied by the user — 2026-12-31

The user supplied the complete `net.minecraft.server.MinecraftServer` class body in chat as the first file of a sequential source handoff. The body includes the NeoForge integration imports and methods for the target project runtime. The method bodies below were directly reviewed. The individual source JAR filename/hash and archive were not included with this paste, so this is direct source-body review, not independent artifact fingerprint verification.

### 13.1 Separate server and player persistence owners

The constructor creates:
- server-scoped `SavedDataStorage` rooted at `LevelResource.DATA`;
- `PlayerDataStorage` from `storageSource.createPlayerStorage()`.

The server `SavedDataStorage` holds server-level state such as world-generation settings, random sequences, game rules, boss events and scheduled events. `getDataStorage()` returns this server-scoped storage. Player files are a separate persistence owner; dimension-level `SavedDataStorage` is also separate from the server-scoped instance.

This confirms separate ownership domains, not a transaction among them.

### 13.2 `saveAllChunks(silent, flush, force)`

The supplied method has this explicit order:

1. Store dirty scoreboard state into server `SavedDataStorage`.
2. Iterate every `ServerLevel` and call `level.save(null, flush, DEBUG_DONT_SAVE_WORLD || level.noSave && !force)`.
3. Save the global `WorldData` tag through `storageSource.saveDataTag(...)`.
4. If `flush` is true, call server `savedDataStorage.saveAndJoin()`; otherwise call `savedDataStorage.scheduleSave()`.
5. Return a boolean set to true when at least one level was iterated.

Important boundaries:
- The return value reports whether a level was iterated; it is not a per-file or aggregate I/O-success result.
- The method does not itself collect a completion future for every persistence owner. The wait/error semantics of `level.save` still depend on `ServerLevel`, `ChunkMap`, chunk/entity workers and their storage implementations.
- `WorldData` is written through `storageSource.saveDataTag`, separately from the server SavedData call.
- `flush=true` does call `saveAndJoin()`, but the actual guarantee is limited by the supplied `SavedDataStorage` implementation. The previously reviewed empty-dirty/pending-future path and swallowed `IOException` behavior remain material risks and must be checked against this same source set and reproduced at runtime.

### 13.3 Autosave and explicit `saveEverything`

`saveEverything` sets `isSaving`, calls `PlayerList.saveAll()`, then `saveAllChunks(...)`, checks low disk space and clears `isSaving` in `finally`.

The autosave path calls `saveEverything(true, false, false)`. Therefore it requests the non-flushing path: level saves receive `flush=false`, and server SavedData uses `scheduleSave()`. The `"Autosave finished"` log is emitted after this call returns; it must not be interpreted as proof that all asynchronously scheduled file writes have finished.

The player save call precedes level/world save orchestration. The method exposes no transaction or shared commit record spanning player data, world metadata, chunks/entities and server SavedData.

### 13.4 Graceful shutdown order

The supplied `stopServer()` body performs the following sequence:

1. Close packet processing and stop the network connection.
2. Set `isSaving=true`; call `playerList.saveAll()`, then `playerList.removeAllForShutdown()`.
3. Set `noSave=false` for all levels.
4. While any `ChunkMap.hasWork()` returns true, deactivate closing tickets, tick each level's chunk source and wait for the next server tick.
5. Call `saveAllChunks(false, true, false)`.
6. Close every level and post `LevelEvent.Unload`.
7. Clear `isSaving`, close server-scoped `SavedDataStorage`, close resources and finally close the world storage access.

The source makes the initial player-save-before-chunk-drain ordering explicit; there is no second `playerList.saveAll()` loop after the drain/final world save. However, the supplied `PlayerList.removeAllForShutdown()` initiates `disconnectForShutdown()` for each player, and `PlayerList.remove()` itself saves the player again after the logout event and `LEAVE_GAME` award. Whether the shutdown disconnect callback actually enters that removal path, and exactly when it runs, depends on `ServerGamePacketListenerImpl`, which is outside the seven requested classes. Therefore do not state that shutdown performs only one player save; verify the disconnect callback chain.

The loop's guarantee depends on the exact meaning of `ChunkMap.hasWork()` and the subsequent save/flush implementation; those bodies are still pending in the current sequential handoff. Level close occurs after the server-level `saveAllChunks` call and may invoke additional owner-specific close/flush work. Do not treat the ordering alone as a cross-owner atomic commit.

### 13.5 Shutdown is not crash injection

`runServer()` invokes `stopServer()` from its `finally` block after the main loop exits or after the exception handler runs. A normal stop and a caught server exception therefore enter cleanup. A forced process termination that prevents Java finalizers/finally execution bypasses this shutdown sequence and is required to test the abrupt-crash windows.

### 13.6 Additional source lead: synchronous-write flag

The supplied class implements `forceSynchronousWrites()` as `return true`. The flag is passed into level/storage construction elsewhere, but the flag's concrete effect must be traced at its consumers. The method name alone is not evidence that every owner is synchronously persisted or that writes are power-loss durable.

### 13.7 Updated evidence table

| Claim | Status |
|---|---|
| Server-scoped SavedData and player data are separate persistence owners | Directly reviewed in supplied `MinecraftServer.java` |
| `saveAllChunks` orders scoreboard, per-level save, world-data tag, then server SavedData | Directly reviewed |
| `saveAllChunks` boolean means all writes succeeded | False; it reflects whether a level was iterated |
| Autosave uses non-flushing level save and `scheduleSave()` | Directly reviewed |
| Graceful stop saves players, drains `ChunkMap.hasWork()`, then invokes `saveAllChunks(..., flush=true)` | Directly reviewed |
| Graceful shutdown is equivalent to abrupt-process crash injection | False |
| `forceSynchronousWrites()` makes every persistence owner durable | Not established; consumers must be traced |
| A cross-owner atomic commit or acknowledged durable barrier exists | Not established |
| Option A is crash-safe | Not established; no runtime experiment has been run |

### 13.8 Immediate implications for the experiment

- Exercise the actual autosave-to-shutdown sequence: an autosave can schedule a SavedData write with `flush=false`; a later shutdown calls `saveAndJoin()`. Under the already reviewed empty-dirty `scheduleSave()` implementation, the later call may not join an earlier pending future if there are no newly dirty tags. Confirm this against the exact `SavedDataStorage.java` in the current sequential handoff and reproduce with a held writer.
- Do not use the boolean returned by `saveAllChunks` as a success signal in the harness.
- Treat the player save, server SavedData, world-data tag, each dimension's SavedData, chunk writes and entity writes as separate participants until their completion/error contracts are established.
- Instrument/observe `ChunkMap.hasWork()`, the chunk flush chain and the consumer of `forceSynchronousWrites()` before selecting a deterministic test seam.
- Preserve both a clean-stop control and a child-process forced-termination test; the latter must stop the child before `stopServer()` can run.

No production code, runtime hook or test source was changed or added. No build, GameTest, delayed-write test, abrupt termination test or runtime recovery test was run as part of this source review. No persistence backend has been selected.


## 14. Direct review of `ChunkMap.java` supplied by the user — 2026-12-31

The user supplied the complete `net.minecraft.server.level.ChunkMap` class body in chat as file 2 of the sequential source handoff. The class extends `SimpleRegionStorage`; its constructor passes the `syncWrites` argument into the base region storage and separately into `PoiManager`. The findings below are direct review of the pasted method bodies. The source JAR was not attached or fingerprinted.

### 14.1 Non-flushing save path

For `saveAllChunks(false)`, the method:
- clears `nextChunkSaveTime`;
- iterates the current `visibleChunkMap`;
- calls `saveChunkIfNeeded` for each holder;
- returns without an explicit `synchronize(...).join()`.

A chunk is eligible only when it was accessible since the previous save, is ready for saving, is an `ImposterProtoChunk` or `LevelChunk`, remains dirty, and has passed its next-save-time check. `saveChunkIfNeeded` then invokes `save`; the normal serialization and region write are asynchronous. This is consistent with the server autosave path (`flush=false`) being a scheduling operation rather than a completion barrier.

### 14.2 Flushing save path

For `saveAllChunks(true)`, the method:
1. snapshots visible holders whose `wasAccessibleSinceLastSave()` is true, and refreshes the accessibility marker;
2. repeatedly waits for each holder's `isReadyForSaving()` through `mainThreadExecutor.managedBlock`, obtains the latest chunk, and calls `save` for eligible full/imposter chunks until an iteration schedules no additional saves;
3. calls `poiManager.flushAll()`;
4. calls `processUnloads(() -> true)`;
5. calls the inherited `synchronize(true).join()`.

Thus the target chunk-region storage has a concrete wait point in the flush path. From the previously reviewed `IOWorker.synchronize(true)` implementation, the per-worker synchronization snapshots pending write futures on its serial executor, awaits them with `CompletableFuture.allOf`, and flushes the associated region storage. The barrier is limited to this `ChunkMap`/region-storage worker; it is not a global barrier for player data, server/dimension SavedData, entity storage or other independent owners. The `PoiManager` is separately constructed with the same `syncWrites` flag and receives `flushAll()`; its internal wait/error contract is not established by this class body alone.

The method itself does not loop on `hasWork()` until the entire chunk scheduler is quiescent. In graceful shutdown, `MinecraftServer.stopServer()` performs an outer `hasWork()` loop before invoking its final `saveAllChunks(..., flush=true)`. Do not generalize that shutdown pre-drain to every standalone invocation of a flush save.

### 14.3 Async write path and error reporting

`save(ChunkAccess)` calls `poiManager.flush(chunkPos)`, then `chunk.tryMarkSaved()`, snapshots with `SerializableChunkData.copyOf`, posts `ChunkDataEvent.Save`, and starts serialization using `CompletableFuture.supplyAsync(data::write, Util.backgroundExecutor())`. It submits `encodedData::join` to the inherited region write path.

A `.handle(...)` dependent stage reports asynchronous failures through `reportChunkSaveFailure` and decrements `activeChunkWrites`, but the returned dependent future is discarded. This handler does not itself transform the original write future. Combined with the previously reviewed `IOWorker` behavior, pending write failures remain visible to the per-worker synchronization future; `synchronize(true).join()` should therefore fail when a captured pending chunk write fails, rather than silently treating that original write future as successful. Verify this against the exact runtime and the full `SimpleRegionStorage` delegation path.

The asynchronous failure handler records/logs the error; this `ChunkMap.save` method does not restore the chunk's dirty marker after the earlier `tryMarkSaved()`. Therefore a failed write may leave the chunk considered clean until another mutation marks it dirty. This is a source-level retry/lost-update risk to test, not yet a reproduced failure.

### 14.4 Active-write counter and shutdown quiescence

`activeChunkWrites` is incremented before the snapshot/event/write setup and decremented in the asynchronous `handle` callback. The `catch` for a synchronous exception after the increment reports the failure and returns false, but does not decrement the counter. If `copyOf`, event dispatch or write submission throws synchronously after increment, this counter can leak. The eager-save loop uses the counter as a 128-write throttle, so a leaked count can suppress later eager saves. This is a conditional source-level defect hypothesis; an injected synchronous failure is needed to exercise it.

`hasWork()` checks light work, pending unloads, the updating chunk map, POI work, drops, unload queue, worldgen/light dispatchers and distance-manager tickets. It does **not** check `activeChunkWrites` and does not explicitly inspect the inherited region I/O worker's pending futures. Therefore `MinecraftServer.stopServer()`'s outer `hasWork()` loop is not itself a chunk-disk-write barrier. The following `saveAllChunks(..., flush=true)` and `synchronize(true).join()` are the separate write wait.

### 14.5 Scope and evidence table

| Claim | Status |
|---|---|
| `saveAllChunks(false)` schedules eligible dirty visible chunks and returns without an explicit join | Directly reviewed |
| `saveAllChunks(true)` waits for eligible chunks to become ready and calls `synchronize(true).join()` | Directly reviewed |
| Previously reviewed IOWorker synchronization waits its pending writes and then flushes the region storage | Directly reviewed in the earlier IOWorker source handoff |
| The ChunkMap flush synchronizes every owner in the world | False; it covers this region-storage worker, while POI and other owners are separate |
| `hasWork()` proves that region-file writes have completed | False; active writes and I/O futures are not part of this predicate |
| Async write failure restores the chunk dirty flag | Not present in this method |
| A synchronous failure after `activeChunkWrites.incrementAndGet()` decrements the counter | Not present in the catch path |
| Option A has a cross-owner durable acknowledgement barrier | Not established |

### 14.6 Experiment implications

1. Hold a chunk region write after it is registered with the IOWorker; invoke `ChunkMap.saveAllChunks(true)`; assert that it blocks/awaits until the held write resolves.
2. Fail the write with IOException; verify that the per-worker synchronize future is exceptional and that the server records the failure.
3. After the failure, inspect `chunk.isUnsaved()` and whether the next autosave/flush reschedules the chunk without a new mutation.
4. Inject a synchronous failure after `activeChunkWrites` is incremented; assert the counter returns to baseline and eager saving does not become stuck. If no non-invasive seam exists, do not add a production hook merely to force this case.
5. Independently hold/fail POI writes; inspect `PoiManager.flushAll()` rather than assuming it shares the chunk region worker.
6. In the actual shutdown test, distinguish the outer `hasWork()` drain from the final region `synchronize(true)` barrier.

No production code, runtime hook or test source was changed or added. No build, GameTest, delayed-write test, crash injection or recovery test was run for this review. No persistence backend has been selected.


## 15. Direct review of `ServerLevel.java` supplied by the user — 2026-12-31

The user supplied the complete `net.minecraft.server.level.ServerLevel` class body in chat as file 3 of the seven-file sequential source handoff. The findings below are direct review of the pasted class body, reconciled with the already reviewed `MinecraftServer`, `ChunkMap`, `ServerChunkCache` and `IOWorker` bodies. The source JAR was not attached or fingerprinted.

### 15.1 Persistence participants constructed by each dimension

The `ServerLevel` constructor reads `syncWrites = server.forceSynchronousWrites()` (the supplied `MinecraftServer` body returns `true`) and passes it into:
- a separate entity-region `SimpleRegionStorage`, wrapped by `EntityStorage` and owned by `PersistentEntitySectionManager`;
- `ServerChunkCache`, which constructs the dimension's chunk/POI storage stack.

The dimension's `SavedDataStorage` is exposed through `getDataStorage()`, which delegates to `ServerChunkCache.getDataStorage()`. For example, dimension-scoped `Raids`, `EnderDragonFight` data and the world border are loaded from this storage. This is distinct from the server-scoped `MinecraftServer.getDataStorage()`. Some data, such as map data and map ID allocation in the supplied methods, instead uses server-scoped SavedData.

A single world therefore has separate server-scoped and per-dimension SavedData participants, as well as chunk/POI and entity region-storage participants. Player data remains separate again.

### 15.2 Exact `ServerLevel.save(progress, flush, noSave)` order

When `noSave` is false, the method executes:

1. `saveLevelData(flush)` — save the dimension's `SavedDataStorage`;
2. `chunkSource.save(flush)` — from the previously reviewed `ServerChunkCache` source, this delegates into the dimension's `ChunkMap.saveAllChunks(flush)` path;
3. when `flush=true`, call `entityManager.saveAll()`; otherwise call `entityManager.autoSave()`;
4. post NeoForge `LevelEvent.Save`.

When `flush=false`, dimension SavedData is scheduled with `scheduleSave()`, chunk writes are scheduled through the non-flushing chunk path, and entity writes are initiated through `autoSave()`. This path is not a completion barrier.

When `flush=true`, the dimension SavedData path calls `saveAndJoin()`, the chunk path reaches the previously reviewed region I/O `synchronize(true).join()`, and the entity manager is asked to `saveAll()`. `EntityStorage.flush()` is now confirmed to join its own `SimpleRegionStorage` worker synchronization. The remaining uncertainty is whether and when `PersistentEntitySectionManager.saveAll()` invokes that flush, whether its auto-save path waits, and how failures reach the level-save caller; the method name alone is not evidence of this integration.

### 15.3 `LevelEvent.Save` is not a global checkpoint

The event is posted after the three calls above return. It is not emitted by an independent transaction coordinator and does not couple player files, server-scoped SavedData, per-dimension SavedData, chunk files, POI files and entity files into a single atomic operation.

For the non-flushing path, the calls may only have scheduled asynchronous writes when the event is posted. Even for `flush=true`, any guarantees remain participant-specific and depend on each storage implementation's actual wait and error propagation.

### 15.4 Meaning and limits of `forceSynchronousWrites()`

The supplied server implementation returns `true`, and `ServerLevel` passes that flag to the entity `SimpleRegionStorage` and `ServerChunkCache`. The latter passes the flag into the chunk/POI storage constructors (directly visible in the reviewed `ChunkMap` constructor for the chunk and POI region paths).

The previously reviewed `RegionFile` code uses its `syncWrites` option for the region-file channel open mode (including `DSYNC`) on the ordinary region-file path. This is a per-file channel write mode; it is not the same as awaiting worker queues, joining all participant futures, or committing separate owner files atomically. The previously identified oversized external `.mcc` file path uses a separately opened temporary-file channel and does not inherit proof of the region channel's `DSYNC` behavior.

Therefore the name `forceSynchronousWrites` must not be interpreted as all world data being synchronously and atomically durable. Its actual effect is narrower and tied to the consumers.

### 15.5 Close ordering

The supplied `ServerLevel.close()` calls `super.close()` first and then `entityManager.close()`. This establishes the call order but not the internal completion semantics of either close. The exact base `Level.close()` implementation is outside the seven requested classes; the already reviewed `ServerChunkCache.close()` path and the still-unreviewed entity manager plus `SimpleRegionStorage.close()` path must be kept distinct. Do not assume closing the base level also flushes entity writes.

### 15.6 Scope and evidence table

| Claim | Status |
|---|---|
| Entity storage is a separate region-storage participant constructed by each ServerLevel | Directly reviewed |
| Per-dimension SavedData and server-scoped SavedData are separate | Directly reviewed with MinecraftServer and ServerLevel |
| `ServerLevel.save` order is dimension SavedData → chunk/POI path → entity manager → LevelEvent.Save | Directly reviewed |
| Non-flushing level save is a full completion barrier | False; it schedules asynchronous saves |
| `flush=true` reaches dimension SavedData join and ChunkMap region-worker synchronization | Directly reviewed across the supplied source bodies |
| `PersistentEntitySectionManager.saveAll()` invokes the entity-local flush and propagates completion/errors | Still requires manager integration source review |
| `LevelEvent.Save` is a cross-owner atomic checkpoint | False |
| `forceSynchronousWrites() == true` establishes global synchronous durability | False; it configures per-storage write behavior and does not join every owner |
| `ServerLevel.close()` by itself proves entity writes are flushed | Not established; exact close implementation remains to be reviewed |
| A cross-owner transaction or acknowledged durable barrier exists | Not established |

### 15.7 Experiment implications

1. Hold dimension SavedData, chunk region, POI and entity storage writes independently; establish which call/returned future waits for each.
2. Test `LevelEvent.Save` callback timing under both `flush=false` and `flush=true`; do not use the event as an acknowledgement until the owner futures are explicitly observed.
3. Reproduce the empty-dirty SavedData future bypass for both server-scoped and dimension-scoped `SavedDataStorage` instances.
4. Verify entity manager `saveAll/autoSave/close` against `EntityStorage` and its region worker, including whether failures reach the caller.
5. On region storage, compare ordinary in-region writes with oversized `.mcc` external writes; `syncWrites=true` on the region channel does not settle the external-file crash window.
6. Treat each dimension independently: a multi-dimension flush runs one `ServerLevel.save` at a time and does not provide a world-wide multi-file transaction.

No production code, runtime hook or test source was changed or added. No build, GameTest, delayed-write test, crash injection or recovery test was run for this review. No persistence backend has been selected.

## 16. Direct review of `PlayerList.java` supplied by the user — 2026-12-31

The user supplied the complete `net.minecraft.server.players.PlayerList` class body in chat as file 4 of the seven-file sequential source handoff. The findings below are direct review of the pasted class body. The source JAR itself was not attached or fingerprinted.

### 16.1 Player save fan-out

`PlayerList.saveAll()` iterates the current online `players` list and invokes `save(player)` for each entry. `save(player)` returns immediately when `player.connection == null`; otherwise it invokes three independent persistence calls in order:

1. `playerIo.save(player)` — player NBT through `PlayerDataStorage`;
2. `stats.save()` if a stats counter is loaded for that UUID;
3. `advancements.save()` if a PlayerAdvancements object is loaded for that UUID.

The method returns `void`, creates no aggregate future and has no shared commit or result object for those three owners. The underlying player NBT call is a synchronous method invocation, but `PlayerDataStorage.save()` catches and logs `Exception` rather than returning a success result (see section 18). The stats and advancement implementations are separate writers whose error/flush contracts are not established by this class.

### 16.2 Ordinary player removal and save order

`PlayerList.remove(player)` performs the following relevant sequence:

1. fires `EventHooks.firePlayerLoggedOut(player)`;
2. resolves the level and awards `Stats.LEAVE_GAME`;
3. calls `save(player)`;
4. then processes mount/passenger cleanup, removes the player's ender pearls, removes the player entity from the level, clears advancement triggers and removes the player from active maps/lists (when this instance is the current map entry).

This means logout event handlers and the leave-game stat award occur before the player save. Mount and ender-pearl cleanup occur after the player save and are separate entity/world operations. This class does not provide a transaction joining those operations with the player's NBT, stats, advancements and entity storage.

### 16.3 Shutdown disconnect path — unresolved callback

`PlayerList.removeAllForShutdown()` copies the current player list and calls `player.connection.disconnectForShutdown()` on each player. It does not directly invoke `saveAll()` or `save(player)` in this method.

However, ordinary `PlayerList.remove()` does save the player after the logout hook and leave-game stat award. `MinecraftServer.stopServer()` first calls `playerList.saveAll()` and then `removeAllForShutdown()`. It is therefore not safe to conclude from these two classes alone that each player is saved only once during shutdown: the disconnect callback may enter `PlayerList.remove()` and cause another, later save. The exact call chain, callback timing and whether it is synchronous must be traced in `ServerGamePacketListenerImpl.disconnectForShutdown()` and its disconnect handler (not among the seven requested source files).

### 16.4 Additional player persistence details

- `loadPlayerData()` normally loads by the requested `NameAndId`, but for the singleplayer owner it can load the UUID recorded in the world's `WorldData` single-player UUID field. This is a load-time identity mapping; it does not change the save fan-out described above.
- `respawn()` creates a replacement `ServerPlayer`, carries the connection over and calls `restoreFrom` on the new instance. This class does not call `PlayerList.save()` as part of the respawn method; its state-copy and later persistence behavior belongs to the player implementation and normal save path.
- A player with a null connection is skipped by `save(player)` even if present in the list. This is an explicit guard against saving during an early, incomplete join.

### 16.5 Scope and evidence table

| Claim | Status |
|---|---|
| `saveAll()` iterates active online players and fans out to player NBT, stats and advancements | Directly reviewed |
| `save(player)` skips when connection is null | Directly reviewed |
| Player save fan-out is an aggregate transaction with one acknowledgement | False; three separate calls, no result object |
| Logout hook and `LEAVE_GAME` stat occur before `save(player)` in `remove()` | Directly reviewed |
| Mount/ender-pearl cleanup and player removal happen after the save call in `remove()` | Directly reviewed |
| `removeAllForShutdown()` directly performs a player save | False; it calls `disconnectForShutdown()` |
| Shutdown may cause a second save through the normal disconnect/removal callback | Plausible from the two reviewed classes; not confirmed without `ServerGamePacketListenerImpl` |
| Stats/advancement writes have the same durability/error contract as PlayerDataStorage | Not established |

### 16.6 Experiment implications

1. Trace `disconnectForShutdown()` through the disconnect handler; record whether `PlayerList.remove()` runs, whether it runs on the server thread and whether this produces a second player/stats/advancements save after shutdown's initial `saveAll()`.
2. Observe each of the three player persistence participants independently; inject/hold failures and check whether any failure reaches the server's save acknowledgement or only logs.
3. Verify that logout event mutations and the `LEAVE_GAME` stat are reflected in the final player/stats/advancement snapshots.
4. Test the null-connection guard explicitly for incomplete login and ensure it cannot silently exclude a player once an operation has been acknowledged.
5. Treat player NBT, stats and advancements as independent owners in the two-owner ItemStack receipt/journal experiment; no cross-file atomicity is established by `PlayerList.saveAll()`.

No production code, runtime hook or test source was changed or added. No build, GameTest, delayed-write test, crash injection or recovery test was run for this review. No persistence backend has been selected.

## 17. Direct review of `SavedDataStorage.java` supplied by the user — 2026-12-31

The user supplied the complete `net.minecraft.world.level.storage.SavedDataStorage` class body in chat as file 5 of the seven-file sequential source handoff. This is a direct review of that pasted class body; the generated source JAR itself was not attached or fingerprinted.

### 17.1 `pendingWriteFuture` serializes writes and cleanup tasks

`pendingWriteFuture` starts as a completed future. Non-empty write batches are chained after it. In addition, `readTagFromDisk()` always appends `IOUtilities.tryCleanupTempFiles(dataFolder, dataFile.getFileName().toString())` to the same future in a `finally` block, using `thenRunAsync(..., Util.ioPool())`. The cleanup is therefore ordered after whatever was already in the chain, and future writes are ordered after cleanup if they are scheduled with dirty tags.

This shared chain is not a barrier unless the caller actually returns/joins it. A cleanup task appended with `thenRunAsync` will not execute if the previous future completed exceptionally; subsequent save batches appended with `thenCompose` will likewise not start after an exceptional predecessor because this class does not recover the chain.

### 17.2 Empty-dirty path bypasses both pending writes and cleanup

`scheduleSave()` calls `collectDirtyTagsToSave()` before checking whether the returned map is empty. If it is empty, it returns a new `CompletableFuture.completedFuture(null)` without reading or returning `pendingWriteFuture`. It does not update the field either.

`saveAndJoin()` is `scheduleSave().join()`. `close()` calls `saveAndJoin()` and sets `closed = true` only after that call returns. Therefore, when there are no newly dirty entries, both `saveAndJoin()` and `close()` may return without waiting for a previously queued write or cleanup task. In that case `close()` marks the storage closed even though the existing chain may still be running. If the pending chain is exceptional, this empty-dirty path may hide that failure as well. If there are dirty tags, the new batch is appended to the prior chain and `join()` waits for the accumulated chain (or propagates its exceptional completion).

This confirms the empty-dirty/pending-future mechanism directly in the exact class body supplied in the current handoff. It remains a source-level control-flow finding; actual timing, disk behavior and crash consequences have not been reproduced.

### 17.3 `IOException` is swallowed; dirty state is cleared before completion

`tryWrite()` resolves the target path, then performs safe directory creation and `IOUtilities.writeNbtCompressed(tag, path)` inside a `try` that catches `IOException` and only logs it. The asynchronous `runAsync` task can consequently complete normally even though the file write failed with an `IOException`. This means a normally completed `pendingWriteFuture` / `saveAndJoin()` is not a reliable success acknowledgement for every SavedData file.

`collectDirtyTagsToSave()` encodes each dirty value into a `CompoundTag` and immediately calls `data.setDirty(false)` before any asynchronous file write starts. If the later write fails with a caught `IOException`, this implementation does not restore the dirty flag; absent a new mutation, a later save may not retry that snapshot.

### 17.4 Synchronous serialization exception edge case

`collectDirtyTagsToSave()` performs encoding and dirty-flag clearing within one cache iteration, before the returned map is submitted. If encoding a later dirty SavedData throws, earlier entries may already have had their dirty flags cleared, while the method exits before `scheduleSave()` receives the partially accumulated map or schedules its writes. This is a source-visible edge case; include it in a focused test only if a controlled failing codec can be supplied safely.

### 17.5 Consequences for server and dimension save paths

Previously reviewed `MinecraftServer.saveAllChunks(..., flush=true)` and `ServerLevel.saveLevelData(true)` both call `SavedDataStorage.saveAndJoin()`. Thus the empty-dirty bypass and swallowed-`IOException` semantics apply to the server-scoped and per-dimension SavedDataStorage instances using this implementation. The `close()` method has the same empty-dirty weakness because it delegates to `saveAndJoin()`.

NeoForge's `IOUtilities.writeNbtCompressed` still provides an individual-file temporary-write / force / replacement procedure from its separately reviewed source. That lower-level file helper does not repair the missing future join or convert the caught `IOException` into a failed future, and it does not provide a multi-owner transaction.

### 17.6 Scope and evidence table

| Claim | Status |
|---|---|
| Empty dirty-tag map returns a completed future rather than `pendingWriteFuture` | Directly reviewed |
| `saveAndJoin()` simply joins the future returned by `scheduleSave()` | Directly reviewed |
| `close()` uses `saveAndJoin()` and then sets `closed = true` | Directly reviewed |
| Pending future also serializes read-triggered temporary-file cleanup | Directly reviewed |
| Empty-dirty `saveAndJoin()` / `close()` may return before prior write or cleanup work completes | Source-level consequence; runtime timing untested |
| `tryWrite()` catches and logs `IOException` | Directly reviewed |
| A caught file-write `IOException` can leave async task/future completed normally | Directly reviewed consequence |
| Dirty flag is cleared before async write; caught write failure does not restore it | Directly reviewed |
| A codec exception during collection may leave earlier entries clean although their snapshot batch was never scheduled | Directly reviewed control flow; reproduction not attempted |
| `saveAndJoin()` proves all SavedData files durable or all errors surfaced | Not established; source shows counterexamples |

### 17.7 Experiment implications

1. Hold a non-empty asynchronous SavedData write, clear/retain all dirty flags, then call `saveAndJoin()` and `close()` with no newly dirty entries. Assert that the call returns while the held prior future is incomplete; verify close marks the storage closed.
2. Repeat with a held `readTagFromDisk()` cleanup task to demonstrate that the same empty-dirty path bypasses the cleanup chain.
3. Inject an `IOException` from the compressed writer. Verify that `tryWrite()` logs it, the returned future completes normally, the dirty flag remains false, and a subsequent empty save does not retry the file.
4. Inject a failure in a later SavedData codec during `collectDirtyTagsToSave()` and inspect whether an earlier object's dirty flag was already cleared although no write batch was submitted.
5. Cause a pending future to complete exceptionally and observe that empty-dirty save may hide the exception, whereas cleanup/save tasks appended with `thenRunAsync` / `thenCompose` do not execute after the failed predecessor.
6. Run the tests independently against server-scoped and per-dimension SavedDataStorage instances; their independent owners do not share one global future.

No production code, runtime hook or test source was changed or added. No build, GameTest, delayed-write test, crash injection or recovery test was run for this review. No persistence backend has been selected.

## 18. Direct review of `PlayerDataStorage.java` supplied by the user — 2026-12-31

The user supplied the complete `net.minecraft.world.level.storage.PlayerDataStorage` class body in chat as file 6 of the seven-file sequential source handoff. This is a direct review of the pasted body; the generated source JAR itself was not attached or fingerprinted.

### 18.1 Save path and file layout

`save(Player)` runs synchronously in the caller's thread and performs these operations in order:

1. Creates a scoped `ProblemReporter` and a `TagValueOutput` using the player's registry access.
2. Calls `player.saveWithoutId(output)`.
3. Creates a unique temporary file in the player data directory, with a UUID-based prefix and `.dat` suffix.
4. Builds the `CompoundTag` and writes it with `NbtIo.writeCompressed(dataToStore, tmpFile)`.
5. Calls `Util.safeReplaceFile(realFile, tmpFile, oldFile)`, where the destination is `<uuid>.dat` and the backup is `<uuid>.dat_old`.
6. Calls `EventHooks.firePlayerSavingEvent(...)` after the replacement call returns.

This is a synchronous call chain from `PlayerList.save()`; this method does not create or return a `CompletableFuture`. However, synchronous method return is not the same as a durability acknowledgement.

### 18.2 Failure handling and acknowledgement

The entire save sequence, including output creation, player serialization, temp-file creation, compressed writing, replacement and the post-replacement NeoForge event, is inside `catch (Exception ignored)`. On any caught exception the method emits only `LOGGER.warn("Failed to save player data for {}", player.getPlainTextName())`; the exception object is not included in the log call and is not rethrown. The method returns `void` in either case.

`PlayerList.save()` therefore cannot distinguish a successful replacement from a failed player-data save. Because `PlayerDataStorage.save()` catches the exception internally, `PlayerList.save()` continues to the stats and advancements saves as though the player NBT call returned normally. The `PlayerList.saveAll()` loop has no aggregate result or per-player acknowledgement.

The saving event occurs after `safeReplaceFile()`. It is not a durability signal. Since it is inside the same `try`, an exception thrown by an event listener would also be caught and logged as a player-save failure even though the file replacement call may already have completed.

### 18.3 Durability and temporary-file handling limits

The shown `save()` method contains no explicit `FileChannel.force()`, `FileDescriptor.sync()` or equivalent durability call, and it does not wait on a worker future. It delegates the final replacement to `Util.safeReplaceFile()` and serialization to `NbtIo.writeCompressed()`. Their internal implementations and filesystem guarantees were not supplied in this source body, so this audit does not claim that they never force data; rather, this method alone does not establish that guarantee.

The temp file is created before `output.buildResult()` and before compressed writing. `save()` has no `finally` block that deletes the temp path on failure. If an exception occurs after creation but before the temp file is moved/replaced, an orphan temp file is possible unless `Util.safeReplaceFile()` or another cleanup mechanism removes it. That helper's exact failure cleanup behavior remains to be inspected.

The constructor calls `playerDir.mkdirs()` but ignores its boolean result. If the directory is absent or not creatable, later temp creation/write fails inside `save()` and is reduced to the generic warning.

### 18.4 Load fallback and corrupted-file backup

`load(nameAndId)` first tries `<uuid>.dat`. If that load returns empty (missing file or a read/decompression exception), it calls `backup()` to copy an existing primary file to `<uuid>_corrupted_<timestamp>.dat`. It then attempts `<uuid>.dat_old` and applies `DataFixTypes.PLAYER.updateToCurrentVersion(...)` to whichever tag is selected.

The fallback improves recoverability when the primary file cannot be read, but this class does not validate logical freshness or completeness of the backup. The corrupted primary is copied, not repaired in place. If both primary and `.dat_old` are unreadable/missing, `load()` returns empty. The backup-copy method catches and logs its own failures.

### 18.5 Scope and evidence table

| Claim | Status |
|---|---|
| Player save serializes to a temp file before replacing `<uuid>.dat` | Directly reviewed |
| Previous player file is passed as `<uuid>.dat_old` to `Util.safeReplaceFile` | Directly reviewed |
| Save call is synchronous and returns no future/result | Directly reviewed |
| Any caught `Exception` in the save sequence is logged and swallowed | Directly reviewed |
| `PlayerList.saveAll()` can observe player-file save failure | No; `PlayerDataStorage.save()` returns `void` and swallows the exception |
| Player save method explicitly calls a file force/sync API | Not present in supplied method body |
| `Util.safeReplaceFile` and `NbtIo.writeCompressed` provide a specific durable-write guarantee | Not established by this class body |
| Temporary file is always deleted on failure | Not established; no `finally` cleanup in this method |
| Saving event runs after the replace call | Directly reviewed |
| Load attempts `.dat_old` after primary load fails and copies corrupt primary aside | Directly reviewed |

### 18.6 Experiment implications

1. Inject failure at each stage: `saveWithoutId`, `buildResult`, temp creation, compressed write, safe replacement and the saving event. Record on-disk primary/old/temp files and the exact warning; verify `PlayerList.save()` continues to stats/advancements and gives no failure acknowledgement.
2. Hold or fault the compressed writer and replacement call; compare method return with actual file contents. Test process termination between temp-file write and replacement.
3. Inspect the target-version implementations of `NbtIo.writeCompressed` and `Util.safeReplaceFile` to establish whether file data is explicitly forced, whether moves are atomic/fallback, and who cleans abandoned temp files.
4. Trigger a failing `firePlayerSavingEvent` listener after successful replacement to distinguish a post-write hook exception from a disk-write failure.
5. Corrupt or remove the primary `.dat` while retaining a valid `.dat_old`; verify the corrupted-file copy, backup selection and datafix path. Also test both files missing/corrupt.
6. Include player NBT, stats and advancements as separate persistence owners in the two-owner recovery tests. A normal return from `PlayerDataStorage.save()` is not proof that the NBT file reached durable storage.

No production code, runtime hook or test source was changed or added. No build, GameTest, delayed-write test, crash injection or recovery test was run for this review. No persistence backend has been selected.

## 19. Direct review of `EntityStorage.java` supplied by the user — 2026-12-31

The user supplied the complete `net.minecraft.world.level.chunk.storage.EntityStorage` class body as file 7 of the sequential source handoff. This is a direct review of the pasted body; the generated source JAR itself was not attached or fingerprinted.

### 19.1 Entity load path and asynchronous deserialization

- `loadEntities(pos)` first checks the in-memory `emptyChunks` set and returns an already-completed empty result when the position is known empty.
- Otherwise it calls `simpleRegionStorage.read(pos)`, attaches an error-reporting continuation, then deserializes the returned tag on `entityDeserializerQueue` through `thenApplyAsync`.
- A read failure is reported through `reportChunkLoadFailure`; the original `loadFuture` is still the input to the returned `thenApplyAsync` chain, so this class does not turn a failed read into a successful empty-chunk result.
- A stored-position mismatch is logged/reported, but the code continues through tag upgrade and entity parsing. A position-parse exception is also reported before parsing continues.
- An absent region tag adds the packed position to `emptyChunks` and returns an empty `ChunkEntities`.

### 19.2 Entity save path and failure visibility

For a non-empty `ChunkEntities`:
1. Each entity is serialized independently into a `TagValueOutput`.
2. An exception from one entity's `save(output)` is caught and logged; that entity is omitted while serialization continues for the remaining entities.
3. The method builds a chunk tag containing the resulting entity list and position, then calls `simpleRegionStorage.write(pos, chunkTag)`.
4. The async write failure is reported through `reportChunkSaveFailure`; `storeEntities()` itself returns `void` and does not expose a completion future to its caller.
5. `emptyChunks` is cleared immediately after scheduling the write, not after successful completion.

This creates two distinct failure classes: a single entity can be absent from the persisted list except for the entity-specific log, while a later region-write failure is asynchronously reported. The class does not restore an entity or a dirty marker in either path.

For an empty chunk, the method first adds the position to `emptyChunks`; only if the set changed does it schedule `IOWorker.STORE_EMPTY`. The in-memory marker is therefore updated before the asynchronous empty-region write completes. If that write fails, a later empty save in the same process will not enqueue another write because `emptyChunks.add(pos)` returns false. This is a source-level retry/stale-data hypothesis: if an older non-empty entity record remains on disk, a restart may read it again. It requires a targeted failure/restart test and is not a reproduced bug.

### 19.3 Flush and close semantics

- `flush(flushStorage)` calls `simpleRegionStorage.synchronize(flushStorage).join()`, then runs all pending entity-deserializer tasks through `entityDeserializerQueue.runAll()`.
- Combined with the previously reviewed `IOWorker.synchronize`, the join waits for the entity region worker's pending write futures. With `flushStorage=true`, the worker also requests the underlying region storage flush. This is an entity-storage-local barrier, not a barrier for player NBT, stats, advancements, SavedData, POI or other dimensions.
- The write-error callback in `reportSaveFailureIfPresent` reports the exception but does not itself convert the original worker write future into success; the exact propagation path is owned by `SimpleRegionStorage` / `IOWorker` and should be covered by an exceptional-write test.
- `close()` delegates directly to `simpleRegionStorage.close()`; this method does not explicitly call `flush()` or drain `entityDeserializerQueue`. Whether the lower-level close waits for or flushes pending operations must be verified from the close implementation and the manager's call order.

### 19.4 Scope and evidence table

| Claim | Status |
|---|---|
| Entity data is stored through a separate region-storage participant | Directly reviewed with `ServerLevel` construction |
| Non-empty entity chunk writes are asynchronous and `storeEntities()` returns no future | Directly reviewed |
| Per-entity serialization exceptions are caught and that entity is omitted from the chunk tag | Directly reviewed |
| Empty-chunk marker is updated before async `STORE_EMPTY` completes | Directly reviewed |
| Failed empty write is automatically retried by a later empty `storeEntities()` call in the same process | No; the in-memory set can suppress another write |
| Save failures are reported through the server chunk-save failure callback | Directly reviewed |
| `flush()` joins the entity region worker synchronization future | Directly reviewed; worker semantics supplied earlier |
| Entity flush is a global world/player/SavedData durability barrier | No; it covers this region-storage worker only |
| `close()` itself performs an explicit entity flush and deserializer drain | Not present in this method body |
| Manager-level `saveAll()` / `close()` call ordering and integration | Still requires `PersistentEntitySectionManager` source review |

### 19.5 Experiment implications

1. Hold an entity-region write and verify `flush(false)` waits for it; verify `flush(true)` additionally invokes the storage flush. Inject an exceptional write and capture both the report callback and the `join()` result.
2. Inject an exception for one entity during `e.save(output)`; verify that the rest of the chunk is written, the failing entity is absent, and no chunk-level save failure callback is emitted for that serialization exception.
3. Start with a persisted non-empty entity chunk, transition it to empty, fail the `STORE_EMPTY` write, call `storeEntities()` with the same empty chunk again, then restart. Check whether stale entities are loaded because the in-memory marker suppressed a retry.
4. Fail a non-empty entity region write after `emptyChunks.remove(pos)`; determine whether manager scheduling provides a later retry or the chunk remains represented as clean.
5. Inspect `PersistentEntitySectionManager.saveAll()`, `autoSave()` and `close()` to prove when `flush()` and `storeEntities()` are called relative to the `ServerLevel.save()` / `ServerLevel.close()` path.
6. Inspect `SimpleRegionStorage.close()` and its worker close semantics before treating `EntityStorage.close()` as a completion barrier.

No production code, runtime hook or test source was changed or added. No build, GameTest, delayed-write test, injected-I/O-failure test, crash injection or recovery test was run for this review. No persistence backend has been selected.


## 20. First executable SavedDataStorage characterization tests — 2026-12-31

A focused NeoForge GameTest class, `SavedDataStorageCharacterizationGameTests`, has been added under `src/main/java/dev/modulerpg/persistence`. It targets the actual Minecraft `SavedDataStorage` implementation using an isolated filesystem path and the active test world's registry access/data fixer. It adds no production persistence hook, no reflection and no backend selection.

Two enabled GameTests are included:

1. `m1_saved_data_storage_round_trip`: constructs the target-version three-argument `SavedDataType`, writes a small integer-backed `SavedData` value using `saveAndJoin()`, closes the writer, opens a fresh `SavedDataStorage` over the same temporary directory and verifies that the value is decoded unchanged.
2. `m1_saved_data_storage_write_failure_contract`: creates a regular temporary file and deliberately uses that file as the storage data-directory root. Creating the namespaced parent directory for the data file must fail with an `IOException`. The test verifies that the dirty flag is already cleared immediately after `scheduleSave()`, that joining the returned future does not throw, and that no target file was created. This characterizes the source-observed `tryWrite()` exception swallowing with an actual target `SavedDataStorage` instance.

The second case deliberately verifies the current failure contract; it does not endorse that contract as acceptable for ModuleRPG's own authoritative persistence. A passing test would mean the test reproduced the swallowed-error behavior, not that persistence is reliable.

The empty-dirty `pendingWriteFuture` bypass remains directly confirmed by source review, but has not yet been dynamically reproduced. No worker-pool saturation, timing sleep, private-field reflection or production-only test hook is used. A deterministic way to hold the actual storage write is still needed before claiming runtime evidence for that separate branch.

**Execution evidence:** Both new tests passed on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta in GameTestServer on commit `555e5ceba231326b658972e92bba6c4fed91d088` (GitHub Actions run `52947551213`). The run reports all 17 required GameTests passed; the expected `SavedDataStorage` error log appeared in the deliberate invalid-path test. The complete workflow also passed `clean test`, `runGameTestServer`, `build`, `runSingleplayer --dry-run` and JAR upload. This verifies the two in-process characterizations only; it does not dynamically reproduce the empty-dirty pending-future bypass, force-terminate a process, test restart recovery or establish a cross-owner transaction. No backend has been selected.
