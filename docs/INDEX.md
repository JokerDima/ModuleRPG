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
9. [REPOSITORY_AUDIT_2026-12-29.md](REPOSITORY_AUDIT_2026-12-29.md) — полный аудит актуального main, риски и следующие шаги.
10. [AUDIT.md](AUDIT.md), [VERIFICATION.md](VERIFICATION.md) и [CHANGELOG.md](CHANGELOG.md) — история аудитов, статус и подтверждённые результаты проверок.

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

На 2026-12-29 актуальный documentation checkpoint `main` — `9f984f0583be8b1d03ced9d6d09fb5f66f660cc3` (merge PR #48, docs-only); последний runtime merge — PR #47 `80cdfb5163eb974e18783d211d59dd69179f6de4`. PR #47 добавил development-only read-only F6 HUD, который отображает Item Instance State локального main-hand ItemStack. HUD gated JVM property `modulerpg.enableNetworkSmokeTests=true`; он не отправляет payload, не меняет ItemStack и не показывает authoritative server value.

На PR #47 HEAD разработчик подтвердил `.\\gradlew.bat clean test` — `BUILD SUCCESSFUL`; `.\\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`, 12/12 required GameTests passed. Реальный client smoke проверил empty hand, iron sword без компонента, Nether Star с component schema v1 / level 42 и F6 toggle. В runClient логе F8 применил 42→43, F9 получил `STALE_STATE`, F10 был отклонён как invalid menu action; framework сообщил PASSED для client component receive и shared-container observer cases. Это не следует трактовать как новый полноценный live two-client session: отдельный ручной two-client shared-chest smoke подтверждён в PR #42.

В GameTest логе присутствует `Expected GameTest collection failure` — намеренная failure injection для проверки сохранения last-known-good snapshot; соответствующий `m0_item_profile_datapack_reload_lifecycle` завершился PASSED. GitHub Actions status/checks и workflow runs для merge commit #47 отсутствуют; CI pass не заявляется.

HUD ограничен отображением client-observed main-hand state и не является server/client comparison или security boundary. Schema migration/unknown-schema recovery, полный Data Pipeline, Scanner/Classifier, Formula Engine и gameplay-системы остаются незавершёнными. См. [ROADMAP.md](ROADMAP.md), [REPOSITORY_AUDIT_2026-12-29.md](REPOSITORY_AUDIT_2026-12-29.md), [AUDIT.md](AUDIT.md), [VERIFICATION.md](VERIFICATION.md), [TESTING.md](TESTING.md) и [CLIENT_DEBUG_HUD.md](CLIENT_DEBUG_HUD.md).


## Current implementation work

PR #50 is being prepared on feat/world-item-profile-overrides: first Data Pipeline vertical slice for world-scoped Item Profile Overrides. See DATA_PIPELINE.md, M0_DATA_CONTRACT.md, TESTING.md and VERIFICATION.md. The branch is not merged and has no user-run verification results yet.

## PR #50 verification status — 2026-12-29

The world-scoped Item Profile Override implementation is on the open PR #50 branch, not yet in `main`. Local `clean test`, all 13 required GameTests, dedicated-server startup loading, live `/reload` update (12.0 → 15.0), and override removal/reversion (15.0 → base 7.0) were confirmed by the developer. See [TESTING.md](TESTING.md), [VERIFICATION.md](VERIFICATION.md), [DATA_PIPELINE.md](DATA_PIPELINE.md) and [DEVELOPMENT_LOG.md](DEVELOPMENT_LOG.md). GitHub Actions status is absent for the current PR head.
