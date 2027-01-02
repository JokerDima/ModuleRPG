# Source-aware live loot pipeline — new integration test (2026-12-31)

The branch `feature/live-source-loot-tests` adds `m1_item_loot_modifier_exact_source_pipeline`. It retrieves the vanilla zombie and simple-dungeon loot tables from the active server registries and calls the non-raw `LootTable.getRandomItems(LootParams, seed)` API, which executes Global Loot Modifiers. A package-private observer captures the vanilla input list and modified output list during the same Global Loot Modifier invocation; this avoids an invalid same-seed comparison for the simple-dungeon table, which declares its own `random_sequence`. The test verifies preservation of vanilla item counts, exactly one appended RPG stack, generated UUID/Definition/level/rarity/count/max-stack, and negative controls for unrelated skeleton/chest-table sources. The temporary server rule snapshot and observer are restored in `finally` blocks.

An opt-in fixture for a manual disposable-world test is under `test-fixtures/live-source-loot-pack`; it must never be copied into production `src/main/resources/data`. Full procedure and limitations: [SOURCE_AWARE_LOOT_TESTING.md](SOURCE_AWARE_LOOT_TESTING.md).

**Evidence status:** GitHub Actions run [#238](https://github.com/JokerDima/ModuleRPG/actions/runs/52990572088) passed on exact commit `3cfe3b28f1a83d225cb3adad64ffa0550b0b869d`: `clean test runGameTestServer build` — `BUILD SUCCESSFUL`; all 26 required GameTests passed, including `m1_item_loot_modifier_exact_source_pipeline`; `runSingleplayer --dry-run` passed and the JAR artifact was uploaded. Manual disposable-world mob-kill / `/loot give` smoke is pending. The GameTest does not simulate the full entity death dispatch or physical chest BlockEntity population.

---

# Свежий локальный baseline — 2026-12-30

На ветке PR #60 разработчик подтвердил на exact commit `f645df8986a5fc8330f14ccef89050c946d47d12`:

- `.\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- GameTestServer: 13 required tests passed; Test Framework summary перечисляет 12 именованных ModuleRPG M0 tests, все Passed.

Это проверка существующей M0 regression suite, а не acceptance tests Item Update Pipeline. UUID identity, balance revision, request queue, idempotency, retries, cross-save crash recovery и сторонние storage adapters ещё не реализованы и не проверены. Намеренная malformed-JSON ошибка в LKG тесте завершается статусом PASSED. Подробности: [LOCAL_BASELINE_VERIFICATION_2026-12-30.md](LOCAL_BASELINE_VERIFICATION_2026-12-30.md). CI pass не заявляется.



# Текущий статус проверок (2026-12-29; main 032041266e3262ab7ffeb60d939afa5e5c56cb47)

Последний runtime/test slice — PR #52, datapack Item Definition loader. На кодовом head `86ee71d` разработчик подтвердил `clean test` и `runGameTestServer` — BUILD SUCCESSFUL; все 13 required GameTests прошли. Это M0 regression suite: отдельного GameTest для нового Item Definition reload listener нет. Dedicated-server smoke подтвердил valid resource load, повторную публикацию через `/reload`, изоляцию malformed JSON и unresolved item reference и восстановление чистого каталога после удаления ошибочных ресурсов. CI pass не заявляется.

Предыдущий PR #50 evidence остаётся актуальным: 13 required GameTests и dedicated-server startup/reload/reversion smoke для world-scoped Item Profile Overrides. Подробности ниже.
## PR #42 — validated development container action and two-client smoke (verified)

- `clean test` — `BUILD SUCCESSFUL`; `runGameTestServer` — `BUILD SUCCESSFUL`; 12 required GameTests passed.
- F9 stale request rejected before mutation; F8 applied 42→43; F9 rejected stale request after mutation; F10 menu slot 999 rejected as `INVALID_MENU_SLOT`.
- Second-client observer `m0_item_instance_state_second_client_observes_shared_container_action` PASSED.
- Tests were run by the developer on PR head `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`; no GitHub Actions checks were present.

## PR #37 — player inventory, item-entity lifecycle and disk persistence (verified; merged to main)

Developer confirmed on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta:

- `.\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- All 10 ModuleRPG GameTests PASSED; Test Framework summary: `All 11 required tests passed` (10 ModuleRPG tests plus one Minecraft default test).

New GameTests:

- `m0_item_instance_state_player_inventory_transaction`: runs the production inventory transaction service against a ticking survival `GameTestPlayer`; verifies count 3 / level 7 remains in the source slot and count 1 / level 9 is placed in the destination slot.
- `m0_item_instance_state_drop_pickup`: calls `Player.drop(toDrop, true, Prediction.SERVER_ONLY)`, verifies the spawned `ItemEntity` retains the exact component, then waits for normal vanilla pickup and verifies the component on the player inventory stack.

### Dedicated-server disk persistence smoke — manually completed

This is a manual stop/restart smoke test, separate from GameTests and the in-memory BlockSnapshot serialization test.

1. The dedicated server ran from the project's `run` directory and loaded world `world`.
2. The chest at absolute coordinates `(0, 100, 0)` contained 5 diamonds with `schema_version: 1, item_level: 37`.
3. **First restart cycle:** the server received `save-all` at 22:55:11 and `stop` at 22:55:23. Logs show `Saving players`, `Saving worlds` and chunk saves for overworld, Nether and End. After reconnecting at 22:56:12, `/data get block 0 100 0 Items` at 22:56:44 still returned count 5 / level 37.
4. **Second restart cycle:** two diamonds with `schema_version: 1, item_level: 23` were issued to the player at 22:58:05. The world was saved at 22:58:12 and the server stopped at 22:58:16. A new `.\gradlew.bat runServer` process started at 22:58:27, loaded the same `run/world` and reached `Done` at 22:58:39. After reconnecting at 22:58:43, `/data get entity @s Inventory` at 22:58:48 returned count 2 / level 23.

**Result:** persistent Item Instance State was observed on both a chest-held ItemStack and a player-inventory ItemStack after a clean dedicated-server process stop and reopening the same world.

**Evidence boundary:** this is a manually observed local dev smoke, not an automated disk test. It covers the recorded chest and player inventory examples only; it does not prove arbitrary third-party Container behavior, crash recovery, backup restoration, migration, network sync or production multiplayer. The `runServer` Gradle task is long-running; do not require a `BUILD SUCCESSFUL` line while the server is intentionally running.

**Environment note:** one startup emitted log-file deletion warnings because the client was still using shared files under `run/logs`. The server started and persistence checks succeeded. Stop both client and server before the next clean run to avoid shared-log contention.


---

## PR #35 — Item Instance State inventory transaction (merged and locally verified)

Developer confirmed on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta:

- `.\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- Eight ModuleRPG GameTests PASSED; Test Framework summary: `All 9 required tests passed` (eight ModuleRPG tests and one Minecraft default test).
- New scenarios verify multi-stack placement into an empty slot, merge into an item+component-compatible stack, count-one in-place replacement, full-container rejection with source/destination unchanged, and rollback after an injected slot-write failure.
- The LKG `Expected GameTest collection failure` is intentional failure injection in the Item Profile lifecycle test; the parent test PASSED. The existing deprecation note in `ProfileSnapshotLifecycle` is non-blocking.

**Evidence boundary:** this verifies the transaction behavior against GameTest containers, including successful placement and a recoverable injected commit failure. It does not establish disk-backed world save followed by process shutdown/reopen, dedicated `runServer`, arbitrary third-party Container semantics, network synchronization, migration or gameplay integration. The transaction expects synchronous `Container#setItem` semantics; authoritative server-side invocation remains the caller's responsibility. A `ROLLBACK_FAILED` result indicates a serious invariant failure, not a normal rejection.

---

# Testing Strategy — автоматическая проверка ModuleRPG

**Статус:** JUnit Jupiter и NeoForge Test Framework подключены. JVM unit tests для revisioned snapshot contracts, ItemRpgProfile Codec и publisher проходят. PR #20 GameTest для world-datapack reload, удаления entries, empty catalog и controlled LKG failure injection подтверждён разработчиком на GameTestServer (`PASSED`). PR #24 также проверен: `clean test` и `runGameTestServer` завершились `BUILD SUCCESSFUL`; оба ModuleRPG GameTests получили `PASSED`. Initial-empty тест проверяет startup entry point после очистки store с пустым collector, но не настоящий fresh server boot с пустыми effective Data Maps.

## 1. Принцип

Автоматизация сокращает ручную проверку, но не заменяет полностью игровой опыт. Одна и та же production-логика формул и боя используется в runtime и тестовом runner. Не создавать упрощённую тестовую формулу, которая расходится с игрой.

## 2. Уровни тестирования

### Unit tests
Формульные операции и порядок стадий; агрегация модификаторов; конверсия и damage packet; schema validation, merge и наследование; классификатор на фиксированных registry fixtures; loot distribution с детерминированными seeds; прогрессирующие шкалы и накопление очков.

Текущая первая тестовая база M0:
- `RevisionedSnapshotStore`: initial revision, последовательные публикации, независимость владельцев, очистка/reset, откат при исключении factory, проверка согласованности revision и конкурентные публикации;
- `ItemProfileSnapshot`: defensive copy, immutable map и стабильный порядок namespaced IDs.

Запуск локально: `./gradlew test` (Windows PowerShell: `./gradlew.bat clean test`). `RevisionedSnapshotStore` остаётся pure-JVM компонентом; тесты `ItemProfileSnapshot` используют Minecraft-типы, поэтому test source set явно наследует compile/runtime classpaths `main`, куда ModDevGradle подключает Minecraft/NeoForge. Эти тесты не запускают Minecraft client/server; они проверяют unit-контракты. Интеграционное поведение NeoForge проверяется отдельно.

### GameTests / integration tests

PR #24 adds and locally verifies `m0_item_profile_initial_empty_catalog_publication`. It clears the active GameTest server's per-server snapshot store, invokes the same package-private initial-publication entry point used by ServerStartedEvent with a successful empty collector, and asserts that an empty snapshot exists at revision 1. The original catalog is restored in finally.

Boundary: this tests the initial-publication code path and empty-result handling after a store reset. It does not modify already-loaded Data Map resources and does not prove a fresh Minecraft server boot with an actually empty effective Data Map. That end-to-end startup fixture remains open.
GameTest PR #19 `m0_item_profile_initial_effective_catalog` успешно проверен разработчиком на GameTestServer: diamond sword (`7.0 / 1.6`) и iron sword (`6.0 / 1.6`) присутствуют, apple без Data Map entry отсутствует.

В PR #20 этот сценарий был объединён с `m0_item_profile_datapack_reload_lifecycle` и теперь находится в `main`. Новый тест создаёт временный datapack в каталоге текущего GameTest world, обнаруживает его через `PackRepository`, включает и запускает штатный `MinecraftServer.reloadResources` pipeline. Проверяются: изменение diamond sword profile, удаление iron sword entry, последующее удаление всех entries с публикацией пустого snapshot и увеличение revision.

**Граница проверки LKG:** это failure injection на production publication boundary, а не утверждение, что некорректный JSON обязательно прерывает весь Minecraft reload. В NeoForge 26.4.1.5-beta `DataMapLoader.readData` перехватывает исключение при чтении отдельного Data Map resource, логирует его и продолжает загрузку; поэтому malformed JSON не является надёжным способом симулировать общий server reload failure. Разработчик подтвердил выполнение GameTest PR #20: `clean test` и `runGameTestServer` завершились `BUILD SUCCESSFUL`, тест получил `PASSED`.

Загрузка на целевом NeoForge; spawn и классификация vanilla entity; назначение RPG-профиля живой сущности; атака, уклонение, блок, броня, резисты, shield и post-hit effects; сохранение/загрузка игрока, существа и item instance; server/client sync и dedicated server без client-only классов.

### Scenario / balance tests
Сценарий задаётся данными: персонаж + билд + предметы + способности + монстр/группа + сложность + окружение + seed.

Метрики: TTK, time to death/survival time, число попаданий, ожидаемый и фактический урон по каналам, mitigated/blocked/dodged damage, расход здоровья/маны/стамины, uptime статусов, частота эффектов, распределение по множеству seed, распределение уровня/раритета/аффиксов лута.

### Regression tests
Каждое исправление формулы или баланса получает сценарий, фиксирующий ожидаемое поведение. Изменение результата требует явного обновления baseline и объяснения.

## 3. Детерминизм

- Seed задаётся сценарием.
- Случайные решения используют контролируемый RNG API.
- Порядок модификаторов и обработчиков событий детерминирован.
- Отчёт включает версии схемы, формулы, профилей и seed.
- Статистические тесты используют диапазоны/допуски, а не один прогон.

## 4. Инварианты

- Физический/магический урон не становится отрицательным.
- Конверсия не теряет/не дублирует объём, если формула явно не задаёт изменение.
- Сумма конверсий соблюдает заданный cap.
- Невалидная конфигурация не заменяет последний корректный snapshot.
- Неизвестные данные не удаляются молча.
- Предмет без RPG profile сохраняет vanilla-поведение.
- Повторная загрузка одинаковых данных даёт тот же результат.
- GUI, команды и файлы используют одну модель.
- Одинаковая атака с одинаковыми входами даёт одинаковый результат.
- Игрок и монстр используют один attack/damage pipeline.
- Если доступной маны меньше полной стоимости магической части, магическая часть не наносит урон и не списывает частичную стоимость.
- При нехватке маны физическая часть смешанной атаки сохраняется.
- Одинаковый mana-gating результат проверяется для игрока и существа.
- Сконвертированная в магию доля не возвращается в физический урон при нехватке маны.

## 5. Отчёты

Каждый запуск создаёт JSON-отчёт и читаемое резюме: pass/fail, различия с baseline, входные данные, explain trace, причины отклонения. Отчёт помогает локализовать причину, но не должен автоматически менять баланс.

## 6. CI

Предлагаемые jobs: Gradle build, unit tests, static checks/formatting при выборе инструмента, GameTestServer smoke tests, data/schema validation, scenario regression suite на фиксированных seeds.

CI вводится после подтверждения локальной воспроизводимой сборки и доступности целевого NeoForge test run.

## 7. Что автоматизация не решает полностью

Субъективное ощущение темпа боя, читаемость телеграфов, удовольствие от прогрессии, ясность HUD/tooltips и неожиданные взаимодействия с произвольными сторонними модами требуют коротких ручных игровых сессий.


Дополнительный боевой regression invariant: обычные on-hit эффекты не срабатывают при уклонении или нулевом фактически нанесённом уроне. On-block/defense эффекты проверяются отдельными событиями и условиями.


### Regression cases: mana-gated attacks

Минимальный обязательный набор:
1. Достаточно маны: полная стоимость списана, магическая и физическая части наносятся согласно формулам.
2. Маны ровно по стоимости: атака выполняет магическую часть, остаток маны равен нулю.
3. Маны меньше стоимости: магическая часть пропущена, мана не списывается частично, физическая часть остаётся.
4. Чисто магическая атака без достаточной маны: урон от магического компонента равен нулю.
5. Смешанная атака с конверсией: при нехватке маны сконвертированная доля не возвращается в физический пакет.
6. Все случаи выше выполняются для игрока и существа через общий production pipeline.


## 7. Formula Engine safety и authoring tests

До принятия M1 должны существовать unit/property-based tests для:
- размерностей и несовместимых операций;
- вложенных выражений, скобок и приоритета;
- произвольного порядка стадий и explain trace;
- совместимых, рекомендуемых и нерекомендуемых блоков;
- семантических предупреждений без необоснованной блокировки допустимых формул;
- деления на ноль, NaN, Infinity, переполнения и граничных значений;
- предельной глубины дерева, количества узлов, ссылок и входных данных;
- циклических зависимостей и попыток неограниченного вычисления;
- детерминизма, изоляции ошибок и безопасной fallback-политики;
- atomic publish, сохранения последнего корректного snapshot и rollback;
- локализации RU/EN, fallback и появления новых поддерживаемых игровых определений в Formula Builder.

Обязательные safety constraints проверяются самим Core, а не только UI. Ошибочные результаты не должны попадать в persistent state или сохранения. Подробный контракт: [FORMULA_ENGINE.md](FORMULA_ENGINE.md).


## M0 Item Data Map catalog publication — required next tests

The next publisher slice must cover the distinction between a successful empty result and a failed build:

1. Successful initial collection with zero profiles publishes revision 1 with an empty immutable map.
2. A non-empty snapshot followed by a successful empty collection publishes the empty snapshot at the next revision; it does not retain stale entries.
3. Removing one effective Data Map entry removes only that item from the next snapshot.
4. An item without an effective ITEM_PROFILE entry is absent from the catalog.
5. A collection/validation/snapshot factory failure after a valid publication preserves the exact previous snapshot and revision.
6. A failed initial build leaves no snapshot; it is not converted into a successful empty result.
7. A later successful collection can publish normally after a failure.

Use pure unit tests for the publication policy and failure injection. Use NeoForge integration/GameTests separately to verify that the effective Data Map view after initial load and /reload matches the publisher input. An empty map is a valid success value and must never be used as a proxy for failure.


## M0 Item Data Map catalog publication — unit coverage added

The publisher implementation now treats a successfully collected empty map as an authoritative catalog and publishes it as the next revision. Runtime collection and publication are guarded so a RuntimeException before successful publication is logged and leaves the previous snapshot untouched.

Unit coverage added:
- empty ItemProfileSnapshot is valid and immutable;
- a successful empty catalog replaces a populated snapshot and advances revision;
- a failed initial factory leaves the store without a snapshot;
- existing failure-retention test verifies that a failed replacement keeps the exact previous snapshot.

These are JVM unit tests. They do not prove the NeoForge Data Map loader's effective result or event ordering; that remains an integration/GameTest task.


## M0 GameTest bootstrap — initial effective item-profile catalog

A first NeoForge Test Framework integration has been added to the mod entrypoint. The framework collects annotation-based tests from the ModuleRPG ModContainer; the existing gameTestServer run configuration is used. The framework is added as a separate dependency matching the project's NeoForge version; no platform-version change is introduced.

The initial effective-catalog GameTest was added in PR #19 and successfully executed on GameTestServer on 2026-12-28. The developer confirmed `clean test` and `runGameTestServer` as `BUILD SUCCESSFUL`; the framework discovered the test, reported `PASSED`, and the server reported `All 2 required tests passed`.

The test now lives inside the expanded PR #20 scenario `m0_item_profile_datapack_reload_lifecycle`, which also covers a controlled world-datapack reload, one-entry removal, full empty catalog publication, and LKG failure injection. The developer ran the branch locally: `clean test` and `runGameTestServer` both reported `BUILD SUCCESSFUL`, and the test passed.

**Dependency note:** NeoForge Test Framework is a separate artifact (`net.neoforged:testframework`) and is declared as an `implementation` dependency because the framework bootstrap and annotated GameTest currently live in the main source set.


### PR #20 — controlled world-datapack reload fixture (merged and locally verified)

- Временный datapack создаётся внутри каталога GameTest world и удаляется после сценария; выбранный pack удаляется из `PackRepository`, после чего выполняется reload для восстановления встроенного каталога.
- Успешный сценарий reload проходит через `MinecraftServer.reloadResources`, а snapshot читается из реального per-server store после события `TagsUpdatedEvent.ServerDataLoad`. Тест не вызывает publisher на success path.
- LKG проверяется отдельной детерминированной ошибкой collection через общий production publication boundary. Это не подмена Data Map reload и не тест того, что malformed JSON валит весь reload.
- PR #20 слит в `main` (`ba5160ece67d4489e6350db1d88b08923cc85d72`). Разработчик подтвердил `clean test` и `runGameTestServer` (`BUILD SUCCESSFUL`); GameTest `m0_item_profile_datapack_reload_lifecycle` получил `PASSED`.


## Текущая проверенная граница M0 (после PR #20)

- JVM unit tests: revisioned snapshot contracts, immutability, deterministic ordering, empty catalog и failure retention.
- NeoForge GameTestServer: начальный effective catalog, реальный world datapack reload, override профиля, удаление одной и всех Data Map entries, empty snapshot publication, controlled LKG failure injection и fixture cleanup/restoration.
- LKG failure injection проверяет collector/publication boundary; полный отказ Minecraft resource reload не проверен.
- Начальный запуск сервера с изначально пустым эффективным Item Data Map каталогом ещё не проверен отдельным NeoForge GameTest; PR #20 проверяет переход populated → empty через reload.
- Обычный `runServer`, CI и полный RPG runtime остаются отдельными незакрытыми проверками.


## M0 ItemRpgProfile Codec contract — locally passed

A dedicated JVM test class `ItemRpgProfileCodecTest` has been added on the current work branch. It exercises the production `ItemRpgProfile.CODEC` through Mojang `JsonOps`:
- valid profile decode and encode round-trip;
- both fields are required;
- non-numeric field values are rejected;
- `base_damage` rejects negative, NaN and both infinities, while zero is accepted;
- `attack_speed` rejects zero, negative, NaN and both infinities.

These tests do not establish gameplay semantics for either field and do not add stable diagnostic codes; they verify the existing Codec constraints only. Developer confirmed `.\gradlew.bat clean test` on this branch: `BUILD SUCCESSFUL` (6 actionable tasks; 5 executed, 1 from cache). This confirms the JVM test suite passed in the reported local run.


### Typed Definition / validation tests — PR #26 (локально проверено; merged)

Добавлены JVM tests для:
- round-trip двух отдельных ID codecs и сохранения различия Java types;
- полного decode/encode round-trip `ItemRpgDefinition`, обязательности всех полей и отклонения невалидного вложенного Item Profile;
- duplicate Definition ID и unresolved item registry reference со стабильными diagnostic codes/severity/field paths;
- детерминированного порядка диагностик и defensive copy результата;
- constructor-level finite/sign invariants `ItemRpgProfile`.

Это pure-JVM validation slice; GameTest для нового validator не требуется, поскольку он не регистрирует новый Minecraft registry и не подключается к runtime lifecycle. Разработчик подтвердил `.\gradlew.bat clean test` — `BUILD SUCCESSFUL`. Дополнительно выполнен `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`; оба существующих ModuleRPG lifecycle GameTests (`m0_item_profile_datapack_reload_lifecycle`, `m0_item_profile_initial_empty_catalog_publication`) получили `PASSED`, framework сообщил `All 3 required tests passed`. Это regression coverage, а не GameTest нового validator. Подробности и ограничения — в `VERIFICATION.md`.


## M0 Item Instance State Data Component prototype — PR #30 (verification pending)

The feature branch adds:
- JVM Codec tests for v1 round-trip, required fields, unsupported schema versions, positive item level, and direct-constructor invariants.
- A NeoForge GameTest that attaches the registered persistent component to a diamond stack, checks copy and split preservation, checks component-aware stack compatibility for equal/different states, verifies ItemStack Codec encode/decode with registry-aware NBT ops, and confirms vanilla stacks receive no implicit state.

Expected owner commands after fetching the PR branch:

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

**Status:** source and tests are committed to the PR branch, but no local build or GameTest result has been reported yet. The GameTest exercises ItemStack codec serialization, not a full process restart or disk-backed world save/load. Stack compatibility is checked through Minecraft's component comparison predicate; no custom inventory merge implementation is introduced.


## M0 Item Instance State — container BlockEntity serialization (PR #31 pending)

The branch extends the existing stack lifecycle GameTest with a vanilla chest integration scenario:

- Attach RPG state to a diamond stack and store it in a chest inventory.
- Capture the chest using NeoForge BlockSnapshot, which calls BlockEntity.saveWithFullMetadata.
- Recreate the saved BlockEntity and restore the chest into the GameTest world, verifying item type, stack count and RPG component.
- Extract part of the stack, verify the remainder, transfer the extracted stack to a second chest, and verify state/count again.
- Store an ordinary diamond stack in another slot and confirm it does not gain RPG state.
- JVM Codec tests also cover wrong field types, fractional item level, and Integer.MAX_VALUE.

Run after fetching the branch:

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

**Important limit:** BlockEntity save/load serialization and restoration are exercised, but the test does not write/reopen a world across a server process restart. It must not be reported as disk-backed world persistence.


## PR #31 — Item Instance State container lifecycle (verified)

Developer confirmed ` .\gradlew.bat clean test` and ` .\gradlew.bat runGameTestServer` as `BUILD SUCCESSFUL` on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta. Four ModuleRPG GameTests passed, including `m0_item_instance_state_container_save_load`. This test captures a chest with NeoForge BlockSnapshot, recreates its BlockEntity from serialized data, restores it in the active GameTest world, and checks extraction/remainder/second-container transfer. JVM Codec tests reject fractional integer values and 32-bit overflow while accepting integral numeric values.

**Boundary:** this does not write chunk/world data to disk, stop the server process, or reopen a world. Disk-backed restart persistence remains unverified. Network synchronization, migration and gameplay mutation remain separate tasks.


## PR #33 — controlled Item Instance State mutation (verified)

Developer confirmed on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta:

- `.\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- Five ModuleRPG GameTests PASSED: `m0_item_instance_state_mutation_lifecycle`, `m0_item_instance_state_container_save_load`, `m0_item_instance_state_stack_lifecycle`, `m0_item_profile_datapack_reload_lifecycle`, `m0_item_profile_initial_empty_catalog_publication`.
- Framework summary: `All 6 required tests passed` including one Minecraft default test.

Mutation coverage includes multi-stack count=1 isolation, single-stack mutation, component compatibility, empty/missing-state/zero-delta/below-minimum/overflow rejections and failure atomicity. The logged `Expected GameTest collection failure` is intentional LKG injection in a different test; its parent test PASSED.

**Boundary:** no inventory slot transaction or rollback is tested. Container test remains in-world BlockEntity serialization/recreation, not disk-backed world restart. Network sync, migration and gameplay integration are not covered.


## Item Instance State inventory transaction tests — PR #35

The new GameTests exercise the container transaction boundary above `ItemRpgInstanceStateMutationService`:

- multi-item source → changed item placed in an empty slot; remainder retains its previous state;
- multi-item source → changed item merges into an existing stack with matching item and all components;
- count-one source → state changes in place without requiring another slot;
- full container with no compatible capacity → rejection with source and occupied slots unchanged;
- injected source-slot commit failure after destination placement → touched slots are restored and the result reports `COMMIT_FAILED_ROLLED_BACK`.

**Verification is pending** until the developer runs `.gradlew.bat clean test` and `.gradlew.bat runGameTestServer` on the PR branch. These tests do not establish disk-backed world restart persistence or dedicated-server behavior.


## PR #39 branch — server authority, network codec and transaction hardening (verification pending)

Expected local commands on `feat/m0-server-authoritative-instance-state-2026-12-29`:

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

New/extended coverage on the branch:

- JVM StreamCodec round trip for schema-v1 Item Instance State and rejection of a non-positive decoded level.
- Player inventory GameTest now enters through the public server facade, and checks null-player rejection.
- Mutation GameTest verifies that preparing changed/remainder stacks does not mutate the original source object.
- Inventory transaction GameTest injects an exception during rollback read-back and expects a typed `ROLLBACK_FAILED` result.
- Existing placement, capacity, rollback, player drop/pickup and Data Map lifecycle GameTests remain regression coverage.

**Not covered by these commands alone:** actual live server-to-client component synchronization, late-join synchronization, integrated-client rendering, or a fresh dedicated-server client session. Those require a client-capable integration/manual smoke test. No result is claimed until the developer supplies local command output.


## PR #39 — automated verification confirmed (2026-12-29)

Developer-provided local results on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25:

- `.\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- 11 ModuleRPG GameTests PASSED; framework summary: `All 12 required tests passed` (11 ModuleRPG tests plus one Minecraft default test).
- New StreamCodec round-trip, public player-facade, detached mutation preparation and rollback read-failure tests passed.
- Existing inventory placement/capacity/rollback, player drop/pickup and Data Map lifecycle tests passed.

The `Expected GameTest collection failure` stack trace is intentional LKG failure injection; its parent Item Profile lifecycle test reports PASSED. At the time of PR #39 alone, actual live server-to-client synchronization had not yet been verified; PR #40 supplies the subsequent real-client evidence below.


## PR #40 — live client synchronization smoke confirmed (2026-12-29)

The dedicated-server + real-client smoke was completed on the stacked PR #40 branch. `/modulerpg syncprobe` created the level-42 component on the server; the real client receive test passed, the slot-move test passed after moving the item from slot 35 to slot 34, and both tests passed again after same-player disconnect/reconnect. This verifies the documented single-client inventory update and reconnect path. A later full dedicated-server + client process restart also retained the level-42 item in the saved player inventory; after the same player logged back in, both client tests passed again. It does not verify a second distinct client, shared-container observation or modified-client security. Automated `clean test` and `runGameTestServer` also passed on the branch; all 11 ModuleRPG GameTests passed.


## PR #39/#40 — server facade and real-client synchronization

Automated checks developer-confirmed on both PR branches:
- `.\gradlew.bat clean test` — BUILD SUCCESSFUL.
- `.\gradlew.bat runGameTestServer` — BUILD SUCCESSFUL.
- 11 ModuleRPG GameTests passed; framework summary: All 12 required tests passed.

Additional coverage:
- Public server facade rejects null player and enforces ServerLevel / owning server thread preconditions.
- StreamCodec round-trip and invalid-level coverage.
- Detached mutation preparation and rollback read failure coverage.
- Client-only event tests inspect the real local player's inventory after server synchronization.
- Manual smoke checks server update, slot movement, same-player reconnect and persistence after full dedicated-server process restart.

**Coverage boundary:** the real-client smoke covers one player/client. Add a separate two-client/shared-container scenario before claiming multiplayer observer synchronization. Do not treat this as adversarial security or anti-cheat verification.


## PR #42 — validated container action and two-client shared-container observer

Automated checks were run by the developer on PR HEAD `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`:
- `.\gradlew.bat clean test` — BUILD SUCCESSFUL.
- `.\gradlew.bat runGameTestServer` — BUILD SUCCESSFUL; all 12 required GameTests passed.
- The logged `Expected GameTest collection failure` is intentional LKG failure injection; its parent lifecycle GameTest passed.

Manual dedicated-server test used two real clients connected to the same server, with both clients keeping the same chest open:
- F9 before F8: server rejected stale expected level with `STALE_STATE`.
- F8: server applied the action to chest slot 0, level 42 → 43.
- Observer client: `m0_item_instance_state_second_client_observes_shared_container_action` PASSED.
- F9 after F8: server rejected stale expected level with `STALE_STATE`.
- F10: server rejected menu slot 999 with `INVALID_MENU_SLOT`.
- Client diagnostics confirmed F9/F8/F9/F10 recognition and payload submission.

**Interpretation:** this verifies one narrow development-only server action and vanilla shared-container synchronization to a second client. It is not adversarial packet testing, creative-mode injection testing, a general anti-cheat guarantee, or proof of universal third-party container atomicity. No GitHub Actions check runs were present; these are local developer-run checks.


## Client Item Instance State Debug HUD prototype

The temporary client HUD is gated by `modulerpg.enableNetworkSmokeTests=true` and toggled with F6. With an item in the main hand, it displays the state currently observed by that client.

Manual check once the branch compiles:
1. Start the dedicated server and client using the existing development run configurations.
2. Put a state-bearing item in a context whose server-side mutation is visible to the client (for example, the already-tested shared chest flow, then hold the item in the main hand when practical).
3. Toggle the HUD with F6 and record the client-observed component presence/schema/level.
4. Trigger a server-side state change and compare the HUD's updated value with the server log.
5. Repeat with a second client observing the same shared container/item when the scenario permits.

The HUD is not a server/client comparison: the server side must be verified independently from server logs. Compile, GameTestServer and live-client verification are pending; do not treat the prototype as tested until results are recorded.


## PR #50 — world Item Profile Overrides

Expected automated coverage:

- Single-field patch inherits the absent field from base.
- Two-field patch replaces both values.
- Missing base profile, invalid ID, unknown patch field, null, invalid number and empty patch are isolated to their record and diagnosed.
- Malformed JSON, duplicate JSON keys, unknown root field and unsupported schema version reject the complete document.
- Missing/removed document restores base values; valid empty overrides document preserves the base catalog.
- Separate world paths do not share override state.
- A real GameTest resource reload applies a world override, retains the exact previous snapshot after malformed input, and reverts after file removal.

Manual acceptance after PR #50 was pulled:

- Confirmed: world-file override is loaded at dedicated-server startup.
- Confirmed: editing diamond sword damage from 12.0 to 15.0 and issuing `/reload` publishes the new value without restarting the server.
- Confirmed: a valid empty overrides document followed by `/reload` restores the effective base value 7.0.
- Confirmed: absent attack_speed inherits 1.6 and iron sword remains 6.0.
- Malformed-document LKG behavior is covered by GameTest, not a separate manual dedicated-server exercise.
- A separate stop/restart after editing the override file was not recorded.

## PR #50 — developer-confirmed results (2026-12-29; pre-merge checkpoint)

Automated:
- `.\gradlew.bat clean test` — `BUILD SUCCESSFUL`; 6 actionable tasks.
- `.\gradlew.bat runGameTestServer` — all 13 required GameTests passed. The world override reload GameTest covers valid patch application, absent-field inheritance, malformed-document LKG retention, and removal/reversion.

Manual dedicated-server:
1. Startup with a world-file override for `minecraft:diamond_sword` loaded `base_damage=12.0`; absent `attack_speed` inherited 1.6. Iron sword remained 6.0.
2. While the server remained running, changing the JSON value to 15.0 and issuing `/reload` published snapshot revision 3 with diamond sword 15.0.
3. Replacing the document with a valid empty overrides object and issuing `/reload` published revision 4 and restored diamond sword base damage 7.0. Iron sword remained 6.0.

The manual run did not separately test malformed JSON or a process restart after editing; malformed-document LKG behavior is covered by GameTest. These are local developer results, not CI. At this checkpoint PR #50 was still open; no GitHub Actions run/status was present for its head. The subsequent merge is recorded in the post-merge section.


**Historical final-head gate:** the `Files.notExists` hardening was re-tested on final runtime code head `edba487`; both automated commands passed and all 13 required GameTests passed. See the final-head and post-merge records below.

## PR #50 — final-head rerun/ (2026-12-29)

Developer confirmed on branch `feat/world-item-profile-overrides`, HEAD `edba4870137a69e44ac4c8007659dd56bb020a86`:

- `.\gradlew.bat clean test` — `BUILD SUCCESSFUL` (6 actionable tasks; 5 executed, 1 from cache).
- `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`; Test Framework reported `All 13 required tests passed`.
- All 12 named ModuleRPG tests were `Passed`, including `m0_item_profile_world_override_reload_lkg`.
- The malformed-JSON exception in the LKG scenario is intentional test input; the test subsequently passed and the last-known-good snapshot was retained.

This rerun includes the final `Files.notExists` missing-file guard. Results are developer-provided local evidence, not GitHub Actions CI. The earlier dedicated-server startup/reload/reversion smoke remains separate evidence.

## PR #50 — post-merge verification status

PR #50 merged into `main` as `02c7b08f47c5144cab698496f64020b90adec3be`. Final runtime code was tested on `edba4870137a69e44ac4c8007659dd56bb020a86`; the later commits through PR head `5c3385897ddc06093be1a326c8626e2e6db33981` changed documentation only.

- `clean test`: BUILD SUCCESSFUL.
- `runGameTestServer`: BUILD SUCCESSFUL; all 13 required tests passed, including world override reload/LKG and existing Item Instance State regression coverage.
- Dedicated-server smoke: startup override loaded; `/reload` hot-updated 12.0 → 15.0; valid empty document restored base 7.0.
- No GitHub Actions checks/runs were present; no CI result is claimed.


## PR #52 — datapack Item Definition loader (verified; merged)

Ветка: `feature/datapack-item-definition-loader`; проверенный кодовый head `86ee71d`, merge commit `032041266e3262ab7ffeb60d939afa5e5c56cb47`.

### Automated checks

- ` .\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- ` .\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`; все 13 required GameTests прошли.
- Это M0 regression suite; отдельного GameTest, который непосредственно проверяет новый retained reload listener, нет.
- Намеренные LKG failure-injection ERROR traces в существующих M0 тестах ожидаемы; соответствующие tests завершились PASSED.

### Manual dedicated-server datapack smoke

Проверенный physical resource path:

`run/network-smoke/server/world/datapacks/mrpg-definition-smoke/data/modulerpg/item_definitions/weapons/iron_sword.json`

Подтверждено: datapack обнаружен; valid resource дал каталог из 1 Definition и 0 diagnostics; `/reload` повторно опубликовал каталог; неизвестная item-ссылка была изолирована при сохранении валидной sibling Definition; malformed JSON был изолирован с diagnostic `definition_resource.invalid_json`; после удаления ошибочных файлов и `/reload` снова опубликован каталог из 1 Definition и 0 diagnostics. M0 Item Profile snapshot остался отдельным и не изменился.

**Не проверено:** отдельный GameTest для listener, конфликтующий resource path/priority в двух datapack, полный неуспешный Minecraft resource reload и LKG между поколениями при таком полном reload. CI не подтверждён.

## Post-merge test status — PR #55 (2026-12-30)

PR #55 merged into main at `d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1` and changed documentation only. No Java/test/build source changed, and no Gradle command was run after merge. GitHub reports zero check runs and zero commit status entries for the merge commit; CI success is not claimed. Existing test results in this file remain valid only for their recorded tested heads and scopes. They are not a fresh verification run of the current main. A future runtime PR must run the applicable clean test/GameTest/client or dedicated-server checks and record exact commit SHA and evidence.


## Current-main checkpoint — PR #56 (2026-12-30)

PR #56 merged at `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74` and changed documentation only. No Gradle build, unit tests, GameTests or gameplay smoke were run after this merge. GitHub reports zero check runs and zero status entries for the merge commit; no CI pass is claimed. Existing evidence remains historical and scoped to the exact tested code heads recorded above, especially PR #52 head `86ee71d`; do not present it as fresh verification of current main.


## Current-main source-audit boundary — PR #57 (2026-12-30)

Audited current main: `405e1a1fc620d32b50d82ca51eac084545a72128`. The read-only source audit is in [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md). No Gradle build, unit tests, GameTests or runtime smoke were executed for this audit. Existing PR #52 test evidence remains historical and tied to tested code head `86ee71d`.

The source contains 12 named ModuleRPG GameTests across Item Profile/Data Map, overrides, Item Instance State lifecycle, mutation, inventory transaction and player lifecycle. Current Item Instance State tests include legacy multi-count state-bearing stack and compatible-stack merge behavior; they do not prove D-092. M1 acceptance tests must explicitly enforce count=1 and prohibit merging different Instance IDs.


## Item Update Pipeline — planned acceptance tests (2026-12-30)

Design contract: [ITEM_UPDATE_PIPELINE_DESIGN.md](ITEM_UPDATE_PIPELINE_DESIGN.md).

The pipeline is **not implemented**, so the following are planned tests, not current passing tests.

### Current-main baseline

- Current main after PR #59: `fc053c9b6206dd8936845d449da4adb1f3b0704a`.
- The current M0 Item Instance State has no UUID and stores only schema version + item level.
- Existing M0 tests intentionally include multi-count state-bearing stacks and component-compatible merges; these are legacy prototype tests and conflict with the future D-092 individualized-item invariant.
- No current test covers global balance revision, durable request queue, retries, ordered operations, duplicate delivery, UUID conflict quarantine or crash recovery.
- The last recorded successful M0 runtime/test evidence is historical PR #52 evidence on its exact tested head; it is not a fresh verification of PR #59 main.

### First executable test tranche after contracts are implemented

1. **Pure JVM:** typed request validation, operation ID uniqueness, per-item ordering, duplicate request suppression, retry budget/due time, queue codec round-trip and deterministic preparation without mutating source state.
2. **Pure JVM:** balance coalescing to latest revision while preserving the order of personal operations.
3. **GameTest:** count-one UUID-bearing ItemStack persists UUID + applied balance revision through codec/container save-load; vanilla stacks without UUID are ignored.
4. **GameTest:** stale balance is applied before ModuleRPG RPG-stat access; transient failure follows the retry policy; exhausted retry budget blocks RPG actions but preserves the item.
5. **GameTest:** same operation delivered twice applies once; two distinct operations on one UUID execute in order.
6. **GameTest:** duplicate UUID claimants are both blocked without destroying or silently rewriting either claimant.
7. **Dedicated server:** restart with queued/prepared/applied-but-unacknowledged operations; verify recovery without lost or duplicate mutations.
8. **Storage integration:** player inventory, online/offline player data, loaded/unloaded chunk containers, entities, dropped items and third-party adapter/opaque-storage boundary.

### Baseline commands for the existing code

Run these on the exact checked-out branch before adding runtime changes:

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

Record the full commit SHA, Java version, command output, number/names of passing GameTests and any failures. These commands only regression-test the current M0 implementation; they do not test the not-yet-implemented Item Update Pipeline.


## Item Update Pipeline — crash consistency tests (planned, not implemented)

The design and failure matrix are in [ITEM_UPDATE_CRASH_CONSISTENCY.md](ITEM_UPDATE_CRASH_CONSISTENCY.md). Required future evidence includes deterministic crash injection before request acceptance, after journal acceptance, after preparation, after in-memory ItemStack mutation, after ItemStack serialization, during journal acknowledgement and during recovery. Tests must prove exactly one logical state transition, no skipped per-item sequence, no lost accepted request and idempotent repeated recovery.

A clean server stop/restart is not crash-injection evidence. The current M0 clean restart smoke does not establish any cross-store transaction guarantee. No pipeline crash-recovery tests exist or have been run.


## Target save lifecycle experiment — planned, not run

Source findings and the deterministic experiment are documented in [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).

Required runtime checks:
1. Start a SavedData asynchronous write and deliberately hold it pending.
2. With no new dirty SavedData entries, invoke the exact `save-all flush` path and verify whether it waits for the earlier write (MC-314624 reproduction).
3. Delay the ItemStack-owning persistence path and record its completion signal independently.
4. Force process termination at controlled boundaries; restart and compare journal sequence with ItemStack receipt.
5. Repeat with player-owned and chunk/container-owned ItemStacks.

A GameTest alone is insufficient for process-termination/storage guarantees. No such experiment has been run; this is a test plan only.


## Exact source input for save-lifecycle audit

The official NeoForm tag `v26.4.1-1` and local ModDevGradle source archive route are recorded in [NEOFORM_EXACT_SOURCE_ACQUISITION.md](NEOFORM_EXACT_SOURCE_ACQUISITION.md). The exact generated source archive has not yet been inspected. No runtime experiment has been run.


## Save lifecycle experiment — planned, not executed (2026-12-30)

Plan: [ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md](ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md).

Evidence boundary: the user pasted IOUtilities.java in full, but only pasted console output for extraction of the vanilla source ZIPs; the ZIPs themselves were not attached. Vanilla method-body claims discussed earlier are provisional until direct review.

Planned stages:
1. Attach and inspect exact vanilla source archives; trace the save/flush call graph.
2. Identify a deterministic async-write interception seam without blocking the server thread or adding production behavior.
3. Test delayed SavedData write, no-new-dirty flush, failure propagation and ordering in-process.
4. Test independent ItemStack receipt and journal persistence, then controlled child-process termination and recovery in a disposable world.
5. Add chunk/container-owned ItemStacks after the player-owned path is understood.

A clean stop/restart is not crash-injection evidence. GameTest alone cannot establish process-crash durability. No harness, runtime hook, crash test or backend selection currently exists.


## Ручной smoke test в одиночной игре

Для запуска Integrated Server и проверки текущих M0 runtime-путей используется отдельный Gradle run profile `runSingleplayer`. Пошаговая инструкция, команды PowerShell, F6 HUD и контейнерный smoke test описаны в [SINGLEPLAYER_TEST_BUILD.md](SINGLEPLAYER_TEST_BUILD.md).

Эта ручная проверка не заменяет unit tests/GameTests и не является проверкой RPG combat/gameplay: Item Profiles/Definitions пока не влияют на vanilla attributes, а Formula Engine, generated items, combat, loot и progression отсутствуют. CI workflow выполняет unit tests, GameTests и сборку JAR, но не запускает интерактивный Minecraft client.


## Formula Engine datapack catalog — post-merge verification

Implementation branch: `feature/formula-datapack-catalog`; final tested PR head: `740bf3857fb9a688c59efee01928c3f861d9370e`; merged main commit: `396631354a55f1756de7f232450d085b17320a15`; PR: [#71](https://github.com/JokerDima/ModuleRPG/pull/71).

Automated CI:
- PR workflow run `52938273592` and push workflow run `52938267001` completed successfully on final PR head `740bf385`.
- Post-merge main workflow run `52938627810` completed successfully on `396631354a55f1756de7f232450d085b17320a15`.
- `clean test runGameTestServer build` — `BUILD SUCCESSFUL`.
- All 15 required GameTests passed; the new `m1_formula_catalog_snapshot_lkg` passed.
- `runSingleplayer --dry-run` — `BUILD SUCCESSFUL`; mod JAR artifact uploaded.

The GameTest checks initial empty catalog publication, successful revision advancement and exact retention of the previous snapshot when candidate construction fails. Loader JVM tests cover typed input binding, invalid-resource isolation, strict field allowlists (including constant values), resource-ID matching, deterministic diagnostics and immutable results.

Manual datapack reload smoke has **not** yet been run in the user's Minecraft installation. Use the constant scalar fixture in [FORMULA_ENGINE_IMPLEMENTATION.md](FORMULA_ENGINE_IMPLEMENTATION.md) to verify discovery and reload publication. The user's separate local baseline on parent main `d000c19` is additional evidence for that earlier commit, not a local run on PR #71.


## ModuleRPG item hover tooltip — server GameTests and CI passed

The tooltip implementation is additive: unclassified vanilla items get no ModuleRPG section, while an archetype/profile Data Map or Item Instance State component activates the localized ModuleRPG section. The original vanilla tooltip remains intact.

Automated coverage added:
- GameTest `m0_item_hover_tooltip_classification_and_profile` checks vanilla-only fallback, the iron-sword archetype/profile lines and preservation of the vanilla item name.
- GameTest `m0_item_hover_tooltip_instance_state` checks that Item Instance State alone activates the ModuleRPG section and displays its current level.
- Client-only test `m0_item_hover_tooltip_client_data_map_sync` waits for the optional synced Data Maps and checks actual client-side ItemStack tooltip generation for mapped, vanilla and instance-state samples.

`ITEM_ARCHETYPE` and `ITEM_PROFILE` are now marked synced with `mandatory=false`; supporting clients receive the values used by the local tooltip, while vanilla/non-supporting clients are not made mandatory.

The current profile values are display-only and do not alter vanilla combat attributes. The M0 item-level value remains provisional.

**CI evidence:** GitHub Actions PR run `52949338165` passed on final PR head `072beaa3e5a07d061ef86946be807903cd02a267`. Java 25, `clean test runGameTestServer build`, `runSingleplayer --dry-run` and JAR upload passed. GameTestServer reported 19/19 required tests passed, including both new tooltip GameTests. The client-only observer compiled but was not executed by this server-only workflow. Manual visual hover checks for item placement, wrapping and RU/EN remain pending.
