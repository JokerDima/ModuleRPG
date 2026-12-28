# ModuleRPG — полный аудит после PR #37

**Дата:** 2026-12-28  
**Проверенная база:** `main`, merge commit PR #37 `d3ebe070c9b1e2294337ed839b237b072feb7a12`. GitHub подтверждает PR #37 как `merged=true`; merge commit — `d3ebe070c9b1e2294337ed839b237b072feb7a12`. Разработчик подтвердил локальный fast-forward на этот commit и чистое рабочее дерево: `main...origin/main`.  
**Область:** Git/PR history #25–#37, текущие M0 runtime/test изменения, целевая платформа, актуальность документации и предоставленные разработчиком результаты локальных проверок. Это документальный аудит; в рамках него Gradle-команды повторно не запускались.

## 1. Итоговое состояние

ModuleRPG остаётся на этапе **M0 — техническая основа и контракты данных**. При этом Item Instance State прошёл заметный вертикальный срез: от persistent Data Component до контролируемой мутации одного предмета, безопасного размещения результата в инвентаре, player inventory/drop/pickup lifecycle и ручного подтверждения disk-backed persistence после перезапуска dedicated server.

На `main` присутствуют:

- Item Profile Codec и Item Data Map → per-server immutable revisioned snapshot lifecycle, включая публикацию пустого каталога и last-known-good поведение при ошибке сборки snapshot;
- типизированные Definition/Registry IDs, Item Definition Codec, pure validation и структурированные diagnostics;
- persistent `modulerpg:item_instance_state` Data Component schema v1 со строгим integer Codec;
- controlled mutation ровно одного предмета с предварительной проверкой отказов;
- inventory transaction service с preflight, component-aware placement, отказом при нехватке места и попыткой rollback;
- GameTests для контейнеров, player inventory, drop → ItemEntity → pickup;
- ручное наблюдение сохранения состояния в сундуке и инвентаре игрока после штатной остановки dedicated server и повторного открытия того же мира.

**Это ещё не готовая RPG-система.** Item level остаётся временным тестовым полем: он не подключён к формулам, характеристикам, бою, луту или прогрессии. Нет network synchronization/client projection, runtime enforcement серверной авторитетности на публичной точке входа, schema migration, полноценного Data Pipeline, Formula Engine, combat, loot, progression и UI.

## 2. Git и история PR

Текущая база: `main` = `d3ebe070c9b1e2294337ed839b237b072feb7a12`. PR #37 закрыт через merge, а не просто закрыт без слияния.

| PR | Содержание | Merge commit / статус |
|---|---|---|
| #25 | Полный аудит и синхронизация документации; установил 10-PR cadence | merged; `321bd065...` |
| #26 | Typed Item Definition и validation diagnostics | merged; `fe982948...` |
| #27 | Документационная синхронизация после #26 | merged; `5e476150...` |
| #28 | Контракт Item Instance State | merged; документационный |
| #29 | Документационная синхронизация после #28 | merged; `27c4f257...` |
| #30 | Persistent Item Instance State Data Component | merged; `7499a5da...` |
| #31 | Container BlockEntity serialization lifecycle tests и строгий integer Codec | merged; `30b86fc...` |
| #32 | Документационная синхронизация после #31 | merged |
| #33 | Controlled single-item state mutation | merged; `9c3e2e45...` |
| #34 | Полный аудит после #33 | merged; `7e496b6e...` |
| #35 | Safe Item Instance State inventory transaction | merged; `424d1774...` |
| #36 | Документация и подтверждение проверки #35 | merged; `b68282dc...` |
| #37 | Player inventory и drop/pickup GameTests, ручной dedicated restart smoke | merged; `d3ebe070c9b1e2294337ed839b237b072feb7a12` |

PR #37: https://github.com/JokerDima/ModuleRPG/pull/37  
PR #37 head `c999ec9bc477a2171d32d55592a8a1389bf52c7c`; merge commit `d3ebe070c9b1e2294337ed839b237b072feb7a12`. PR содержал 7 файлов (1 новый GameTest и 6 документационных), 264 additions / 11 deletions. Runtime/schema/dependency/platform behavior не менялся.

