# ModuleRPG — Roadmap

**Платформа:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java toolchain 25.  
**Main runtime baseline:** current main at the audit checkpoint is 41533e10acba2d175a4ef2181190b3f90c184d90. PR #79/#82/#85 remain unmerged; their code and checks are branch evidence, not main capabilities.


**Актуальный branch-stack checkpoint (2027-01-02):** открыты Draft PR #79 → main, #82 → #79 и #85 → #82. На их heads есть успешные CI прогоны; пользователь подтвердил RU tooltip mode и live zombie/loot-table smoke. PR #79 имеет GitHub mergeable_state=dirty, конфликт с актуальным main необходимо устранить до merge. Новый /modulerpg identityprobe и JUnit-проверка RU/EN language files добавлены в downstream branch; CI run #241 прошёл (unit tests, 26/26 required GameTests, build, runSingleplayer registration и JAR artifact). Ручной запуск identityprobe ещё ожидается. Английский клиентский визуальный тест отложен отдельно.

## Принципы планирования

- Сначала проверяем техническую основу и архитектурные контракты.
- Сначала делаем data pipeline и вычислительный движок, потом наращиваем контент.
- Балансируем персонажа и монстров совместно.
- Каждый этап заканчивается проверяемым результатом, тестами и документацией.
- Не объявлять этап завершённым только потому, что написан код: нужны тесты и проверка в целевой среде.

## A0 — Проектный baseline и независимое ревью
- [x] Проверить текущее дерево репозитория и Gradle-конфигурацию.
- [x] Подтвердить целевую платформу по текущим файлам.
- [x] Сверить документацию с историческим планировочным материалом.
- [x] Зафиксировать текущее состояние: bootstrap есть, RPG runtime отсутствует.
- [x] Обновить обзор, SPEC, ARCHITECTURE, DECISIONS, ROADMAP и CHANGELOG.
- [x] Добавить методику Formula Engine и комплексного баланса.
- [x] Подготовить пакет независимого ревью для второго агента.
- [ ] Получить независимые замечания и классифицировать их по severity.
- [ ] Согласовать открытые решения и контракты M0/M1.
**Выход:** понятный проектный baseline, список рисков и вопросов, готовый к внешней критике.

