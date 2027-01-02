# ModuleRPG — индекс документации

**Назначение:** карта проектных документов и единый маршрут чтения для разработчиков, авторов сборок, ревьюеров и AI-агентов.

## С чего начать

> Актуальный аудит: [REPOSITORY_AUDIT_2027-01-02.md](REPOSITORY_AUDIT_2027-01-02.md) — цепочка PR #79/#82/#85, CI evidence, пользовательские smoke-проверки и оставшиеся ограничения.


1. [README](../README.md) — коротко о проекте и текущем статусе.
2. [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md) — единая сводная архитектура.
3. [AGENTS.md](../AGENTS.md) — рабочие правила для агентов и разработчиков.
4. [PROJECT_GOVERNANCE.md](PROJECT_GOVERNANCE.md) — делегированные полномочия, совместные решения, тестирование и PR/merge policy.
5. [PROJECT_GUIDE.md](PROJECT_GUIDE.md) — обзор концепции и систем.
6. [DECISIONS.md](DECISIONS.md) — подтверждённые решения, baseline и открытые вопросы.
7. [SPEC.md](SPEC.md) — функциональная спецификация.
8. [ARCHITECTURE.md](ARCHITECTURE.md) — техническая архитектура.
9. [M1_DESIGN_WORKSPACE.md](M1_DESIGN_WORKSPACE.md) — актуальная рабочая область проектирования идентичности и persistence M1.
10. [ROADMAP.md](ROADMAP.md) — порядок реализации и критерии завершения этапов.
11. [SINGLEPLAYER_TEST_BUILD.md](SINGLEPLAYER_TEST_BUILD.md) — запуск тестового клиента в одиночном мире и проверка M0 runtime.
12. [ITEM_ARCHETYPE_CATALOG.md](ITEM_ARCHETYPE_CATALOG.md) — roles/capabilities для ванильных предметов 26.4.1 и runtime snapshot.
12. [ITEM_ARCHETYPE_CATALOG.md](ITEM_ARCHETYPE_CATALOG.md) — роли и способности vanilla items, datapack catalog и server snapshot.
12. [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md) — аудит текущего main и M1 blockers.
13. [AUDIT.md](AUDIT.md), [VERIFICATION.md](VERIFICATION.md), [TESTING.md](TESTING.md) — состояние кода и evidence.

## Карта документов