Полный аудит PR #34 закрыл интервал #25–#34. Следующий плановый полный аудит — после PR #44 включительно (#35–#44); этот аудит после #37 выполнен досрочно по прямому запросу разработчика.

## 3. Целевая техническая платформа

| Компонент | Значение |
|---|---|
| Minecraft | 26.4.1 |
| NeoForge | 26.4.1.5-beta |
| Java toolchain | 25 |
| Gradle Wrapper | 9.2.1 |
| ModDevGradle | 2.0.151 |
| Mod ID | `modulerpg` |
| Java package | `dev.modulerpg` |

В PR #34–#37 версии платформы, Gradle и зависимости не менялись. Изменения платформы требуют отдельного обоснования и согласования.

## 4. Реализованные технические срезы

### 4.1 Item Profile / Data Map lifecycle

- `ItemRpgProfile` имеет production Codec: `base_damage` finite и неотрицательный; `attack_speed` finite и строго положительный.
- Item Data Map собирается в per-server immutable revisioned snapshot.
- Поддержаны initial publication и публикация после datapack/resource reload.
- Успешный пустой effective catalog публикуется как новая revision.
- При ошибке сбора/создания нового snapshot сохраняется last-known-good snapshot.
- GameTests проверяют override/removal entries, удаление всех записей, empty snapshot и controlled failure injection на publication boundary.

**Граница:** controlled failure injection не эквивалентен полному отказу Minecraft resource reload; fresh boot с реально пустым effective Data Map отдельно не подтверждён.

### 4.2 Typed Definition и diagnostics

- `RpgDefinitionId` и `RegistryObjectId` — разные типы.
- `ItemRpgDefinition` имеет явный Codec.
- Validation принимает внешний registry predicate, не зависит от глобального Minecraft registry.
- Диагностики имеют стабильные code/severity/field context; результат immutable.
- Проверяются duplicate Definition IDs и unresolved item references.

**Граница:** полноценного datapack loader/registry для этих definitions, multi-source merge и production content pipeline пока нет.

### 4.3 Persistent Item Instance State

