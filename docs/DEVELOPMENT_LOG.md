## 2027-01-02 — F6 UUIDv7 diagnostics for Item Instance identity

- Kept UUIDs out of player-facing summary/detail tooltips; the detailed tooltip builder already omits internal identifiers. Removed the now-unused detailed-tooltip UUID translation key from both language files.
- Extended the opt-in, read-only F6 HUD to display the main-hand item's canonical Instance UUIDv7, or an explicit absent state. It reads the existing client-side Data Component and does not add packets, server handlers or persistent fields.
- Added matching Russian and English translation keys. Localization resource count changes from 120 to 121 keys per language (one obsolete tooltip key removed, two F6 keys added).
- The earlier `/modulerpg identityprobe` was subsequently executed successfully in the integrated client: the two same-definition swords received distinct UUIDv7 values and passed count-one/max-stack-one validation. Their exact UUIDs and the manual evidence are recorded in `docs/REPOSITORY_AUDIT_2027-01-02.md`; save/reload verification is still pending.
- GitHub Actions run #53301468451 passed on commit `34755d0dd75806bfad41de7d3558b676c8c8f3bb`. The user confirmed that F6 visibly renders the UUIDv7 row and that the two identityprobe swords show different UUIDs. Save/exit/restart/reopen persistence comparison is still pending.

---

## 2027-01-02 — Branch-stack audit, live loot acceptance and next identity probe

- Audited the #79 → #82 → #85 stack, relevant runtime/test changes, language resources, fixture and CI evidence. Current main at audit time: 41533e10acba2d175a4ef2181190b3f90c184d90; all three PRs remain Draft and unmerged.
- User-confirmed live loot smoke: actual zombie kill added Iron Sword L43 Mythic with rotten flesh retained; simple-dungeon loot-table output added Diamond Helmet L27 Rare while vanilla items remained; abandoned-mineshaft output remained vanilla-only; disabling the fixture datapack/reloading published zero source rules and zero diagnostics. Physical chest BlockEntity population is not covered.
- User-confirmed RU tooltip smoke: gearprobe gave an Iron Sword and Diamond Helmet at level 43/Common; Ctrl and Alt modes behaved as intended; syncprobe Nether Star remained vanilla-only. English-client visual verification remains separate and deferred.
- Added an opt-in identityprobe for two same-definition Iron Sword instances; it checks UUIDv7, distinct IDs and count-one/max-stack-one invariants before placing them into free slots and displaying both IDs. Manual test awaits fresh build and user execution.
- Localized dev-command feedback and F6 debug HUD output in RU/EN. syncprobe now chooses a free slot instead of overwriting fixed slot 35.
- Added JUnit LocalizationFilesTest for language JSON structure, duplicate keys, exact key parity and placeholder parity. GitHub Actions run #241 passed on commit 351e242cdaf3c3bf581f45b578fc7632eb9bffd2: all 26 required GameTests, unit tests, build, runSingleplayer task registration and JAR upload succeeded.
- Reconciled stale loot/tooltip/localization/audit/verification documentation and added REPOSITORY_AUDIT_2027-01-02.md.

---

## 2026-12-31 — Live loot Global Loot Modifier GameTest and CI passed

