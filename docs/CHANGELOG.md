## 2027-01-02 — F6 Instance UUIDv7 diagnostic verified

- F6 now displays the main-hand ItemStack's existing Instance UUIDv7, or an explicit absent state; player-facing summary/detail tooltips continue to hide internal identifiers.
- Added paired RU/EN diagnostics and removed the obsolete tooltip UUID translation key.
- GitHub Actions run #53301468451 passed on commit `34755d0dd75806bfad41de7d3558b676c8c8f3bb`. The user visually confirmed that F6 shows UUIDv7 values and that the two identityprobe swords have different values.
- Save/exit/restart/reopen persistence comparison remains pending; fresh documentation head `03489118c3d7e2764574c17fd09d05575da87ce3` is documentation-only and has no separate CI result yet.

---

## 2027-01-02 — Show Item Instance UUIDv7 in F6 diagnostics

- Extended the opt-in F6 client HUD with the UUIDv7 from the main-hand ItemStack's existing `ITEM_INSTANCE_ID` component and an explicit absent state.
- Kept internal IDs out of the player-facing detailed tooltip; removed its obsolete UUID translation entry.
- Added paired RU/EN labels. No packet, server mutation, save format or gameplay rule changed.
- CI and manual integrated-client visual/save-reload verification are pending.

---

## 2026-12-31 — Live loot pipeline automated verification passed

