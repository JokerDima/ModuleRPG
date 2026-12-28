# ModuleRPG — полный аудит после PR #33

**Дата:** 2026-12-28  
**Проверенная база:** `main`, merge commit PR #33 `9c3e2e45f5508e5923eb740a02ffd90ca7ae3874`. GitHub подтверждает PR #33 как merged; разработчик подтвердил локальный `main...origin/main`, чистое рабочее дерево и HEAD `9c3e2e4`.  
**Область:** PR history, исходники M0, тестовые классы, Gradle/platform baseline, ключевые документы и предоставленные разработчиком логи. Это аудит репозитория и доказательств, а не новый запуск Gradle: команды в рамках аудита не запускались.

## 1. Итог

Проект остаётся на стадии **M0**. За последние PR сформирован проверяемый вертикальный срез Item Definition/Profile/Instance State:
- typed Item Definition IDs, модель и validation diagnostics;
- persistent ItemStack Data Component `modulerpg:item_instance_state`, schema v1;
- strict integer Codec для schema version и item level;
- stack copy/split/compatibility tests;
- chest BlockEntity serialization/recreation и in-world restoration;
- контролируемая мутация уровня ровно одного предмета с проверкой failure atomicity.

Это ещё не полная система предметов и не RPG runtime. Item level остаётся provisional test field и не влияет на игровой баланс или бой. Не реализованы inventory transaction orchestration, network sync, migrations, unique item identity, generation, affixes, runes, Formula Engine, combat и progression.

## 2. Git и PR history

| PR | Содержание | Статус |
|---|---|---|
| #25 | Полный аудит и синхронизация документации | merged |
| #26 | Typed Item Definition и validation diagnostics | merged |
| #27 | Документация и verification sync | merged |
| #28 | Item Instance State architecture contract | merged |
| #29 | Документационный sync | merged |
| #30 | Persistent Item Instance State Data Component | merged |
| #31 | Container BlockEntity serialization lifecycle tests | merged |
| #32 | Документационный sync | merged |
| #33 | Controlled Item Instance State mutation + GameTest | merged |

PR #33: `merged=true`, merge commit `9c3e2e45f5508e5923eb740a02ffd90ca7ae3874`. Локальная рабочая копия разработчика после fast-forward чистая и синхронизирована. В PR #33 нет незакрытых review threads.

PR #25 установил cadence полного аудита после десяти последующих merged PR, включая PR #34. Настоящий PR #34 закрывает эту контрольную точку.

## 3. Техническая база

| Компонент | Значение |
|---|---|
| Minecraft | 26.4.1 |
| NeoForge | 26.4.1.5-beta |
| Java toolchain | 25 |
| Gradle Wrapper | 9.2.1 |
| ModDevGradle | 2.0.151 |
| Mod ID | `modulerpg` |
| Java package | `dev.modulerpg` |

В PR #26–#33 версии платформы, Gradle и зависимости не менялись. Проверки выполнялись локально разработчиком на указанной целевой среде.

## 4. Что реализовано

### Item Profile / Data Map lifecycle
- ItemRpgProfile Codec: `base_damage` finite и >= 0; `attack_speed` finite и > 0.
- NeoForge Item Data Map → per-server immutable revisioned snapshot.
- Initial publication и datapack reload publication.
- Реальный datapack reload GameTest: override, removal одной записи, removal всех записей и empty snapshot.
- Controlled LKG failure injection на production collection/publication boundary.
- Успешный пустой каталог публикуется как новая revision; ошибка сохраняет предыдущий snapshot.

### Typed Definition и diagnostics
- `RpgDefinitionId` и `RegistryObjectId` — отдельные типы.
- `ItemRpgDefinition` с явным Codec.
- Stable diagnostic code/severity, immutable ValidationResult.
- Pure validator для duplicate Definition IDs и unresolved item registry references.

