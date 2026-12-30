# Local baseline verification — 2026-12-30

**Status:** developer-provided local verification; documentation-only evidence update.  
**Tested repository commit:** `f645df8986a5fc8330f14ccef89050c946d47d12`  
**Branch:** `docs/item-update-pipeline-design`  
**Environment:** Windows PowerShell 5.1, Oracle Java 25.0.5.0.3 LTS, project Gradle Wrapper 9.2.1, Minecraft 26.4.1 / NeoForge 26.4.1.5-beta.

## Repository synchronization

The developer ran:

```powershell
git fetch origin
git switch docs/item-update-pipeline-design
git pull --ff-only origin docs/item-update-pipeline-design
git rev-parse HEAD
```

The branch was up to date at the exact tested commit shown above.

## JVM / Gradle tests

Command:

```powershell
.\gradlew.bat clean test
```

Result: `BUILD SUCCESSFUL` in 10 seconds; 6 actionable tasks (3 executed, 3 from cache). This verifies the existing JVM test task on the tested documentation branch/code head.

## NeoForge GameTests

Command:

```powershell
.\gradlew.bat runGameTestServer
```

Result: `BUILD SUCCESSFUL` in 25 seconds; 6 actionable tasks (3 executed, 3 up-to-date).

GameTestServer reported:

- `13 GAME TESTS COMPLETE`.
- `All 13 required tests passed`.
- The Test Framework summary listed 12 named ModuleRPG tests, all `Passed`: Item Instance container save/load, stack lifecycle, inventory transaction rollback/read failure, transaction rollback, capacity, placement, mutation lifecycle, drop/pickup, player inventory transaction, Item Profile datapack reload lifecycle, initial empty catalog publication and world override reload/LKG.

The framework's required-test total and its named ModuleRPG summary are recorded separately to avoid conflating the two counts.

## Expected negative-test diagnostic

The log contains an `ERROR` from `ItemProfileOverrideLoader` with a Gson `MalformedJsonException` while the world-override reload/LKG test supplies malformed JSON. The same test subsequently reports `PASSED`, and the final GameTest summary reports all required tests passed. This is expected failure injection for the last-known-good (LKG) behavior, not a failed GameTest.

## Warnings and limits

- Gradle emitted a deprecation warning: deprecated features used by the build will be incompatible with Gradle 10. The warning did not fail either command; its source has not been investigated here.
- The Gradle configuration cache was recalculated because `JAVA_HOME` changed.
- No GitHub Actions workflow run or CI pass is claimed.
- This is a regression baseline for the existing M0 implementation. It does **not** test the not-yet-implemented Item Update Pipeline, UUID identity, global balance revision, retry queue, idempotency, crash recovery or third-party storage discovery.
- Existing M0 multi-count/split/merge behavior remains a prototype and does not establish compliance with D-092.

## Conclusion

On commit `f645df8986a5fc8330f14ccef89050c946d47d12`, both `clean test` and `runGameTestServer` completed successfully in the developer's local Windows environment. These results provide fresh local baseline evidence for the current M0 regression suite only.
