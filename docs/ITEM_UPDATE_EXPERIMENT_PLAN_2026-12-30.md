# Item Update Pipeline — source findings and crash-consistency experiment plan

**Date:** 2026-12-30  
**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25  
**Pinned NeoForge source:** 827c61cfc12318b2618280233699b9c28a8983be  
**Current main at branch creation:** 5e0a76e798334cc7967e1359e884fc16dc21feec  
**Status:** all seven sequential save-lifecycle source classes and NeoForge IOUtilities directly reviewed; two real-SavedDataStorage GameTests passed in CI (17/17 required GameTests overall); empty-dirty pending-future runtime seam, ancillary integration and crash/recovery tests remain; no production persistence backend selected.

## 1. Purpose and decision boundary

Determine whether Minecraft's exact persistence lifecycle can support a reliable ItemStack + world-journal protocol (Option A), or whether the project should compare retained redo journal (B) and SQLite canonical store (C). Reliable, low-friction single-player use has priority, followed by dedicated-server use. SQLite is an allowed fallback, not preselected.

## 2. Directly reviewed finding: NeoForge IOUtilities

The user supplied the complete IOUtilities.java source. atomicWrite creates a temporary file in the target's parent directory, opens it through FileChannel, passes a close-shielded stream to the callback, calls channel.force(true), closes the channel, then attempts Files.move with ATOMIC_MOVE. If atomic move is unsupported, it retries with REPLACE_EXISTING. On failure it attempts to delete the temporary file and rethrows the original exception, adding cleanup failure as suppressed.

The NBT helpers route serialization through this method. This is directly reviewable from the pasted source.

Limits:
- no explicit parent-directory fsync follows the move;
- the fallback does not guarantee atomic replacement;
- this is a single-file replacement strategy, not a transaction across player data, chunks/entities and SavedData;
- temporary-file cleanup deletes matching abandoned files; it does not replay or recover their contents.

Do not infer universal power-loss durability from force(true) plus rename. Filesystem, OS and storage-device semantics remain relevant.

## 3. Vanilla source evidence boundary

The user supplied the complete source bodies for ServerChunkCache, IOWorker, RecreatingSimpleRegionStorage, RegionFile and RegionFileStorage. The current seven-file handoff has now directly reviewed `MinecraftServer`, `ChunkMap`, `ServerLevel`, `PlayerList`, `SavedDataStorage`, `PlayerDataStorage` and `EntityStorage`. The generated source archive has not been attached or fingerprinted. Mojira MC-314624 is a lead to investigate, while the empty-dirty bypass is confirmed in the pasted `SavedDataStorage` source; exact-runtime behavior remains untested.

Required archives:
1. ModuleRPG-MC2641-save-sources.zip: MinecraftServer, ChunkMap, ServerLevel, PlayerList, SavedDataStorage, PlayerDataStorage, EntityStorage.
2. ModuleRPG-MC2641-storage-sources.zip: ServerChunkCache, IOWorker, SimpleRegionStorage, RegionFileStorage, RegionFile, RecreatingSimpleRegionStorage.

## 4. Hypotheses to test

After direct source review, answer:
- Does exact SavedDataStorage.scheduleSave/saveAndJoin return or join a previously pending write when no new data is dirty?
- Does save-all flush await all outstanding SavedData writes, including writes scheduled before the flush call?
- What does ChunkMap.saveAllChunks(true) await, and are write failures propagated?
- What does IOWorker.synchronize(true) await and flush? Does its RegionFileStorage.flush cover external .mcc files (the supplied code indicates it forces cached .mca channels only)?
- PlayerDataStorage.save is now source-confirmed to catch `Exception`, log a generic warning and return `void`; test how this interacts with disk failures and event-hook exceptions, and inspect `NbtIo.writeCompressed` / `Util.safeReplaceFile` for durability guarantees.
- Is there a common durable completion barrier across player data, chunk/entity storage and server SavedData?

These are questions, not established results.

## 5. Experiment stages

### Stage A — identify a source-grounded seam

Trace the exact target-version save/flush call graph. Identify the narrowest deterministic interception point for an asynchronous write. Do not use timing sleeps or block the server thread. If a write cannot be held without invasive production changes, stop and redesign rather than adding brittle reflection.

### Stage B — deterministic in-process ordering test