| Документ | Для чего читать |
|---|---|
| [PROJECT_GOVERNANCE.md](PROJECT_GOVERNANCE.md) | Делегированные полномочия, границы совместных решений, тестовая ответственность и условия самостоятельного merge |
| [M1_DESIGN_WORKSPACE.md](M1_DESIGN_WORKSPACE.md) | Рабочий маршрут проектирования M1 Identity и Persistence |
| [ITEM_ARCHETYPE_CATALOG.md](ITEM_ARCHETYPE_CATALOG.md) | Typed roles/capabilities and data-driven item registry classification |
| [ITEM_HOVER_TOOLTIP.md](ITEM_HOVER_TOOLTIP.md) | ModuleRPG item hover tooltip, vanilla fallback, Data Map sync and verification boundaries |
| [ITEM_INSTANCE_IDENTITY_IMPLEMENTATION.md](ITEM_INSTANCE_IDENTITY_IMPLEMENTATION.md) | First runtime slice for UUIDv7 item identity and Definition-linked count-one creation |
| [FORMULA_ENGINE_IMPLEMENTATION.md](FORMULA_ENGINE_IMPLEMENTATION.md) | Implemented Formula Engine compile/evaluate slice and remaining M1 work |
| [FORMULA_ENGINE.md](FORMULA_ENGINE.md) | Agreed Formula Engine/Builder architecture, type safety and authoring rules |
| [ITEM_ARCHETYPE_CATALOG.md](ITEM_ARCHETYPE_CATALOG.md) | Typed roles/capabilities and data-driven item registry classification |
| [M1_IDENTITY_CONTRACT.md](M1_IDENTITY_CONTRACT.md) | Instance ID, серверный реестр, lifecycle, duplicate detection и операции с предметом |
| [M1_PERSISTENCE_CONTRACT.md](M1_PERSISTENCE_CONTRACT.md) | Владение данными, save/load, mutation, sync, schema evolution и backup boundary |
| [ITEM_INSTANCE_STATE.md](ITEM_INSTANCE_STATE.md) | Исторический provisional M0 ItemStack state; читать с учётом D-092 и M1 документов |
| [ITEM_INSTANCE_GENERATION_MODEL.md](ITEM_INSTANCE_GENERATION_MODEL.md) | Модель RPG Item Instance, сохранённых generated facts и стратегий числовой генерации |
| [ITEM_GENERATION_RULES.md](ITEM_GENERATION_RULES.md) | Datapack rules for source-aware generation: candidates, chance, item level and ordinary rarity |
| [SOURCE_AWARE_LOOT_TESTING.md](SOURCE_AWARE_LOOT_TESTING.md) | Автоматическая проверка Global Loot Modifier и ручной smoke для мобов и loot tables / Live loot integration test and disposable-world procedure |
| [SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md](SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md) | User-confirmed integrated-client verification and remaining manual checks for PR #82 |
| [ITEM_UPDATE_PIPELINE_DESIGN.md](ITEM_UPDATE_PIPELINE_DESIGN.md) | Единая очередь запросов/ответов, global balance revision, retries, idempotency и тестовая матрица |
| [ITEM_UPDATE_CRASH_CONSISTENCY.md](ITEM_UPDATE_CRASH_CONSISTENCY.md) | Анализ crash windows, варианты транзакционного хранения, recovery protocol и crash-injection tests |
| [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md) | Source-level аудит save lifecycle точной версии Minecraft/NeoForge и следующий falsifiable experiment |
| [NEOFORM_EXACT_SOURCE_ACQUISITION.md](NEOFORM_EXACT_SOURCE_ACQUISITION.md) | Точные версии NeoForm/NeoForge и инструкция получить семь исходников save lifecycle из локального source JAR |
| [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md) | Аудит M0 runtime и ограничения перед M1 |
| [DECISIONS.md](DECISIONS.md) | Журнал подтверждённых решений, baseline и открытых вопросов |
| [LOCALIZATION.md](LOCALIZATION.md) | Правила RU/EN интерфейса, ключей переводов, placeholders и проверки покрытия |
| [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md) | Консолидированный дизайн RPG-систем |
| [NEOFORGE_API_VERIFICATION.md](NEOFORGE_API_VERIFICATION.md) | Проверка API точной версии NeoForge |
| [TESTING.md](TESTING.md) | Unit, GameTests, интеграционные и regression tests |
| [ROADMAP.md](ROADMAP.md) | Этапы работ и критерии завершения |
| [AUDIT.md](AUDIT.md) | Фактически проверенное состояние |
| [VERIFICATION.md](VERIFICATION.md) | Среда и подтверждённые проверки |
| [DEVELOPMENT_LOG.md](DEVELOPMENT_LOG.md) | Хронология merge и проектных изменений |

## Приоритет источников при расхождениях

1. Последнее прямое решение пользователя.
2. Запись со статусом **Подтверждено** в DECISIONS.md.
3. Соответствующее правило в SPEC.md.
4. Профильные документы.
5. Рекомендуемый **Baseline** — предложение, а не автоматически подтверждённое решение.
6. Исторические записи и старые черновики не переопределяют более поздние решения.

Если найдено противоречие, его нужно явно описать и согласовать; не выбирать вариант молча.

## Статусы

- **Подтверждено** — прямо согласованное пользователем правило.
- **Baseline** — рекомендуемое техническое решение, ожидающее ревью/проверки.
- **Открыто** — требуется отдельное решение или проверка.
- **Реализовано** — подтверждено исходным кодом и тестами; документация сама по себе не доказывает реализацию.

## Formula Engine datapack catalog

PR #71 слит в main (`396631354a55f1756de7f232450d085b17320a15`). CI прошёл: 15/15 required GameTests, clean test/build и singleplayer task dry-run. Реализованы загрузчик `data/<namespace>/formulas/**/*.json`, типизированная компиляция и per-server revisioned snapshot с candidate-build LKG. Core пока не объявляет игровые input IDs и не поставляет игровые формулы; ручной datapack reload smoke ещё не выполнен.

## Текущее состояние

