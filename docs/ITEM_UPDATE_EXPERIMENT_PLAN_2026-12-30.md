# Item Update Pipeline — source findings and crash-consistency experiment plan

**Date:** 2026-12-30  
**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25  
**Pinned NeoForge source:** 827c61cfc12318b2618280233699b9c28a8983be  
**Current main at branch creation:** 5e0a76e798334cc7967e1359e884fc16dc21feec  
**Status:** IOUtilities source directly reviewed; vanilla source archives extracted locally but not attached for independent review; experiment design only; no runtime code or tests added; no backend selected.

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

The user successfully extracted two ZIP archives locally and pasted console output showing the requested entries were found. The ZIP files themselves were not attached, so their Java contents were not independently available for line-by-line review in this session.

Consequently, earlier conversational claims about method bodies in SavedDataStorage, MinecraftServer, ChunkMap, IOWorker, RegionFile, PlayerDataStorage and EntityStorage remain provisional until the actual files are attached. This document does not promote those claims to confirmed findings. Mojira MC-314624 is a lead to investigate, not proof of reproduction on the target build.

Required archives:
1. ModuleRPG-MC2641-save-sources.zip: MinecraftServer, ChunkMap, ServerLevel, PlayerList, SavedDataStorage, PlayerDataStorage, EntityStorage.
2. ModuleRPG-MC2641-storage-sources.zip: ServerChunkCache, IOWorker, SimpleRegionStorage, RegionFileStorage, RegionFile, RecreatingSimpleRegionStorage.

## 4. Hypotheses to test

After direct source review, answer:
- Does exact SavedDataStorage.scheduleSave/saveAndJoin return or join a previously pending write when no new data is dirty?
- Does save-all flush await all outstanding SavedData writes, including writes scheduled before the flush call?
- What does ChunkMap.saveAllChunks(true) await, and are write failures propagated?
- What does IOWorker.synchronize(true) await and flush, including external chunk files?
- Does PlayerDataStorage.save expose failure to its caller or only log it?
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
| Exact save/flush call graph | Pending |
| Deterministic test seam selection | Pending source review |
| Runtime harness | Not implemented |
| Abrupt process-termination test | Not run |
| Option A/B/C decision | Open |
