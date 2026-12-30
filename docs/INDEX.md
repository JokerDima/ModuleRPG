# ModuleRPG — индекс документации

**Назначение:** карта проектных документов и единый маршрут чтения для разработчиков, авторов сборок, ревьюеров и AI-агентов.

## С чего начать

1. [README](../README.md) — коротко о проекте и текущем статусе.
2. [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md) — единая сводная архитектура предметов, прогрессии, Mastery, Identification, Echo, стихий, контроля, синергий, монстров и rebalance.
3. [AGENTS.md](../AGENTS.md) — рабочие правила для агентов и разработчиков, требования к изменениям и проверкам.
4. [PROJECT_GUIDE.md](PROJECT_GUIDE.md) — понятный обзор концепции, систем и игрового цикла.
5. [DECISIONS.md](DECISIONS.md) — что подтверждено, что является baseline, а что ещё открыто.
6. [SPEC.md](SPEC.md) — сводная функциональная спецификация.
7. [ARCHITECTURE.md](ARCHITECTURE.md) — технические контракты и предполагаемое устройство Core.
8. Профильный документ задачи: [DATA_PIPELINE](DATA_PIPELINE.md), [NEOFORGE_API_VERIFICATION](NEOFORGE_API_VERIFICATION.md), [M0_IMPLEMENTATION_NOTES](M0_IMPLEMENTATION_NOTES.md), [MONSTERS](MONSTERS.md), [ENTITY_MODEL](ENTITY_MODEL.md), [BALANCE](BALANCE.md), [CONFIGURATION_UX](CONFIGURATION_UX.md), [TESTING](TESTING.md) или [CLIENT_SYNC_SMOKE_TEST](CLIENT_SYNC_SMOKE_TEST.md).
9. [ROADMAP.md](ROADMAP.md) — порядок реализации и критерии завершения этапов.
10. [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md) — source audit текущего main, runtime boundaries и M1 blockers.
11. [REPOSITORY_AUDIT_2026-12-29.md](REPOSITORY_AUDIT_2026-12-29.md) — исторический аудит и предыдущая контрольная точка.
11. [AUDIT.md](AUDIT.md), [VERIFICATION.md](VERIFICATION.md) и [CHANGELOG.md](CHANGELOG.md) — история аудитов, статус и подтверждённые результаты проверок.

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
| [CLIENT_DEBUG_HUD.md](CLIENT_DEBUG_HUD.md) | Изолированный client-only HUD для наблюдения Item Instance State на клиенте |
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

На 2026-12-30 PR #55 был слит как `d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1`; текущий `main` после PR #56 — `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74`. PR #55 добавил консолидированный master design и актуализировал решения/проектные документы; runtime-код не менялся. В M0 реализованы world-scoped Item Profile Overrides и отдельный datapack Item Definition catalog. PR #52 добавил загрузку `data/<namespace>/item_definitions/<path>.json`, typed validation, immutable catalog и per-resource diagnostics.

На проверенном кодовом head `86ee71d` разработчик подтвердил `clean test` и `runGameTestServer` — BUILD SUCCESSFUL; все 13 required GameTests прошли. Dedicated-server smoke подтвердил valid resource load, `/reload`, изоляцию malformed JSON и unresolved item reference и восстановление чистого каталога после удаления ошибочных ресурсов. Новый listener не имеет отдельного GameTest; CI pass не заявляется.

Definition catalog не объединён с effective Item Profile snapshot и пока не влияет на gameplay. Общий source precedence/merge, Scanner/Classifier и Formula Engine остаются открытыми. Schema migration/unknown-schema recovery для Item Instance State также остаётся отдельной задачей. См. [ROADMAP.md](ROADMAP.md), [DATA_PIPELINE.md](DATA_PIPELINE.md), [TESTING.md](TESTING.md), [VERIFICATION.md](VERIFICATION.md) и [REPOSITORY_AUDIT_2026-12-29.md](REPOSITORY_AUDIT_2026-12-29.md).


## Текущий архитектурный контракт

- [ITEM_INSTANCE_GENERATION_MODEL.md](ITEM_INSTANCE_GENERATION_MODEL.md) — согласованный baseline идентичности RPG Item Instance (D-092: строго count=1, non-stackable), генерации диапазонов, модификаторов, редкости и persistence. Документ не означает runtime-реализацию.


## Data-driven RPG stats and rebalance

- [BALANCE_RULES_AND_REBALANCE.md](BALANCE_RULES_AND_REBALANCE.md) — фундаментальные механики и конкретные Stat Definitions, каталоги терминов/эффектов/действий/редкостей, граф зависимостей, Stat Resolver, cache и подтверждаемый Rebalance Change Request для применения изменений к существующим предметам.


## Актуальный архитектурный аудит (2026-12-30)

- [ARCHITECTURE_REVIEW_2026-12-30.md](ARCHITECTURE_REVIEW_2026-12-30.md) — повторная проверка main и PR #54, найденные противоречия, исправления, границы доказательств и блокирующие решения.


## Консолидированный дизайн

[RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md) — актуальная сводная точка входа для целостного понимания RPG-систем. Она не заменяет профильные контракты и не является доказательством реализации. При изменениях сначала синхронизировать master design, DECISIONS и затронутые профильные документы.


## Post-merge актуализация — PR #55

- Merge commit PR #55: `d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1`; current main is tracked in the PR #56 checkpoint below.
- Master design: [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md).
- Новые проектные направления: D-093—D-102; baseline B-046—B-050; открытые вопросы Q-038—Q-051.
- PR #55 documentation-only; после merge Gradle/tests не запускались. GitHub check runs/statuses отсутствуют; CI pass не заявляется.


## Актуальная контрольная точка — PR #56

Текущий `main`: `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74` (PR #56 merged). PR #56 — documentation-only reconciliation после PR #55; runtime baseline не менялся. Текущие проверки не запускались; GitHub check runs/status entries отсутствуют. Для фактического состояния и границ evidence см. [AUDIT.md](AUDIT.md), [VERIFICATION.md](VERIFICATION.md) и [TESTING.md](TESTING.md).


## Source audit checkpoint — PR #57

Текущий `main`: `405e1a1fc620d32b50d82ca51eac084545a72128`. Read-only source audit: [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md). Главный M1 blocker — переход от provisional Item Instance State v1 без Instance ID к D-092 count-one identity contract; текущие prototype tests ещё проверяют stack/split/merge поведение и не являются acceptance criteria для individualized items. Свежих Gradle/GameTest/runtime checks не проводили.
