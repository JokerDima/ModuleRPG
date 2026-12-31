# ModuleRPG

**ModuleRPG** — расширяемая Action-RPG-платформа для Minecraft. Проект строится как настраиваемое ядро для модпаков, а не как закрытая монолитная RPG.

> **Текущее состояние (2026-12-31):** runtime source baseline после PR #71 и до документационного PR #73 — `8047fd1837b7b1a9b65cf52eb7146cc0eb81dc9b` (PR #73 меняет только документацию, runtime source не меняется). PR #71 добавил Formula datapack catalog: строгую загрузку `data/<namespace>/formulas/**/*.json`, типизированную компиляцию и per-server immutable revisioned snapshots с LKG при ошибке сборки кандидата. CI на финальном PR head и post-merge CI прошли: `clean test runGameTestServer build`, 15/15 required GameTests, `runSingleplayer --dry-run` и JAR artifact. Дополнительно разработчик подтвердил локальный Windows smoke test: `clean test runGameTestServer build` — `BUILD SUCCESSFUL`, 15/15 required GameTests; `runSingleplayer` запустил integrated server, Item Instance State был синхронизирован, изменение 42→43 принято, устаревший и некорректный slot requests отклонены. Точный локальный Git HEAD в присланном console capture не напечатан; локальная проверка не приписывается SHA без этой сверки. Игровые input IDs и формулы по умолчанию не объявлены; формулы ещё не связаны с combat/Stat Resolver. Ручной datapack reload smoke пока не выполнен. Полный M1, Item Update Pipeline и D-092 identity enforcement остаются отдельными задачами.

## Тестовый запуск в одиночной игре

Для проверки уже реализованного M0 runtime подготовлен отдельный Gradle-профиль `runSingleplayer`.
Он открывает чистый каталог `run/singleplayer` и включает development-only инструменты проверки синхронизации Item Instance State.
Пошаговая инструкция и ограничения тестового билда: [docs/SINGLEPLAYER_TEST_BUILD.md](docs/SINGLEPLAYER_TEST_BUILD.md).

## Каталог типов предметов

Первый data-driven каталог ролей и способностей ванильных предметов 26.4.1 описан в [docs/ITEM_ARCHETYPE_CATALOG.md](docs/ITEM_ARCHETYPE_CATALOG.md). Он покрывает 98 предметов из оружия, инструментов, боеприпасов и утилит; сам по себе не меняет vanilla combat или характеристики.

## Цель проекта

- Автоматически обнаруживать предметы, существ и зачарования сторонних модов.
- Предоставлять единый, детерминированный и объяснимый движок характеристик и эффектов.
- Настраивать типизированные формулы и коэффициенты через данные/конфигурацию; математические операции контролируются Core, игровые определения расширяются в рамках поддерживаемых типов и свойств.
- Балансировать персонажа, экипировку, навыки, монстров, лут и сложность как связанную систему.
- Расширяться отдельными RPG-модулями и необязательными интеграциями.

## Целевая техническая платформа

| Компонент | Цель |
|---|---|
| Minecraft | 26.4.1 |
| Mod loader | NeoForge 26.4.1.5-beta |
| Java toolchain | 25 |
| Gradle Wrapper | 9.2.1 |
| ModDevGradle | 2.0.151 |
| Mod ID | modulerpg |
| Java package | dev.modulerpg |

## С чего начать чтение

1. [Индекс документации](docs/INDEX.md)
2. [Правила для разработчиков и агентов](AGENTS.md)
3. [Управление проектом и делегированные полномочия](docs/PROJECT_GOVERNANCE.md)
4. [Обзор проекта](docs/PROJECT_GUIDE.md)
5. [Функциональная спецификация](docs/SPEC.md)
6. [Баланс и вычисления](docs/BALANCE.md)
7. [Техническая архитектура](docs/ARCHITECTURE.md)
8. [Журнал решений](docs/DECISIONS.md)
9. [Дорожная карта](docs/ROADMAP.md)
10. [Актуальное состояние и аудит](docs/AUDIT.md), [техническая проверка](docs/VERIFICATION.md) и [журнал разработки](docs/DEVELOPMENT_LOG.md)

## Статусы проектирования

- **Подтверждено** — явно согласованное направление или правило.
- **Baseline** — рекомендуемое техническое решение, которое ещё может потребовать ревью/прототипа.
- **Открыто** — требуется отдельное решение или проверка.
- **Реализовано** — подтверждено кодом и тестами.