### Item Instance State
- `ItemRpgInstanceState(schemaVersion, itemLevel)`, schema v1.
- Persistent Data Component `modulerpg:item_instance_state`.
- Strict integer Codec отвергает дробные значения и 32-bit overflow; целые numeric значения принимаются.
- Copy/split и component-aware stack compatibility покрыты GameTests.
- Chest BlockEntity serialization/recreation и in-world restoration покрыты GameTest.
- `ItemRpgInstanceStateMutationService.adjustItemLevel` проверяет все условия до изменения стака; для multi-stack выделяет count=1 и сохраняет исходное состояние остатка.
- Rejections покрывают empty source, missing state, zero delta, level below minimum и overflow; тест подтверждает неизменность источника.

## 5. Подтверждённые проверки

| PR / команда | Результат |
|---|---|
| #26 `clean test` | BUILD SUCCESSFUL |
| #26 `runGameTestServer` | BUILD SUCCESSFUL; два ModuleRPG GameTests PASSED |
| #30 `clean test` | BUILD SUCCESSFUL |
| #30 `runGameTestServer` | BUILD SUCCESSFUL; три ModuleRPG GameTests PASSED |
| #31 `clean test` | BUILD SUCCESSFUL |
| #31 `runGameTestServer` | BUILD SUCCESSFUL; четыре ModuleRPG GameTests PASSED |
| #33 `clean test` | BUILD SUCCESSFUL |
| #33 `runGameTestServer` | BUILD SUCCESSFUL; пять ModuleRPG GameTests PASSED |

PR #33 GameTests:
- `m0_item_instance_state_mutation_lifecycle` — PASSED;
- `m0_item_instance_state_container_save_load` — PASSED;
- `m0_item_instance_state_stack_lifecycle` — PASSED;
- `m0_item_profile_datapack_reload_lifecycle` — PASSED;
- `m0_item_profile_initial_empty_catalog_publication` — PASSED.

Framework сообщил `All 6 required tests passed`: пять ModuleRPG tests и один Minecraft default test. `Expected GameTest collection failure` в Item Profile lifecycle — намеренная failure injection для проверки LKG; родительский тест PASSED. Компиляция сообщает о deprecated API в ProfileSnapshotLifecycle, но сборка успешна.

## 6. Ограничения доказательств

Не утверждать, что подтверждены:
- disk-backed chunk/world save across process restart и reopen;
- network synchronization/client projection;
- schema migration или unknown-schema recovery;
- inventory insertion/slot replacement transaction и rollback при невозможности размещения;
- authoritative server enforcement внутри mutation service — сейчас это ответственность caller, указанная в Javadoc;
- unique item identity/UUID и антидублирование;
- dedicated `runServer` и CI;
- полный Data Pipeline, Scanner/Classifier, multi-source merge;
- Formula Engine, combat, loot, progression и UI.

Container test использует BlockSnapshot и восстановление BlockEntity в активном GameTest world; это не процессный restart. Mutation service возвращает две mutable ItemStack ownership values; безопасное размещение обеих остаётся задачей caller.

## 7. Архитектурные выводы и следующий шаг

Следующий технический этап — inventory transaction orchestration. Нельзя просто вызвать mutation service, а затем попытаться вставить результат: если места нет, изменённый предмет нельзя терять. Транзакция должна сначала определить доступность назначения или иметь корректный rollback, учитывать компонентную совместимость, полный инвентарь, частичное размещение и отсутствие дублирования/потери.

Предпочтительно начать с узкого адаптера/контракта над слотами или inventory access, не привязывая доменную логику к конкретной GUI-механике улучшения. Точные NeoForge/Minecraft API целевой версии должны быть сверены перед реализацией. После этого — GameTests для пустого места, совместимого стака, полного инвентаря, исходного count=1, multi-stack, rejection и rollback.

Disk-backed restart persistence и network sync остаются важными отдельными пробелами. Не переходить к Formula Engine M1 и боевому балансу, пока M0 item-state lifecycle не имеет безопасной транзакционной границы.

## 8. Итог аудита

M0 Item Instance State достиг уровня типизированного persistent component с тестируемой мутацией одного предмета. Следующий PR должен закрыть безопасное размещение результата, а не добавлять новые игровые свойства. Источники истины по статусу — этот аудит, профильный `ITEM_INSTANCE_STATE.md`, `TESTING.md` и журнал разработки.