- `ItemRpgInstanceState(schemaVersion, itemLevel)`, schema v1.
- Persistent Data Component: `modulerpg:item_instance_state`.
- Codec требует schema version 1 и item level >= 1; дробные значения и 32-bit overflow отвергаются, целые numeric значения допускаются и кодируются как integer.
- Нет обязательного UUID для каждого ItemStack.
- Copy/split/component-aware stack compatibility покрыты GameTests.
- Chest BlockEntity serialization/recreation и восстановление в активном GameTest world покрыты отдельным тестом.
- Контейнерные данные и player inventory дополнительно проверены после disk-backed dedicated-server restart (ручной smoke, PR #37).

**Граница:** schema v2 не существует; migration framework не реализован. Item level — provisional test field без gameplay effect.

### 4.4 Controlled mutation и inventory transaction

- `ItemRpgInstanceStateMutationService.adjustItemLevel` валидирует операцию до изменения.
- Multi-stack разделяется на count=1 изменяемый предмет и остаток со старым state; single-stack изменяется без лишнего слота.
- Typed rejection причины включают empty source, missing state, zero delta, below minimum и overflow.
- Transaction service планирует операцию на копиях, проверяет destination capacity и совместимость item + components.
- Count-one source заменяется на месте; multi-stack remainder остаётся в source slot, изменённый предмет направляется в совместимый stack или empty slot.
- Commit failure запускает попытку rollback затронутых слотов; результат различает успешный rollback и rollback failure.

**Критическое ограничение:** низкоуровневые mutation/transaction services сами по себе не обеспечивают logical-server guard. Вызывающая сторона обязана вызывать их в authoritative server context. Это следующий runtime контракт, который ещё предстоит реализовать и проверить.

## 5. Подтверждённые проверки

### 5.1 Автоматические локальные проверки

Разработчик подтвердил на Windows / PowerShell, Minecraft 26.4.1, NeoForge 26.4.1.5-beta, Java 25:

```powershell
.\\gradlew.bat clean test
.\\gradlew.bat runGameTestServer
```

Для PR #37 обе команды завершились `BUILD SUCCESSFUL`. Обнаружены и успешно прошли все 10 ModuleRPG GameTests; Test Framework сообщил `All 11 required tests passed` (10 ModuleRPG tests + один Minecraft default test).

Набор ModuleRPG GameTests на проверенной ветке:

1. `m0_item_instance_state_container_save_load`
2. `m0_item_instance_state_stack_lifecycle`
3. `m0_item_instance_state_inventory_transaction_rollback`
4. `m0_item_instance_state_inventory_transaction_capacity`
5. `m0_item_instance_state_inventory_transaction_placement`
6. `m0_item_instance_state_mutation_lifecycle`
7. `m0_item_instance_state_drop_pickup`
8. `m0_item_instance_state_player_inventory_transaction`
9. `m0_item_profile_datapack_reload_lifecycle`
10. `m0_item_profile_initial_empty_catalog_publication`

PR #37 добавил два сценария:
- production inventory transaction на ticking survival GameTestPlayer: из count 4 / level 7 получены remainder count 3 / level 7 и destination count 1 / level 9;
- реальный `Player.drop(toDrop, true, Prediction.SERVER_ONLY)`, сохранение компонента в ItemEntity и последующий vanilla pickup обратно в player inventory.

В логе `Expected GameTest collection failure` — намеренная failure injection для проверки LKG, а не провал соответствующего GameTest: родительский тест завершился PASSED. Deprecated API note в `ProfileSnapshotLifecycle` не блокировал сборку.

### 5.2 Ручная disk-backed persistence проверка

На одном и том же `run/world` выполнены два штатных stop/restart цикла dedicated server:

- После первого `save-all` / `stop` и повторного запуска сундук в координатах `(0, 100, 0) сохранил 5 алмазов с schema v1 / level 37.
- Во втором цикле игрок получил 2 алмаза с schema v1 / level 23; после сохранения, остановки процесса, нового `runServer` и повторного подключения в player inventory сохранились count 2 / level 23.

**Граница доказательства:** это ручной локальный smoke test для конкретного сундука и инвентаря игрока. Он не является автоматизированным disk test и не доказывает crash recovery, backup restore, migration, произвольные сторонние контейнеры или production multiplayer deployment.

Во время одного запуска были предупреждения удаления файлов `run/logs`, поскольку клиент и сервер одновременно держали общие файлы. Сервер запустился, оба persistence наблюдения после перезапуска успешны; затем пользователь остановил и клиент, и сервер. Это предупреждение о file locking/log rotation, а не установленная потеря данных. Для следующих запусков сначала закрывать предыдущие процессы.

### 5.3 Что не запускалось в рамках этого аудита

- В рамках данного документационного аудита Gradle-команды повторно не запускались.
- Новая проверка CI не проводилась; успешный CI статус не заявляется.
- Нет подтверждённого multiplayer test с несколькими реальными клиентами.
- Нет подтверждённого network synchronization/client projection.
- Нет проверки, что клиентский запрос не может изменить persistent state напрямую.

## 6. Серверная авторитетность: архитектурное направление

Игровая логика должна иметь один серверный путь исполнения.

- В одиночной игре Minecraft использует Integrated Server.
- В мультиплеере используется Dedicated Server.
- Правила изменения предметов, проверки, транзакции, сохранение и расчёты выполняются на серверной стороне в обоих режимах.
- Клиент отвечает за ввод, интерфейс и отображение синхронизированного состояния; клиентский запрос не является готовым авторитетным результатом.
- Сервер проверяет запрос и самостоятельно выполняет mutation/transaction.

Это направление согласуется с D-005 и уточняется в текущем обсуждении. Важно: архитектурный принцип ещё не означает, что соответствующие runtime guards и network codecs уже реализованы.

## 7. Что остаётся открытым

| Область | Текущее состояние / риск |
|---|---|
| Network codec и client projection | Не реализованы и не проверены |
| Logical-server enforcement | Требование зафиксировано; low-level services полагаются на caller |
| Client request validation | Нет игрового сетевого action path |
| Schema migration | Нет schema v2 и migration framework |
| Unknown/future schema recovery | Требует политики; нельзя молча переписывать неизвестные данные старой версией |
| Data Pipeline | Нет полного loader, scanner/classifier, generated/overrides/review merge |
| Formula Engine | Не реализован |
| Combat / stats / loot / progression | Не реализованы |
| Item identity / UUID | Не реализована и не требуется для текущего обычного ItemStack state |
| UI / tooltip / upgrade interaction | Не реализованы |
| Automated disk persistence | Есть ручной smoke, но нет автоматизированного restart test |
| CI | Не подтверждён |
| Multiplayer deployment | Не подтверждён |

## 8. Риски и инженерные выводы

1. **Не расширять Item Instance State преждевременно.** Текущая schema v1 содержит тестовое поле уровня. До появления реальных полей и schema v2 достаточно определить политику неизвестных версий; не строить абстрактный migration framework без реальной миграции.
2. **Сначала закрыть server authority и synchronization.** Иначе последующие механики улучшения предмета рискуют вызывать низкоуровневые сервисы из неправильного контекста.
3. **Сетевой контракт должен передавать намерение, а не новое состояние.** Клиент просит выполнить действие; сервер проверяет игрока, слот/предмет, условия и ресурсы, затем меняет state.
4. **Integrated Server — не отдельная реализация.** Тестировать тот же server-side путь в integrated и dedicated окружениях.
5. **Сохранение проверено, но ограниченно.** Ручной restart smoke ценен, но автоматический test/reproducible fixture был бы сильнее для регрессии.
6. **Не переходить к Formula Engine M1 до стабилизации M0 data contracts и pipeline.** Иначе формулы будут потреблять ещё неустойчивые определения и derived values.

## 9. Следующие этапы

### Следующий runtime PR после этого документационного аудита

**Server-authoritative Item Instance State mutation + client synchronization.**

Обязательные подготовительные действия:
- сверить Data Component Builder и StreamCodec API по исходникам именно NeoForge 26.4.1.5-beta;
- выбрать точный механизм network synchronization для persistent component;
- определить серверную точку входа, которая принимает действие и вызывает mutation + inventory transaction только в authoritative server context;
- проверить, что client не может прислать готовый ItemRpgInstanceState и навязать его серверу;
- не смешивать network transport с доменной математикой mutation.

Минимальная проверочная матрица:
- StreamCodec encode/decode roundtrip;
- server entrypoint применяет валидный запрос и отклоняет некорректный;
- отказ не меняет ни исходный, ни destination stack;
- клиент получает актуальный component после серверного изменения;
- одинаковая server-side логика работает через Integrated Server и Dedicated Server;
- dedicated smoke с клиентским подключением подтверждает видимое обновление состояния.

Планировать как один связанный PR с кодом, unit/GameTests и точным ручным smoke; не считать PR готовым только после компиляции.

### После синхронизации

1. Уточнить unknown/future schema policy; migration реализовывать вместе с первой реальной schema v2.
2. Довести M0 Definition/Profile loader, validation, provenance, generated/overrides/review и source priority/merge.
3. Закрепить Entity Model: Definition/Profile, Instance State, Derived Snapshot.
4. После стабилизации M0 перейти к Formula Engine и explainable derived stats.
5. Затем строить комплексный балансировочный стенд и только потом подключать характеристики, combat, loot, progression и UI.

## 10. Вывод

M0 больше не ограничивается простым хранением ItemStack component: уже проверены controlled mutation, безопасная inventory transaction, player inventory lifecycle, drop/pickup и два ручных dedicated-server restart наблюдения. Это хороший фундамент для дальнейшей работы.

Но проект ещё не имеет server-authoritative gameplay entrypoint и network projection. Следующая задача должна закрыть именно этот архитектурный слой и доказать одинаковое поведение на Integrated Server и Dedicated Server. После этого можно безопаснее переходить к завершению Data Pipeline.