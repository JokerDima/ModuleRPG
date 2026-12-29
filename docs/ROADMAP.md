# ModuleRPG — Roadmap

**Платформа:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java toolchain 25.  
**Статус main (2026-12-29):** PR #50 — последний runtime merge, commit `02c7b08f47c5144cab698496f64020b90adec3be`. Он добавил world-scoped Item Profile Overrides schema v1 поверх effective NeoForge Item Data Maps. На проверенном кодовом head `edba4870137a69e44ac4c8007659dd56bb020a86` разработчик подтвердил `clean test`, `runGameTestServer` (13/13 required GameTests) и dedicated-server startup/`/reload`/reversion smoke. Последующие коммиты до PR head `5c3385897ddc06093be1a326c8626e2e6db33981` были docs-only. GitHub Actions checks/runs отсутствовали; CI pass не заявляется. PR #47 F6 HUD и PR #42 server-bound two-client smoke остаются частью main; ограничения их доказательств описаны в аудите.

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
- [ ] Общая Generated / Overrides / Review folder layout и workflow за пределами world Item Profile Overrides.
- [ ] Приоритеты источников и field-level merge.
- [ ] Загрузчик данных, schema validation и отчёты.
- [ ] Registry snapshot и Scanner/Classifier предметов, существ и зачарований.
- [ ] Ручные overrides и review-list.
- [ ] Команды inspect/validate/rebuild.
- [ ] Unit/GameTests на загрузчик, merge и классификацию.
**Выход:** безопасное обнаружение и загрузка данных с диагностикой.

## M1 — Formula Engine и стенд вычислений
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


## Current state after PR #50 merge — 2026-12-29

PR #50 merged в `main` как `02c7b08f47c5144cab698496f64020b90adec3be`. Реализован и проверен только первый вертикальный срез: world-scoped Item Profile Overrides поверх effective Item Data Maps. Подробные контракты, тестовые evidence и ограничения см. в `DATA_PIPELINE.md`, `TESTING.md` и `VERIFICATION.md`.

**Оставшиеся M0 направления:**
- Definitions/Profiles/Instances resource loading и registry/snapshot model за пределами текущего Item Data Map + world override пути.
- Общие source precedence и field-level merge rules для дополнительных источников.
- Generated/Review storage, diagnostics и явное принятие scanner candidates.
- Registry snapshot и read-only Scanner/Classifier для предметов, существ и зачарований.
- Schema migration/unknown-schema recovery contract для persistent Item Instance State до расширения его schema.

**Рекомендуемый следующий технический срез (предложение для согласования, не принятое решение):** узкий datapack resource loader для ModuleRPG-owned Item Definitions/Profiles с exact resource ID rules, строгой typed validation, deterministic diagnostics и immutable per-server snapshot publication. Сначала сверить существующие модели и NeoForge 26.4.1.5-beta resource lifecycle; не вводить общий универсальный framework преждевременно.

Formula Engine M1 начинать только после устойчивых M0 data contracts и проверенного data-loading pipeline.


## M0 follow-up — PR #52 implementation branch

A dedicated datapack Item Definition loader is being implemented on `feature/datapack-item-definition-loader`, based on main `0642bbd`. The intended output is an immutable catalog separate from effective Item Profiles. The branch is not yet locally compiled or runtime-verified; do not mark the Data Pipeline complete. Next gate is developer-run `clean test`, `runGameTestServer`, and the datapack reload smoke in [TESTING.md](TESTING.md).