Use a synthetic monotonic operation sequence and a test-controlled writer. Hold the first write on a worker path, clear dirty state as the target implementation does, invoke the exact flush path, and observe:
- whether flush waits for the held write;
- whether completion and failure propagate;
- whether a second write is ordered behind the first;
- dirty-state and future transitions;
- resulting file contents.

This tests ordering and error propagation, not power-loss durability.

### Stage C — two-owner recovery test

Represent one synthetic operation in two places: an ItemStack Data Component receipt/sequence and a separate world-journal record. Hold each owner's persistence independently. Test each acknowledgement ordering. At controlled termination points restart a fresh process and compare operation ID, sequence, logical item state and recovery decision.

Start with player-owned ItemStacks. Add chunk/container-owned ItemStacks only after the first path is understood. Exclude consumed inputs, Mutagens, currency, spawned entities and third-party storage from the first experiment; those are separate multi-participant transaction problems.

### Stage D — abrupt process termination

Use a disposable world and a separate child server process. The controller records the reached barrier, terminates only the child, preserves the world, then launches a fresh process and inspects recovery. A clean server stop is not crash-injection evidence. Process termination does not cover every power-loss/device-cache failure; record OS, filesystem, storage medium, exact crash point and logs.

## 6. Acceptance criteria

- no accepted operation is silently lost;
- no logical operation is applied twice;
- per-item sequence never skips;
- recovery is deterministic and idempotent;
- acknowledgement has a precise durability meaning;
- participant write failures are observable;
- journal/receipt retention and compaction cannot reopen a recovered crash window.

If A cannot meet these criteria with a simple maintainable barrier, compare B and C under the same reliability contract. Choose the simplest reliable option for single-player backup/restore and dedicated-server operation.

## 7. Current status

| Work item | Status |
|---|---|
| Pinned NeoForge source provenance | Documented |
| IOUtilities.atomicWrite source review | Directly reviewed |
| Vanilla source archive extraction on user's PC | User-confirmed via console output |
| Independent review of vanilla archive contents | Pending attachment |
| Seven-class save/flush control flow | Directly reviewed from supplied source bodies |
| Ancillary manager/close/disconnect integration | Pending |
| Deterministic filesystem-failure test seam | Passed in target-version SavedDataStorage GameTest |
| Deterministic hold of an existing pending write | Pending; no safe source-grounded seam selected |
| SavedDataStorage runtime characterization | Both GameTests passed; 17 required GameTests passed overall (run `52947551213`) |
| Abrupt process-termination/restart test | Not run |
| Option A/B/C decision | Open |


## 8. Newly reviewed vanilla storage findings

From the source bodies pasted by the user:

- `ServerChunkCache.save(true)` delegates to `ChunkMap.saveAllChunks(true)`; dimension SavedDataStorage is a separate field and is closed separately.
- `IOWorker.synchronize(true)` snapshots the pending per-chunk result futures on its serial executor, waits for them with `allOf`, then schedules `RegionFileStorage.flush()`. Pending write failures therefore propagate through the returned future.
- `RegionFileStorage.flush()` calls `RegionFile.flush()` for cached region files. `RegionFile.flush()` forces the `.mca` FileChannel.
- For oversized chunks, `RegionFile.write()` writes the region stub and header before running the callback that moves the temporary external `.mcc` file into its final path. The external temp-file channel has no explicit `force(true)` in the supplied implementation, and the region flush does not force external files.

The oversized-chunk sequence is a concrete source-level crash-window hypothesis: the region may point to an external file before the final external file move completes. This has not been reproduced and must be tested separately. It is not evidence that ordinary in-region chunks have the same issue.

The specialized `RecreatingSimpleRegionStorage.close()` closes its write worker and deletes its write folder; its relevance to normal world persistence remains unknown until call sites are traced.

## 9. Follow-up source checks before harness design — updated 2026-12-31

The current sequential handoff has directly reviewed all seven requested classes:
- `net/minecraft/server/MinecraftServer.java`
- `net/minecraft/server/level/ChunkMap.java`
- `net/minecraft/server/level/ServerLevel.java`
- `net/minecraft/server/players/PlayerList.java`
- `net/minecraft/world/level/storage/SavedDataStorage.java`
- `net/minecraft/world/level/storage/PlayerDataStorage.java`
- `net/minecraft/world/level/chunk/storage/EntityStorage.java`