- Exact tested head: `3cfe3b28f1a83d225cb3adad64ffa0550b0b869d`; Draft PR #85.
- GitHub Actions run [52990572088](https://github.com/JokerDima/ModuleRPG/actions/runs/52990572088) passed on Java 25: `clean test runGameTestServer build` — `BUILD SUCCESSFUL`; all **26/26 required GameTests** passed, including `m1_item_loot_modifier_exact_source_pipeline`; `runSingleplayer --dry-run` passed; mod JAR artifact uploaded.
- The live-loot test invokes the actual vanilla zombie and simple-dungeon loot tables through the registered Global Loot Modifier. A package-private observer captures vanilla input and modified output during the same `doApply` invocation, avoiding repeat-roll assumptions for the chest table's `random_sequence`.
- Artifact: `ModuleRPG-test-build-3cfe3b28f1a83d225cb3adad64ffa0550b0b869d`, retained until 2027-01-14.
- Still pending: manual smoke in a disposable singleplayer world for an actual zombie kill and `/loot give @s loot minecraft:chests/simple_dungeon`; physical chest BlockEntity population remains outside the current adapter.

---

## 2026-12-31 — Loot integration test corrected for random-sequence tables

- The first live-loot GameTest revision compared separate `minecraft:chests/simple_dungeon` rolls by reusing the numeric seed. CI showed a missing `melon_seeds` item in the comparison. This was an invalid test assumption: the vanilla table declares its own `random_sequence`, so separate invocations are not a stable same-seed equality baseline.
- The current implementation captures the original vanilla list and the post-generation list inside the same registered Global Loot Modifier invocation via a package-private GameTest observer. It compares all original item counts and verifies exactly one appended RPG stack without re-rolling the chest table.
- The observer and temporary rule snapshot are always restored in `finally`. No production loot rules or chances were added.
- The new corrected GameTest commit is awaiting CI.

---

## 2026-12-31 — Live source-aware loot pipeline test slice

- Added `m1_item_loot_modifier_exact_source_pipeline`, which calls the actual vanilla zombie and simple-dungeon loot tables through `LootTable.getRandomItems(LootParams, seed)`, invoking the registered Global Loot Modifier.
- The GameTest temporarily installs deterministic source rules for zombie and simple-dungeon sources, compares same-seed vanilla output before/after, checks the explicit Definition, Item Level, rarity, new identity and count-one invariant, then restores the original server rule snapshot in `finally`.
- Added a disposable-world-only datapack fixture under `test-fixtures/live-source-loot-pack`; it is not part of production resources and enables guaranteed test drops only when explicitly installed.
- Added [SOURCE_AWARE_LOOT_TESTING.md](SOURCE_AWARE_LOOT_TESTING.md) with RU-first instructions, English equivalent, exact commands and evidence boundaries.
- CI for this commit and the manual disposable-world mob/chest smoke are pending. The automated test exercises loot-table generation but does not yet test physical chest inventory population or the full entity-death event dispatch.

---

## 2026-12-31 — PR #82 expanded integrated-client verification and D-129 localization rule

- User confirmed the updated Russian tooltip hint is visible as intended: `Ctrl — подроб. · Alt — Прочее`.
- Shift-click crafting filled the player inventory with iron boots. Once capacity was reached, further output transfer stopped while ingredients remained available; boots created earlier and then dropped retained RPG tooltip and Item Level 1.
- Crafting of an iron pickaxe, shovel and axe produced RPG tooltips and Item Level 1.
- D-129 records the global requirement that all ModuleRPG player-facing UI/messages be localized in RU and EN, with Russian as the priority design language. Every new key must be added to both `ru_ru.json` and `en_us.json`; hardcoded new user-facing strings are prohibited.
- Exact manual evidence remains in [SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md](SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md). An English-client visual smoke and direct UUID-pair uniqueness inspection remain open.

---

## 2026-12-31 — PR #82 integrated-client crafting verification

- User-confirmed integrated-client checks on `feature/source-aware-item-generation`: normal iron-sword crafting produced a level-1 Common RPG item with base-damage input 6.0, attack-speed input 1.6 and 250/250 durability; three separately crafted swords each received level 1.
- Shift-click produced five iron swords and five iron boots with RPG tooltips and level 1; one iron boots item crafted with normal pickup also received its RPG tooltip and level 1.
- Crafted arrows remained vanilla/stackable with no RPG tooltip. Ctrl/Alt mode switching worked.
- Automated CI evidence remains tied to the previous exact head `c06197d68d6c14317576579f202e50b11f529596`: run `52976425688`, Java 25, `clean test runGameTestServer build`, 25/25 required GameTests, `runSingleplayer --dry-run` and JAR upload. A new run is required for the documentation/localization commit.
- Not manually checked: full-inventory Shift-click fallback; helmet/pickaxe Shift-click; UUID pairwise uniqueness; live entity-drop/loot-table generation; the revised localized label on a rebuilt client.
- Source-specific rules remain empty by design; no non-craft probabilities were silently enabled. Loot/entity generation currently requires explicit `fixed_source_level` because RPG level resolvers are not implemented.
- Detailed manual evidence: [SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md](SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md).

---

## 2026-12-31 — PR #77 merged: UUIDv7 Item Instance identity foundation

- PR #77 merged to main as `617e0603358ecb7b0ac7cfcfce807a099bd785e7`.
- Added persistent/network-synchronized UUIDv7 and RPG Definition ID Data Components.
- Added a server-thread-checked preparation factory that isolates one item from a vanilla stack, enforces count one and max stack size one, and returns the untouched remainder.
- Added an explicit intentional-clone path that assigns a new UUIDv7; ordinary ItemStack.copy() retains the same identity.
- PR-head CI run 52956820136 passed on `c0a2479d72c175af87ef25b7aa2a77054e057ab2`: Java 25, `clean test runGameTestServer build`, `runSingleplayer --dry-run`, JAR upload and 21/21 required GameTests.
- Post-merge CI run 52957092901 also passed on exact main merge commit `617e0603358ecb7b0ac7cfcfce807a099bd785e7`: Java 25, `clean test runGameTestServer build`, `runSingleplayer --dry-run` and JAR upload all succeeded.
- This is a partial identity foundation only. It does not include the world-scoped ACTIVE/RETIRED registry, active claimant/duplicate detection, retirement, crash-consistent cross-owner persistence, automatic item generation, Stat Resolver or combat integration. See [ITEM_INSTANCE_IDENTITY_IMPLEMENTATION.md](ITEM_INSTANCE_IDENTITY_IMPLEMENTATION.md).

---

## 2026-12-31 — Windows integrated singleplayer verification completed

- Developer supplied the PowerShell transcript from `C:\Users\Admin\Documents\git\ModuleRPG`; runtime versions were Minecraft 26.4.1, NeoForge 26.4.1.5-beta and 64-bit Java 25.0.5.0.3 LTS.
- `.\gradlew.bat --no-daemon clean test runGameTestServer build` completed with `BUILD SUCCESSFUL in 28s`; GameTestServer reported `All 15 required tests passed`. Fourteen named ModuleRPG GameTests were listed as Passed; the fifteenth required test was the Minecraft default test. The console capture did not report a separate JUnit test count.
- `.\gradlew.bat runSingleplayer` launched the graphical client and an Integrated Server in `run/singleplayer`. Startup published two item profiles, 98 item archetypes and an empty formula snapshot (expected because gameplay input IDs/default formulas are not declared).
- Manual client/server sequence: `/modulerpg syncprobe` created level-42 Nether Star; client component-receive and inventory-slot-move tests passed; F8 applied server-side item level 42→43 in chest slot 0; F9 was rejected with `STALE_STATE`; F10 was rejected with `INVALID_MENU_SLOT`.
- `m0_item_instance_state_second_client_observes_shared_container_action` reported Passed, but this run used one integrated client; the named test result is not claimed as a second independently connected client.
- Gradle remained in `EXECUTING` while the Minecraft client stayed open. This is expected for `runSingleplayer`; close the client to let the task terminate.
- Intentional LKG/invalid-document failure-injection traces appeared in GameTest output; all corresponding tests passed.
- Local console capture did not include `git rev-parse HEAD`, so local evidence is not asserted against an exact local SHA. At the time of this record GitHub main was `8047fd1837b7b1a9b65cf52eb7146cc0eb81dc9b`; post-merge CI on that exact SHA separately passed `clean test runGameTestServer build`, 15/15 required GameTests, `runSingleplayer --dry-run` and JAR upload (run 52939388969).
- Updated [SINGLEPLAYER_TEST_BUILD.md](SINGLEPLAYER_TEST_BUILD.md), [VERIFICATION.md](VERIFICATION.md), README, CHANGELOG and AUDIT with the evidence and its limits.
- Documentation-only record. No Java/runtime/test source or Gradle configuration changed in this checkpoint.

---

## 2026-12-31 — PR #71 merged: Formula datapack catalog

- Implemented on `feature/formula-datapack-catalog` from main `d000c19`; merged to main as `396631354a55f1756de7f232450d085b17320a15`.
- Added strict resource loader for `data/<namespace>/formulas/**/*.json`, resource-ID/definition-ID consistency, per-resource diagnostics and bounded preparation input.
- Added typed input schema registration. The core schema remains empty until actual game-input IDs and types are designed; the loader does not invent player/item/combat contracts.
- Added immutable per-server compiled formula snapshots with monotonic revisions and candidate-build LKG retention.
- Added JVM catalog tests and a GameTest for initial publication, revision advancement and failed candidate retention.
- Wired the reload listener and lifecycle hooks into ModuleRPG. Strict validation also rejects unknown nested constant-value fields.
- CI passed on final PR head `740bf3857fb9a688c59efee01928c3f861d9370e` (PR run `52938273592`, push run `52938267001`) and post-merge main commit `396631354a55f1756de7f232450d085b17320a15` (run `52938627810`). `clean test runGameTestServer build` passed; all 15 required GameTests passed, including `m1_formula_catalog_snapshot_lkg`; `runSingleplayer --dry-run` passed and the JAR artifact uploaded. Manual datapack reload smoke remains pending.

---

## 2026-12-31 — Initial Formula Engine compile/evaluate core

- Added `dev.modulerpg.formula` pure domain model: typed finite values, stable operation IDs, flat node graph, formula definition and graph complexity limits.
- Added `FormulaCompiler` for duplicate/missing node detection, input schema/type checking, operation arity/dimensional typing, cycle detection, root output typing and depth/node bounds.
- Added `FormulaEvaluator` for deterministic, memoized evaluation and explain trace. Runtime errors return structured diagnostics instead of writing invalid results into persistent state.
- Added JVM tests covering data model Codec, arithmetic semantics, nested stages, dimensions, cycles/limits, runtime inputs, divide-by-zero, clamp bounds and overflow.
- This is not a full M1 implementation: formula datapack loading, revisioned snapshots/atomic publish, semantic authoring validation, resolver and gameplay integration remain open.

---

## 2026-12-31 — Initial vanilla item archetype catalog

- Added `ItemRpgItemRole`, `ItemRpgItemCapability` and `ItemRpgItemArchetype` as a typed data-driven classification contract. Family IDs are namespaced; an item can have multiple roles (for example axe = melee weapon + tool).
- Registered the `modulerpg:item_archetype` Item Data Map and added 98 vanilla item entries covering the requested Minecraft 26.4.1 weapons, tools, ammunition, throwables, defense, utility, navigation, transport and storage items.
- Added a separate deterministic `ItemRpgItemArchetypeSnapshot` and per-server snapshot store/lifecycle. Initial publication uses `ServerStartedEvent`; datapack reloads publish the next revision; failed collection keeps the last-known-good snapshot.
- Added JVM Codec tests and `m0_item_archetype_catalog_snapshot` GameTest. Updated the CI workflow to run the test/build job on `feature/**` pushes.
- No vanilla combat or item behavior is modified by this classifier. CI run 52931467239 passed `clean test runGameTestServer build` with 14/14 required GameTests; Windows `runSingleplayer` confirmed the initial and reload snapshots contain 98 classified items.

---

## 2026-12-31 — Singleplayer test profile and build verification workflow

- Added `singleplayer` to `neoForge.runs`: `runSingleplayer` launches an integrated client/server world in the isolated `run/singleplayer` directory with `modulerpg.enableNetworkSmokeTests=true`. No Minecraft, NeoForge, Java, Gradle or ModDevGradle version was changed.
- Added `docs/SINGLEPLAYER_TEST_BUILD.md` and linked it from README and the documentation index. It describes the PowerShell commands, in-game test path and exact limitations of the existing M0 runtime.
- Added `.github/workflows/test-build.yml` to run `clean test runGameTestServer build` on pull requests and pushes to main, and publish `build/libs/*.jar` as a 14-day artifact.
- No Java gameplay logic changed. The profile only exposes existing development-only diagnostics that are already gated by the explicit Gradle system property.
- GitHub Actions passed on exact branch head `9d680096b8834b62aed9d41b3ce164b361dcba55`: PR run `52927389308` and push run `52927384193` succeeded. The job executed `clean test runGameTestServer build`; GameTestServer reported 13/13 required tests passed and the JAR artifact upload succeeded. Push artifact ID `18315060048`, name `ModuleRPG-test-build-9d680096b8834b62aed9d41b3ce164b361dcba55`, SHA-256 `7fa10d568382929de12e599c030755ab639b509aec3428a3a3a9081807e07748`, expiry `2027-01-14T07:59:34Z`. The downloaded `ModuleRPG-0.1.0.jar` is 126,823 bytes and SHA-256 `89df8d2d4a8975a32d71c7b8cb48efa9185a99abcbae3f2545af85625017e2ab`; ZIP/JAR integrity check passed. The manual graphical `runSingleplayer` test on Windows remains outstanding.

---

## 2026-12-29 — PR #52 merged: datapack Item Definition resource loading

- PR #52 merged into `main` as `032041266e3262ab7ffeb60d939afa5e5c56cb47`; local `main` was fast-forwarded to the same commit and the working tree was clean.
- Added a server-generation-scoped immutable Item Definition catalog loaded from datapack resources at `data/<namespace>/item_definitions/<path>.json`. The loader reuses the existing typed Codec and validator, checks resource ID against semantic Definition ID, validates item references and isolates invalid resources with deterministic diagnostics.
- Developer-confirmed automated checks on code head `86ee71d`: `clean test` — BUILD SUCCESSFUL; `runGameTestServer` — BUILD SUCCESSFUL; all 13 required M0 GameTests passed. These are regression tests, not dedicated coverage of the new reload listener.
- Dedicated-server manual smoke: one valid definition loaded at startup and after `/reload`; unknown item reference and malformed JSON were independently isolated while the valid sibling remained; after removing invalid files and reloading, catalog returned to one definition / zero diagnostics.
- M0 Item Profile snapshot remained separate and unchanged; applying Item Definitions to effective profiles/gameplay is not implemented.
- No GitHub Actions checks/runs are claimed. This is developer-provided local evidence.
- Next architectural gate: define Definition → Profile resolution and source precedence before applying definitions or building a general multi-source pipeline.

---

## 2026-12-29 — PR #48 merged: post-PR #47 documentation reconciliation

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/48; merged into `main` as `9f984f0583be8b1d03ced9d6d09fb5f66f660cc3`.
- Documentation-only follow-up after runtime PR #47. Reconciled README, ROADMAP, INDEX, TESTING, VERIFICATION, CHANGELOG, DEVELOPMENT_LOG, CLIENT_DEBUG_HUD, AUDIT and repository audit.
- Corrected the HUD verification status from pending to developer-confirmed, and recorded the exact local test/manual evidence and its boundaries.
- No Java source, Gradle configuration, dependencies, platform versions or runtime behavior changed. No Gradle tests rerun; no CI pass claimed.

## 2026-12-29 — PR #47 merged: client Item Instance State debug HUD

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/47; merged into `main` as `80cdfb5163eb974e18783d211d59dd69179f6de4`.
- **Tested head:** `2918747d4374af4b00d09ec39b14c9908cd27c64`.
- Added an opt-in, client-only, read-only F6 HUD for the main-hand ItemStack's locally observed Item Instance State. It shows item registry ID, count, component presence, schema version and item level; empty hand and absent component are explicit.
- HUD is gated by `modulerpg.enableNetworkSmokeTests=true`; no payload, server handler, item mutation, persistent data, dependency or platform version was added.
- Developer confirmed `.\\gradlew.bat clean test` — `BUILD SUCCESSFUL`; `.\\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`; all 12 required GameTests passed.
- Manual client checks: empty hand, iron sword with component absent, Nether Star with component present / schema v1 / level 42, and F6 show/hide. RunClient smoke also recorded F8 mutation 42→43, F9 stale-state rejection and F10 invalid-menu rejection.
- In the runClient test summary, client component receive and shared-container observer cases reported PASSED; this is not described as a new live two-client session. A separate live two-client shared-chest smoke was already confirmed for PR #42.
- `Expected GameTest collection failure` in datapack reload coverage is intentional LKG failure injection; the parent test passed.
- GitHub Actions status/workflow runs for merge commit #47 were absent; no CI pass is claimed. Verification evidence was produced locally on the PR head before merge.

## 2026-12-29 — Full repository audit after PR #43 (main 590232c)

- **Base:** `590232cdf3199f5868062d31cdd933ad78f60249` (PR #43 merge).
- **Scope:** current main, recent PR/merge history, M0 runtime source, tests, Gradle/platform files and documentation/evidence consistency.
- **Findings:** stale current-status blocks remained in README, AGENTS, ROADMAP, AUDIT, VERIFICATION, TESTING and Item Instance State/API notes. They contradicted PR #39–#42 implementation/evidence. Updated status text while retaining historical chronological entries.
- **Source findings:** Item Instance State schema v1 strict Codec rejects unknown schema; network StreamCodec carries item level with schema v1 implicit; server facade checks player/server thread; inventory transaction rollback is bounded to synchronous restorable slots; PR #42 open-container action is development-only and JVM-property gated.
- **Platform:** Minecraft 26.4.1, NeoForge 26.4.1.5-beta, Java 25, Gradle 9.2.1, ModDevGradle 2.0.151; no version changes.
- **Verification:** PR #42 developer-provided `clean test` and `runGameTestServer` passed (12 required GameTests); two-client manual smoke passed. No Gradle command rerun during this documentation audit. No CI status/check runs found for current merge commit.
- **Next:** design and experimentally verify schema migration/unknown-schema recovery before extending persistent state, then complete the Data Pipeline. See `REPOSITORY_AUDIT_2026-12-29.md`.

## 2026-12-28 — PR #38 prepared: full repository audit after PR #37

- **Branch:** `docs/full-audit-after-pr37-2026-12-28`; base `main` `d3ebe070c9b1e2294337ed839b237b072feb7a12`.
- **Scope:** reconcile GitHub PR/merge history through #37; synchronize current status, M0 implementation inventory, test evidence, persistence boundaries and next steps across the project documentation.
- **Architecture clarification:** expand confirmed D-005 to state that singleplayer Integrated Server and multiplayer Dedicated Server execute the same authoritative gameplay path; the client is not the source of truth.
- **Next technical focus:** server-authoritative Item Instance State entrypoint and network synchronization/client projection; validate exact NeoForge 26.4.1.5-beta APIs and test both Integrated Server and Dedicated Server.
- **Verification:** documentation consistency and GitHub diff review only. No Gradle tests/build rerun and no runtime changes are claimed.

## 2026-12-28 — PR #37 merged and repository state reconciled

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/37
- **Merge commit / main SHA:** `d3ebe070c9b1e2294337ed839b237b072feb7a12`; GitHub confirms `merged=true`. The developer fast-forwarded local `main` to this commit and reported a clean `main...origin/main` worktree.
- **Runtime/test scope:** PR #37 adds the player inventory transaction GameTest and drop → ItemEntity → vanilla pickup GameTest. It does not change production runtime behavior, schema, dependencies, Minecraft/NeoForge versions or networking.
- **Automated verification:** developer confirmed `.\\gradlew.bat clean test` and `.\\gradlew.bat runGameTestServer` as `BUILD SUCCESSFUL`; all 10 ModuleRPG GameTests passed (framework: `All 11 required tests passed`).
- **Manual persistence evidence:** two clean dedicated-server stop/restart cycles on the same `run/world` preserved a chest stack (count 5 / level 37) and a player inventory stack (count 2 / level 23). This is manual local smoke evidence, not an automated disk test.
- **Next technical focus:** server-authoritative Item Instance State mutation entrypoint and network synchronization/client projection. Integrated Server (singleplayer) and Dedicated Server (multiplayer) must execute the same server-side rules. Runtime guard and network path are not yet implemented.
- **Audit:** full repository audit requested after PR #37; see `docs/AUDIT.md`. This is an early audit after the PR #34 checkpoint; scheduled next audit remains after PR #44.

Historical PR #37 entries below that describe the PR as open/pending are retained as chronological records and superseded by this merge record.

## 2026-12-28 — PR #37 verification confirmed: player/item lifecycle and disk persistence

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/37
- **Branch:** `test/m0-item-instance-player-drop-persistence-2026-12-28`; PR remains open pending merge. The runtime/test code was locally tested at initial head `60cfc08cd5794343a5cbea3a7f36f8f5443b17f3`; the verification record was then added to the same PR branch in subsequent documentation commits.
- **Automated verification:** developer confirmed `.\\gradlew.bat clean test` and `.\\gradlew.bat runGameTestServer` both finished with `BUILD SUCCESSFUL`. All 10 ModuleRPG GameTests passed; framework summary: `All 11 required tests passed` (10 ModuleRPG tests plus one Minecraft default test).
- **New GameTests:** `m0_item_instance_state_player_inventory_transaction` exercises the production inventory transaction against a ticking survival GameTestPlayer; `m0_item_instance_state_drop_pickup` exercises `Player.drop(..., Prediction.SERVER_ONLY)`, verifies the ItemEntity component, then verifies vanilla pickup restores it to player inventory.
- **Dedicated-server persistence smoke:** manually completed against the same `run/world` world in two restart cycles. First, the server received `save-all` at 22:55:11 and `stop` at 22:55:23, saving players and all dimensions; after the restart/reconnect at 22:56:12, the chest at `(0, 100, 0)` still contained 5 diamonds with `schema_version: 1, item_level: 37` (query at 22:56:44). Second, two diamonds with `schema_version: 1, item_level: 23` were issued to the player at 22:58:05, the world was saved at 22:58:12 and the server stopped at 22:58:16; a new `.\\gradlew.bat runServer` process started at 22:58:27, reached `Done` at 22:58:39, and after reconnect at 22:58:43 the inventory query at 22:58:48 still showed count 2 / level 23. The long-running server task remained active as expected.
- **Evidence boundary:** this is a manual same-world dedicated-server stop/restart observation, not an automated disk-persistence test. It verifies the observed chest and player inventory samples on this local dev setup; it does not prove every container/modded inventory, crash recovery, backup restore, migration, network sync, or production multiplayer deployment.
- **Runtime scope:** PR #37 adds tests and documentation only; no production Java behavior, schema, dependencies, Minecraft/NeoForge version or gameplay behavior changes.
- **Log note:** the later server startup reported inability to delete several shared `run/logs` files while the client process was still active. The server nevertheless started and the persistence queries succeeded. Both client and server were subsequently stopped; do not treat log rotation warnings as evidence of state loss.

The earlier PR #37 entries that describe verification and disk persistence as pending are superseded by this record.

---

## 2026-12-28 — PR #37 opened: player inventory and item-entity lifecycle coverage

- **Branch:** `test/m0-item-instance-player-drop-persistence-2026-12-28`; base `main` `b68282dc938463321ae6b88af05dc17b4c650126`.
- **Scope:** add GameTests for the existing inventory transaction service against a ticking survival `GameTestPlayer` inventory, and for the state-bearing stack through `Player.drop` followed by vanilla item pickup.
- **Persistence smoke:** document a separate dedicated `runServer` stop/restart procedure that checks both a chest-held stack and a player-inventory stack after reopening the same server world. This is a manual verification protocol, not an automated assertion and not yet executed.
- **Verification:** pending developer run of `.\gradlew.bat clean test`, `.\gradlew.bat runGameTestServer`, and the documented dedicated-server restart smoke.
- **Boundary:** GameTest coverage does not itself prove disk-backed restart persistence. No schema, runtime service, networking, migration or gameplay behavior is changed.

---

## 2026-12-28 — PR #35 merged: safe Item Instance State inventory transactions

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/35
- **Branch:** `feat/m0-item-instance-state-inventory-transaction-2026-12-28`.
- **Merge commit / main SHA:** `424d1774f5e1a7655f29f4ac0f3f37c7d7039c3e`; GitHub confirms `merged=true`. Developer fast-forwarded local `main` to `424d177`; `git status --short --branch` reported `## main...origin/main`.
- **Developer verification:** `.\\gradlew.bat clean test` and `.\\gradlew.bat runGameTestServer` both reported `BUILD SUCCESSFUL`.
- **GameTests:** all eight ModuleRPG GameTests passed, including inventory transaction placement, capacity rejection and rollback; framework summary: `All 9 required tests passed` (eight ModuleRPG tests plus one Minecraft default test).
- **Coverage:** multi-stack changed-item placement into an empty slot; merge into an item-and-component-compatible stack; count-one in-place replacement; full-container rejection without mutation; injected commit write failure with touched-slot restoration and `COMMIT_FAILED_ROLLED_BACK` result.
- **Expected diagnostic:** the `Expected GameTest collection failure` log is intentional LKG failure injection in the Item Profile lifecycle test; that parent test passed. Existing deprecation note in `ProfileSnapshotLifecycle` is non-blocking.
- **Boundaries:** transaction service relies on synchronous `Container#setItem` semantics and expects authoritative server-side invocation by its caller; it does not enforce logical-server context. `ROLLBACK_FAILED` remains a serious invariant failure if the container refuses restoration. No disk-backed world restart, dedicated `runServer`, network sync, migration, player UI or gameplay integration is established.

---

## 2026-12-28 — PR #31 merged: Item Instance State container serialization lifecycle

PR #31 — Item Instance State container serialization lifecycle

- PR #31 merged into `main`: https://github.com/JokerDima/ModuleRPG/pull/31
- Merge commit / locally confirmed main HEAD: `30b86fc7561829571545fe89252dd3f5f4888d3e`; working tree clean and synchronized (`main...origin/main`).
- Developer confirmed `.\\gradlew.bat clean test` and `.\\gradlew.bat runGameTestServer`: both `BUILD SUCCESSFUL`.
- Four ModuleRPG GameTests passed: `m0_item_instance_state_container_save_load`, `m0_item_instance_state_stack_lifecycle`, `m0_item_profile_datapack_reload_lifecycle`, `m0_item_profile_initial_empty_catalog_publication`. Framework summary: `All 5 required tests passed`.
- The LKG `Expected GameTest collection failure` log is intentional injection; the parent Item Profile lifecycle test passed.
- A strict 32-bit integer Codec now rejects fractional and overflow values for `schema_version` and `item_level`, while accepting integral numeric values; JVM suite passed.
- Container GameTest verifies chest BlockEntity serialization/recreation via NeoForge BlockSnapshot, in-world restoration, partial extraction, remainder state, and transfer to another container.
- Evidence boundary: no disk-backed chunk/world save, process shutdown, or world reopen was tested. Network sync, schema migration, unique identity, and gameplay effects remain unimplemented/unverified.

**Verification details:** strict integer Codec compile correction was applied on the PR branch after the first compile attempt failed due to generic lambda incompatibility in `Codec.of`. The replacement anonymous Codec compiled and passed the full local test commands. Earlier “PR #31 opened / verification pending” entry below is retained as historical context and superseded by this merge record.

## 2026-12-28 — PR #31 открыт: Item Instance State container serialization lifecycle

- **Branch:** test/m0-item-instance-state-container-persistence-2026-12-28; base main 7499a5daaaaf1b1990e6d17b1180e7edfb1c49d7.
- **Scope:** расширен GameTest до vanilla chest BlockEntity: state-bearing stack помещается в инвентарь, сериализуется через NeoForge BlockSnapshot, восстанавливается в GameTest world, затем частично извлекается и переносится в другой контейнер. Проверяются component, item type и count на каждом шаге.
- **Codec tests:** добавлены wrong field types, fractional item level и верхняя граница Integer.MAX_VALUE.
- **Verification:** локальные clean test и runGameTestServer для PR #31 ещё не запускались.
- **Ограничение:** это BlockEntity/container serialization round-trip, не запись region/chunk данных на диск и не restart/reopen мира. Disk-backed persistence остаётся отдельной задачей.
- **PR:** pending creation/verification.

## 2026-12-28 — PR #30 merged: Item Instance State Data Component

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/30
- **Merge commit:** 7499a5daaaaf1b1990e6d17b1180e7edfb1c49d7.
- **Verification confirmed by developer:** .\\gradlew.bat clean test — BUILD SUCCESSFUL; .\\gradlew.bat runGameTestServer — BUILD SUCCESSFUL.
- GameTests m0_item_instance_state_stack_lifecycle, m0_item_profile_datapack_reload_lifecycle, and m0_item_profile_initial_empty_catalog_publication all PASSED; framework reported All 4 required tests passed.
- The injected Expected GameTest collection failure remains intentional LKG coverage, not a failed test.
- Disk-backed world restart persistence, network synchronization, migration and gameplay integration remain unverified.

## 2026-12-28 — PR #30 открыт: Item Instance State Data Component prototype

- **Branch:** `feat/m0-item-instance-state-component-2026-12-28`; base main `27c4f2576b4498e320ce96b73d1e0dc7f523c90c`.
- **Runtime:** typed `ItemRpgInstanceState` schema v1 with provisional positive `item_level`; persistent `modulerpg:item_instance_state` Data Component registered through `DeferredRegister.DataComponents`.
- **Tests added:** JVM Codec constraints/round-trip; GameTest for attach/read, copy, split, component compatibility, registry-aware ItemStack Codec round-trip and vanilla absence.
- **API research:** exact NeoForge `26.4.x` upstream commit `025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d` confirms `createDataComponents`, `registerComponentType`, persistent Codec, and registry-aware `ItemStack.CODEC` usage. Source references are in `NEOFORGE_API_VERIFICATION.md`.
- **Verification:** no local compile/JVM/GameTest result yet; owner run is pending. No disk-backed restart persistence or network sync is claimed.
- **Scope:** no dependencies, Minecraft/NeoForge versions, combat behavior, generation, UUID, or client UI changes.

## 2026-12-28 — PR #28 merged: Item Instance State contract

- **Branch:** `docs/m0-item-instance-state-contract-2026-12-28`; base main `5e476150cc09abe9b79f5be46dca60b762c3b56d`.
- **Изменения:** новый `docs/ITEM_INSTANCE_STATE.md`; согласование профильных документов по identity, ItemStack/Data Components, stack lifecycle, schema/migration и roadmap.
- **PR:** https://github.com/JokerDima/ModuleRPG/pull/28
- **Merge commit / main SHA:** `9cc2c3bf33d5d180fadc1af249f5bbb97fa44182`; GitHub подтвердил `merged=true`, `main` указывает на этот commit.
- **Локальная синхронизация:** ожидает подтверждения разработчика.
- **Границы:** Java, Gradle, зависимости, platform versions и runtime не менялись; сборка/GameTests не запускались и не требуются для docs-only изменения.

# ModuleRPG — журнал разработки и проверок

Хронологический журнал событий между полными аудитами. Новые записи добавляются сверху; старые записи не удаляются и не переписываются. Если обнаружено уточнение, добавляется новая запись со ссылкой на исходную.

## 2026-12-28 — PR #26 открыт: typed Item Definition and validation slice

- **Branch:** `feat/m0-item-definition-validation-2026-12-28`; base main `321bd06571d1358251e06c454cdb7693ae289247`.
- **Состав:** отдельные ID value types, ItemRpgDefinition Codec model, structured diagnostics, pure validator для duplicate IDs/unresolved item references, constructor-level ItemRpgProfile invariants и JVM tests.
- **Проверка (впоследствии подтверждена):** `clean test` и `runGameTestServer` завершились `BUILD SUCCESSFUL`; оба ModuleRPG GameTests прошли. Подробности и merge зафиксированы отдельной записью ниже.
- **Границы:** нет loader, registry registration, persistence, Instance State, merge, provenance, network или gameplay effects.

## 2026-12-28 — PR #26 merged: typed Item Definition and validation slice

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/26
- **Branch:** `feat/m0-item-definition-validation-2026-12-28`; base `main` `321bd06571d1358251e06c454cdb7693ae289247`.
- **Merge commit / main SHA:** `fe982948fd0a4c64bcb4920ab7fe78992ac82354`; GitHub подтвердил `merged=true`, локальный `main` fast-forwarded до того же SHA и чист (`main...origin/main`).
- **Локальная проверка:** `.\gradlew.bat clean test` — `BUILD SUCCESSFUL`; `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- **GameTests:** `m0_item_profile_datapack_reload_lifecycle` — PASSED; `m0_item_profile_initial_empty_catalog_publication` — PASSED; framework сообщил `All 3 required tests passed`.
- **Ожидаемая диагностика:** `IllegalStateException: Expected GameTest collection failure` — намеренная failure injection для проверки LKG в lifecycle GameTest; сам тест завершился PASSED, предыдущий snapshot был сохранён.
- **Состав:** `RpgDefinitionId`, `RegistryObjectId`, `ItemRpgDefinition` + Codec, structured diagnostics, immutable `ValidationResult`, pure validator для duplicate IDs/unresolved item references, constructor-level `ItemRpgProfile` invariants и JVM tests.
- **Границы:** нет datapack registry/loader, registry registration, multi-source merge, persistence, Item Instance State, migration, network, localization UI или gameplay consumer. Существующий Item Data Map → per-server snapshot lifecycle не менялся.

## 2026-12-28 — PR #25 merged: полный аудит и журнал разработки

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/25
- **Merge commit:** `321bd06571d1358251e06c454cdb7693ae289247`.
- **База аудита:** PR #24 / `473638a81039c7d09dc498aa00b4ca67a4dcaf59`.
- **Изменения:** синхронизация README/AUDIT/ROADMAP/TESTING/VERIFICATION и проектных правил; добавлен этот журнал; новая контрольная точка полного аудита.

## 2026-12-28 — Полный аудит PR #24

- **База:** `main` SHA `473638a81039c7d09dc498aa00b4ca67a4dcaf59`; PR #24 merged; локальная рабочая копия чистая и синхронизирована.
- **История после PR #20:** PR #21 docs sync, PR #22 M0 data contract baseline, PR #23 Codec tests, PR #24 initial empty publication-path GameTest.
- **PR #23 verification:** `clean test` — BUILD SUCCESSFUL; production Codec constraints покрыты unit tests.
- **PR #24 verification:** `clean test` — BUILD SUCCESSFUL; `runGameTestServer` — BUILD SUCCESSFUL; `m0_item_profile_datapack_reload_lifecycle` и `m0_item_profile_initial_empty_catalog_publication` — PASSED; framework сообщил `All 3 required tests passed`.
- **Наблюдение:** в логе PR #24 ожидаемая `IllegalStateException: Expected GameTest collection failure` относится к намеренной LKG failure injection PR #20; тест прошёл.
- **Точная граница:** PR #24 empty publication test очищает per-server store, вызывает production initial-publication entry point с пустым collector, проверяет revision 1 и восстанавливает исходный snapshot. Он не изменяет Data Map resources и не доказывает fresh server boot с реально пустым effective Data Map.
- **Аудит:** код M0, Gradle/platform baseline, документация и GitHub PR history сверены. Не обнаружено открытых PR; CI workflow в текущем дереве не обнаружен. Dedicated `runServer`, CI, полный resource reload failure и полноценный Data Pipeline остаются непроверенными/нереализованными.
- **Следующий этап:** типизированный Definition/Profile/Instance vertical slice с ID/value/validation/diagnostics и unit tests; Scanner, multi-source merge, persistence и GUI пока вне scope.

## 2026-12-28 — PR #24 merged

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/24
- **Merge commit:** `473638a81039c7d09dc498aa00b4ca67a4dcaf59`
- **Локальная синхронизация:** `git switch main`, `git pull --ff-only origin main`; статус `main...origin/main`, чисто; HEAD совпал с merge commit.
- **Изменения:** initial-publication entry point и GameTest empty collector publication; обновлены TESTING/M0 notes/CHANGELOG.

## 2026-12-28 — PR #24 verification

- **Ветка:** `test/m0-initial-empty-profile-publication-2026-12-28`.
- **Команды:** `.\gradlew.bat clean test` и `.\gradlew.bat runGameTestServer`.
- **Результат:** обе BUILD SUCCESSFUL; оба ModuleRPG GameTests PASSED; all 3 required framework tests passed.
- **Существенное уточнение:** initial-empty test — проверка production publication path после очистки store, а не отдельный пустой effective Data Map boot fixture.

## 2026-12-28 — PR #23 merged

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/23
- **Merge commit:** `dc6cd45d3cedd53f2809c08c2bb13a29678ae8a7`.
- **Изменения:** JVM tests production ItemRpgProfile Codec; `clean test` — BUILD SUCCESSFUL.

## 2026-12-28 — PR #22 merged

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/22
- **Merge commit:** `20865a0eebf60b9ec95911835f44e9d388e5d8b1`.
- **Изменения:** документационный baseline registry/definition IDs, schema versioning, typed Codec, validation, stable diagnostics и provenance.

## 2026-12-28 — PR #21 merged

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/21
- **Merge commit:** `cf1967c8f79109e8f7283c584f809c6bab4b9542`.
- **Изменения:** синхронизация документации после PR #20 и правило полного аудита каждые 10 merge.

## Правило добавления записей

После каждого существенного PR добавлять запись с branch/PR, merge SHA, изменёнными файлами/компонентами, командами и фактическими результатами, а также явными ограничениями теста. До merge можно фиксировать событие как pending, затем отдельной записью подтверждать merge и тесты. Не выдавать ожидаемую тестовую ошибку за сбой, если итоговый тест PASSED; одновременно не скрывать её назначение.


## PR #33 — controlled Item Instance State mutation (verification pending)

- Add a typed mutation result with explicit rejection reasons.
- Add a controlled item-level adjustment operation. All validation and overflow checks occur before stack mutation.
- A successful operation changes exactly one item. If the source stack contains multiple items, one item is split and receives the new state while the remainder retains its original state.
- Rejected operations leave the source stack and component unchanged. Covered rejection cases include empty source, missing state, zero delta, level below one and integer overflow.
- Add a GameTest covering multi-item isolation, single-item mutation, component compatibility and failure atomicity.
- **Verification pending:** local compile, JVM tests and GameTests have not yet been run for this PR.
- Scope excludes inventory-slot replacement/transaction orchestration, network synchronization, progression rules, migration and gameplay effects.


## 2026-12-28 — PR #33 merged: controlled Item Instance State mutation

- PR: https://github.com/JokerDima/ModuleRPG/pull/33
- Merge commit: `9c3e2e45f5508e5923eb740a02ffd90ca7ae3874`; GitHub confirms `merged=true`. Developer fast-forwarded local main; `git status --short --branch` reported `## main...origin/main` and HEAD `9c3e2e4`.
- Developer confirmed `.\\gradlew.bat clean test` and `.\\gradlew.bat runGameTestServer`: both `BUILD SUCCESSFUL`.
- Five ModuleRPG GameTests PASSED, including `m0_item_instance_state_mutation_lifecycle`; framework reported `All 6 required tests passed` including one Minecraft default test.
- The LKG `Expected GameTest collection failure` is intentional injection in the Item Profile lifecycle test; the test itself PASSED.
- Mutation service splits one item from multi-stack before changing state; rejection cases preserve source count/component. Caller still owns safe placement of changed stack and remainder.
- **Evidence boundary:** no inventory transaction/rollback, disk-backed restart persistence, network sync, migration or gameplay integration is claimed.

## 2026-12-28 — PR #34 full repository audit

- Base: `9c3e2e45f5508e5923eb740a02ffd90ca7ae3874` (PR #33 merge). Full audit checkpoint established by PR #25 after PR #34 inclusive.
- Reconciled M0 implementation and verification evidence through PR #33. See `AUDIT.md` for current implementation inventory, test matrix, evidence limits and next-step recommendation.
- Documentation-only change; no runtime/build/platform changes and no new test run claimed.


## 2026-12-28 — PR #35 opened: Item Instance State inventory transaction

- **Branch:** `feat/m0-item-instance-state-inventory-transaction-2026-12-28`; base `main` `7e496b6e03c5eec8c2848b3b426b984e3832fedc`.
- **Runtime:** added a container transaction service that plans the changed stack and destination on copies before writing live slots. A count-one source is replaced in place; a multi-item source keeps its old-state remainder and places the changed item into a compatible stack or empty slot.
- **Failure handling:** no-capacity and slot-policy rejections occur before mutation. Commit exceptions trigger restoration of the touched slot snapshots; result distinguishes successful rollback from rollback failure.
- **GameTests added:** empty-slot placement, compatible-stack merge, count-one replacement while other slots are occupied, full-inventory rejection with unchanged stacks, and injected source-slot commit failure with destination rollback.
- **Verification:** pending developer run of `clean test` and `runGameTestServer`. No compile or runtime success is claimed yet.
- **Boundary:** transaction relies on synchronous `Container#setItem` slot semantics and is intended for authoritative server-side callers. A reported `ROLLBACK_FAILED` means the container refused restoration; callers must treat that as a serious invariant failure. No player inventory UI, networking, migration, disk-backed restart persistence or gameplay effect is included.


## 2026-12-29 — PR #39 branch: server-authoritative Item Instance State and network component sync (verification pending)

- **Branch:** `feat/m0-server-authoritative-instance-state-2026-12-29`; based on `main` `49ceac028041eaaf50fb70ac5e994e341c9e50d3`.
- Added a public player-inventory facade that rejects a missing player and calls outside the owning Minecraft server thread. Low-level ItemStack mutation and Container transaction primitives are package-private, so gameplay integrations in other packages cannot bypass the facade.
- Registered the Item Instance State Data Component with a network StreamCodec through NeoForge's `networkSynchronized` builder API. The current wire payload carries the item level; schema v1 is implicit. Any future schema/wire change must explicitly revise this contract.
- Mutation preparation now builds detached changed/remainder copies before any live inventory slot is changed.
- Rollback read-back exceptions are caught and reported as `ROLLBACK_FAILED` rather than escaping the transaction method.
- Added JVM StreamCodec round-trip/invalid-level tests and extended GameTests for facade use, detached mutation preparation and rollback read failure.
- **Verification pending:** no local `clean test`, `runGameTestServer`, integrated-client synchronization or dedicated-server test has yet been reported for this branch. No compile/runtime success is claimed.
- **Evidence boundary:** the StreamCodec unit test verifies wire encode/decode only. Actual server-to-client component update and late-join synchronization still require client-capable integration verification. The facade currently exposes player-inventory mutation only. Container rollback remains bounded to synchronous slot-based containers whose touched slot contents can be restored; arbitrary third-party Container side effects are not guaranteed atomic.


## 2026-12-29 — PR #39 automated verification confirmed; client sync smoke remains open

- **PR:** https://github.com/JokerDima/ModuleRPG/pull/39
- **Branch:** `feat/m0-server-authoritative-instance-state-2026-12-29`; based on main `49ceac028041eaaf50fb70ac5e994e341c9e50d3`.
- **Developer-provided local verification:** `.\\gradlew.bat clean test` — `BUILD SUCCESSFUL`; `.\\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- **GameTests:** all 11 ModuleRPG tests PASSED; framework summary: `All 12 required tests passed` (11 ModuleRPG tests plus one Minecraft default test).
- **New PR #39 coverage passed:** StreamCodec round-trip and invalid non-positive decoded level; player inventory mutation through the public server facade and null-player rejection; detached mutation preparation preserving the original source; rollback read-back exception mapped to typed `ROLLBACK_FAILED`.
- **Regression coverage passed:** inventory placement/capacity/rollback, player drop/pickup, ItemStack lifecycle, container save/load and Item Profile Data Map lifecycle.
- **Expected log:** `Expected GameTest collection failure` is intentional LKG failure injection; `m0_item_profile_datapack_reload_lifecycle` itself reports PASSED.
- **Evidence boundary:** compilation, JVM tests and headless GameTests are verified. The StreamCodec test does not prove live server-to-client component synchronization, late-join synchronization or integrated-client behavior. Those remain open for a client-capable smoke test. No actual client sync success is claimed.
- **Code correction history:** the initial facade used unavailable ServerPlayer accessors (`serverLevel()`, then `getServer()`); the final compiling implementation obtains the server from the player's `ServerLevel`. The final source is verified by the successful developer build above.


## 2026-12-29 — PR #40 live client synchronization smoke confirmed

- **Branch:** `test/m0-instance-state-client-sync-2026-12-29`, stacked on PR #39.
- **Automated checks on the current branch:** `clean test` and `runGameTestServer` both `BUILD SUCCESSFUL`; all 11 ModuleRPG GameTests passed (`All 12 required tests passed` in the framework summary).
- **Live smoke:** dedicated server `/modulerpg syncprobe` created a level-42 Nether Star in slot 35; client receive test PASSED; after moving the item to slot 34, slot-move test PASSED.
- **Reconnect:** after disconnect/reconnect with the same player and retained item, both client tests PASSED again.
- **Evidence boundary:** real network observation is confirmed for one client's own player inventory, reconnect path and persistence across a full dedicated-server restart. A second distinct client, shared-container observation and modified-client packet-forgery resistance remain untested.
- **Repository state:** PR #39 merged into `main` (merge commit `bf9278e6c9cbbc70253b2dee6e8fecf9ed09489a`). PR #40 remains open and is retargeted to `main`.


## 2026-12-29 — PR #39/#40: server authority и real-client synchronization

### PR #39 — merged
- Merge commit: `bf9278e6c9cbbc70253b2dee6e8fecf9ed09489a`.
- Добавлен публичный `ItemRpgInstanceStateServerService.adjustPlayerInventoryItemLevel`.
- Добавлены null/ServerLevel/server-thread guards; низкоуровневые mutation/transaction services package-private.
- Добавлен `ItemRpgInstanceState.STREAM_CODEC` и регистрация Data Component через `networkSynchronized`.
- Подготовка detached ItemStack copies предшествует live inventory writes; rollback read-back failure возвращает typed `ROLLBACK_FAILED`.
- Разработчик подтвердил `clean test` и `runGameTestServer` — BUILD SUCCESSFUL; 11 ModuleRPG GameTests, framework All 12 required tests passed.

### PR #40 — merged
- Merge commit / текущий main: `58e43706d5d1bb004baf1b733d3d4b7f102bba99`.
- Добавлен opt-in development-only `/modulerpg syncprobe` и client-only observer tests.
- Разработчик подтвердил automated checks: `clean test`, `runGameTestServer` — BUILD SUCCESSFUL; 11 ModuleRPG GameTests, framework All 12 required tests passed.
- Ручной dedicated-server/client smoke подтвердил level 42 update, move slot 35→34, same-player reconnect и полную остановку/перезапуск обоих процессов с сохранением компонента в player inventory.

### Evidence boundaries / next step
Проверен один игрок и его собственный inventory. Не проверены два независимых клиента, shared-container observation, malicious packet forgery, creative injection или общая anti-cheat граница. Следующий технический этап — validated client intent/action path и two-client synchronization smoke. Документационный аудит после PR #40 выполнен отдельным PR.


## 2026-12-29 — Historical checkpoint: PR #42 merged (validated container action and two-client synchronization)

> Historical main-at-merge checkpoint: `d464aaa`. PR #43 and the repository audit PR #44 follow this point.

- **PR:** [#42](https://github.com/JokerDima/ModuleRPG/pull/42), merged into `main`.
- **Merge commit / current main at merge:** `d464aaa1ee88ecea7c21613b7534c35bda22f250`.
- **Verified head:** `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`; local and origin branch SHAs matched and the working tree was clean before merge.
- **Automated checks (developer-confirmed on that exact head):** `.\\gradlew.bat clean test` — BUILD SUCCESSFUL; `.\\gradlew.bat runGameTestServer` — BUILD SUCCESSFUL; all 12 required GameTests passed. The `Expected GameTest collection failure` log is intentional failure injection in the LKG datapack reload test; the GameTest itself passed.
- **Two-client smoke:** both clients opened the same chest. F9 was rejected with `STALE_STATE` before mutation; F8 applied `menuSlot=0, containerSlot=0, level 42 -> 43`; F9 was rejected again with `STALE_STATE`; F10 was rejected with `INVALID_MENU_SLOT` for slot 999.
- **Observer:** `m0_item_instance_state_second_client_observes_shared_container_action` reported PASSED on the observing client.
- **Implementation boundary:** the request carries only menu slot and observed level; server derives sender from `IPayloadContext.player()`, resolves current menu/container/slot and computes the new level server-side. The whole path is gated by `modulerpg.enableNetworkSmokeTests=true`.
- **GitHub checks:** no GitHub Actions check runs were present for this commit; automated results above are local developer-provided results, not CI.
- **Evidence boundary:** this proves the narrow development-only action and vanilla shared-chest observer flow. It does not prove arbitrary modified-client resistance, creative-mode injection protection, universal anti-cheat, or atomicity for arbitrary third-party containers.
- **Documentation synchronization:** this entry accompanies the documentation audit PR based on the merged `main`.


## 2026-12-29 — Client Item Instance State Debug HUD prototype

- Added an isolated client-only overlay in `dev.modulerpg.client.debug.ItemInstanceStateDebugHud`.
- F6 toggles the overlay; it reads the local player's main-hand ItemStack and displays item registry ID, count, component presence, schema version and item level.
- The overlay is gated by the existing `modulerpg.enableNetworkSmokeTests=true` JVM property and is read-only: no payload, mutation or server-side code was added.
- The displayed state is explicitly client-observed, not server-confirmed. Compare it with server logs when checking a server-side mutation.
- **Verification pending:** no compile, GameTestServer or live-client result is claimed for this prototype yet. See `docs/CLIENT_DEBUG_HUD.md`.


## 2026-12-29 — PR #50 started: world Item Profile Overrides

- User approved the first Data Pipeline vertical slice: world-scoped Item Profile Overrides layered over effective NeoForge Item Data Maps.
- Working branch: feat/world-item-profile-overrides, based on main checkpoint a019ea35ac23d8221860a870b8bcbbcdd0ec5679.
- Scope: schema-v1 JSON loader, strict document parsing, record-level validation/diagnostics, field-level merge, immutable snapshot diagnostics, startup/reload integration, unit tests and GameTest.
- Storage path: <world>/data/modulerpg/item_profile_overrides.json.
- Verification is pending. No build/test result is claimed at branch preparation time.

## 2026-12-29 — PR #50 local verification and final hardening

- Developer confirmed `.\gradlew.bat clean test`: `BUILD SUCCESSFUL`, 6 actionable tasks.
- Developer confirmed `.\gradlew.bat runGameTestServer`: all 13 required GameTests passed.
- Dedicated server startup loaded the world override and logged diamond sword `base_damage=12.0`, inherited `attack_speed=1.6`, and iron sword `base_damage=6.0`.
- While the server remained online, editing diamond sword damage to 15.0 then issuing `/reload` published snapshot revision 3 with 15.0.
- Replacing the file with `{"schema_version":1,"overrides":{}}` then issuing `/reload` published revision 4 and restored base damage 7.0.
- Malformed-document LKG retention was exercised by the automated GameTest; the manual dedicated-server run did not separately inject malformed JSON.
- Final code hardening changes the optional-file guard from `Files.exists` to `Files.notExists`, so an indeterminate existence check is not treated as an absent override file.
- At this historical checkpoint PR #50 was still open. No GitHub Actions runs/status checks were present; no CI success was claimed. The later merge is recorded below.


## 2026-12-29 — PR #50 final-head verification completed

- Developer synchronized `feat/world-item-profile-overrides` to `edba4870137a69e44ac4c8007659dd56bb020a86`.
- Final-head `.\\gradlew.bat clean test` completed with `BUILD SUCCESSFUL`.
- Final-head `.\\gradlew.bat runGameTestServer` completed with `BUILD SUCCESSFUL`; all 13 required tests passed, including all 12 named ModuleRPG tests.
- The intentional malformed-JSON LKG failure injection logged the expected parse exception; `m0_item_profile_world_override_reload_lkg` passed and the prior snapshot was retained.
- This is local developer-confirmed evidence, not a GitHub Actions CI result. At the time of this entry the PR was still awaiting merge; the final merge is recorded in the later entry.

## 2026-12-29 — PR #50 merged: world-scoped Item Profile Overrides

- PR #50 merged into `main` as `02c7b08f47c5144cab698496f64020b90adec3be`; tested PR head was `5c3385897ddc06093be1a326c8626e2e6db33981`, with final code verification on `edba4870137a69e44ac4c8007659dd56bb020a86`.
- Implemented schema-v1 world-local Item Profile Overrides at `<world>/data/modulerpg/item_profile_overrides.json`, layered over effective NeoForge Item Data Maps.
- Developer-confirmed on `edba487`: `.\\gradlew.bat clean test` and `.\\gradlew.bat runGameTestServer` both completed BUILD SUCCESSFUL; all 13 required GameTests passed.
- Dedicated-server smoke confirmed startup loading (diamond sword damage 12.0, inherited attack speed 1.6, iron sword 6.0), live `/reload` update to 15.0, and valid empty-document reversion to base 7.0.
- Malformed-document LKG retention is covered by the passing GameTest; it was not separately injected in the manual dedicated-server session. A separate process restart after editing the override was not recorded.
- Four docs-only commits followed the tested code head; no runtime code changed after local automated verification.
- No GitHub Actions check run or status was present for PR #50; these are local developer-provided results, not CI.
- Remaining scope: this is not the full Data Pipeline, general multi-source merge, Generated/Review workflow, Scanner/Classifier, Formula Engine or gameplay integration.


## 2026-12-29 — PR #52 implementation started: datapack Item Definition loader

- Created branch `feature/datapack-item-definition-loader` from main `0642bbd309741c4331926a339b63853f0c37c0f0`.
- Added a retained server reload listener, immutable per-generation Definition catalog, typed Codec decode, strict known-field checks, resource-ID/JSON-ID equality, per-resource diagnostics and semantic item-reference validation using the existing Definition validator.
- Added JVM tests for valid definitions, multiple definitions targeting one item, unresolved item references, ID mismatch, unknown fields, invalid shapes/values, empty catalog and deterministic diagnostics.
- Updated pipeline/API/testing/verification/roadmap docs with the implementation contract and unverified status.
- **Not yet verified:** no Gradle compilation/test, GameTest or live datapack reload has been run on this branch. Opened draft [PR #52](https://github.com/JokerDima/ModuleRPG/pull/52); nothing has been merged.

## 2026-12-30 — Item Instance Identity & Generation Model baseline

- Зафиксировано согласованное направление per-ItemStack RPG Definition assignment и уникального Instance ID.
- Описан единый typed numeric-generation mechanism с CENTERED_RANGE, FIXED_RANGE и RANGE_OFFSET, применяемыми независимо для каждого параметра.
- Разделены generation range, stored stat interval и combat roll range; описаны модификаторы, пересекающиеся диапазоны редкости и persistence generated facts.
- Добавлен [ITEM_INSTANCE_GENERATION_MODEL.md](ITEM_INSTANCE_GENERATION_MODEL.md); обновлены README, INDEX, ROADMAP, DECISIONS и DATA_PIPELINE.
- Это документационный PR. Runtime, schema migration, generation engine и gameplay effects не реализованы и не проверены.


## 2026-12-30 — Data-driven stat resolution and rebalance direction

- Зафиксировано разделение фундаментальных переиспользуемых механик и конкретных typed Stat/Effect Definitions.
- Добавлены логические каталоги терминов, типов урона, механик, характеристик, эффектов/статусов, действий/триггеров, редкостей, аффиксов/суффиксов и формул; физическая DB/SQL реализация не предполагается.
- Описаны dependency graph, Stat Resolver, производные effective stats и ограниченный revision-based cache.
- Зафиксирован выбор scope изменения баланса: только новые генерации или существующие экземпляры; для существующих — preview, validation, approval и audit request.
- Разделены dynamic formula/rules update и реальная persisted-instance migration. Добавлен [BALANCE_RULES_AND_REBALANCE.md](BALANCE_RULES_AND_REBALANCE.md).
- Документационный change only; runtime и проверки не выполнялись.


## 2026-12-30 — Repeat architecture audit and PR #54 corrections

- Rechecked GitHub main HEAD `f9911d611c85feb63175544c0d939f698f006d9b`, PR #54 state/head and changed-file list.
- Inspected current source data models for Item Definition, Item Profile, Item Instance State and loaders; confirmed schema v1 still stores only provisional item level and no per-item identity.
- Reviewed generation, balance, Formula Engine, Data Pipeline, Item Instance State, README, Roadmap and decision records for contradictory or underspecified claims.
- Corrected the balance contract: Formula Engine remains the single evaluator; Stat Resolver is orchestration; two user-facing rebalance scopes map to generation/formula/schema technical classes; new-only requires old rule retention; formula-only apply-to-all need not rewrite ItemStacks; persisted-fact changes require migration.
- Added blocking identity/stack count and split/merge questions; clarified conversion and catalog boundaries; corrected arithmetic examples.
- Added [ARCHITECTURE_REVIEW_2026-12-30.md](ARCHITECTURE_REVIEW_2026-12-30.md).
- Documentation-only. No Gradle build, unit tests, GameTests or runtime smoke were run. No CI pass is claimed.


## 2026-12-30 — D-092 confirmed: individualized RPG items are non-stackable

- User confirmed every individualized RPG Item Instance must occupy a separate ItemStack with `count = 1`.
- Different instances never stack together, even if their definitions and all generated/effective parameters are identical; identity is not inferred from value equality.
- Ordinary non-individualized ItemStacks remain stackable.
- Updated DECISIONS, Item Instance State, generation model, architecture review, README, Roadmap and audit. The previous count>1 identity blocker is closed.
- Runtime schema/behavior is unchanged; no code or tests were added/run. Creation, clone and mutation-boundary enforcement remain future implementation requirements.


## 2026-12-30 — Consolidated RPG systems design

- Rechecked repository main after PR #54; GitHub confirmed PR #54 was merged at `34794bd3e4752ec776f087fe828640257bb4fd41`.
- Consolidated available project discussion context and repository architecture into [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md).
- Recorded independent Item Level/Rarity/Quality axes; hidden Mastery; basic/deep Identification; Item Level progression cap direction; Echo chance vs power retention; provisional elemental interactions; typed Control Resistance; bounded affix/suffix synergies; deterministic passive progression vs Mutagens; and a separate monster modifier generator.
- Added decision directions D-093—D-102 and open questions Q-038—Q-051; reconciled older SPEC wording where it could be read as conflicting.
- Documentation only. No runtime code, Gradle build, tests or gameplay smoke were run. No CI result is claimed.


## 2026-12-30 — PR #55 merged and main reconciled

- PR #55 `docs: consolidate RPG systems master design` merged successfully.
- Merge commit: `d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1`; current main HEAD after PR #56: `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74`.
- PR #55 added the cross-system master design and synchronized README, INDEX, SPEC, DECISIONS, ROADMAP, AUDIT, CHANGELOG, and relevant profile-document pointers.
- Post-merge GitHub verification: PR state closed, `merged=true`, main ref points to the merge SHA. Combined status has zero entries and check-runs count is zero; CI pass is not claimed.
- No runtime source/build configuration changed in PR #55. No Gradle build, unit tests, GameTests or gameplay smoke were run after merge.
- Follow-up documentation reconciliation updates current-main pointers and preserves prior test evidence as historical evidence for the exact tested code heads.


## 2026-12-30 — PR #56 merged; repository checkpoint updated

- PR #56 merged successfully; merge commit/current `main`: `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74`.
- The PR reconciles documentation after PR #55; 9 documentation files changed, with no runtime source or build configuration changes.
- Post-merge GitHub check-runs count is zero and combined status has zero entries. No CI success is inferred.
- No local Gradle build, unit tests, GameTests or runtime smoke were executed after merge.
- Historical PR #52 runtime evidence remains bounded by its tested code head; it is not evidence of a fresh test on current main.


## 2026-12-30 — PR #57 merged; current-main source audit

- PR #57 merged as `405e1a1fc620d32b50d82ca51eac084545a72128`; current `main` points to the merge commit.
- Added [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md), a read-only audit of current source and architecture boundaries.
- Confirmed three separate M0 paths: effective Item Profile snapshots, datapack Item Definition catalog, and provisional Item Instance State v1. They are not yet a production generated-item pipeline and have no joined Definition-to-Instance consumer.
- Identified a critical M1 migration boundary: D-092 count-one individualized identity is not implemented. Current no-ID prototype and tests still support multi-count state-bearing stacks and compatible-stack merges; those are legacy prototype semantics, not the future individualized item contract.
- No runtime code changed and no Gradle/unit/GameTest/runtime checks were run. Existing PR #52 evidence remains historical and scoped to its exact tested code head.


## 2026-12-30 — Item Update Pipeline design captured

- Reconciled current repository state after PR #59 merge at `fc053c9b6206dd8936845d449da4adb1f3b0704a`.
- Recorded user-confirmed balance revision, request/response, retry, availability, startup and UUID-conflict rules as D-116—D-122.
- Added [ITEM_UPDATE_PIPELINE_DESIGN.md](ITEM_UPDATE_PIPELINE_DESIGN.md) with architecture boundaries, operation ordering, persistence ownership, retry policy, crash-consistency risks and a layered acceptance-test matrix.
- Added technical baselines B-051—B-058 and open questions Q-061—Q-072. In particular, queue/ItemStack atomicity and crash-safe idempotency remain unresolved and must be proven before implementation.
- Source audit confirms current M0 Item Instance State has no UUID or balance revision; no update queue exists. Existing legacy multi-count/split/merge tests must not be mistaken for D-092 coverage.
- Documentation only. No Java source, test source or Gradle configuration changed. No Gradle/JUnit/GameTest/runtime command was executed in this environment; no new test result or CI pass is claimed.


## 2026-12-30 — PR #60 local M0 baseline verification

- На ветке `docs/item-update-pipeline-design`, exact tested commit `f645df8986a5fc8330f14ccef89050c946d47d12`, разработчик выполнил `.\gradlew.bat clean test` и `.\gradlew.bat runGameTestServer`; обе команды завершились `BUILD SUCCESSFUL`.
- GameTestServer сообщил `All 13 required tests passed`; summary перечисляет 12 именованных ModuleRPG M0 tests, все Passed.
- Подробный протокол, включая ожидаемую malformed-JSON failure injection в LKG test и ограничения evidence, добавлен в [LOCAL_BASELINE_VERIFICATION_2026-12-30.md](LOCAL_BASELINE_VERIFICATION_2026-12-30.md).
- Это local baseline M0, не тестирование Item Update Pipeline/M1. CI pass не заявляется; Gradle 10 deprecation warning остаётся неисследованным.
- PR #60 остаётся documentation-only: runtime и test source не менялись.



## 2026-12-30 — Item Update Pipeline crash-consistency design

- Added [ITEM_UPDATE_CRASH_CONSISTENCY.md](ITEM_UPDATE_CRASH_CONSISTENCY.md), a design analysis of the independent ItemStack and world-journal persistence boundary.
- Recorded crash windows, including the decisive case where the journal acknowledgement becomes durable before the ItemStack's new component.
- Compared three architecture options: SavedData journal + ItemStack receipt; redo journal retaining recovery state; transactional canonical store (e.g. SQLite) with ItemStack projection.
- Recommended investigating the least invasive SavedData option first, but only accepting it after exact target-version save-lifecycle inspection and deterministic abrupt-crash injection. If no durable barrier is demonstrated, an explicit architecture choice is required.
- Added per-item operation sequence/idempotency semantics, an acceptance/crash-injection matrix, external-side-effect boundary and open decisions CC-01—CC-05.
- Updated ITEM_UPDATE_PIPELINE_DESIGN, DECISIONS, M1_DESIGN_WORKSPACE, ROADMAP, INDEX and README.
- Documentation-only. No Java/runtime/test source changed; no tests were run. No persistence backend is selected and crash consistency remains open.


## 2026-12-30 — Project governance delegation and SQLite fallback decision

- User delegated ongoing technical and repository management of ModuleRPG to the project agent, including implementation within confirmed product requirements, documentation, tests, PR review and independent merge after verification gates.
- Product-facing mechanics, balance, player-experience trade-offs and other material non-technical decisions remain collaborative.
- Tests requiring the user's Minecraft installation, interactive gameplay, local server operation or manual crash/restart actions will be prepared and interpreted jointly; no result is claimed before evidence is supplied.
- SQLite is explicitly permitted as a fallback canonical store only if Option A (SavedData journal + ItemStack receipt/sequence) fails deterministic crash-recovery requirements. No backend is selected now; investigate A first, then compare B and C if necessary.
- Added [PROJECT_GOVERNANCE.md](PROJECT_GOVERNANCE.md), updated AGENTS, README, INDEX and DECISIONS (D-123—D-124).
- Documentation-only. No runtime or test source changed; no Gradle tests or Minecraft runtime checks were run.


## 2026-12-30 — target-version save lifecycle audit tranche

- Inspected the exact pinned NeoForge source commit `827c61cfc12318b2618280233699b9c28a8983be`, including SavedDataStorage, ServerLevel, ChunkMap and PlayerList patches.
- Inspected NeoForge `IOUtilities.atomicWrite`: individual SavedData file writes use a temporary file, `FileChannel.force(true)`, and a move into place (atomic when supported).
- Confirmed the chunk path has asynchronous serialization/write stages and the LevelEvent.Save hook is emitted after entity-manager auto-save; neither fact creates a global transaction.
- Confirmed player persistence remains a separate PlayerDataStorage owner.
- Recorded the evidence, boundaries and next delayed-write experiment in [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).
- No cross-owner durability barrier has been demonstrated. Full vanilla call-graph inspection and exact-target runtime reproduction of MC-314624 remain open.
- Documentation only. No runtime/test source changed; no Gradle/GameTest/crash test was run. Option A remains unproven.


## 2026-12-30 — exact vanilla source acquisition route

- Located official NeoForm tag `v26.4.1-1`, resolving to `fd68c702096a2a8bfc168a23b73ed31e5a038070` (Update to 26.4.1).
- Confirmed pinned NeoForge `gradle.properties` specifies Minecraft 26.4.1, NeoForm 1 and Java 25.
- Inspected ModDevGradle `2.0.151` workflow: `createMinecraftArtifacts` generates the source artifact under `build/moddev/artifacts`; NFRT cache is under Gradle user home at `caches/neoformruntime`.
- Added a minimal extraction guide for seven exact save-related Java classes. Waiting for the locally generated source archive; no vanilla method bodies have been audited yet.

See [NEOFORM_EXACT_SOURCE_ACQUISITION.md](NEOFORM_EXACT_SOURCE_ACQUISITION.md).


## 2026-12-30 — save lifecycle evidence reconciliation and experiment plan

- Added [ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md](ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md) with reviewed source facts, evidence provenance, hypotheses, staged experiment design and acceptance criteria.
- Directly reviewed the complete user-pasted NeoForge IOUtilities.java: temporary sibling file, FileChannel write, force(true), atomic-move attempt, replace-existing fallback and best-effort temporary-file cleanup.
- Corrected evidence provenance: the user supplied console output showing local extraction of vanilla source ZIPs, but the ZIP files themselves were not attached. Vanilla method-body claims remain provisional until the actual source files are reviewed.
- No runtime/test source changed. No harness, instrumentation hook, delayed-write test or abrupt-crash test was implemented or run. No persistence backend selected.
- Next: obtain both source ZIPs, verify exact call graph, choose the least invasive deterministic test seam, then jointly run the disposable-world experiment.


## 2026-12-30 — vanilla chunk-storage source tranche reviewed

- Reviewed the user-supplied source bodies for `ServerChunkCache`, `IOWorker`, `RecreatingSimpleRegionStorage`, `RegionFile` and `RegionFileStorage` from the locally generated Minecraft 26.4.1 source artifact.
- Confirmed `ServerChunkCache.save(true)` delegates to `ChunkMap.saveAllChunks(true)`, while dimension SavedDataStorage is a separate owner.
- Confirmed `IOWorker.synchronize(true)` waits for pending per-worker chunk write futures and then calls RegionFileStorage.flush; failed pending writes propagate through the returned future.
- Identified a separate oversized-chunk (.mcc) crash-window hypothesis: RegionFile writes the region stub/header before moving the external temporary file to its final path; the external temp channel is not explicitly forced, and RegionFile.flush forces the .mca channel only. Not reproduced.
- The ordinary in-region write path writes chunk bytes before updating the region header. No universal filesystem/power-loss guarantee is inferred.
- Updated the save-lifecycle audit and experiment plan. Remaining exact sources: MinecraftServer, ChunkMap, SavedDataStorage, PlayerDataStorage and EntityStorage.
- No runtime/test code or hooks added; no Gradle/GameTest/crash test run; no persistence backend selected.

## 2026-12-30 — expanded save-lifecycle source audit

- Reviewed user-supplied complete source bodies for ServerLevel, PlayerList, EntityStorage, PlayerDataStorage and SavedDataStorage; consolidated them with the previously reviewed chunk-region/IOWorker and NeoForge IOUtilities sources.
- Confirmed at source level that SavedDataStorage.scheduleSave() returns a completed future when no new dirty tags exist, without joining an already pending write chain. saveAndJoin() delegates to that method. Also confirmed tryWrite() swallows IOException and collectDirtyTagsToSave() clears dirty flags before asynchronous writes complete.
- Confirmed player NBT is written through a temporary file and safe replacement with .dat_old backup, while PlayerDataStorage catches/logs exceptions; stats and advancements are separate save calls.
- Confirmed EntityStorage.storeEntities() does not wait for its asynchronous write; EntityStorage.flush() joins SimpleRegionStorage.synchronize().
- Recorded ServerLevel save order and LevelEvent.Save placement, without treating the event as a cross-owner commit.
- Updated the save audit and experiment plan. Source review only: no runtime reproduction, Gradle build, tests or crash-injection test was run; ChunkMap completion/error semantics remain open; no backend selected.


## 2026-12-31 — MinecraftServer save orchestration source reviewed

- Received and directly reviewed the complete user-pasted `net.minecraft.server.MinecraftServer` source body as the first file in a sequential source handoff.
- Confirmed the source-level order in `saveAllChunks`: dirty scoreboard → each `ServerLevel.save` → global `WorldData` tag → server SavedData `saveAndJoin` for flush or `scheduleSave` otherwise.
- Confirmed autosave uses `saveEverything(true, false, false)`, so it follows the non-flushing path; its "finished" log does not establish completion of all asynchronous writes.
- Confirmed the graceful stop order: player save/removal → wait while any `ChunkMap.hasWork()` → final `saveAllChunks(..., flush=true)` → level close/unload → server SavedData close → world storage close.
- The `saveAllChunks` boolean indicates whether at least one level was iterated, not aggregate write success. `forceSynchronousWrites()` returns true, but its consumers still need review.
- This identifies a high-priority test sequence: hold an autosave-scheduled SavedData write, then invoke a later flush/shutdown with no new dirty entries and observe whether the earlier future is joined. This is not yet a runtime reproduction.
- Updated the save lifecycle audit and experiment plan. Source provenance is direct user-pasted body review; the source JAR was not attached or fingerprinted.
- No runtime/test code or hooks added; no Gradle build, GameTest, delayed-write or abrupt-process termination test run; no persistence backend selected.


## 2026-12-31 — ChunkMap chunk-write barrier source reviewed

- Received and directly reviewed the complete user-pasted `net.minecraft.server.level.ChunkMap` class body as file 2 of the sequential source handoff.
- Confirmed the difference between `saveAllChunks(false)` (schedules eligible asynchronous chunk writes and returns) and `saveAllChunks(true)` (waits for chunks to be ready, processes POI/unloads and calls inherited `synchronize(true).join()`).
- Combined with the previously reviewed IOWorker implementation, the synchronization is a per-region-worker barrier for pending chunk writes, not a global barrier for player data, SavedData, POI and other independent persistence owners.
- Confirmed `hasWork()` omits both `activeChunkWrites` and the inherited region worker's pending write futures; shutdown's outer loop is not itself the disk-write barrier. The final flush is a separate wait.
- Identified retry risk: `tryMarkSaved()` precedes async serialization/write, and the asynchronous failure handler reports the error but does not re-mark the chunk dirty in this method.
- Identified a conditional active-write counter leak: a synchronous exception after `activeChunkWrites.incrementAndGet()` reaches a catch path that does not decrement it.
- Added deterministic test cases for held writes, exceptional completion, dirty retry, sync exception/counter behavior, POI independence and shutdown ordering.
- Updated the save lifecycle audit, experiment plan and index. The body was directly reviewed from chat; no source JAR archive/hash was attached.
- No production/test code, hook or backend changed; no build, GameTest, delayed-write, forced-termination or recovery test was run.


## 2026-12-31 — ServerLevel save ownership and ordering source reviewed

- Received and directly reviewed the complete user-pasted `net.minecraft.server.level.ServerLevel` source body as file 3 of the sequential source handoff.
- Confirmed each dimension constructs a separate `EntityStorage` / `PersistentEntitySectionManager` participant and a `ServerChunkCache` / chunk-POI storage stack; dimension SavedData is separate from server-scoped SavedData and player files.
- Confirmed `ServerLevel.save` order: dimension SavedData → chunk source → entity manager → NeoForge `LevelEvent.Save`. The event is posted after calls return, but the non-flushing path may only have scheduled async work, and no global transaction is established.
- `flush=true` invokes dimension SavedData `saveAndJoin()`, the ChunkMap region-worker `synchronize(true).join()` path and entity-manager `saveAll()`; the entity manager's actual completion/error contract still needs review from its source.
- Confirmed `forceSynchronousWrites()` returns true and configures the entity/chunk/POI region storage constructors. This is not a global queue join or multi-owner durability guarantee; the previously identified external `.mcc` write path remains a separate risk.
- Confirmed `ServerLevel.close()` calls base close before `entityManager.close()`; the latter's exact save/flush semantics remain open.
- Added dimension-vs-server SavedData, event timing, entity write completion and POI independence test cases.
- Updated the save lifecycle audit, experiment plan and index. The body was directly reviewed from chat; the source JAR archive/hash was not supplied.
- No production/test code, hook or backend changed; no build, GameTest, delayed-write, forced-termination or recovery test was run.

## 2026-12-31 — PlayerList persistence and shutdown removal source reviewed

- Received and directly reviewed the complete user-pasted `net.minecraft.server.players.PlayerList` source body as file 4 of the sequential source handoff.
- Confirmed `saveAll()` iterates active players and fans each save out to player NBT, stats and advancements with no aggregate future or success acknowledgement; players with null connections are skipped.
- Confirmed ordinary `remove(player)` fires the logout event and awards `LEAVE_GAME` before calling `save(player)`, then processes mount/ender-pearl/player removal afterward.
- Confirmed `removeAllForShutdown()` calls `disconnectForShutdown()` rather than directly saving. Because `MinecraftServer.stopServer()` calls `saveAll()` first, a later disconnect callback may enter `remove()` and save again. This needs `ServerGamePacketListenerImpl` review; no second-save claim is made yet.
- Updated the earlier shutdown source note to include the possible disconnect-triggered player save and added a follow-up source check.
- Added separate player NBT/stats/advancements persistence and logout-ordering cases to the experiment plan.
- Updated the save lifecycle audit, experiment plan and index. Source body was pasted in chat; source JAR archive/hash was not supplied.
- No production/test code, hook or backend changed; no build, GameTest, delayed-write, forced-termination or recovery test was run.

## 2026-12-31 — SavedDataStorage persistence scheduling source reviewed

- Received and directly reviewed the complete user-pasted `net.minecraft.world.level.storage.SavedDataStorage` class body as file 5 of the sequential source handoff.
- Confirmed `scheduleSave()` returns a fresh completed future when no dirty snapshots exist, bypassing the existing `pendingWriteFuture`; `saveAndJoin()` joins only the returned future, and `close()` can mark storage closed before prior queued work completes.
- Confirmed the same `pendingWriteFuture` chains async SavedData writes and temporary-file cleanup appended in `readTagFromDisk()`'s `finally` block.
- Confirmed `tryWrite()` catches/logs `IOException`; the async task can finish normally despite a failed file write. Dirty flags are cleared before async completion and are not restored on this path.
- Recorded the partial-batch codec exception edge case: earlier dirty flags may be cleared before a later encode throws and aborts scheduling of the accumulated snapshot map.
- Applied the findings to both server-scoped and per-dimension SavedData owners; NeoForge atomic per-file output does not create a future join or cross-owner transaction.
- Updated the save lifecycle audit, experiment plan, development log and index. Source body was pasted in chat; source JAR archive/hash was not supplied.
- No production/test code, hook or backend changed; no build, GameTest, delayed-write, forced-termination or recovery test was run.

## 2026-12-31 — PlayerDataStorage player-file persistence source reviewed

- Received and directly reviewed the complete user-pasted `net.minecraft.world.level.storage.PlayerDataStorage` class body as file 6 of the sequential source handoff.
- Confirmed synchronous player NBT save order: build output; create UUID-named temp `.dat`; compressed NBT write; `Util.safeReplaceFile(real .dat, temp, .dat_old)`; then fire the NeoForge player-saving event.
- Confirmed the entire sequence catches and swallows `Exception`, logging only a generic warning without the exception object. The method returns `void`, so PlayerList cannot observe player-file save failure and continues with stats/advancement saves.
- Confirmed no explicit force/sync call or worker future in the supplied `save()` body. Durability internals of `NbtIo.writeCompressed` and `Util.safeReplaceFile` remain unverified.
- Recorded temp-file orphan risk (no `finally` cleanup in this method, subject to helper cleanup), and that a post-replacement event exception is caught and logged as a save failure after replacement may already have occurred.
- Confirmed load fallback: if primary `.dat` cannot be read, copy it to a timestamped `_corrupted_` file, then try `.dat_old` and apply datafixing.
- Reconciled earlier PlayerList/audit wording and updated the save lifecycle audit, experiment plan, development log and index. The generated source JAR itself was not attached or fingerprinted.
- No production/test code, hook or backend changed; no build, GameTest, delayed-write, forced-termination or recovery test was run.

## 2026-12-31 — EntityStorage entity-region persistence source reviewed

- Received and directly reviewed the complete user-pasted `net.minecraft.world.level.chunk.storage.EntityStorage` class body as file 7 of the sequential source handoff.
- Confirmed entity chunks are written asynchronously through `SimpleRegionStorage.write()`; `storeEntities()` returns no completion future, while `flush()` joins the entity region worker's `synchronize(flushStorage)` and drains the entity-deserializer queue.
- Combined with the earlier `IOWorker` review, documented that this is a local entity-region storage barrier, not a cross-owner barrier for player data, stats, advancements, SavedData, POI or other dimensions.
- Confirmed that exceptions during an individual entity's serialization are caught and logged; that entity is omitted while the rest of the entity chunk can still be written.
- Identified a retry/stale-data hypothesis for empty chunks: `emptyChunks` is marked before asynchronous `STORE_EMPTY` completes, so a failed write may suppress a repeated empty write in the same process. A stale non-empty entity record could then be observed after restart. This is not a reproduced failure.
- Confirmed write failures are reported through `reportChunkSaveFailure`; manager-level retry behavior, exception propagation through synchronization, and `SimpleRegionStorage.close()` semantics remain to verify.
- Updated the save lifecycle audit, experiment plan, development log and index. All seven classes in the sequential handoff are now directly reviewed from pasted bodies; the generated source JAR archive/hash was not supplied.
- No production/test code, hook or backend changed; no build, GameTest, delayed-write, injected-I/O-failure, forced-termination or recovery test was run.


## 2026-12-31 — Initial SavedDataStorage characterization tests added

- Created branch `feature/saved-data-storage-characterization-tests` from the post-PR-74 main commit.
- Added `SavedDataStorageCharacterizationGameTests` using the actual target-version `SavedDataStorage` class and test-world registry/data-fixer context.
- Added an isolated file round-trip test using the target three-argument `SavedDataType` constructor.
- Added a deterministic filesystem-failure test using a regular file as the data-folder root. It checks synchronous dirty clearing, normal completion of the returned future despite the swallowed `IOException`, and absence of the expected output file.
- No reflection, thread-pool saturation, sleeps, production hooks or production persistence implementation were added.
- The empty-dirty pending-future branch remains source-confirmed but still needs a deterministic hold point for an actual runtime test. No crash-injection/restart test or backend selection has occurred.
- GitHub Actions run `52947551213` passed on commit `555e5ceba231326b658972e92bba6c4fed91d088`: `clean test runGameTestServer build`, `runSingleplayer --dry-run` and JAR upload all succeeded; GameTestServer reported all 17 required tests passed, including both new SavedDataStorage cases. The expected `Could not save data` error was logged by the deliberate failure test.
- The empty-dirty pending-future branch remains only source-confirmed; no dynamic hold of a prior pending write, crash injection or restart-recovery test has been completed.


## 2026-12-31 — ModuleRPG item hover tooltip implementation started

- Created branch `feature/item-hover-tooltip` from current main.
- Added a common `ItemTooltipEvent` handler and a pure tooltip-content builder. The handler appends ModuleRPG lines while retaining all existing vanilla lines.
- The item is considered ModuleRPG-related when its registered type has an `ITEM_ARCHETYPE` or `ITEM_PROFILE` Data Map, or its stack carries `ITEM_INSTANCE_STATE`.
- Enabled optional non-mandatory client synchronization for the archetype/profile Data Maps; without this, a client-side tooltip cannot rely on the server's data-map contents.
- Added RU/EN translations for built-in families, roles and capabilities, plus profile and instance-state labels.
- Added target-version GameTests for vanilla fallback, mapped type/profile tooltip content and per-stack Item Instance State. Added a client-only observer for received Data Maps and the actual client ItemStack tooltip path.
- Automated checks and live visual hover verification are pending; no tooltip UI claim is marked verified yet.


## 2026-12-31 — ModuleRPG item hover tooltip automated checks passed

- GitHub Actions PR run `52949338165` passed on PR head `072beaa3e5a07d061ef86946be807903cd02a267`.
- Java 25, `clean test`, `runGameTestServer`, `build`, `runSingleplayer --dry-run` and JAR upload all completed successfully.
- GameTestServer reported all 19 required tests passed, including `m0_item_hover_tooltip_classification_and_profile` and `m0_item_hover_tooltip_instance_state`.
- The first push workflow attempt failed before configuration because Maven Central returned HTTP 429 while downloading Gson; the PR-triggered run succeeded. This transient dependency-fetch failure is not a source-code failure.
- The client-only Data Map sync observer is compiled but not executed by the server-only GameTestServer workflow. Real-client visual hover, tooltip wrapping and RU/EN review remain open; PR #76 stays draft pending that user-side check.

## 2027-01-02 — F6 UUID persistence smoke confirmed

- User confirmed that, after fully closing and reopening the client and reopening the same world, the UUID displayed by F6 for the same observed held item remained unchanged.
- Together with the prior visual check of distinct UUIDs for the two identityprobe swords, this confirms both in-session distinction and clean-restart persistence for the observed player-held stack.
- Scope remains limited to the reported item and clean restart; no crash-recovery, backup/restore, migration, cross-owner or world-scoped identity-registry guarantee is claimed.