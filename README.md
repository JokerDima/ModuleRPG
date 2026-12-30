# ModuleRPG

**ModuleRPG** — расширяемая Action-RPG-платформа для Minecraft. Проект строится как настраиваемое ядро для модпаков, а не как закрытая монолитная RPG.

> **Текущее состояние (2026-12-30):** актуальный `main` включает PR #54, merge commit `34794bd3e4752ec776f087fe828640257bb4fd41`. PR #54 — документационный аудит архитектуры RPG Item Instance, генерации и rebalance; он не добавляет runtime-механики. В M0 реализованы world-scoped Item Profile Overrides schema v1 и отдельный server-generation-scoped datapack Item Definition catalog. PR #52 добавил загрузку `data/<namespace>/item_definitions/<path>.json`, typed Codec/validation, immutable catalog и per-resource diagnostics. На проверенном кодовом head `86ee71d` разработчик подтвердил `clean test` и `runGameTestServer` — BUILD SUCCESSFUL; все 13 required GameTests прошли. Dedicated-server smoke подтвердил valid resource load, повторную публикацию через `/reload`, изоляцию malformed JSON и unresolved item reference, а также восстановление чистого каталога после удаления некорректных ресурсов. CI pass не заявляется. Definition catalog пока не применяется к effective Item Profiles или gameplay attributes. Полный multi-source Data Pipeline, Scanner/Classifier, Formula Engine и RPG gameplay-системы ещё не реализованы.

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
3. [Обзор проекта](docs/PROJECT_GUIDE.md)
4. [Функциональная спецификация](docs/SPEC.md)
5. [Баланс и вычисления](docs/BALANCE.md)
6. [Техническая архитектура](docs/ARCHITECTURE.md)
7. [Журнал решений](docs/DECISIONS.md)
8. [Дорожная карта](docs/ROADMAP.md)
9. [Актуальное состояние и аудит](docs/AUDIT.md), [техническая проверка](docs/VERIFICATION.md) и [журнал разработки](docs/DEVELOPMENT_LOG.md)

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
- [ ] Реализация Formula Engine и тестового стенда баланса.
- [ ] Реализация предметов, характеристик, боя, лута и прогрессии.

Подробности среды и точные команды: [VERIFICATION.md](docs/VERIFICATION.md).

## Принцип баланса

Базовый эталон — сложный режим. Баланс проверяется на полных боевых сценариях, а не по отдельным цифрам оружия.

## Правило изменений

Сначала согласуются спецификация и решения, затем реализация. Изменения формул и схем сопровождаются объяснением, версией, тестами, миграциями при необходимости и обновлением документации.


## Текущая работа

PR #54 слит в `main` как `34794bd3e4752ec776f087fe828640257bb4fd41`. Datapack Item Definition loader загружает ресурсы из `data/<namespace>/item_definitions/<path>.json` в отдельный immutable catalog. Проверены валидная загрузка, повторная публикация через `/reload`, изоляция malformed JSON и unresolved item reference. Каталог не изменяет M0 Item Profile snapshot и пока не имеет gameplay consumer.

PR #54 слит в `main` как `34794bd3e4752ec776f087fe828640257bb4fd41`. Текущая консолидированная архитектура, включая новые уточнения по Item Level/Rarity, Mastery, Identification, Echo, стихиям, Control Resistance, синергиям, Mutagens и генератору монстров, собрана в [RPG_SYSTEMS_MASTER_DESIGN.md](docs/RPG_SYSTEMS_MASTER_DESIGN.md). Подтверждено D-092: каждый индивидуализированный RPG Item Instance — отдельный non-stackable ItemStack (`count = 1`), даже если параметры совпадают. Остаются design gates, перечисленные в master design и профильных документах; наличие документации не означает runtime-реализацию.


### Data-driven stats and rebalance design

The agreed design direction separates reusable fundamental mechanics from concrete typed stat/effect definitions, uses stable data-driven catalogs (terms, damage types, mechanics, stats, effects/statuses, actions, rarities, affixes and formulas), and computes effective stats through a dependency-aware resolver. Balance changes must explicitly choose new generations only or existing instances too; changes affecting existing instances require a reviewable preview/approval workflow. This is architecture documentation, not runtime implementation. See [BALANCE_RULES_AND_REBALANCE.md](docs/BALANCE_RULES_AND_REBALANCE.md).


## Консолидированная RPG-архитектура

Единая точка входа для согласованных направлений, baseline и открытых вопросов — [RPG_SYSTEMS_MASTER_DESIGN.md](docs/RPG_SYSTEMS_MASTER_DESIGN.md). Документ синхронизирован с DECISIONS, SPEC, ITEM_INSTANCE_GENERATION_MODEL, BALANCE_RULES_AND_REBALANCE, MONSTERS и ENTITY_MODEL. Все описанные механики остаются проектными, если отдельная запись VERIFICATION.md не подтверждает их реализацию.