Next inspect the integration/helpers: `PersistentEntitySectionManager.saveAll()` / `autoSave()` / `close()`, `SimpleRegionStorage.close()`, `ServerGamePacketListenerImpl.disconnectForShutdown()` / disconnect callbacks, `Util.safeReplaceFile`, and `NbtIo.writeCompressed`. Trace POI internals and `RecreatingSimpleRegionStorage` call sites where needed. The generated source JAR archive remains unattached/unfingerprinted. Keep production hooks out until the full call graph establishes a deterministic test seam.

## 9. Directly reviewed save-orchestration findings — 2026-12-30

The user supplied complete source bodies for ServerLevel, PlayerList, EntityStorage, PlayerDataStorage and SavedDataStorage. Direct findings are recorded in ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md, section 10.

Priority experiment cases:
1. Reproduce the empty-dirty SavedDataStorage.scheduleSave() path while an earlier pendingWriteFuture is held. The supplied source returns a completed future before consulting that pending chain when no new dirty data exists.
2. Inject IOException into SavedDataStorage.tryWrite(). Verify that the task/future reports normal completion despite the logged failure, and verify the dirty flag was cleared before the write.
3. Hold PlayerData temp-file write/replacement and compare completion/error behavior. The supplied PlayerDataStorage catches and logs exceptions; it contains no explicit fsync.
4. Hold EntityStorage region writes and test flush() -> SimpleRegionStorage.synchronize() -> IOWorker, including exceptional completion.
5. Only then test cross-owner ItemStack receipt + journal recovery. Do not treat a successful method return as durable acknowledgement unless the test proves what it waits for and what errors escape.

The MC-314624 mechanism is now confirmed at source level in the supplied SavedDataStorage body, rather than merely an unverified hypothesis. Exact-runtime reproduction on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta remains pending.

### Updated evidence boundary

- Directly reviewed from user-supplied source: ServerChunkCache, IOWorker, RecreatingSimpleRegionStorage, RegionFile, RegionFileStorage, MinecraftServer, ChunkMap, ServerLevel, PlayerList, SavedDataStorage, PlayerDataStorage and EntityStorage, plus NeoForge IOUtilities. All seven classes in the sequential handoff are covered.
- The sources were pasted in chat; they have not been independently re-extracted and compared against the generated source JAR in this session.
- The seven-class control-flow review is complete; the owner-wide barrier is still not established. Manager-level entity save/close integration, player disconnect callbacks and low-level write helpers remain to verify.
- PlayerDataStorage.save() catches/logs `Exception`, returns no status, and contains no explicit file-force call in the supplied method body. Exact durability still depends in part on `NbtIo.writeCompressed` and `Util.safeReplaceFile` internals.
- No Gradle build, unit test, GameTest, delayed-write test, abrupt process termination test or runtime crash-recovery test was run as part of this source review.
- No persistence backend selected; Option A remains unproven, and SQLite remains an allowed fallback rather than a selected design.


## 10. MinecraftServer source handoff — direct review 2026-12-31

The user pasted the complete `net.minecraft.server.MinecraftServer` source body as file 1 in a sequential seven-file handoff. See section 13 of [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md) for the method-by-method findings.

Newly confirmed from this body:
- server-scoped SavedData and player data are distinct storage owners;
- `saveEverything` saves online players before levels/world state;
- autosave calls `saveEverything(true, false, false)`, so it schedules rather than flushes server SavedData;
- `saveAllChunks` calls each level save, then saves the global world-data tag, then calls `saveAndJoin()` only for `flush=true`, otherwise `scheduleSave()`;
- the `saveAllChunks` boolean is not a write-success status;
- graceful shutdown saves players, drains `ChunkMap.hasWork()`, then runs `saveAllChunks(..., flush=true)`, closes levels and closes server SavedData;
- the server calls shutdown cleanup from `runServer()`'s `finally`, so abrupt child-process termination must bypass the shutdown path.

The already observed SavedData empty-dirty/pending-future issue becomes a concrete sequence to reproduce: hold a write scheduled by autosave, then perform a later flush/shutdown with no newly dirty data and verify whether the earlier future is joined. This remains a runtime hypothesis until tested against the exact source artifact/runtime.