- GitHub Actions run [52990572088](https://github.com/JokerDima/ModuleRPG/actions/runs/52990572088) passed on exact head `3cfe3b28f1a83d225cb3adad64ffa0550b0b869d`: Java 25, `clean test runGameTestServer build`, 26/26 required GameTests, `runSingleplayer --dry-run`, and JAR artifact upload.
- The new `m1_item_loot_modifier_exact_source_pipeline` GameTest passed using the actual zombie and simple-dungeon loot tables through the registered Global Loot Modifier.
- Manual disposable-world verification of an actual mob kill and the chest loot-table command remains pending; physical container inventory population is not implemented.

---

## 2026-12-31 — Source-aware live loot integration test added

- Added a GameTest that rolls the real vanilla zombie and simple-dungeon loot tables through the registered Global Loot Modifier, checking exact source matching and vanilla loot retention.
- Added an isolated datapack fixture for a disposable-world smoke test. No production non-craft rule or default drop probability is enabled.
- Added RU-first and EN-equivalent instructions in [SOURCE_AWARE_LOOT_TESTING.md](SOURCE_AWARE_LOOT_TESTING.md).
- CI and manual singleplayer loot tests are pending; physical chest-container population remains outside this integration.

---

## 2026-12-31 — Source-aware crafting follow-up and bilingual UI rule

- Confirmed in the integrated client that Shift-click crafting stops when the player inventory is full; ingredients remain available and generated boots retain RPG data when dropped.
- Confirmed crafted iron pickaxe, shovel and axe receive RPG tooltips and Item Level 1.
- Confirmed the Russian tooltip hint now reads `Ctrl — подроб. · Alt — Прочее`.
- Added D-129: all ModuleRPG player-facing UI and messages require RU/EN translations, with Russian prioritized. New translation keys must be added to both language files in the same change.
- Explicit UUID pairwise inspection, English-client visual check and live non-craft loot generation remain open.

---

## 2026-12-31 — PR #82 crafting and tooltip client verification

- Confirmed in the integrated client that normal iron-sword and iron-boots crafting creates level-1 Common RPG gear; the iron sword displays its configured profile inputs and vanilla durability.
- Confirmed Shift-click crafting for five iron swords and five iron boots; every output receives an RPG tooltip and level 1.
- Confirmed crafted arrows remain vanilla/stackable and Ctrl/Alt tooltip mode switching works.
- Updated the RU hint from `Alt — Minecraft` to `Alt — Прочее` and the EN hint to `Alt — Other`.
- Full-inventory Shift-click, helmet/pickaxe Shift-click, manual UUID uniqueness and actual non-craft loot generation remain open. No default loot probabilities are enabled.
- See [SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md](SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md) for exact evidence boundaries.

---

## 2026-12-31 — Windows integrated singleplayer smoke verified

- Developer-confirmed Windows run: Java 25.0.5.0.3 LTS; `clean test runGameTestServer build` completed successfully; all 15 required GameTests passed.
- `runSingleplayer` launched Minecraft 26.4.1 / NeoForge 26.4.1.5-beta with Integrated Server. The client received Item Instance State, observed its inventory move, and server-side F8 mutation changed a chest-held item from level 42 to 43.
- Server rejected F9 stale-state and F10 invalid-slot probes with `STALE_STATE` and `INVALID_MENU_SLOT`.
- Post-merge CI for main `8047fd1837b7b1a9b65cf52eb7146cc0eb81dc9b` also passed 15/15 required GameTests and the Gradle build; `runSingleplayer --dry-run` and JAR artifact upload succeeded.
- Exact local Git HEAD was not printed in the supplied console capture. This record distinguishes developer-provided local evidence from exact-SHA GitHub Actions evidence.
- Documentation/status update only; no runtime source changed in this checkpoint.

---

## 2026-12-31 — PR #71 merged: Formula datapack catalog

- Added a retained NeoForge server reload listener for `data/<namespace>/formulas/**/*.json`, strict schema validation, bounded resource reads and source-aware diagnostics.
- Added typed input schema registration, Formula Engine compilation, per-resource failure isolation and immutable per-server revisioned catalog snapshots.
- Added atomic candidate publication with last-known-good retention, JVM catalog loader tests and a GameTest for initial snapshot publication/revision/LKG behavior.
- This change does not add gameplay inputs, default gameplay formulas, combat/stat integration, Formula Builder, cross-formula dependency resolution or scenario testing.
- PR #71 merged as `396631354a55f1756de7f232450d085b17320a15`. CI passed on the final PR head and post-merge main: `clean test runGameTestServer build`, all 15 required GameTests, `runSingleplayer --dry-run`, and JAR upload. Manual datapack reload smoke remains unverified.

---

## 2026-12-31 — Initial Formula Engine compile/evaluate core

- Added finite typed formula values, a flat node graph with constants/inputs/operations/named stages, a closed operation vocabulary, static type/reference/cycle/complexity validation, deterministic evaluation and post-order explain trace.
- Added safe runtime failures for missing inputs, type mismatch, division by zero, invalid clamp bounds and non-finite arithmetic results.
- Added JVM tests for typed operations, nested stages, deterministic traces, dimension mismatches, graph cycles, limits and Codec validation.
- This is the first pure core slice only: no datapack loader/catalog publication, Formula Builder, combat integration, stat resolver, damage packet or final unit/rounding policy is claimed.

---

## 2026-12-31 — Initial vanilla item archetype catalog

- Added a typed `modulerpg:item_archetype` Item Data Map with namespaced families, multiple roles per item and typed capabilities.
- Classified 98 vanilla Minecraft 26.4.1 items from the requested equipment/utility set, including all seven material tiers, spears, axes with both weapon/tool roles, projectiles, shield, buckets and all colored bundles.
- Added deterministic per-server immutable snapshot publication on server start and data reload, with last-known-good retention on a failed build.
- Added JVM Codec tests and a GameTest covering multi-role weapons and representative tool/storage capabilities.
- This is classification data only: it does not change vanilla combat, stats, reach, durability or tool behavior. CI run 52931467239 passed `clean test runGameTestServer build`, 14/14 required GameTests and `runSingleplayer --dry-run`; Windows `runSingleplayer` startup confirmed revision 1 with 98 classified items.

---

## 2026-12-31 — Singleplayer test profile and build verification workflow

- Added a dedicated ModDevGradle `runSingleplayer` run with its own `run/singleplayer` directory and opt-in M0 network-smoke diagnostics; the existing `client`, `client2`, `server` and `gameTestServer` profiles remain unchanged.
- Added [SINGLEPLAYER_TEST_BUILD.md](SINGLEPLAYER_TEST_BUILD.md) with PowerShell build/launch commands and a bounded manual smoke scenario for the persisted Item Instance State component, integrated-server mutation, container request validation and Item Profile reload logging.
- Added a GitHub Actions workflow to run JVM tests, NeoForge GameTests and the distributable mod JAR build, then upload the JAR as a workflow artifact.
- This is a developer test harness, not a new RPG gameplay feature. Item Profiles and Item Definitions are still data-loading prototypes and do not alter vanilla attributes or combat; combat, Formula Engine, loot and progression remain unimplemented.
- GitHub Actions verification passed on branch head `9d680096b8834b62aed9d41b3ce164b361dcba55` on 2026-12-31: PR run `52927389308` and push run `52927384193` both succeeded. `clean test runGameTestServer build` completed successfully; GameTestServer reported `All 13 required tests passed`. Artifact `ModuleRPG-test-build-9d680096b8834b62aed9d41b3ce164b361dcba55` was uploaded and retained until 2027-01-14. The downloaded JAR was validated as a readable ZIP/JAR. The Windows graphical `runSingleplayer` interaction remains pending; no manual gameplay result is claimed.

---

## 2026-12-29 — PR #52 merged: datapack Item Definition resource loading

- PR #52 merged into `main` as `032041266e3262ab7ffeb60d939afa5e5c56cb47`.
- Added server-generation-scoped datapack Item Definition loading from `data/<namespace>/item_definitions/<path>.json`, separate immutable catalog publication, strict resource-ID/definition-ID matching, typed validation, unresolved item-reference diagnostics and per-resource failure isolation.
- Developer-confirmed `clean test` and `runGameTestServer` succeeded on code head `86ee71d`; all 13 required M0 GameTests passed. Dedicated-server smoke confirmed valid load, `/reload`, malformed/unresolved resource isolation and clean catalog restoration.
- Definition catalog does not currently feed effective Item Profiles or gameplay attributes.
- No GitHub Actions CI pass is claimed.

---

## 2026-12-29 — PR #48 merged: post-PR #47 documentation reconciliation

- PR #48 merged into `main` as `9f984f0583be8b1d03ced9d6d09fb5f66f660cc3`.
- Reconciled current status pointers and recorded PR #47's verified HUD behavior and local test evidence across the project documentation.
- Documentation-only; no runtime, Gradle, dependency or platform changes. No tests rerun and no CI success claimed.

## 2026-12-29 — PR #45 merged: final current-status pointer reconciliation

- PR #45 merged into `main` at `6634e18a257a7a0b43571ec5d4718d0e66b6bcce`.
- README and ROADMAP now distinguish the source-audit baseline (`590232c`) from the post-merge documentation checkpoint (`cc2ffff`) and record PR #45 as a documentation-only follow-up.
- Audit report records both PR #44 and PR #45 merge checkpoints.
- Documentation-only; no runtime or Gradle changes; no tests rerun; no CI success claimed.

## 2026-12-29 — PR #44 merged and post-merge audit follow-up

- PR #44 merged into `main` at `cc2ffff18619a6e95ce1225dc074f5fed98710ac`.
- Updated current-main pointers in README and ROADMAP; clarified the audit document's original source-audit base (`590232c`) versus the latest documentation-only merge (`cc2ffff`).
- Rechecked 19 key files after merge, including docs and Gradle configuration. Historical PR #42/PR #43 references remain as historical records; they are not current-main claims.
- No runtime code or platform configuration changed; no Gradle tests rerun; no CI success claimed.

## 2026-12-29 — Full repository audit after PR #43

- Reconcile documentation with `main` `590232cdf3199f5868062d31cdd933ad78f60249`.
- Correct stale current-status statements after PR #39–#42; retain historical PR records.
- Add `REPOSITORY_AUDIT_2026-12-29.md` with source findings, evidence boundaries, open risks and next-step order.
- Documentation-only: no Java/runtime, tests, Gradle configuration, dependencies or platform versions changed. No tests rerun; no CI pass claimed.

## 2026-12-28 — PR #38: full documentation audit after PR #37

- Reconcile main at `d3ebe070c9b1e2294337ed839b237b072feb7a12` and record PR #37 as merged.
- Update README, audit, project guide, index, roadmap, Item Instance State, testing, verification, M0 notes, agent guidance and decision D-005 clarification.
- Record that Integrated Server (singleplayer) and Dedicated Server (multiplayer) must use the same server-authoritative gameplay path.
- Documentation-only: no Java, Gradle, dependencies, platform versions, runtime behavior or schema changes. No tests rerun; this audit relies on developer-confirmed PR #37 results.

## 2026-12-28 — PR #37 merged: player/item lifecycle and disk persistence verification

- Add GameTests for the production inventory transaction service against a ticking survival GameTestPlayer inventory and for `Player.drop` → ItemEntity → vanilla pickup.
- Developer confirmed `clean test` and `runGameTestServer` as `BUILD SUCCESSFUL`; all 10 ModuleRPG GameTests passed (framework: `All 11 required tests passed`).
- Manually verify persistent Item Instance State across a clean dedicated-server stop/restart on the same world: chest retains 5 diamonds at level 37; player inventory retains 2 diamonds at level 23.
- Test and documentation only; no production runtime/schema/network/gameplay behavior changes.
- PR #37 merged to `main` as `d3ebe070c9b1e2294337ed839b237b072feb7a12`.

## 2026-12-28 — PR #31 merged: Item Instance State container serialization lifecycle

- Extend Item Instance State GameTest through a vanilla chest BlockEntity and NeoForge BlockSnapshot.
- Verify BlockEntity serialization/recreation, in-world restoration, inventory extraction, partial-stack remainder, transfer to a second container, counts, and component retention.
- Strict integer Codec rejects fractional and 32-bit overflow values for schema fields while accepting integral numeric values.
- Developer confirmed `clean test` and `runGameTestServer`: both `BUILD SUCCESSFUL`; all four ModuleRPG GameTests PASSED.
- Evidence boundary: this is in-world BlockEntity/container serialization coverage, not disk-backed world save, process restart, or world reopen.
- Merged to `main` as `30b86fc7561829571545fe89252dd3f5f4888d3e`.

## 2026-12-28 — PR #30 merged: Item Instance State Data Component prototype

- Add typed schema-v1 `ItemRpgInstanceState` with provisional positive `item_level`.
- Register persistent `modulerpg:item_instance_state` through the NeoForge Data Components deferred register.
- Add JVM Codec and GameTest coverage for component attachment, copy/split, stack compatibility and ItemStack Codec round-trip.
- Verify upstream API shape against NeoForge 26.4.x commit `025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d`.
- Developer confirmed clean test and runGameTestServer — both BUILD SUCCESSFUL; all three ModuleRPG GameTests passed. No disk-backed restart persistence or client synchronization is claimed.

## 2026-12-28 — PR #28 merged: Item Instance State contract

- Add `docs/ITEM_INSTANCE_STATE.md` with the proposed ItemStack state, identity, Data Components, stack lifecycle, schema/migration, validation and test contracts.
- Record recommended baselines B-030–B-036; keep unique identity, final fields and unknown-schema recovery open.
- Synchronize SPEC, ARCHITECTURE, ENTITY_MODEL, ROADMAP, README and INDEX.
- Documentation only: no Java, Gradle, dependency, platform or runtime changes; no build/test claim.
- Merged to `main` as `9cc2c3bf33d5d180fadc1af249f5bbb97fa44182`.

## 2026-12-28 — PR #26 merged: typed item definitions and validation

- Add distinct `RpgDefinitionId` and `RegistryObjectId` value types and codecs.
- Add typed `ItemRpgDefinition` model that references an item registry object and the existing `ItemRpgProfile`.
- Add stable diagnostic codes/severity, immutable validation result, and pure item-definition validator for duplicate definition IDs and unresolved registry references.
- Enforce existing `ItemRpgProfile` finite/sign constraints in its constructor as well as its Codec.
- Add JVM tests for ID/model codecs, required fields, validation diagnostics, deterministic ordering, defensive copies, and constructor invariants.
- Developer confirmed `clean test` and `runGameTestServer` — both `BUILD SUCCESSFUL`; both existing ModuleRPG GameTests PASSED. See `VERIFICATION.md` for scope and limits.
- Merged to `main` as `fe982948fd0a4c64bcb4920ab7fe78992ac82354`.
- No runtime loader, persistence, Instance State, or gameplay behavior is added.

## 2026-12-28 — Full repository audit at PR #24 baseline

- Audited main tree, source files, Gradle/platform configuration, PR history and local verification evidence at `473638a81039c7d09dc498aa00b4ca67a4dcaf59`.
- Synchronized README, AUDIT, ROADMAP, TESTING, VERIFICATION, PROJECT_GUIDE and agent workflow rules with PRs #21–#24.
- Added `DEVELOPMENT_LOG.md` for chronological traceability between full audits.
- Confirmed PR #24 `clean test` and `runGameTestServer`; both ModuleRPG GameTests passed. The initial-empty test is a publication-path test, not a fresh-boot test with an empty effective Data Map.

## 2026-12-28 — PR #24 merged: M0 initial empty publication-path GameTest

- Added m0_item_profile_initial_empty_catalog_publication. After clearing the active GameTest server's per-server snapshot store, it invokes the same initial-publication entry point used by ServerStartedEvent with a successful empty collector and asserts an empty snapshot at revision 1.
- The original snapshot is restored in finally so the test does not leave shared GameTest server state empty.
- Explicit limitation: this does not change already-loaded Data Map resources and does not prove a fresh server boot with an actually empty effective Data Map. That end-to-end fixture remains open.

## 2026-12-28 — PR #23 merged: M0 ItemRpgProfile Codec tests

- Добавлен JVM test class `ItemRpgProfileCodecTest` для реального production Codec: valid round-trip, обязательность обоих полей, неверные типы, границы конечности и знака.
- Проверяются NaN и ±Infinity для обоих числовых полей; нулевой `base_damage` разрешён, нулевой `attack_speed` запрещён.
- Разработчик подтвердил `.\gradlew.bat clean test`: `BUILD SUCCESSFUL` (6 actionable tasks; 5 executed, 1 from cache).

## 2026-12-28 — PR #22 merged: M0 data contract baseline

- Добавлен docs/M0_DATA_CONTRACT.md: минимальный контракт registry/definition IDs, schema versioning, typed Codec values, validation, stable diagnostics и provenance для следующего M0 среза.
- Разделены Minecraft registry ID и самостоятельный RPG Definition ID; текущий Item Data Map profile остаётся адресован registry ID предмета.
- Уточнено, что schema_version не добавляется механически в текущий NeoForge Data Map JSON; версионирование требуется ModuleRPG-owned persistent formats и форматам с собственной миграцией.
- Зафиксирован запрет на выдуманный pack/source provenance, если exact-version API предоставляет только effective Data Map value.
- Синхронизированы DECISIONS, DATA_PIPELINE, M0_IMPLEMENTATION_NOTES, ROADMAP, INDEX, AUDIT и README с текущей базой после PR #21.
- Документальный baseline: Java-код, Gradle, зависимости, версии платформы и runtime не менялись; сборка и GameTests этим изменением не заявляются.

## 2026-12-28 — M0 controlled item-profile datapack reload GameTest (PR #20 merged)

- Добавлен интеграционный GameTest, создающий временный datapack в `world/datapacks`, добавляющий его в `PackRepository` и запускающий штатный `MinecraftServer.reloadResources` pipeline.
- Проверяются override diamond sword, удаление iron sword через Data Map `remove`, revision progression и успешная публикация полностью пустого каталога после удаления всех entries.
- Publication boundary получил package-private supplier overload для детерминированной инъекции ошибки сборки; GameTest подтверждает сохранение identity и revision LKG snapshot. Мутируемых глобальных test switches не добавлено.
- Сценарий выполняется одним GameTest и восстанавливает выбранные datapacks в `finally`, чтобы не влиять на другие тесты.
- Важно: NeoForge 26.4.1.5-beta `DataMapLoader` перехватывает ошибки отдельных Data Map resources и продолжает загрузку; malformed JSON не считается надёжным способом вызвать полный reload failure. LKG проверяется на production publication boundary через failure injection.
- **Локальная проверка подтверждена разработчиком:** `.\\gradlew.bat clean test` и `.\\gradlew.bat runGameTestServer` завершились `BUILD SUCCESSFUL`; `m0_item_profile_datapack_reload_lifecycle` получил `PASSED`.
- PR #20 слит в `main`; merge commit `ba5160ece67d4489e6350db1d88b08923cc85d72`.
- Подтверждены изменение diamond sword profile, удаление iron sword entry, LKG retention при injected collection failure, успешная публикация empty snapshot и восстановление built-in catalog после cleanup.
- LKG проверяется детерминированной ошибкой на production publication boundary; это не тест полного отказа Minecraft resource reload.

## 2026-12-28 — M0 revisioned snapshot contracts (PR #16 merged)

- Вынесен `RevisionedSnapshotStore<K, V>` без зависимости от Minecraft; `ProfileSnapshotStore` теперь является thin adapter для `MinecraftServer`.
- Выделение revision и публикация нового immutable snapshot выполняются атомарно для одного owner key; ошибки factory и неверная revision сохраняют предыдущую опубликованную версию.
- Подключён JUnit Jupiter и добавлены unit tests для revision lifecycle, изоляции owner keys, clear/reset, failure retention, конкурентных публикаций, defensive copy, immutability и порядка namespaced IDs.
- Тесты в этой ветке ещё не запускались локально; dedicated server, GameTests и persistence не затрагивались.

# Changelog

## 2026-12-28 — Universal item-profile catalog (PR #15 merged; integrated-server smoke test passed)

- Удалена привязка snapshot publisher к `minecraft:diamond_sword`: теперь обходятся все зарегистрированные `BuiltInRegistries.ITEM`, и включаются только предметы с ModuleRPG Item Data Map profile.
- Добавлен второй fixture `minecraft:iron_sword` (`base_damage=6.0`, `attack_speed=1.6`).
- Snapshot сохраняет стабильный порядок по namespaced registry ID и остаётся immutable.
- Startup/reload lifecycle, per-server isolation и Data Map schema не менялись.
- Пользовательский latest.log подтвердил runClient/integrated-server сценарий: initial revision 1 с двумя профилями, revision 2 после `/reload`, корректные значения обоих предметов и повторный revision 1 в каждом новом мире.
- PR #15 слит в `main` коммитом `0a934b98163fe55ebc4c03099bd0c6a628579c32` после пользовательской проверки.
- Отдельный Gradle `BUILD SUCCESSFUL`, dedicated server, GameTestServer/GameTests и CI не подтверждены.

## [Unreleased] — 2026-12-28 — M0 initial snapshot lifecycle correction

- Исправлена первоначальная публикация item-profile snapshot: `ServerStartedEvent` передаёт конкретный `MinecraftServer` в общий `publishSnapshot`.
- Datapack reload по-прежнему обрабатывается через `TagsUpdatedEvent.ServerDataLoad` на `EventPriority.LOWEST`, после штатного применения Data Maps.
- Первый smoke test выявил пропуск initial publication; исправление через `ServerStartedEvent` прошло повторный пользовательский client/integrated-server smoke test.
- latest.log подтвердил initial revision 1, revision 2 после `/reload`, ожидаемые значения `7.0`/`1.6`, повторный старт с revision 1 в разных мирах и отсутствие прежнего сообщения о пропущенном snapshot.
- Dedicated server, GameTests, CI и полный RPG runtime по-прежнему не проверены; отдельный вывод Gradle `BUILD SUCCESSFUL` в предоставленном логе отсутствует.

## [Unreleased] — 2026-12-28 — M0 first item-profile code slice

- Добавлен минимальный Item Data Map для `minecraft:diamond_sword` и Codec профиля с `base_damage`/`attack_speed`.
- Добавлен обработчик `TagsUpdatedEvent.ServerDataLoad` на `EventPriority.LOWEST`, публикующий immutable snapshot отдельно для каждого экземпляра сервера.
- Snapshot очищается при `ServerStoppedEvent`; отсутствие профиля сохраняет предыдущий snapshot.
- Прототип не меняет vanilla combat, не реализует Scanner/Generated/Review/Overrides/persistence/network sync/GameTests. Первоначальная версия была проверена пользователем; результаты и выявленный lifecycle defect описаны в `VERIFICATION.md`.

## [Unreleased] — 2026-12-28 — NeoForge 26.4.1.5-beta API source verification

- Добавлен `docs/NEOFORGE_API_VERIFICATION.md` с результатами сверки исходников точной NeoForge 26.4.1.5-beta (commit `827c61c`).
- Подтверждены server reload listener lifecycle, `ContextAwareReloadListener`, фактический порядок применения Data Maps через `TagsUpdatedEvent.ServerDataLoad`, различия `worldRegistry`/`reloadableRegistry`, ограничения registry/Data Map sync, SavedData scopes, payload lifecycle и code-first GameTest Framework.
- Отклонено использование `ServerAboutToStartEvent` как точки запуска Scanner: событие наступает до загрузки серверных данных.
- `DATA_PIPELINE.md` и `M0_IMPLEMENTATION_NOTES.md` синхронизированы с частично подтверждёнными API; отдельно уточнено, что dependency ordering reload listeners не означает, что Data Maps уже применены.
- Это source-level verification, не компилируемый прототип: build, reload, dedicated server и GameTests не запускались; runtime не реализован.

## [Unreleased] — 2026-12-28 — M0 Data Pipeline architecture synthesis

- Добавлен docs/DATA_PIPELINE.md: сводный архитектурный baseline после четырёх независимых экспертных заключений.
- Разделены declarative sources, derived Scanner outputs, human decisions и client/server scopes.
- Уточнено, что datapack priority остаётся штатной семантикой Minecraft; собственный field-level patch ограничен прежде всего границей базовый профиль → server/world Override.
- Зафиксированы обязательные инварианты Scanner/Overrides/Review, world isolation, immutable snapshot, LKG, provenance, migrations, security и testing.
- M0_IMPLEMENTATION_NOTES.md, ARCHITECTURE.md, DECISIONS.md и INDEX.md синхронизированы с новой профильной спецификацией.
- Конкретные NeoForge API/lifecycle и физические пути storage остаются открытыми до проверки exact target version.
- Документационные изменения: Java-код, Gradle, зависимости и runtime не менялись; сборка и GameTests этим PR не заявляются.

## [Unreleased] — 2026-12-28 — Documentation consistency cleanup

- AUDIT.md синхронизирован с фактическим состоянием main и результатами локальной проверки; устаревшие заявления о несогласованной модели Formula Engine удалены.
- ARCHITECTURE.md уточняет границу публичного API: сторонние модули регистрируют формулы на базе операций Core, но не новые математические операции.
- B-001 помечен как исторический baseline, уточнённый решениями D-074—D-082.
- README, INDEX и PROJECT_GUIDE синхронизированы с текущим этапом M0 Data Pipeline и согласованной, но ещё не реализованной архитектурой Formula Engine.
- Удалён одноразовый REVIEW_BRIEF.md после завершения этапа независимого ревью; актуальные выводы перенесены в нормативные документы и аудит.
- Изменения документальные: Java-код, Gradle, версии платформы и runtime не менялись.

## [Unreleased] — 2026-12-28 — Formula Engine architecture decisions

- Добавлена профильная спецификация docs/FORMULA_ENGINE.md: типизированные декларативные деревья выражений, скобки, свободный порядок стадий и explain trace.
- Зафиксирован контролируемый Core набор математических операций; сторонние авторы расширяют игровые определения только из поддерживаемых типов/свойств, но не добавляют произвольные математические операции.
- Formula Builder динамически показывает совместимые, рекомендуемые и допустимые, но нерекомендуемые блоки.
- Разделены обязательная безопасность ядра, семантические предупреждения и рекомендации баланса.
- Зафиксированы числовая безопасность, лимиты сложности, изоляция ошибок, atomic publish и сохранение последнего корректного snapshot.
- Зафиксированы RU/EN локализация и возможность сторонних переводов через языковые файлы.
- Обновлены SPEC, ARCHITECTURE, BALANCE, CONFIGURATION_UX, TESTING, ROADMAP и DECISIONS. Изменения документальные; runtime не реализован.

## [Unreleased] — 2026-12-28 — Verified local build and client launch

- В build.gradle каталог src/main/templates подключён к main resources.
- processResources подставляет Gradle properties в META-INF/neoforge.mods.toml.
- Разработчик подтвердил clean build и clean runClient на Java 25.
- NeoForge обнаружил ModuleRPG 0.1.0, выполнил bootstrap; клиент загрузил мир и штатно завершился.
- Проверены только build и клиентский smoke test. runServer, GameTestServer и RPG runtime не проверены/не реализованы.
- Gradle сообщает о deprecated features, несовместимых с будущим Gradle 10; предупреждение не блокирует текущий запуск.

## [Unreleased] — 2026-12-27 — Entity model and authoring workflow

- Добавлены ENTITY_MODEL.md, MONSTERS.md, CONFIGURATION_UX.md и TESTING.md.
- SPEC/DECISIONS/ROADMAP дополнены моделью сущностей, monster traits, Potential/Quality, post-hit effects, прогрессивными шкалами и единым GUI/CLI configuration model.
- Уточнён общий attack/damage pipeline для игрока и монстра.
- Изменения документальные; Java/Gradle не менялись.

## [Unreleased] — 2026-12-28 — Documentation consistency and creature mana rules

- Синхронизированы MONSTERS, SPEC, BALANCE и DECISIONS по бюджетам характеристик существ и оплате маны.
- Подтверждено единое mana-gating для игрока и существ: при нехватке полной стоимости магическая часть атаки не выполняется; частичного урона и списания маны нет; физическая часть сохраняется.
- Сконвертированная в магию доля не возвращается в физический урон при неуспешной проверке ресурса.
- Добавлены regression cases и исправлена нумерация SPEC.
- Добавлены AGENTS.md и docs/INDEX.md.

## [Unreleased] — 2026-12-27 — Project documentation

- README и PROJECT_GUIDE оформлены как точки входа.
- Добавлены BALANCE.md и REVIEW_BRIEF.md.
- ARCHITECTURE.md дополнена Formula Engine, explain trace, entity profiles и стендом баланса.
- DECISIONS.md разделяет подтверждённые решения, baseline и открытые вопросы.
- ROADMAP.md ставит Formula Engine и балансировочный стенд до массовой реализации контента.

## [0.4.0] — 2026-12-24 (historical entry; requires reconciliation)
- Историческая запись о таксономии аффиксов, угрозе и целевой версии 26.4/26.4.1 сохранена.
- Старое заявление SPEC v1.0 FROZEN снято до восстановления и согласования содержательной спецификации.

## Changelog policy

- Не обозначать проектную идею как реализованную.
- Не объявлять спецификацию frozen без подтверждения пользователя.
- Разделять изменения документации, API и runtime.
- Для breaking changes документировать миграции сохранений и схем datapack.

## 2026-12-28 — M0 Data Pipeline preparation

- Добавлен `M0_IMPLEMENTATION_NOTES.md`: рабочие архитектурные направления, риски, тестовая матрица, открытые вопросы и задания для независимого экспертного ревью.
- Обновлён `INDEX.md`, чтобы заметки M0 были доступны как часть основного маршрута документации.
- На момент подготовки PR #8 окончательная спецификация `DATA_PIPELINE.md` ещё не создавалась; это историческое состояние было superseded последующим PR #9 и exact-version API verification.
- Runtime-код и build-конфигурация не менялись; технические предположения в заметках не считаются подтверждёнными API-контрактами.


## [Unreleased] — 2026-12-28 — M0 Item Data Map empty/LKG contract

- Зафиксировано различие между успешным пустым каталогом и ошибкой построения snapshot.
- Успешный пустой каталог должен публиковаться как новая revision; исчезнувшие эффективные Data Map entries не должны оставаться в snapshot.
- LKG сохраняется только при фактической ошибке collection/validation/build; failed build не меняет snapshot и revision.
- В следующем code PR реализована публикация успешного пустого каталога и безопасное сохранение LKG при RuntimeException; новые unit tests прошли локальный прогон: `clean test` и `clean build` завершились с `BUILD SUCCESSFUL`.
- Только документация; runtime и build configuration не менялись.



## [Unreleased] — 2026-12-28 — M0 empty item-profile snapshot publisher

- Publisher публикует успешно собранный пустой каталог как новый immutable snapshot/revision.
- RuntimeException во время collection/publication логируется; предыдущий LKG сохраняется без увеличения revision.
- Добавлены unit tests для empty snapshot, перехода populated → empty и failed initial build.
- Локальные `.\gradlew.bat clean test` и `.\gradlew.bat clean build` подтверждены разработчиком: обе команды завершились с `BUILD SUCCESSFUL`.


## [Unreleased] — 2026-12-28 — M0 NeoForge GameTest bootstrap

- Инициализирован NeoForge Test Framework из ModuleRPG entrypoint с текущим ModContainer; версии платформы не менялись. Добавлена зависимость `net.neoforged:testframework` той же версии, что и NeoForge.
- Добавлен первый enabled GameTest начального effective item-profile catalog: проверяет наличие diamond/iron sword profiles, их fixture values и отсутствие apple без Data Map entry.
- Проверка читает snapshot активного GameTest server и не вызывает publisher напрямую.
- Изменения кода и теста ещё не скомпилированы/не запущены в целевой среде; GameTestServer verification ожидается.
- Реальный datapack /reload с удалением одной/всех Data Map entries не входит в этот первый срез и остаётся отдельной задачей.

- Исправлена конфигурация зависимостей: NeoForge Test Framework публикуется отдельным артефактом `net.neoforged:testframework` и добавлен как `implementation` для production source set, поскольку bootstrap и тест находятся в `main`.

- Исправлен import `@GameTest`: в NeoForge 26.4.x используется `net.neoforged.testframework.gametest.GameTest`, а не удалённый `net.minecraft.gametest.framework.GameTest`. Это подтверждено исходником NeoForge 26.4.x `tests/.../ItemTests.java`. Повторная компиляция после исправления ещё не выполнена.


## 2026-12-28 — First M0 NeoForge GameTest passed (PR #19 merged)

- Подключён NeoForge Test Framework отдельной зависимостью `net.neoforged:testframework` той же версии, что и NeoForge.
- Исправлен import аннотации `@GameTest` на `net.neoforged.testframework.gametest.GameTest`.
- Добавлен тест `m0_item_profile_initial_effective_catalog`, читающий snapshot активного GameTest server и проверяющий diamond/iron sword profiles и отсутствие apple без Data Map entry.
- Разработчик подтвердил `.\\gradlew.bat clean test` и `.\\gradlew.bat runGameTestServer`: обе команды завершились `BUILD SUCCESSFUL`; GameTest обнаружен и получил `PASSED`, сервер сообщил `All 2 required tests passed`.
- PR #19 слит в `main` merge commit `051d5291693bfbf8e3660e23badc248d947521c3`. Реальный datapack `/reload` removal/empty catalog и LKG failure injection вынесены в следующий PR #20.


## 2026-12-28 — PR #33 merged: controlled Item Instance State mutation

- Add typed mutation result with explicit rejection reasons and `adjustItemLevel` service.
- Validate source, state, nonzero delta, positive resulting level and integer overflow before mutation.
- For a multi-item source, split exactly one item and update only that item; remainder retains its original state. A single-item source is updated in place.
- Rejected operations preserve source count and component. GameTest covers empty source, missing state, zero delta, below-minimum level, overflow, one-item mutation, multi-stack isolation and component compatibility.
- Developer confirmed `clean test` and `runGameTestServer`: both BUILD SUCCESSFUL; all five ModuleRPG GameTests PASSED. Framework: `All 6 required tests passed` including Minecraft default test.
- The LKG `Expected GameTest collection failure` is intentional failure injection; its parent test PASSED.
- PR #33 merged to `main` as `9c3e2e45f5508e5923eb740a02ffd90ca7ae3874`.
- Scope excludes inventory transaction orchestration, network sync, migration, progression rules and gameplay effects.

## 2026-12-28 — PR #34: full audit after PR #33

- Re-audit Git history, M0 runtime, tests, platform baseline and verification evidence after ten PRs following the PR #25 audit checkpoint.
- Synchronize current status and evidence limits across README, AUDIT, INDEX, PROJECT_GUIDE, ROADMAP, TESTING, VERIFICATION and Item Instance State documentation.
- Documentation-only; no Java, Gradle, dependencies, platform versions or runtime behavior changed.


## 2026-12-29 — M0 server authority and client sync

- **PR #39:** public server-authoritative player-inventory mutation facade, server-thread/level guards, native Item Instance State StreamCodec, detached-copy transaction preparation and typed rollback failure.
- **PR #40:** opt-in development sync probe and client-only observer tests; developer-confirmed real-client update, slot move, same-player reconnect and persistence across full dedicated-server restart.
- **Docs audit:** synchronized repository status to main `58e43706d5d1bb004baf1b733d3d4b7f102bba99`.
- **Next:** validated client intent/action path and two-client/shared-context synchronization smoke.


## 2026-12-29 — PR #47 merged: client Item Instance State debug HUD

- PR #47 merged into `main` as `80cdfb5163eb974e18783d211d59dd69179f6de4` (tested head `2918747d4374af4b00d09ec39b14c9908cd27c64`).
- Added an opt-in, client-only, read-only F6 HUD for the locally observed main-hand ItemStack: item ID, count, component presence, schema version and level.
- Developer-confirmed `clean test` and `runGameTestServer` succeeded; all 12 required GameTests passed. Manual client checks covered empty hand, missing component, schema-v1 level 42 and F6 toggle; F8/F9/F10 development smoke actions were also exercised.
- HUD is not an authoritative server display or client/server comparison. No payload, mutation, dependency, platform change or CI pass is claimed.


## PR #50 development checkpoint (historical; superseded by merge entry below)

- Added the first world-scoped Item Profile Override pipeline slice on a feature branch: schema-v1 JSON document, strict parsing, per-record validation diagnostics, field-level inheritance and startup/reload snapshot integration.
- Added JVM tests and a GameTest for patch merge, invalid-document LKG retention, reload publication and override removal.
- Not merged and not yet verified on the developer's local Minecraft/Gradle environment.

## 2026-12-29 — PR #50 verification update and missing-file guard

- Hardened optional-file detection: use `Files.notExists` instead of `Files.exists`. Definite absence means no overrides; an indeterminate existence check falls through to file reading, where I/O failure prevents candidate publication and retains LKG.
- Developer confirmed `.\gradlew.bat clean test`: `BUILD SUCCESSFUL` (6 actionable tasks).
- Developer confirmed `.\gradlew.bat runGameTestServer`: all 13 required GameTests passed.
- Manual dedicated-server checks passed: startup loaded the world override; changing diamond sword `base_damage` from 12.0 to 15.0 and issuing `/reload` published revision 3 with 15.0; an empty overrides object then published revision 4 and restored base 7.0. Inherited attack speed remained 1.6; iron sword remained 6.0.
- Malformed-document LKG retention is covered by the passing GameTest. At this historical checkpoint PR #50 was still open; no GitHub Actions run/status was present. These are local results, not CI results; the later merge is recorded below.

- Follow-up gate: the recorded Gradle/GameTest runs predate the final `Files.notExists` guard commit `f95a854`; rerun both automated commands on that exact head before merge.


## [Unreleased] — 2026-12-29 — PR #50 final-head verification

- Closed the final-head verification gate after rerunning `clean test` and `runGameTestServer` on `edba4870137a69e44ac4c8007659dd56bb020a86`.
- Both commands completed successfully; all 13 required GameTests passed, including the world override reload/LKG scenario.
- Verification is local developer-provided evidence; no GitHub Actions CI result is claimed.

## 2026-12-29 — PR #50 merged: world-scoped Item Profile Overrides

- PR #50 merged into `main` as `02c7b08f47c5144cab698496f64020b90adec3be` (tested PR head `5c3385897ddc06093be1a326c8626e2e6db33981`; final runtime code tested on `edba4870137a69e44ac4c8007659dd56bb020a86`).
- Adds schema-v1 world-local Item Profile Overrides at `<world>/data/modulerpg/item_profile_overrides.json`, layered over effective NeoForge Item Data Maps.
- Implements startup and datapack-reload loading, strict document validation, per-record diagnostics, partial field inheritance, immutable snapshot publication and LKG retention on document-level failure.
- Developer-confirmed: `clean test` and `runGameTestServer` succeeded; all 13 required GameTests passed. Dedicated-server startup, live `/reload` update and empty-document reversion were manually verified.
- No GitHub Actions checks/runs were present; CI success is not claimed. Broader Data Pipeline, Scanner/Classifier, universal source merge and gameplay integration remain out of scope.

Earlier PR #50 entries in this changelog are chronological development/verification checkpoints; this merge entry is the final status.


## 2026-12-29 — PR #52 implementation started (historical checkpoint; superseded by merge entry at top)

- Added server datapack Item Definition resource loading on branch `feature/datapack-item-definition-loader`.
- Added a separate immutable Definition catalog, strict field allowlist, typed Codec decode, resource-ID matching, per-resource diagnostics and unresolved-item validation.
- Added JVM test coverage for core catalog assembly and validation cases.
- No Gradle tests, GameTests or manual server reload checks have yet been run on this branch. Draft PR #52 is open; it has not been merged or released.

## 2026-12-30 — Item Instance Identity & Generation Model (design baseline)

- Добавлен архитектурный контракт per-ItemStack Definition/Instance identity.
- Зафиксирован общий механизм числовой генерации с тремя стратегиями: CENTERED_RANGE, FIXED_RANGE и RANGE_OFFSET.
- Разделены генерация параметров экземпляра, сохранённые интервалы характеристик и возможный боевой random roll.
- Runtime-реализация не входит в этот документационный срез.


## 2026-12-30 — Data-driven stat resolution and rebalance design

- Added [BALANCE_RULES_AND_REBALANCE.md](BALANCE_RULES_AND_REBALANCE.md): reusable fundamental mechanics vs concrete typed stats, data-driven catalogs, dependency-aware Stat Resolver, derived cache baseline, and explicit new-only/all-existing rebalance scope.
- Defined reviewable Rebalance Change Request with diff, preview, validation, administrator approval and audit; distinguished rules-snapshot activation from migrations that rewrite persisted instance facts.
- Recorded confirmed direction and open implementation questions in DECISIONS.md. No runtime code or migration engine was added.


## 2026-12-30 — Architecture audit and contract corrections

- Audited main `f9911d6`, PR #54 and current source data models; recorded evidence boundaries and unimplemented scope in [ARCHITECTURE_REVIEW_2026-12-30.md](ARCHITECTURE_REVIEW_2026-12-30.md).
- Clarified Formula Engine vs Stat Resolver responsibilities; separated two user-facing rebalance scopes from three technical change classes.
- Added stack-count/unique-identity lifecycle blocker, conversion semantics baseline, catalog boundaries, cache context constraints and corrected illustrative arithmetic.
- No runtime code or tests changed/run.


## 2026-12-30 — D-092: count-one individualized RPG identity

- Confirmed each individualized RPG Item Instance is non-stackable (`ItemStack count = 1`).
- Distinct instances never merge even when their data is identical; ordinary non-individualized stacks remain stackable.
- Documented the invariant and remaining creation/clone/mutation enforcement work. No runtime implementation or tests changed.


## 2026-12-30 — Consolidated RPG systems architecture

- Added `RPG_SYSTEMS_MASTER_DESIGN.md` as the single cross-system design entry point.
- Consolidated Item Instance generation and identity, Item Level/Rarity/Quality, Mastery, Identification, Echo, elements, Control Resistance, affix/suffix synergies, Mutagens, monster modifiers, Formula Engine/Resolver and rebalance contracts.
- Added D-093—D-102 and Q-038—Q-051; linked the master design from README and INDEX and updated SPEC/ROADMAP/AUDIT.
- Documentation-only; no runtime code or tests changed/run. No CI pass is claimed.


## 2026-12-30 — PR #55 merged; post-merge documentation reconciliation

- PR #55 merged into `main` as `d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1`.
- Consolidated RPG system architecture is now part of main in `docs/RPG_SYSTEMS_MASTER_DESIGN.md`.
- Updated current-main pointers and verification boundaries in README, INDEX, ROADMAP, AUDIT, DEVELOPMENT_LOG, VERIFICATION and TESTING.
- Documentation-only. No runtime source/build configuration changed; no Gradle/test/runtime command was run after merge. No CI pass is claimed because GitHub reports zero check runs and zero status entries.


## 2026-12-30 — PR #56 merged; current-main checkpoint

- PR #56 merged into `main` as `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74`.
- Reconciled current-main SHA references across project entry points and verification records.
- PR #56 is documentation-only (9 files; 80 additions, 20 deletions); no runtime/build/test source changed.
- No Gradle, unit test, GameTest or gameplay smoke was run after merge. GitHub reports zero check runs and zero status entries; no CI pass is claimed.


## 2026-12-30 — PR #57 merged; source audit recorded

- PR #57 merged into `main` as `405e1a1fc620d32b50d82ca51eac084545a72128`.
- Added a read-only source audit covering M0 runtime boundaries and the M1 identity blocker.
- Clarified that D-092 count-one/unique-instance enforcement is not implemented by the provisional no-ID Item Instance State v1; current stack/split/merge tests are legacy prototype coverage.
- Documentation-only; no runtime code changed and no tests were rerun. No CI pass is claimed.