## A1 — Воспроизводимая среда
- [x] Проверить локальные Java/JAVA_HOME и Gradle JVM: Gradle Launcher и Daemon на Java 25.
- [x] Проверить Gradle Wrapper 9.2.1 и toolchain 25.
- [x] Выполнить clean build без изменения целевых версий.
- [x] Запустить clean runClient; NeoForge обнаружил ModuleRPG 0.1.0, bootstrap выполнился, клиент загрузил мир.
- [x] Запустить GameTestServer и выполнить M0 Item Profile lifecycle GameTests (PR #19/#20; `PASSED`).
- [x] Запустить обычный dedicated `runServer` и вручную проверить save/stop/restart того же мира (PR #37 merged; chest + player inventory state сохранились).
- [x] Проверить обработку neoforge.mods.toml: шаблон подключён к resources и expand подставляет project properties.
- [x] Зафиксировать команды для Windows PowerShell.
**Выход:** локальная сборка, клиентский smoke test, M0 GameTestServer сценарии и ручной dedicated-server restart smoke подтверждены; CI остаётся отдельной проверкой.

## M0 — Bootstrap, data pipeline и диагностика
- [x] Source-level проверить exact-version lifecycle и common/client/server API; см. `NEOFORGE_API_VERIFICATION.md`.
- [x] Добавить первый source prototype Item Data Map → per-server snapshot (без gameplay effect).
- [x] Выполнить первый локальный smoke test: клиент и мир загрузились, профиль читался после `/reload`, revision и per-server isolation наблюдались.
- [x] Зафиксировать дефект первого варианта: initial snapshot пропускался, пока `ServerLifecycleHooks.getCurrentServer()` был недоступен.
- [x] Проверить исправленный lifecycle: initial publish через `ServerStartedEvent`, затем `/reload` и два последовательных мира (integrated-server smoke test; последующие GameTests PR #19/#20 дополнительно проверили каталог и controlled LKG publication-boundary failure).
- [x] Универсальный каталог всех зарегистрированных Item Data Map profiles, детерминированный порядок и несколько fixtures (PR #15; пользовательский integrated-server smoke test пройден; отдельный Gradle clean build output не предоставлен).
- [x] Выделить независимый JVM-контракт revisioned snapshot publication и добавить JUnit-тесты для revision, owner isolation, clear, failure retention и concurrency (PR #16 слит; `clean test` и `clean build` подтверждены разработчиком).
- [x] Первый типизированный Item Definition/Profile validation slice: отдельные ID-типы, Codec model, pure validator, structured diagnostics и JVM tests (PR #26 merged; `clean test` и regression `runGameTestServer` прошли). Это не полный Data Pipeline и не Instance State.
- [x] Спроектировать и реализовать Item Instance State Data Component/Codec, controlled mutation и safe inventory transaction (PR #28–#35).
- [x] Проверить player inventory transaction и drop/pickup lifecycle GameTests, а также вручную проверить disk-backed restart persistence chest/player ItemStacks на dedicated server (PR #37 merged; 10 ModuleRPG GameTests passed).
- [x] Определить и проверить network Codec/client projection и server-authoritative mutation boundary (PR #39–#42; automated + real-client verification).
- [ ] Спроектировать migration/unknown-schema recovery до расширения persistent state schema.
- [ ] Definitions/profiles/instances.
- [x] Первый world-scoped Item Profile Overrides slice schema v1 поверх effective Item Data Maps (PR #50 merged; local tests и dedicated-server startup/reload/reversion smoke подтверждены).
- [x] Отдельный datapack Item Definition loader/catalog с typed validation и изоляцией ошибочных ресурсов (PR #52 merged; local JVM tests, M0 regression GameTests и dedicated-server reload smoke подтверждены).
- [ ] Общая Generated / Overrides / Review folder layout и workflow за пределами world Item Profile Overrides.
- [ ] Приоритеты источников и field-level merge.
- [ ] Загрузчик данных, schema validation и отчёты.
- [x] Первый Item Archetype Catalog: 98 vanilla 26.4.1 item IDs, typed multi-role/capability classification and per-server immutable snapshot (CI 14/14 GameTests and Windows singleplayer startup confirmed).
- [ ] General Scanner/Classifier for arbitrary modded items, entities and enchantments.
- [ ] Ручные overrides и review-list.
- [ ] Команды inspect/validate/rebuild.
- [ ] Unit/GameTests на загрузчик, merge и классификацию.
**Выход:** безопасное обнаружение и загрузка данных с диагностикой.

## M1 — Formula Engine и стенд вычислений
- [x] Первый pure Formula Engine core slice: typed finite values, flat expression graph, type/complexity compiler, deterministic evaluator and explain trace (full M1 is still open; see `FORMULA_ENGINE_IMPLEMENTATION.md`).
- [x] Formula datapack catalog slice merged in PR #71: strict bounded resource loading, typed input schema registry, per-server immutable revisioned snapshots and candidate-build LKG retention; CI passed (15 required GameTests). Manual datapack reload smoke remains pending.
- [ ] Типизированные определения величин и размерностей (damage, armor, resistance, duration, multiplier, percent, points и др.).
- [ ] Декларативное дерево выражений с вложенностью, скобками и именованными стадиями.
- [ ] Контролируемый Core набор математических операций; без пользовательской регистрации произвольных операций.
- [ ] Свободная авторская последовательность стадий при обязательной типовой и числовой безопасности.
- [ ] Расширяемые игровые определения из поддерживаемых категорий/типов/свойств; динамическая совместимость блоков.
- [ ] Группы increased/more/reduced/less, conversion и flat modifiers.
- [ ] Explain trace, детерминизм, кэширование/инвалидация.
- [ ] Семантическая валидация: ошибки, предупреждения и рекомендации.
- [ ] Защита от деления на ноль, NaN/Infinity, overflow, циклов и чрезмерной сложности.
- [ ] Изоляция ошибок, atomic publish, последний корректный snapshot и rollback.
- [ ] Unit/property-based tests для арифметики, размерностей, скобок, стадий, safety и воспроизводимости.
- [ ] Тестовые профили предмета, персонажа и существа.
- [ ] Сценарный runner, который показывает входы, trace и результат.
**Выход:** формулы можно менять данными, результат объясним, тесты воспроизводимы.

## M2 — Модель предметов, персонажей и существ
- [ ] RPG profile vs per-instance state.
- [ ] Многоролевые профили предметов.
- [ ] Профили существ и назначение уровней.
- [ ] Требования и прогрессивные штрафы.
- [x] Persistent Data Component для ItemStack state и exact-version Codec/stack/container/mutation GameTests (PR #30–#33); attachments для player/entity state остаются отдельной задачей.
- [ ] Persistence, sync и миграции.
- [ ] Неопознанный/запечатанный/повреждённый состояния.
- [ ] Две независимые шкалы прогрессии предмета.
- [ ] Character ID и переносимый .mrpg export/import.
**Выход:** данные предмета, игрока и существа корректно создаются, сохраняются и загружаются.

## M3 — Характеристики, эффекты и ресурсы
- [ ] Реестр первичных/производных характеристик.
- [ ] Базовые mapping defaults и overrides.
- [ ] Здоровье, стамина, мана, магический щит.
- [ ] Категории эффектов и детерминированная агрегация.
- [ ] Статусы, длительность, stacking/refresh и триггеры.
- [ ] Unit tests и explain trace.
**Выход:** характеристики и эффекты вычисляются и диагностируются.

## M4 — Бой и монстры
- [ ] Утвердить baseline damage pipeline на тестах.
- [ ] Профили атак и защиты существ.
- [ ] Физический/магический каналы и типы урона.
- [ ] Единый mana-gating для игрока и существ: полная оплата или полный пропуск магической части; физическая часть сохраняется.
- [ ] Броня, сопротивления, конверсия, пробитие.
- [ ] Блок, уклонение, Poise и магический щит.
- [ ] Криты, статусы, DoT и area damage.
- [ ] Сценарные тесты игрок vs обычный моб/элита/босс.
- [ ] Regression tests для mana-gating, смешанной атаки и конверсии.
- [ ] Проверить разные уровни и пресеты сложности.
**Выход:** полный боевой цикл для игрока и существ, подтверждённый тестами.

## M5 — Редкости и модификаторы
- [ ] Редкости и генерационные бюджеты.
- [ ] Аффиксы/суффиксы, positive/negative/mixed.
- [ ] Фильтры по ролям и условиям.
- [ ] Матрица Magic/Unique/Rune.
- [ ] Tooltip/inspect источников свойств.
- [ ] Проверка сочетаний с ванильными и модовыми зачарованиями.
**Выход:** генерация предметов с модификаторами без конфликтов с vanilla enchantments.

## M6 — Лут и сложность
- [ ] Контекст источника лута.
- [ ] Уровни по игроку/существу/структуре.
- [ ] Биомные/измеренческие веса слов.
- [ ] Крафт level 1/common по умолчанию.
- [ ] Контейнеры сторонних модов через адаптеры.
- [ ] Пресеты Easy/Normal/Hard.
- [ ] Анти-фарм и защита от эксплойтов.
- [ ] Сценарные тесты лут-экономики и сложности.
**Выход:** воспроизводимая генерация лута и согласованные пресеты.

## M7 — Сеты, руны и предметная прогрессия
- [ ] Set definitions: family/group/line/generation.
- [ ] Inheritance и evaluator с учётом одной ветки.
- [ ] Пороговые и full-set бонусы.
- [ ] Сокеты, руны и комбинации.
- [ ] Источники XP/мастерства и анти-фарм.
- [ ] Пробуждение/именование после согласования правил.
- [ ] Echo и last-stand durability после согласования.
- [ ] Сценарные тесты смешанных сетов и билдов.
**Выход:** полная предметная прогрессия и взаимодействия.

## M8 — Клиентский интерфейс и инструменты автора сборки
- [ ] Tooltip и расширенные подсказки.
- [ ] HUD ресурсов и прогресса.
- [ ] Скрытие свойств неопознанных/запечатанных предметов.
- [ ] Клиентские настройки.
- [ ] RU/EN локализация.
- [ ] Понятный интерфейс коэффициентов и формульных профилей.
- [ ] Административная диагностика и отчёты валидатора.
**Выход:** игрок понимает предметы, а автор сборки может настраивать систему без кода.

## M9 — Модули и интеграции
- [ ] Classes & Skills.
- [ ] Professions.
- [ ] Upgrades & Mutations через ItemMutationAPI.
- [ ] Bosses & Elites.
- [ ] Quests.
- [ ] Curios / Accessories / Trinkets.
- [ ] Lootr, JEI/EMI/Jade, FTB/Theseus adapters.
- [ ] Совместимость с выбранными spell/combat mods.
**Выход:** экосистема расширений без обязательных внешних зависимостей Core.

## M10 — Стабилизация и релиз
- [ ] Тесты обновления сохранений и миграций.
- [ ] Профилирование и кэширование.
- [ ] Совместимость с целевыми модами.
- [ ] Документация API/datapack для авторов.
- [ ] Проверка multiplayer/dedicated server.
- [ ] Релизные артефакты и changelog.
**Выход:** воспроизводимый релиз и документация пользователей/авторов.

## Дополнение после уточнения модели сущностей

### M0/M1 — обязательные контракты до runtime реализации
- [ ] Зафиксировать Entity Model: definition/profile, instance state, derived snapshot.
- [ ] Зафиксировать scope и apply policy глобальных настроек.
- [x] Зафиксировать baseline ItemStack identity/storage/lifecycle и разделение persistent facts от derived values в ITEM_INSTANCE_STATE.md (контракт на ревью; не runtime).
- [x] Проверить copy/split/component compatibility/ItemStack Codec поведение прототипа PR #30 локально через JVM tests и GameTests.
- [x] Проверить ItemStack state через vanilla container BlockEntity save/load serialization (PR #31); это промежуточный serialization boundary, отдельно от disk-backed restart.
- [x] Отдельно проверить disk-backed world/chunk save-load через сохранение, штатную остановку dedicated server и повторное открытие того же мира (ручной smoke PR #37; chest + player inventory).
- [ ] Определить network Codec/client projection до появления клиентского потребителя.
- [ ] Утвердить минимальные поля, schema migration и unknown-data recovery до расширения Instance State.
- [ ] Зафиксировать общие attack/damage contracts для игрока и монстра.
- [ ] Зафиксировать единый источник конфигурации для GUI, текста и команд.

### M1.5 — Formula Builder и authoring tools
- [ ] Визуальное редактирование типизированного дерева выражений, вложенных скобок и стадий.
- [ ] Автоматический список совместимых, рекомендуемых и нерекомендуемых блоков.
- [ ] Локализация блоков, подсказок и диагностики: RU как основной, EN как обязательный, сторонние языковые файлы.
- [ ] Подсказки источника/назначения/единиц/ограничений.
- [ ] Текстовое представление той же формулы.
- [ ] Команды list/show/validate/diff/test/reload/rollback.
- [ ] Draft revision, preview, atomic apply и rollback.
- [ ] Права на серверную конфигурацию.

### Testing gate
- [ ] Unit tests для formula/data model до M1 exit.
- [ ] GameTestServer smoke test до M0 exit.
- [ ] Scenario runner с фиксированными seed до принятия числового баланса.
- [ ] CI build/test после подтверждения локальной сборки.

## Критерии готовности

Этап завершён, когда функциональность работает на целевой версии, критические сценарии покрыты тестами, ошибки диагностируются, схемы версионированы, результат воспроизводим, документация соответствует реализации и нет скрытых обязательных зависимостей.


### M0 — Item Profile catalog publication follow-up (2026-12-28)

- [x] Publish a successful empty item-profile catalog as an authoritative snapshot (JVM unit contract added; `clean test` and `clean build` passed locally).
- [x] Remove stale item profiles when their effective Data Map entry disappears (PR #20 GameTest).
- [x] Preserve the exact last-known-good snapshot only on actual collection/validation/build failure (publisher catches RuntimeException before publication; failure-retention unit coverage exists).
- [ ] Verify an initially empty effective Item Data Map catalog on first server load through NeoForge GameTest; PR #20 verifies populated → empty through reload, not the initially-empty startup case.
- [ ] Test full Minecraft resource-reload failure; LKG publication-boundary failure is covered by controlled injection, while actual full reload failure remains unverified.
- [x] Verify effective Data Map behavior on initial load and `/reload`, including single-entry removal and successful empty catalog, with NeoForge GameTests (PR #19/#20).


## [Unreleased] — 2026-12-28 — M0 empty item-profile snapshot publication

- Убран запрет на публикацию пустого каталога: успешный сбор с нулём эффективных профилей публикует новый snapshot/revision.
- Ошибка сбора или создания snapshot логируется; предыдущий snapshot остаётся активным, revision не увеличивается.
- Добавлены unit tests для пустого immutable snapshot, перехода populated → empty и неуспешной initial factory.
- Runtime unit tests и build локально подтверждены на Java 25 / Gradle 9.2.1 (`clean test`, `clean build` — `BUILD SUCCESSFUL`); NeoForge GameTest PR #20 подтвердил effective Data Map reload, entry removal и empty catalog publication.


## Status addendum after PR #31

`main` SHA `30b86fc7561829571545fe89252dd3f5f4888d3e` after PR #31. Developer confirmed `clean test` and `runGameTestServer` as `BUILD SUCCESSFUL`; all four ModuleRPG GameTests passed. The M0 runtime now includes typed Item Definition/validation contracts and persistent ItemStack Data Component schema v1. PR #31 verifies BlockEntity/container serialization and in-world restoration. Disk-backed world restart, schema migration, network sync, gameplay integration, ordinary dedicated `runServer`, CI and full multi-source Data Pipeline remain unverified or unimplemented.

Next recommended runtime slice: controlled server-side Item Instance State mutation with count=1 isolation, atomic failure behavior and tests for both the mutated item and the untouched remainder stack.


## PR #37 verification addendum (2026-12-28; merged to main)

The PR #37 closes the player inventory/drop-pickup and manual dedicated-server restart evidence gaps for the current Item Instance State prototype. The automated test commands passed and all 10 ModuleRPG GameTests passed. The manual restart smoke observed chest level 37 / count 5 and player inventory level 23 / count 2 after reopening the same world. Network synchronization/client projection, explicit logical-server enforcement at the mutation entrypoint, and schema migration/unknown-version recovery remain open. PR #37 is merged to `main` as `d3ebe070c9b1e2294337ed839b237b072feb7a12`.


## Historical snapshot — PR #39 branch before PR #42 verification (2026-12-29; superseded)

The pending status below records the state before PR #39/#40 verification and before PR #42. It is retained as development history; the current merged implementation and evidence are summarized in the PR #42 section later in this document.

A branch has been prepared from main `49ceac028041eaaf50fb70ac5e994e341c9e50d3` to address the next M0 boundary: a public server-thread-checked player-inventory mutation facade, package-private low-level services, native Data Component network codec registration, detached mutation preparation and rollback read-back exception handling.

The branch is not yet verified. Local JVM/GameTest results and actual client synchronization/late-join smoke remain required. Do not mark the M0 network/server-authority work complete based only on the presence of a StreamCodec.


## PR #39 + #40 verification addendum (2026-12-29)

The server-authoritative Item Instance State mutation boundary and live client synchronization smoke are now verified on the stacked PR branches. `clean test` and `runGameTestServer` both passed; all 11 ModuleRPG GameTests passed. A dedicated server and real client confirmed the level-42 component update, slot movement (35 → 34), and same-player reconnect/initial inventory synchronization. This closes the planned single-client inventory sync evidence gap for this prototype. Cross-client observation, shared-container synchronization and modified-client security remain outside the tested scope. PR #39 is merged into `main`; PR #40 is retargeted to `main` and awaits final local verification/review.


## M0 — multi-client boundary and validated server action path (PR #42 merged)

**Статус: реализовано и проверено в пределах development smoke-контракта.** PR #42 добавил server-bound PLAY payload с ограниченными полями (menu slot + client-observed level), server-side resolution текущего open menu/container/slot, sender derivation через `IPayloadContext.player()`, stale-state и slot validation, server-side mutation и opt-in F8/F9/F10 smoke inputs.

**Подтверждённые результаты на PR HEAD `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`:**
- `clean test` — BUILD SUCCESSFUL;
- `runGameTestServer` — BUILD SUCCESSFUL, все 12 required GameTests прошли;
- два клиента держали один сундук открытым;
- F9 до изменения отклонён как `STALE_STATE`;
- F8 применил изменение level 42 → 43;
- второй F9 отклонён как `STALE_STATE`;
- F10 отклонён как `INVALID_MENU_SLOT`;
- `m0_item_instance_state_second_client_observes_shared_container_action` — PASSED.

**Ограничения:** это development-only тестовая операция и один vanilla shared chest. Не подтверждены malicious packet forgery, creative-mode injection, универсальная anti-cheat гарантия, arbitrary third-party container atomicity или универсальный production gameplay action API. Formula Engine M1, боевые эффекты и progression не входят в PR #42.

**Следующие открытые M0 направления:** schema migration/unknown-schema recovery; полноценный Definitions/Profiles/Instances pipeline, source precedence/merge, loader/validation reports, Registry snapshot и Scanner/Classifier. Перед расширением persistent schema нужно отдельно спроектировать migration/recovery контракт.


## Current state after PR #52 merge — 2026-12-29

PR #52 merged в `main` как `032041266e3262ab7ffeb60d939afa5e5c56cb47`. Реализованы два независимых data-loading контура: Item Profile Data Maps + world overrides и datapack Item Definition catalog. Второй каталог не сливается с Item Profile snapshot и не меняет игровые атрибуты. Автоматические и ручные evidence перечислены в `TESTING.md` и `VERIFICATION.md`.

## M0 follow-up after PR #52

Следующий срез должен закрыть архитектурный контракт между Definition и Profile: какие поля являются declarative definition, какие дают effective item profile, как разрешаются ссылки, и где будут зафиксированы source precedence и field-level merge. До этого не применять Definition profile к runtime-атрибутам, не вводить общий универсальный loader и не начинать Scanner/Classifier или Formula Engine.

## Архитектурный addendum — Item Instance Identity & Generation Model (2026-12-30)

- [x] Согласовать направление: RPG Definition назначается конкретному ItemStack; один Minecraft Item может представлять множество разных RPG Item Instances.
- [x] Зафиксировать baseline единого numeric-generation mechanism с per-parameter стратегиями CENTERED_RANGE, FIXED_RANGE и RANGE_OFFSET.
- [x] Разделить generation range, stored stat interval и combat roll range.
- [x] Зафиксировать принципы modifier types, пересекающихся диапазонов редкости, сохранения generated facts и separation Definition / Instance / Effective Stats.
- [ ] Спроектировать точную schema/migration/unknown-schema recovery для Item Instance State до расширения schema v1.
- [ ] Утвердить copy/split/clone/creation lifecycle semantics и тесты уникальности Instance ID.
- [ ] Реализовать typed Stat Definitions и общий numeric-generation mechanism.
- [ ] Реализовать сохранение generated state и тесты persistence/network.
- [ ] Реализовать rarity/affix/suffix definitions и gameplay consumers отдельными последующими срезами.

**Контракт:** [ITEM_INSTANCE_GENERATION_MODEL.md](ITEM_INSTANCE_GENERATION_MODEL.md). Все пункты [x] выше означают согласование/документирование, а не наличие runtime-кода. Этот addendum задаёт текущую архитектурную последовательность для Item Instance Identity/Generation; более ранний follow-up про Definition/Profile resolution остаётся отдельной задачей до применения Definition к effective profiles, но не отменяет необходимость сначала определить per-ItemStack identity и schema migration.


## Data-driven stat resolution and rebalance — design direction (2026-12-30)

Before Formula Engine gameplay integration, the item/stat architecture must define:
- reusable fundamental mechanics and concrete typed Stat/Effect definitions;
- logical data catalogs for vocabulary, damage channels, mechanics, stats, effects/statuses, actions/triggers, rarities, affixes/suffixes and formulas;
- dependency-aware effective-stat resolution from persisted per-instance generated facts and versioned rules;
- explicit change scope: new generations only vs existing instances;
- reviewable preview/approval for existing-instance balance changes;
- distinction between rules-snapshot activation/cache invalidation and persisted ItemStack migration.

See [BALANCE_RULES_AND_REBALANCE.md](BALANCE_RULES_AND_REBALANCE.md). This is a design contract only; no resolver, catalog runtime, cache, change-request processor or migration engine is implemented. Exact old-rule retention and full-world migration coverage remain open.


## Architecture freeze gate after review — 2026-12-30

This section supersedes the earlier generic "next technical step" sequencing until the design questions below are closed. No new runtime implementation or tests should start during this gate.

Required design decisions:
1. ~~Per-unit identity vs stack count~~ — resolved by D-092: every individualized RPG ItemStack has count=1 and cannot stack with another instance. Clone/creation enforcement remains to be specified.
2. Item Definition vs Item Profile vs Item Instance responsibility and future schema migration/recovery.
3. Formula Engine integration (no parallel evaluator) and conversion semantics.
4. Two user-facing rebalance scopes with three technical change classes and old-rule retention for NEW_GENERATIONS_ONLY.
5. Catalog schema/source precedence and Rebalance Change Request approval/recovery lifecycle.

The full findings and corrected architecture are in [ARCHITECTURE_REVIEW_2026-12-30.md](ARCHITECTURE_REVIEW_2026-12-30.md). The current runtime status remains the PR #52 baseline; PR #54 and PR #55 are documentation-only architecture/design updates and do not add runtime implementation.


### Identity decision closed — D-092 (2026-12-30)

Every individualized RPG Item Instance is non-stackable and has `ItemStack count = 1`. Distinct instances never merge even when their data is identical. Non-individualized vanilla stacks remain stackable. The previous count>1/per-unit collection design gate is closed; implementation must enforce the invariant at every creation/mutation boundary and define intentional clone semantics. See [DECISIONS.md](DECISIONS.md) and [ITEM_INSTANCE_GENERATION_MODEL.md](ITEM_INSTANCE_GENERATION_MODEL.md).


## 2026-12-30 — Consolidated RPG design checkpoint

PR #54 is merged into main as `34794bd3e4752ec776f087fe828640257bb4fd41`. The current consolidated design is documented in [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md), with new decision records D-093—D-102 and open questions Q-038—Q-051.

The next phase remains architecture closure, not broad runtime implementation. Priority gates:
1. Reconcile Definition/Profile/Instance responsibilities and schema/migration/recovery.
2. Finalize generation arithmetic, interval semantics and rules-version retention.
3. Resolve Mastery ownership and Identification knowledge scope.
4. Specify Item Level cap/requirements penalties, Echo lifecycle and operation idempotency.
5. Define elemental conflict scope, typed interaction ordering, Control Resistance and bounded synergies.
6. Define monster modifier taxonomy, mechanical budgets, compatibility and vanilla-AI integration.
7. Complete rebalance request persistence/permissions/preview/approval/recovery.

Do not mark any of these systems implemented based on this documentation update. Runtime work should start only after the relevant contracts are explicitly reviewed and agreed.


## Post-merge актуализация — PR #55 (2026-12-30)

PR #55 merged into `main` as `d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1`. The consolidated architecture is [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md); D-093—D-102, B-046—B-050 and Q-038—Q-051 are recorded in DECISIONS.md. This merge is documentation-only. No Gradle build, unit tests, GameTests or runtime smoke were run after the merge; GitHub check runs/statuses are absent. Do not treat the new systems as implemented.

Next step remains design-gate closure in the master design, prioritizing Definition/Profile/Instance and persistence contracts, generation arithmetic/versioning, Mastery/Identification ownership and storage, Echo lifecycle, combat interaction ordering, monster modifier budget, and rebalance approvals/recovery.


## Контрольная точка после PR #56 — 2026-12-30

Текущий `main` — `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74`. PR #56 завершил документационную синхронизацию после PR #55; runtime-код не менялся. Следующий технический этап не следует считать начатым: текущие M0 runtime slices и их evidence остаются прежними, свежие Gradle/GameTest/runtime проверки на этом main не запускались. Перед новым runtime PR выполнить source audit по текущему SHA и закрыть design gates из master design.


## Контрольная точка после PR #57 и source audit — 2026-12-30

Текущий `main`: `405e1a1fc620d32b50d82ca51eac084545a72128`. Source audit: [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md). M0 data-loading slices остаются раздельными; production Definition → ItemStack → generated Instance pipeline отсутствует. Перед Formula Engine M1 должен закрыть persisted identity contract: Instance ID, count=1, clone/copy semantics, no split/merge, save/load/transfer preservation and recovery. Текущие GameTests stateful stack split/merge относятся к старому prototype без Instance ID и должны быть пересмотрены, а не механически перенесены в M1. Fresh verification не запускалась.


## 2026-12-30 — Item Update Pipeline design and test gate

Current main after PR #59 is fc053c9b6206dd8936845d449da4adb1f3b0704a. The next identity/persistence design work now includes [ITEM_UPDATE_PIPELINE_DESIGN.md](ITEM_UPDATE_PIPELINE_DESIGN.md).

Before a runtime request queue is implemented:
1. Close the exact global balance revision and operation payload contracts.
2. Verify exact NeoForge 26.4.1.5-beta discovery, save lifecycle and world-scoped persistence APIs.
3. Design and prototype crash-safe idempotency across ItemStack state and world-owned operation journal.
4. Define operation ordering, coalescing and retry/blocked behavior.
5. Add pure JVM contract tests, then GameTests for UUID-bearing count-one items, followed by dedicated-server restart and storage integration tests.

The existing M0 Item Instance State is not a valid substitute: it has no UUID/revision and its legacy stack/split/merge tests do not satisfy D-092. Do not begin broad Formula Engine work by bypassing these identity/persistence gates. No runtime implementation or fresh tests are claimed by this documentation checkpoint.


## M1 — Item Update Pipeline crash-consistency gate (2026-12-30)

- [ ] Audit exact Minecraft 26.4.1 / NeoForge 26.4.1.5-beta save ordering for ItemStack owners and server SavedData; identify any real durable checkpoint/barrier.
- [ ] Prototype SavedData journal + ItemStack operation sequence/receipt with deterministic crash injection.
- [ ] Prove or reject safe acknowledgement/compaction ordering under abrupt termination; clean shutdown alone is insufficient.
- [ ] If no barrier exists, explicitly choose retained redo state vs transactional canonical store and reconcile that choice with M1 ItemStack data ownership.
- [ ] Define external-participant transaction semantics before Mutagens consume inventory resources or other side effects.
- [ ] Add pure JVM crash-state-machine tests, then persistence/GameTests and abrupt-restart integration evidence.

Design analysis: [ITEM_UPDATE_CRASH_CONSISTENCY.md](ITEM_UPDATE_CRASH_CONSISTENCY.md). This is a design gate, not an implementation status.


## 2026-12-30 — target save-lifecycle audit tranche

The first exact-NeoForge-source audit tranche is recorded in [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).

- [x] Inspect pinned NeoForge patches for SavedData, ServerLevel save hook, ChunkMap save stages and PlayerList player-save ownership.
- [x] Inspect NeoForge `IOUtilities.atomicWrite` used by SavedData: temporary-file write, `FileChannel.force(true)`, then move.
- [ ] Inspect the full vanilla 26.4.1 method-body call graph for `MinecraftServer.saveEverything/saveAllChunks`, `PlayerDataStorage.save`, `EntityStorage` and `SavedDataStorage.scheduleSave/saveAndJoin`.
- [ ] Reproduce or rule out Mojira MC-314624 on exact Minecraft 26.4.1 / NeoForge 26.4.1.5-beta.
- [ ] Run delayed SavedData + delayed ItemStack-owner write experiment; observe completion and crash recovery.
- [ ] Decide A acceptance/rejection from evidence; if rejected, compare B and C.

The source audit confirms distinct persistence owners and asynchronous stages, but no cross-owner durable barrier. No runtime prototype or crash test has been run. Option A remains unproven.


## 2026-12-30 — save lifecycle evidence correction and experiment design

The full NeoForge IOUtilities.java source was directly reviewed. The two vanilla source archives were extracted locally, but the ZIPs were not attached for independent method-body review; vanilla method-level claims remain provisional until that review. See [ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md](ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md).

- [x] Review supplied IOUtilities.atomicWrite implementation.
- [x] Record source provenance and distinguish local extraction from independent review.
- [x] Define staged experiment design and acceptance criteria.
- [ ] Attach and inspect both exact vanilla source archives.
- [ ] Trace exact save/flush call graph and identify deterministic async-write test seam.
- [ ] Implement test-only harness only after source review.
- [ ] Run controlled delayed-write and abrupt-process-termination tests on a disposable world.
- [ ] Decide whether A passes; if not, compare B and C.

No runtime code, test hook or crash experiment has been implemented. No backend is selected.


## Current technical checkpoint after PR #71 and Windows smoke — 2026-12-31

- Runtime source baseline before this documentation-only PR: `8047fd1837b7b1a9b65cf52eb7146cc0eb81dc9b`.
- Formula Engine pure compile/evaluate core and Formula datapack loading/revisioned snapshots/LKG are implemented. The catalog is intentionally empty until gameplay input IDs and formula resources are authored; no Stat Resolver or combat consumer exists.
- Windows integrated singleplayer test is developer-verified: all 15 required GameTests passed; the live client/server smoke confirmed Item Instance State delivery, slot movement, chest-held state mutation 42→43 and rejection of stale/invalid-slot intents. Exact evidence and boundaries are in [VERIFICATION.md](VERIFICATION.md) and [SINGLEPLAYER_TEST_BUILD.md](SINGLEPLAYER_TEST_BUILD.md).
- This verifies the current M0 development test surface; it does not close M1 identity, persistence, crash consistency or RPG gameplay.
- **Next technical gate:** resolve the open M1 Identity/Persistence contract questions and run the target-version delayed-write/flush experiment. Only then implement the smallest Option A journal/receipt prototype with deterministic crash injection. Accept Option A only if the durability/recovery contract is demonstrated; otherwise compare retained redo journal and SQLite canonical storage as already documented. No persistence backend is selected now.
- This is a roadmap/evidence update only; it does not authorize or implement gameplay mechanics or change runtime code.


## Current technical checkpoint after PR #77 — 2026-12-31

- Current main: `617e0603358ecb7b0ac7cfcfce807a099bd785e7`.
- PR #76 merged the additive item hover tooltip. It preserves vanilla lines and displays the diagnostic ModuleRPG section for mapped/state-bearing stacks.
- PR #77 merged the first identity runtime slice: persistent/network-synchronized UUIDv7 and Definition ID components, server-thread-checked count-one factory, per-stack maximum of one, explicit new-ID clone semantics, and UUID/ItemStack serialization tests.
- CI passed on the PR head `c0a2479d72c175af87ef25b7aa2a77054e057ab2`: 21/21 required GameTests, unit tests/build, `runSingleplayer --dry-run`, and JAR upload. Post-merge main CI run 52957092901 also passed on merge commit `617e0603358ecb7b0ac7cfcfce807a099bd785e7`.
- **Identity is not complete.** The world-scoped ACTIVE/RETIRED registry, active claimant tracking, duplicate detection/conflict behavior, item retirement and full transfer/reconciliation hooks remain open. No crash-safe transaction across ItemStack owner stores and world-owned registry/journal has been demonstrated.
- The factory requires a Definition from the active validated catalog but does not choose loot, generate variable stats, rarity or affixes, or publish the created item into player/container storage. No Stat Resolver or combat consumer exists; Q-021 (the meaning of profile base_damage/attack_speed relative to vanilla attributes and the combat pipeline) remains open.
- **Next technical gate:** complete the target-version save-lifecycle/delayed-write experiment and close the registry/claim ownership contract. Do not treat the first identity slice as a finished item generation system.