The supplied `forceSynchronousWrites()` returns true; its consumers and actual guarantee remain open. The next source required for the central chunk barrier is `ChunkMap.java`. Also continue the sequential handoff with `ServerLevel.java`, `PlayerList.java`, `SavedDataStorage.java`, `PlayerDataStorage.java` and `EntityStorage.java` to reconcile all owner contracts against one artifact.

**Evidence boundary:** direct review of the pasted source body; the source JAR itself was not attached or fingerprinted. No runtime test, build, hook or production code change was made.


## 11. ChunkMap source handoff — direct review 2026-12-31

The user supplied the complete `net.minecraft.server.level.ChunkMap` source body as file 2 in the sequential source handoff. See section 14 of [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).

Newly confirmed:
- `saveAllChunks(false)` walks eligible visible dirty chunks and schedules async writes without an explicit wait;
- `saveAllChunks(true)` waits for eligible chunks to be ready, attempts saves, calls POI flush/unload processing and then inherited `synchronize(true).join()`;
- the previously reviewed IOWorker path provides a per-region-worker wait for its pending writes and flushes the region storage; this is not a world-wide owner barrier;
- `hasWork()` checks chunk scheduling/unload/light/POI/ticket activity, but omits `activeChunkWrites` and the region worker's pending write futures. The server shutdown loop therefore does not itself wait for chunk disk writes; the final flush synchronization is the separate wait;
- `tryMarkSaved()` is called before async serialization/write. The async failure handler reports the error but this method does not re-mark the chunk dirty; rescheduling after failure needs a runtime test;
- the synchronous catch path after `activeChunkWrites.incrementAndGet()` does not decrement that counter, creating a conditional counter-leak hypothesis if snapshot/event/write submission throws synchronously.

Priority tests added: held region write vs `synchronize(true)`; exceptional completion; dirty-marker state/retry after async failure; synchronous exception/counter leak; independent POI flush; shutdown's `hasWork` drain versus the final I/O barrier.

The next sequential input is `ServerLevel.java`; then reconcile `PlayerList.java`, `SavedDataStorage.java`, `PlayerDataStorage.java` and `EntityStorage.java` against this same target source set.

**Evidence boundary:** direct review of the pasted class body plus previously reviewed IOWorker behavior; source JAR fingerprint not supplied. No build, runtime test, test hook or production code change; no backend selected.


## 12. ServerLevel source handoff — direct review 2026-12-31

The user supplied the complete `net.minecraft.server.level.ServerLevel` class body as file 3 in the sequential source handoff. See section 15 of [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).

Newly confirmed:
- each dimension owns separate entity-region storage and dimension-scoped SavedData, in addition to its chunk/POI storage; server-scoped SavedData and player files remain separate;
- `ServerLevel.save` order is dimension SavedData → `ServerChunkCache.save` / `ChunkMap` → `PersistentEntitySectionManager.saveAll/autoSave` → `LevelEvent.Save`;
- the `flush=false` path schedules each owner and is not a completion barrier;
- the `flush=true` path reaches dimension SavedData `saveAndJoin()` and the ChunkMap region-worker `synchronize(true).join()`, but entity-manager completion/error propagation still needs confirmation from its manager/storage methods;
- `LevelEvent.Save` is posted after calls return, but is not a cross-owner transaction or globally durable checkpoint;
- `forceSynchronousWrites()` returns true and is passed to the entity/chunk/POI storage constructors. It configures per-file region write mode (the previously reviewed RegionFile path uses DSYNC) but does not itself join queues, synchronize other owners, or make oversized external `.mcc` writes durable;
- `ServerLevel.close()` calls base close before entity-manager close; internal close/flush guarantees remain open.

Priority experiment additions: hold dimension SavedData/chunk/POI/entity writes independently; observe LevelEvent.Save timing in both flush modes; reproduce SavedData pending-future bypass separately in server and dimension storage; test entity manager save/close propagation; compare normal region and external `.mcc` paths.

The next sequential input is `PlayerList.java`; then reconcile `SavedDataStorage.java`, `PlayerDataStorage.java` and `EntityStorage.java`.

**Evidence boundary:** direct review of the pasted source body and previously reviewed related classes; source JAR archive/hash not supplied. No build, test, hook, production change or backend selection.

## 13. PlayerList source handoff — direct review 2026-12-31

The user supplied the complete `net.minecraft.server.players.PlayerList` class body as file 4 in the sequential source handoff. See section 16 of [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).