На 2026-12-30 PR #59 зафиксировал M1 identity/persistence design без изменения runtime. Свежий local baseline существующего M0 кода проверен разработчиком на exact commit `f645df8986a5fc8330f14ccef89050c946d47d12`: `clean test` и `runGameTestServer` — `BUILD SUCCESSFUL`, все 13 required GameTests прошли. Подробности: [LOCAL_BASELINE_VERIFICATION_2026-12-30.md](LOCAL_BASELINE_VERIFICATION_2026-12-30.md). Три M0 пути остаются раздельными: Item Data Maps/overrides, datapack Item Definition catalog и Item Instance State v2 (с миграцией v1). На ветке `feature/source-aware-item-generation` реализован первый source-aware generation slice: обычный крафт eligible gear создаёт level-1 Common RPG Item Instance; state schema v2 мигрирует v1 и сохраняет ordinary rarity; 80 встроенных gear items имеют явные Definition mappings. Добавлены codec/loader/catalog для source-specific non-craft rules и server-side generation API; Global Loot Modifier подключает точные entity-drop и loot-table источники. Для них пока требуется fixed_source_level, поскольку runtime RPG levels ещё нет. Container population вне loot tables, smithing и smelting adapters ещё не подключены. D-092 требует count-one индивидуализированные экземпляры с разной идентичностью и запретом merge. Текущий factory устанавливает count=1/max-stack=1 при создании и валидирует этот инвариант, но все mutation boundaries, копирование через сторонние хранилища и глобальная защита от merge ещё не завершены. CI на runtime commit `d2f5e4b1c6a778ada546fe0c05a30aea1af08141` и документационном head `d153c017dd582620b6b49345b704b04188e1d675` прошёл: Java 25, clean test/runGameTestServer/build, runSingleplayer --dry-run, 25/25 GameTests. Это не подтверждает полноту M1 world registry, balance revision, retry/idempotency или crash recovery.

## M1 design workspace

Работа над M1 начинается с согласования двух контрактов:
- [M1_IDENTITY_CONTRACT.md](M1_IDENTITY_CONTRACT.md)
- [M1_PERSISTENCE_CONTRACT.md](M1_PERSISTENCE_CONTRACT.md)

Они фиксируют подтверждённые правила отдельно от технических baseline и открытых вопросов. Пока это проектные документы; Java/runtime реализация не начата.


## Item Update Pipeline

Рабочий дизайн и тестовая матрица находятся в [ITEM_UPDATE_PIPELINE_DESIGN.md](ITEM_UPDATE_PIPELINE_DESIGN.md). D-116—D-122 фиксируют пользовательские правила; B-051—B-058 — технические baseline, требующие проверки. Очередь запросов, UUID identity и балансная ревизия пока не реализованы.


| [ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md](ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md) | Уточнённые результаты аудита, provenance исходников и поэтапный план crash-consistency эксперимента |

## Save lifecycle investigation — current findings

The direct source review includes all seven supplied save-lifecycle classes. The first target-version `SavedDataStorage` characterization GameTests now pass in CI: a real file round-trip and a deterministic write-failure case recording dirty clearing and swallowed `IOException` behavior. All 17 required GameTests passed on the checked commit; the empty-dirty pending-future branch is source-confirmed but not yet dynamically reproduced. Player NBT save exceptions, entity serialization omission and empty-entity marker retry risk remain recorded. Chunk, entity, POI, player NBT, stats, advancements and SavedData are independent participants; no cross-owner durable barrier or crash-safe backend has been demonstrated. No production persistence backend has been selected. See [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md) and [ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md](ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md).


## ModuleRPG item hover tooltip

The additive hover-tooltip slice is merged to main as PR #76 (`5fa500d7990245af8357e8c7cb6fb31b89257edb`). The user confirmed the RU integrated-client display for the mapped iron sword and state-bearing Nether Star; post-merge Java 25 CI passed (run 52955727921), including 19/19 required GameTests. Vanilla tooltip content is preserved. See [ITEM_HOVER_TOOLTIP.md](ITEM_HOVER_TOOLTIP.md) for field ownership and verification boundaries.

## M1 item instance identity — first runtime slice

PR #77 merged the UUIDv7 identity and Definition-linked count-one factory foundation to main as `617e0603358ecb7b0ac7cfcfce807a099bd785e7`. PR-head CI passed Java 25, `clean test runGameTestServer build`, `runSingleplayer --dry-run`, JAR upload and 21/21 required GameTests; post-merge main CI run 52957092901 also passed. The world-scoped ACTIVE/RETIRED registry, active claimant tracking, duplicate resolution and crash-consistent persistence remain open. See [ITEM_INSTANCE_IDENTITY_IMPLEMENTATION.md](ITEM_INSTANCE_IDENTITY_IMPLEMENTATION.md).
