# ModuleRPG — индекс документации

**Назначение:** карта проектных документов и единый маршрут чтения для разработчиков, авторов сборок, ревьюеров и AI-агентов.

## С чего начать

1. [README](../README.md) — коротко о проекте и текущем статусе.
2. [AGENTS.md](../AGENTS.md) — рабочие правила для агентов и разработчиков, требования к изменениям и проверкам.
3. [PROJECT_GUIDE.md](PROJECT_GUIDE.md) — понятный обзор концепции, систем и игрового цикла.
4. [DECISIONS.md](DECISIONS.md) — что подтверждено, что является baseline, а что ещё открыто.
5. [SPEC.md](SPEC.md) — сводная функциональная спецификация.
6. [ARCHITECTURE.md](ARCHITECTURE.md) — технические контракты и предполагаемое устройство Core.
7. Профильный документ задачи: [DATA_PIPELINE](DATA_PIPELINE.md), [NEOFORGE_API_VERIFICATION](NEOFORGE_API_VERIFICATION.md), [M0_IMPLEMENTATION_NOTES](M0_IMPLEMENTATION_NOTES.md), [MONSTERS](MONSTERS.md), [ENTITY_MODEL](ENTITY_MODEL.md), [BALANCE](BALANCE.md), [CONFIGURATION_UX](CONFIGURATION_UX.md), [TESTING](TESTING.md) или [CLIENT_SYNC_SMOKE_TEST](CLIENT_SYNC_SMOKE_TEST.md).
8. [ROADMAP.md](ROADMAP.md) — порядок реализации и критерии завершения этапов.
9. [AUDIT.md](AUDIT.md), [VERIFICATION.md](VERIFICATION.md) и [CHANGELOG.md](CHANGELOG.md) — актуальный статус и подтверждённые результаты проверок.

## Карта документов

| Документ | Для чего читать |
|---|---|
| [PROJECT_GUIDE.md](PROJECT_GUIDE.md) | Общее понимание ModuleRPG без погружения в детали |
| [SPEC.md](SPEC.md) | Игровые правила, сущности, предметы, бой, прогрессия и конфигурация |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Слои Core/Modules/Integrations, данные, формулы, события, хранение и API |
| [DATA_PIPELINE.md](DATA_PIPELINE.md) | Архитектурный baseline M0: источники, scope, merge, Scanner, storage, snapshot, security и testing |
| [M0_DATA_CONTRACT.md](M0_DATA_CONTRACT.md) | Минимальный следующий контракт M0: registry/definition IDs, schema versioning, typed values, validation, diagnostics и provenance |
| [ITEM_INSTANCE_STATE.md](ITEM_INSTANCE_STATE.md) | Архитектурный контракт ItemStack RPG state: identity, Data Components, stack lifecycle, versioning и миграции |
| [CLIENT_SYNC_SMOKE_TEST.md](CLIENT_SYNC_SMOKE_TEST.md) | Ручная проверка реальной client/server передачи Item Instance State и повторного подключения |
| [NEOFORGE_API_VERIFICATION.md](NEOFORGE_API_VERIFICATION.md) | Проверка исходников точной NeoForge 26.4.1.5-beta: reload lifecycle, registries, Data Maps, storage, networking и GameTests |
| [M0_IMPLEMENTATION_NOTES.md](M0_IMPLEMENTATION_NOTES.md) | Рабочие заметки M0, результаты независимого ревью, риски и вопросы для проверки |
| [DECISIONS.md](DECISIONS.md) | Журнал подтверждённых решений, рекомендуемых baseline и открытых вопросов |
| [BALANCE.md](BALANCE.md) | Математика характеристик, конверсия, бой, профили монстров и сценарный баланс |
| [FORMULA_ENGINE.md](FORMULA_ENGINE.md) | Согласованная архитектура Formula Engine/Builder, типы, выражения, расширения, безопасность и локализация |
| [MONSTERS.md](MONSTERS.md) | Автоклассификация существ, раритеты, traits, бюджеты и магические профили |
| [ENTITY_MODEL.md](ENTITY_MODEL.md) | Definition/Profile, Instance State, Derived Snapshot и хранение сущностей |
| [CONFIGURATION_UX.md](CONFIGURATION_UX.md) | Formula Builder, GUI, текстовая конфигурация, команды и права |
| [TESTING.md](TESTING.md) | Unit, GameTests, интеграционные и сценарные/regression tests |
| [ROADMAP.md](ROADMAP.md) | Этапы работ, зависимости и критерии готовности |
| [AUDIT.md](AUDIT.md) | Фактически проверенное состояние кода, сборки и документов на дату аудита |
| [CHANGELOG.md](CHANGELOG.md) | История документальных, архитектурных и runtime изменений |
| [DEVELOPMENT_LOG.md](DEVELOPMENT_LOG.md) | Хронология merge, проверок, наблюдений и изменений между полными аудитами |

## Приоритет источников при расхождениях

1. Последнее прямое решение пользователя.
2. Запись со статусом **Подтверждено** в DECISIONS.md.
3. Соответствующее правило в SPEC.md.
4. Профильные документы (MONSTERS.md, BALANCE.md, ENTITY_MODEL.md и др.).
5. Рекомендуемый **Baseline** — это предложение для реализации/ревью, а не автоматически подтверждённое решение.
6. Исторические записи и старые черновики не переопределяют более поздние решения.

Если нашли противоречие, не выбирайте вариант молча: укажите оба места, исправьте документы в одном изменении и добавьте запись в журнал решений при необходимости.

## Статусы

- **Подтверждено** — прямо согласовано пользователем.
- **Baseline** — рекомендуемое техническое решение, которое ещё может потребовать ревью/прототипа.
- **Открыто** — нужно отдельное решение или проверка.
- **Реализовано** — подтверждено исходным кодом и тестами; наличие спецификации или TODO не считается реализацией.

## Текущее состояние

На 2026-12-28 актуальная база `main` — `d3ebe070c9b1e2294337ed839b237b072feb7a12` (PR #37 merged). M0 включает Item Profile/Data Map lifecycle, typed Item Definition/validation, persistent Item Instance State schema v1, controlled mutation, safe inventory transaction и тесты player inventory/drop/pickup. Для PR #37 подтверждены `clean test` и `runGameTestServer` (`BUILD SUCCESSFUL`); все 10 ModuleRPG GameTests прошли. Ручной dedicated-server stop/restart smoke подтвердил сохранение state в сундуке и инвентаре игрока. Полный актуальный аудит: [AUDIT.md](AUDIT.md).

**Текущий технический контур:** PR #39 merged в `main`: server-authoritative mutation facade и network codec интегрированы. PR #40 остаётся открытым и содержит real-client sync smoke. Для веток подтверждены `clean test` и `runGameTestServer`; 11 ModuleRPG GameTests прошли. Ручной dedicated-server/client smoke подтвердил получение компонента, перенос предмета, reconnect и сохранение состояния инвентаря после полного перезапуска сервера. PR #40 retargeted на `main`. См. [CLIENT_SYNC_SMOKE_TEST.md](CLIENT_SYNC_SMOKE_TEST.md).

Item level остаётся provisional test field без gameplay/balance effect. Полный Data Pipeline, Formula Engine, combat, loot, progression, UI, schema migration и CI не завершены/не подтверждены.

Последнее согласованное правило магических атак: магическая часть требует полной стоимости маны; если маны не хватает, она полностью пропускается без частичного урона/списания, физическая часть сохраняется. Правило едино для игрока и существ.