Newly confirmed:
- `PlayerList.saveAll()` iterates active online players and calls `save(player)`; each player save fans out sequentially to player NBT, stats and advancements, with no aggregate future/acknowledgement.
- `save(player)` skips players with `connection == null`.
- ordinary `remove(player)` fires the logout event and awards `LEAVE_GAME` before saving, then performs mount/ender-pearl/player-entity cleanup after the save call.
- `removeAllForShutdown()` invokes `disconnectForShutdown()` rather than directly saving. Because `MinecraftServer.stopServer()` calls `saveAll()` first, a later disconnect callback may perform an additional save through `remove(player)`; this must be traced in `ServerGamePacketListenerImpl` before claiming the exact shutdown count/order.
- stats and advancement persistence are separate from PlayerDataStorage; their error and durability semantics remain unverified.

Priority tests: trace shutdown disconnect callback, hold/fail each player data owner, verify logout event and leave-stat ordering, exercise null connection, and include all player persistence participants in cross-owner recovery testing.

The next sequential inputs after `PlayerList.java` were `SavedDataStorage.java`, `PlayerDataStorage.java` and `EntityStorage.java`. At the time of this earlier checkpoint the last class was still pending; it is now covered in section 16 and in section 19 of the save lifecycle audit.

**Evidence boundary:** direct review of pasted `PlayerList.java`; no source JAR hash/archive attached. `PlayerDataStorage.java` is now directly reconciled in section 15 of this plan / section 18 of the audit; its save method swallows exceptions and exposes no result. No build, hook, runtime test or backend selection.

## 14. SavedDataStorage source handoff — direct review 2026-12-31

The user supplied the complete `net.minecraft.world.level.storage.SavedDataStorage` class body as file 5 in the sequential source handoff. See section 17 of [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).

Confirmed directly from the source:
- `scheduleSave()` collects dirty snapshots and clears dirty flags before async writes are launched. An empty map returns a fresh completed future without returning or joining `pendingWriteFuture`.
- `saveAndJoin()` is just `scheduleSave().join()`; `close()` calls it then marks the storage closed. If no new data is dirty, close can return while prior writes remain pending.
- `pendingWriteFuture` serializes both async write batches and temporary-file cleanup appended in `readTagFromDisk()`'s `finally` block. The empty-dirty branch bypasses both.
- `tryWrite()` catches and logs `IOException`; the async task may complete normally even though the file was not written. Dirty state is not restored after this caught failure.
- A codec exception while collecting a batch can occur after earlier objects have already been marked clean but before the batch is returned/scheduled.
- An exceptional prior chain is not recovered: queued `thenRunAsync` cleanup and `thenCompose` write batches do not run after an exceptional predecessor, while the empty-dirty path can hide that failure.

These findings apply separately to server-scoped and dimension-scoped SavedDataStorage instances. NeoForge's atomic per-file writer does not create a future join or cross-owner transaction.

Priority tests: hold pending write and cleanup futures across empty-dirty `saveAndJoin()`/`close()`; inject writer `IOException`; inject codec failure partway through collection; test exceptional predecessor behavior; run independently for server and dimension storage.

All seven source classes in the sequential handoff are now directly reviewed; remaining work is integration/helper verification.

**Evidence boundary:** direct review of the pasted source body. The source JAR archive/hash was not supplied. No build, hook, runtime test or backend selection.

## 15. PlayerDataStorage source handoff — direct review 2026-12-31

The user supplied the complete `net.minecraft.world.level.storage.PlayerDataStorage` class body as file 6 in the sequential source handoff. See section 18 of [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).

Newly confirmed:
- `save()` performs player serialization, compressed temp-file write and `Util.safeReplaceFile(real, tmp, old)` synchronously in the calling thread, then posts `firePlayerSavingEvent()`.
- The entire operation is wrapped in `catch (Exception ignored)`. Failure is reduced to a generic warning without the exception object; no status/future is returned. `PlayerList.save()` therefore continues to stats and advancements without knowing whether player NBT replacement succeeded.
- The method body contains no explicit `FileChannel.force()` / `FileDescriptor.sync()`; internal durability of `NbtIo.writeCompressed` and `Util.safeReplaceFile` remains to be verified separately.
- There is no `finally` cleanup for its temp file in `save()`; a temp orphan is possible if an exception occurs after creation and before successful replacement, unless the helper cleans it.
- The saving event runs after the replacement call and is inside the same catch. An event listener exception can therefore produce a generic save warning after the file was already replaced.
- Load first tries `<uuid>.dat`; if unavailable/unreadable it copies the existing primary aside as `_corrupted_<timestamp>.dat`, then tries `<uuid>.dat_old` and applies player datafixing.

