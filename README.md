# ModuleRPG

**ModuleRPG** — расширяемая Action-RPG-платформа для Minecraft. Проект строится как настраиваемое ядро для модпаков, а не как закрытая монолитная RPG.

> **Текущее состояние (2026-12-29):** актуальный `main` включает PR #44 и PR #45 (оба документационные, merged 2026-12-29); последний проверенный source-audit baseline — `590232c`, post-merge documentation checkpoint — `cc2ffff`. M0 включает Item Profile/Data Map lifecycle, typed Item Definition/validation, persistent Item Instance State schema v1, controlled mutation/transaction, server-authoritative player-inventory facade, native Data Component network codec и development-only validated action для открытого non-player container с двухклиентским shared-chest smoke (PR #42). Подтверждены локальные automated tests и ручной smoke на PR #42 head; GitHub Actions CI не подтверждён. Schema migration/unknown-schema recovery, полный Data Pipeline, Scanner/Classifier, Formula Engine, combat, loot, progression и UI не реализованы. Item level остаётся provisional и не влияет на gameplay/balance. Полный аудит: [REPOSITORY_AUDIT_2026-12-29.md](docs/REPOSITORY_AUDIT_2026-12-29.md).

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
- [ ] Реализация полного data pipeline и Scanner/Classifier.
- [ ] Реализация Formula Engine и тестового стенда баланса.
- [ ] Реализация предметов, характеристик, боя, лута и прогрессии.

Подробности среды и точные команды: [VERIFICATION.md](docs/VERIFICATION.md).

## Принцип баланса

Базовый эталон — сложный режим. Баланс проверяется на полных боевых сценариях, а не по отдельным цифрам оружия.

## Правило изменений

Сначала согласуются спецификация и решения, затем реализация. Изменения формул и схем сопровождаются объяснением, версией, тестами, миграциями при необходимости и обновлением документации.
