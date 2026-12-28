# ModuleRPG — полный аудит состояния репозитория

**Дата аудита:** 2026-12-28  
**Проверенная база:** `main`, commit `473638a81039c7d09dc498aa00b4ca67a4dcaf59` (merge PR #24). GitHub подтвердил merge PR #24 и совпадение merge SHA с локальным HEAD, сообщённым разработчиком. Локальная рабочая копия: `main...origin/main`, чистая.  
**Область:** Git/PR history, дерево файлов, исходники M0, Gradle/platform baseline, ключевые проектные документы и предоставленные разработчиком логи проверок. Это аудит репозитория и доказательств, а не повторный запуск сборки: в рамках аудита локальные Gradle-команды повторно не запускались.

## 1. Итог

ModuleRPG остаётся на стадии **M0**. В runtime реализован ограниченный Item Profile catalog: NeoForge Item Data Map → типизированный Codec → immutable, revisioned snapshot per `MinecraftServer`. Каталог читается после initial server startup и datapack reload. Проверены пустая публикация, удаление записей и сохранение LKG при контролируемой ошибке на границе сборки/публикации.

Это рабочий и тестируемый вертикальный срез инфраструктуры данных, но **не полный Data Pipeline и не RPG runtime**. Formula Engine, Definition/Profile/Instance runtime, Scanner, multi-source merge, persistence, combat, progression и UI пока отсутствуют.

## 2. Проверенная Git-база и PR history

- `main` на момент аудита: `473638a81039c7d09dc498aa00b4ca67a4dcaf59`.
- PR #24: `merged=true`, merge commit `473638a81039c7d09dc498aa00b4ca67a4dcaf59`; локальный `HEAD` совпадает.
- После контрольной точки PR #20 в main вошли четыре PR: #21, #22, #23 и #24.
- В полном списке PR репозитория на момент аудита открытых PR нет. PR #13 — намеренный revert PR #12; он закрыт без merge как самостоятельный PR. Остальные перечисленные PR #1–#24 имеют подтверждённый merge status, кроме этого revert.
- PR #21 — документационная синхронизация после PR #20.
- PR #22 — документационный baseline ID/schema/value/validation/provenance.
- PR #23 — JVM tests реального production `ItemRpgProfile.CODEC`.
- PR #24 — startup publication seam и GameTest успешной пустой публикации.

## 3. Техническая база

| Компонент | Значение в репозитории |
|---|---|
| Minecraft | 26.4.1 |
| NeoForge | 26.4.1.5-beta |
| Java toolchain | 25 |
| Gradle Wrapper | 9.2.1 |
| ModDevGradle | 2.0.151 |
| mod id / version | `modulerpg` / `0.1.0` |
| group / package | `dev.modulerpg` |
| основной branch | `main` |

Проверены `build.gradle`, `gradle.properties`, wrapper properties и дерево исходников. Версии не менялись в PR #21–#24. В Gradle подключены NeoForge Test Framework и JUnit Jupiter; GameTestServer run configuration включён. В дереве нет workflow-файлов GitHub Actions, поэтому CI-проверки не подтверждены и настроенный CI workflow в текущем дереве не обнаружен.

## 4. Что реализовано в коде

### 4.1 M0 Item Profile source

- `ItemRpgProfile` — Java record с явным Codec.
- Обязательные поля: `base_damage` (finite, >= 0) и `attack_speed` (finite, > 0).
- `ItemRpgDataMaps` регистрирует Data Map для `Registries.ITEM`.
- Встроенный datapack содержит профили diamond sword и iron sword.
- `ProfileSnapshotLifecycle` обходит зарегистрированные предметы и включает только эффективные записи Data Map; порядок по namespaced ID детерминирован.
- Initial publication идёт через `ServerStartedEvent`; reload publication — через `TagsUpdatedEvent.ServerDataLoad` с LOWEST priority.
- `ProfileSnapshotStore` использует `RevisionedSnapshotStore<MinecraftServer, ItemProfileSnapshot>`.
- Snapshot копирует map, делает её immutable и сохраняет стабильный порядок.
- При успешном пустом сборе публикуется пустой snapshot с новой revision.
- При RuntimeException до успешной публикации предыдущий snapshot остаётся активным; при неудачной первой сборке snapshot не появляется.
- При остановке сервера per-server snapshot очищается.

### 4.2 Тестовая база

JVM tests присутствуют для:
- generic revisioned store: sequence, owner isolation, clear/reset, failure retention, revision mismatch, concurrency, missing owner;
- immutable/defensive ItemProfileSnapshot и детерминированного порядка;
- production ItemRpgProfile Codec: round-trip, обязательность полей, неверные типы, finite/sign constraints, NaN и ±Infinity.

NeoForge GameTests присутствуют для:
- начального effective catalog (diamond/iron sword присутствуют, apple без Data Map отсутствует);
- реального world-datapack reload: override профиля, удаление одной записи, удаление всех записей и empty snapshot;
- controlled collector failure на production publication boundary с проверкой сохранения прежнего snapshot/revision;
- initial-publication entry point с успешным пустым collector после очистки per-server store, проверка revision 1 и восстановление исходного snapshot.

## 5. Подтверждённые проверки

**Пользовательские локальные результаты, предоставленные в этой истории:**

| Проверка | Результат | Что доказывает |
|---|---|---|
| `clean build` | BUILD SUCCESSFUL | Компиляция и сборка bootstrap на целевой среде |
| `clean runClient` | BUILD SUCCESSFUL | Клиент загружается, мир открывается и штатно закрывается |
| Integrated-server smoke test PR #15 | успешный лог | initial/reload publication, два профиля, per-server isolation |
| PR #16 `clean test`, `clean build` | BUILD SUCCESSFUL | JVM snapshot contracts |
| PR #18 `clean test`, `clean build` | BUILD SUCCESSFUL | empty/LKG publisher unit contracts |
| PR #19 `clean test`, `runGameTestServer` | BUILD SUCCESSFUL; GameTest PASSED | initial effective catalog |
| PR #20 `clean test`, `runGameTestServer` | BUILD SUCCESSFUL; GameTest PASSED | реальный datapack reload lifecycle и controlled LKG |
| PR #23 `clean test` | BUILD SUCCESSFUL | production Codec constraints |
| PR #24 `clean test` | BUILD SUCCESSFUL | unit suite после добавления startup-path test seam |
| PR #24 `runGameTestServer` | BUILD SUCCESSFUL; оба ModuleRPG GameTests PASSED; все 3 required tests passed | datapack lifecycle и initial empty publication path |

В PR #24 лог содержит ожидаемый `IllegalStateException: Expected GameTest collection failure` из теста PR #20. Это намеренная failure injection; после неё тест получил PASSED, LKG сохранился, GameTest suite завершился успешно.

**Не запускалось повторно во время аудита.** Результаты выше считаются подтверждёнными по логам, предоставленным разработчиком, а не по новому запуску в ходе аудита.

## 6. Ограничения проверок — не преувеличивать

Не подтверждены:
- fresh server boot с реально пустым effective Data Map. PR #24 очищает snapshot store и передаёт пустой collector в тот же production startup entry point; уже загруженные Data Map resources не меняются;
- реальный отказ полного Minecraft resource reload. LKG проверен deterministic failure injection на publication boundary; malformed individual Data Map resource в NeoForge может быть обработан без abort всего reload;
- обычный dedicated `runServer`;
- CI build/test;
- совместимость с произвольным набором сторонних модов;
- производительность, persistence, migration и restart recovery;
- полный multi-source Data Pipeline и все RPG gameplay systems.

## 7. Что пока не реализовано

- самостоятельная Definition/Profile/Instance runtime model;
- schema migration и ModuleRPG-owned persistent formats;
- source provenance/diagnostic index beyond текущего Codec error reporting;
- structural/semantic validation layer и стабильные diagnostic codes;
- Built-in/Owner Mod/Datapack/Generated/Overrides/Review aggregation и field-level merge;
- Scanner/Classifier;
- Formula Engine/Builder;
- характеристики, ресурсы, эффекты, combat pipeline, monster scaling, loot, progression, HUD, GUI, commands и публичный API.

Текущие `base_damage` и `attack_speed` только декодируются и публикуются. Их окончательная игровая семантика, единицы и связь с vanilla attributes не утверждены и не реализованы.

## 8. Документационные несоответствия, исправляемые этим аудитом

До этого аудита README, AUDIT и ROADMAP продолжали ссылаться на PR #21/#20 как на последнюю базу; AUDIT не учитывал PR #22–#24; CHANGELOG помечал уже слитые PR #23/#24 как Unreleased; некоторые testing/status summaries не отражали результат PR #24. Эти несоответствия синхронизируются текущим audit PR. Исторические технические заметки сохраняются, но их статусы и последующие результаты должны быть явно различимы.

## 9. Следующий технический этап

Следующий runtime PR должен быть существенным, но ограниченным срезом: **минимальная типизированная Definition/Profile/Instance model + идентификаторы + базовая валидация/диагностика + полный набор unit tests**. Текущий Item Profile Data Map lifecycle не следует ломать или преждевременно заменять. Scanner, multi-source merge, persistence и GUI не входят в этот срез, пока контракты не доказаны.

Перед кодом нужно согласовать точные границы: какие Definition types реально вводятся первыми, что является immutable definition, что относится к instance state, какие ID-типы необходимы для compile-time safety, какие поля обязательны и где проходит граница blocking errors vs advisory diagnostics. `M0_DATA_CONTRACT.md`, `ENTITY_MODEL.md` и `DECISIONS.md` — исходная база; их baseline не становится подтверждённым решением автоматически.

## 10. Журнал и следующий аудит

- Точка синхронизации: PR #24 / main SHA `473638a81039c7d09dc498aa00b4ca67a4dcaf59`.
- PR #21–#24 — четыре merge после предыдущей точки PR #20.
- Полный аудит выполнен досрочно по прямому запросу пользователя.
- Следующий полный аудит — после следующих 10 успешно слитых PR, считая audit PR #25 первым в новом интервале (ориентир PR #34 при последовательной нумерации).
- Между полными аудитами каждый существенный runtime/test/contract change записывается в `DEVELOPMENT_LOG.md` и отражается в затронутой профильной документации и CHANGELOG.

---
Этот документ фиксирует проверяемые факты на указанном commit. Проектные намерения и будущие механики описаны в SPEC и профильных документах; они не являются свидетельством реализации.


## Post-audit update — PR #26 (2026-12-28)

Этот раздел дополняет, но не переписывает историческую точку полного аудита выше (`473638a81039c7d09dc498aa00b4ca67a4dcaf59`). После неё PR #26 merged в `main` коммитом `fe982948fd0a4c64bcb4920ab7fe78992ac82354`.

В коде теперь присутствует первый самостоятельный typed Item Definition/validation slice: `RpgDefinitionId`, `RegistryObjectId`, `ItemRpgDefinition` с Codec, structured diagnostics, immutable `ValidationResult`, pure validator для duplicate Definition IDs и unresolved item registry references. `ItemRpgProfile` дополнительно проверяет finite/sign invariants при прямом создании объекта.

Разработчик подтвердил `clean test` и `runGameTestServer` — обе команды `BUILD SUCCESSFUL`; оба существующих ModuleRPG GameTests прошли. Это подтверждает JVM model/validation slice и регрессионную совместимость существующего Item Profile lifecycle.

Это **не** означает завершение Definition/Profile/Instance системы или полного Data Pipeline: datapack registry/loader, multi-source merge, provenance pipeline, persistence, Item Instance State, migrations, network и gameplay consumer не реализованы. Ранее перечисленные ограничения dedicated `runServer`, CI, fresh empty effective Data Map boot и full resource reload failure остаются актуальными.


## Post-audit documentation update — PR #27 and Item Instance State design

The historical audit baseline above remains PR #24 and is not rewritten. Subsequent status:
- PR #26 added typed Item Definition/validation model; developer confirmed `clean test` and `runGameTestServer` successful, with both ModuleRPG GameTests PASSED.
- PR #27 documentation synchronization merged at `5e476150cc09abe9b79f5be46dca60b762c3b56d`; developer confirmed local clean `main...origin/main`.
- PR #28 merged at `9cc2c3bf33d5d180fadc1af249f5bbb97fa44182`; it records the Item Instance State architecture contract. Its Data Components, no-default-UUID and stack isolation rules are documented baselines, not runtime implementation.
- Item Instance State component registration, persistence, migration, unique-item registry and gameplay integration remain unimplemented.


## 2026-12-28 — Status addendum after PR #31 (not a full audit)

The full audit baseline above remains the PR #24 audit and is not retroactively rewritten. Subsequent merged PRs #25–#31 have advanced the repository. At PR #31 merge, `main` is `30b86fc7561829571545fe89252dd3f5f4888d3e`; the developer confirmed a clean, synchronized local checkout. PR #31 adds verified Item Instance State container serialization coverage; see `VERIFICATION.md` and `DEVELOPMENT_LOG.md` for exact evidence and limits. This addendum is a status correction, not the scheduled full source/PR/docs audit. Per `AGENTS.md`, the next full audit remains scheduled after PR #34, assuming sequential merges.