Priority tests: fault each save stage and confirm the player save caller sees no error; inspect temp/primary/old files; test crash before replacement; inspect `NbtIo.writeCompressed` and `Util.safeReplaceFile`; fault the post-replace save event; validate `.dat_old` fallback from a corrupt primary.

All seven source classes in the sequential handoff are now directly reviewed; remaining work is integration/helper verification.

**Evidence boundary:** direct review of the pasted source body; source JAR archive/hash not supplied. No build, hook, runtime test or backend selection.

## 16. EntityStorage source handoff — direct review 2026-12-31

The user supplied the complete `net.minecraft.world.level.chunk.storage.EntityStorage` class body as file 7 of the sequential handoff. See section 19 of [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).

Newly confirmed:
- Non-empty entity chunks are serialized and passed to asynchronous `SimpleRegionStorage.write()`; `storeEntities()` returns no future.
- Each entity is serialized in an individual try/catch. A failing entity is logged and omitted while the remainder of that chunk continues to be written. This is data omission, not a failed region write.
- Empty chunks update the in-memory `emptyChunks` set before scheduling `IOWorker.STORE_EMPTY`. If that write fails, a subsequent empty save in the same process can skip retry because the marker is already present. If an older non-empty record remains on disk, restart may re-expose stale entities; this is a hypothesis requiring an injected-failure/restart test.
- The async region write failure is reported through `reportChunkSaveFailure`. `EntityStorage.flush()` joins `simpleRegionStorage.synchronize(flushStorage)` and then drains the entity deserializer queue.
- With the previously reviewed `IOWorker`, this synchronization is local to the entity region worker. It is not a cross-owner world/player/SavedData barrier. `close()` delegates to `simpleRegionStorage.close()` without an explicit flush or deserializer drain in this method; lower-level close semantics and manager call ordering remain to be inspected.
- Error propagation through the worker's retained write future, partial entity serialization, empty-marker retry, and manager-level save/close integration are priority experiments/source checks.

The seven source classes in this sequential handoff are now all directly reviewed. Remaining source work concerns integration/helpers: `PersistentEntitySectionManager`, `SimpleRegionStorage.close()`, `ServerGamePacketListenerImpl.disconnectForShutdown()`, `Util.safeReplaceFile` and `NbtIo.writeCompressed`, plus POI/recreating-storage call sites as needed.

**Evidence boundary:** direct review of the pasted source body; source JAR archive/hash not supplied. No build, hook, runtime test, crash injection, recovery test or backend selection.


## 17. First executable target-version SavedDataStorage characterization — 2026-12-31

Added `src/main/java/dev/modulerpg/persistence/SavedDataStorageCharacterizationGameTests.java` with two enabled NeoForge GameTests against the real Minecraft storage class:

- `m1_saved_data_storage_round_trip`: isolated temporary directory, target 3-argument `SavedDataType`, real `scheduleSave/saveAndJoin/close`, reopen a fresh storage instance and verify the integer payload survives the file round trip.
- `m1_saved_data_storage_write_failure_contract`: use a regular file as the data-directory root so creation of the namespaced data directory fails. Verify the dirty flag is cleared synchronously during snapshot collection, the returned write future joins normally, and the target file is absent. This is a characterization of the swallowed `IOException` behavior, not a passing durability policy.

No reflection, worker-pool saturation, timing sleeps or production test hooks are used. The async pending-future empty-dirty bypass remains source-confirmed but is not yet dynamically reproduced; its test needs a deterministic write barrier that controls the actual `SavedDataStorage` worker path.

**Validation passed:** both named GameTests passed in Java 25 CI on commit `555e5ceba231326b658972e92bba6c4fed91d088` (run `52947551213`); GameTestServer reported all 17 required tests passed. The full workflow also completed unit tests, mod build, singleplayer task dry-run and JAR upload. The deliberate invalid-path test emitted the expected `Could not save data` error log while its own test status was PASSED. This does not test the pending-future empty-dirty branch, abrupt process termination or restart recovery.