Наличие документации не доказывает реализацию. Сейчас крупные RPG-системы не реализованы.

## Статус разработки

- [x] Начальный NeoForge bootstrap.
- [x] Первичная функциональная и архитектурная документация.
- [x] Локальная команда clean build успешна (2026-12-28; подтверждено разработчиком).
- [x] Локальный runClient успешен; NeoForge обнаружил мод и клиент загрузил мир (2026-12-28).
- [x] Добавлен первый M0 Item Data Map → per-server snapshot source prototype; проверена предыдущая версия, включая чтение после `/reload` и изоляцию счётчика миров.
- [x] Проверить исправленный initial lifecycle (`ServerStartedEvent`) и универсальный каталог двух Item Data Map profiles в integrated-server smoke test (PR #14 и #15 слиты); отдельный Gradle build output для PR #15 не предоставлен.
- [x] Первый GameTest начального item-profile catalog обнаружен и прошёл на GameTestServer (PR #19 слит в main; `clean test` и `runGameTestServer` — `BUILD SUCCESSFUL`).
- [x] Проверен GameTest с временным datapack: реальный resource reload, override/removal entries, empty snapshot и controlled LKG failure injection (PR #20; `PASSED`).
- [x] Проверен initial-publication entry point с успешным пустым collector после очистки per-server store (PR #24; `PASSED`). Это не fresh-boot test с реально пустым effective Data Map.
- [x] Добавлен первый typed Item Definition/validation slice с JVM tests; `clean test` и regression `runGameTestServer` прошли (PR #26 merged).
- [x] Ручной dedicated `runServer` stop/restart smoke: state сохранился в сундуке и инвентаре игрока (PR #37; локально подтверждено).
- [x] Server-authoritative player-inventory mutation facade и native Data Component network codec (PR #39).
- [x] Real-client update, slot-move, same-player reconnect и restart persistence smoke для одного игрока (PR #40).
- [x] Multi-client shared-container observation и development-only validated client intent/action smoke (PR #42; automated и ручная проверка пройдены).
- [x] Первый world-scoped Item Profile Overrides vertical slice поверх effective Item Data Maps (PR #50; 13 required GameTests и dedicated-server startup/reload/reversion smoke подтверждены разработчиком).
- [x] Datapack Item Definition resource loader с отдельным immutable catalog, typed validation и per-resource diagnostics (PR #52; `clean test`, 13 required regression GameTests и dedicated-server startup/reload/invalid-resource smoke подтверждены разработчиком).
- [ ] Реализация полного data pipeline и Scanner/Classifier.
- [x] Базовое ядро Formula Engine (typed compile/evaluate) и Formula datapack catalog с revisioned snapshots/LKG; gameplay input IDs, Stat Resolver, combat integration и тестовый стенд баланса остаются открытыми.
- [ ] Реализация предметов, характеристик, боя, лута и прогрессии.

Подробности среды и точные команды: [VERIFICATION.md](docs/VERIFICATION.md).

## Принцип баланса

Базовый эталон — сложный режим. Баланс проверяется на полных боевых сценариях, а не по отдельным цифрам оружия.

## Правило изменений

Сначала согласуются спецификация и решения, затем реализация. Изменения формул и схем сопровождаются объяснением, версией, тестами, миграциями при необходимости и обновлением документации.


## Текущая работа

PR #59 слит в main как `fc053c9b6206dd8936845d449da4adb1f3b0704a`; он завершил документацию M1 Identity/Persistence. Следующий design slice — единая система запросов и ответов для изменения состояния RPG Item Instance. Её контракт и acceptance-test matrix находятся в [ITEM_UPDATE_PIPELINE_DESIGN.md](docs/ITEM_UPDATE_PIPELINE_DESIGN.md), решения D-116—D-122 — в [DECISIONS.md](docs/DECISIONS.md). PR #60 содержит только документацию и тестовый план; runtime pipeline не реализован.
### Data-driven stats and rebalance design

The agreed design direction separates reusable fundamental mechanics from concrete typed stat/effect definitions, uses stable data-driven catalogs (terms, damage types, mechanics, stats, effects/statuses, actions, rarities, affixes and formulas), and computes effective stats through a dependency-aware resolver. Every balance change applies globally to all existing and future RPG Item Instances; there is no new-items-only scope. The request/response update mechanism and its test plan are documented in [ITEM_UPDATE_PIPELINE_DESIGN.md](docs/ITEM_UPDATE_PIPELINE_DESIGN.md). This is architecture documentation, not runtime implementation. See also [BALANCE_RULES_AND_REBALANCE.md](docs/BALANCE_RULES_AND_REBALANCE.md).


## Консолидированная RPG-архитектура

Единая точка входа для согласованных направлений, baseline и открытых вопросов — [RPG_SYSTEMS_MASTER_DESIGN.md](docs/RPG_SYSTEMS_MASTER_DESIGN.md). Документ синхронизирован с DECISIONS, SPEC, ITEM_INSTANCE_GENERATION_MODEL, BALANCE_RULES_AND_REBALANCE, MONSTERS и ENTITY_MODEL. Все описанные механики остаются проектными, если отдельная запись VERIFICATION.md не подтверждает их реализацию.


**Актуализация после PR #56 (2026-12-30):** текущий `main` — `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74`. PR #56 синхронизировал документацию после PR #55; оба PR не меняли runtime. Для текущего main GitHub сообщает ноль check runs и ноль status entries. Последнее локальное runtime evidence остаётся привязанным к проверенным кодовым head PR #52; актуальная main-ветка после документационных merge не была повторно проверена Gradle/GameTest/runtime-командами.


## Historical source audit checkpoint — 2026-12-30

Source audit was performed at PR #57 merge `405e1a1fc620d32b50d82ca51eac084545a72128`. PR #58 and PR #59 changed documentation only, so the audited runtime source findings remain applicable. The read-only audit and M1 blockers are recorded in [docs/SOURCE_AUDIT_2026-12-30.md](docs/SOURCE_AUDIT_2026-12-30.md). No runtime source was changed and no tests were rerun after the later documentation merges.


## Item Update Pipeline design checkpoint — 2026-12-30

The request/response update design is documented in [ITEM_UPDATE_PIPELINE_DESIGN.md](docs/ITEM_UPDATE_PIPELINE_DESIGN.md), with decisions D-116—D-122 and baselines B-051—B-058. It defines one global balance revision, one current applied revision per item, a proposed persistent world-scoped operation queue, ordered/idempotent operations, bounded retries, diagnostics and a layered test plan. The design remains unimplemented. The critical crash-consistency boundary between ItemStack persistence and the world journal must be proven before runtime implementation.

Current main is PR #59 merge fc053c9b6206dd8936845d449da4adb1f3b0704a. This documentation branch adds design/test-plan files only; no runtime or test code is changed.


## Item Update Pipeline — persistence investigation

PR #61 merged as `5008763f71ed57faf40e881a773226c0dc6c1315`. The user permits SQLite as a fallback canonical store only if Option A fails the reliability gate; SQLite is not selected in advance. The first target-version save-lifecycle audit tranche is recorded in [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](docs/ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md): distinct persistence owners and asynchronous writes are confirmed, but no cross-owner durability barrier is proven. The next step is a delayed-write/flush runtime experiment. No pipeline runtime implementation or crash test exists.


## Save lifecycle investigation — evidence boundary update (2026-12-30)

The full NeoForge IOUtilities.java source was reviewed directly. The two vanilla source archives were extracted locally by the developer, but the archive files were not attached for independent method-body review. Vanilla save-lifecycle conclusions discussed before that review are provisional. The evidence boundary and staged experiment plan are documented in [ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md](docs/ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md). No runtime harness or crash test has been run; no persistence backend has been selected.

## Save-lifecycle audit update — 2026-12-30

The source review now includes the supplied ServerLevel, PlayerList, EntityStorage, PlayerDataStorage and SavedDataStorage bodies. A concrete SavedData hazard is confirmed at source level: when no new SavedData is dirty, scheduleSave() returns an already-completed future without joining an earlier outstanding pendingWriteFuture. In addition, tryWrite() logs and swallows IOExceptions after dirty flags have been cleared. Player NBT uses a separate temp-file/backup replacement path and catches save exceptions; entity storage has a separate synchronize/join path. These are independent owners, not one transaction. Runtime reproduction, ChunkMap barrier/error review and crash-injection tests remain pending. Option A is not accepted as crash-safe; no backend is selected. Details: [save lifecycle audit](docs/ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md) and [experiment plan](docs/ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md).
