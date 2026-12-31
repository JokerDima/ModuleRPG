> **Актуальное состояние main (2026-12-29; PR #43):** `590232cdf3199f5868062d31cdd933ad78f60249`. PR #39–#42 реализовали server-authoritative player-inventory facade, native Data Component network codec и opt-in development-only server-bound action для открытого non-player container. На PR #42 head разработчик подтвердил 12 required GameTests и двухклиентский shared-chest smoke: F8 42→43, F9 stale rejection до/после, F10 invalid slot и PASSED observer второго клиента. Это не production action API и не anti-cheat гарантия. Schema v1 Codec отвергает неизвестные версии; migration/recovery отсутствуют; network StreamCodec подразумевает schema v1 и передаёт item level. Item level не влияет на gameplay/balance.

---

> **Историческая запись о PR #42 (merge commit `d464aaa1ee88ecea7c21613b7534c35bda22f250`; текущий main после PR #43 — `590232cdf3199f5868062d31cdd933ad78f60249`):** В main реализованы server-authoritative player-inventory facade, native Data Component network codec и development-only server-bound action для Item Instance State в открытом non-player container. Сервер получает отправителя из `IPayloadContext.player()`, сам разрешает текущие menu/container/slot, проверяет stale observed level и допустимость слота, затем вычисляет и применяет изменение на сервере. На проверенном PR #42 HEAD `8dea2281d163ba51c0d9238f9fe946ff5c8f957e` разработчик подтвердил `clean test` и `runGameTestServer` (12/12 required GameTests), а ручной smoke двумя клиентами подтвердил изменение общего сундука 42 → 43, два отказа `STALE_STATE`, отказ `INVALID_MENU_SLOT` и PASSED observer второго клиента. Это узкий opt-in development smoke, а не универсальный container API или anti-cheat гарантия. Malicious packet forgery и creative-mode injection не тестировались. Item level остаётся provisional и не влияет на gameplay/balance. См. [CLIENT_SYNC_SMOKE_TEST.md](CLIENT_SYNC_SMOKE_TEST.md), [VERIFICATION.md](VERIFICATION.md) и [TESTING.md](TESTING.md).

---

> **Историческая контрольная точка PR #37 (superseded PR #39–#42):** `main` = `d3ebe070c9b1e2294337ed839b237b072feb7a12`. Persistent Item Instance State schema v1, strict integer Codec, controlled single-item mutation и safe inventory transaction реализованы. Локально подтверждены `clean test` и `runGameTestServer`; все 10 ModuleRPG GameTests прошли (framework: `All 11 required tests passed`). Ручной dedicated-server stop/restart smoke подтвердил state в сундуке (count 5 / level 37) и инвентаре игрока (count 2 / level 23). На момент PR #37 network synchronization/client projection и явный runtime server-authority guard ещё не были реализованы; это состояние superseded PR #39–#42. Item level остаётся provisional и не влияет на gameplay/balance. Подробности — [AUDIT.md](AUDIT.md), [TESTING.md](TESTING.md) и [VERIFICATION.md](VERIFICATION.md).

---

> **Актуальное уточнение после PR #35 (2026-12-28):** PR #35 слит в `main` (merge commit `424d1774f5e1a7655f29f4ac0f3f37c7d7039c3e`). Разработчик подтвердил `.\\gradlew.bat clean test` и `.\\gradlew.bat runGameTestServer` — обе команды `BUILD SUCCESSFUL`; все восемь ModuleRPG GameTests прошли (framework: `All 9 required tests passed`, включая один Minecraft default test). Реализована транзакция размещения изменённого предмета и остатка с preflight, проверкой совместимости item+components, отказом без мутации при нехватке места и попыткой rollback при ошибке commit. Подробная матрица — в [TESTING.md](TESTING.md). Это не доказывает disk-backed restart persistence, dedicated-server smoke, network sync, migration или gameplay integration. Исторические записи ниже со статусом PR #35 pending superseded этим уточнением.

---

# M0 — Item Instance State: архитектурный контракт

**Статус:** рекомендуемый baseline для ревью; не является подтверждённым окончательным решением и не означает реализованный runtime.  
**Дата:** 2026-12-28  
**Целевая платформа:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.  
**Связанные документы:** [ENTITY_MODEL.md](ENTITY_MODEL.md), [M0_DATA_CONTRACT.md](M0_DATA_CONTRACT.md), [NEOFORGE_API_VERIFICATION.md](NEOFORGE_API_VERIFICATION.md), [ARCHITECTURE.md](ARCHITECTURE.md), [SPEC.md](SPEC.md), [DECISIONS.md](DECISIONS.md).

## 1. Назначение и границы

Документ определяет предварительный контракт индивидуального RPG-состояния предмета (Item Instance State) до реализации его хранения и жизненного цикла.

Цель — не описать все будущие свойства предмета, а избежать ошибок идентичности, копирования, стаков, сериализации и миграций, которые будет дорого исправлять после появления генерации, улучшений, аффиксов, рун и прогрессии.

В scope:
- различие Minecraft Item, ItemStack, RPG Definition/Profile и RPG Instance State;
- предварительная модель идентичности;
- выбор механизма хранения;
- правила copy/split/merge и серверной авторитетности;
- versioning, migration, validation и unknown data;
- lifecycle matrix и план первого вертикального прототипа.

Не входит:
- Java implementation, регистрация Data Component и production Codec;
- окончательный перечень игровых полей и числовой баланс;
- генератор лута, аффиксов, рун, мутаций или боевых эффектов;
- отдельная глобальная база уникальных предметов;
- клиентский UI и сетевой protocol;
- перенос предметов между мирами/серверами как защищённая операция.

## 2. Термины и разделение идентичности

| Термин | Значение |
|---|---|
| Minecraft Item | Зарегистрированный тип предмета, например minecraft:diamond_sword. |
| ItemStack | Стек: тип предмета, количество и набор компонентов/данных стека. Это объект инвентаря, а не гарантированно один физический предмет. |
| RPG Definition/Profile | Общие правила и базовые данные типа предмета. Не содержит изменяемую историю экземпляра. |
| Item Instance State | Типизированное состояние RPG-данных, прикреплённое к ItemStack. |
| Unique Item Identity | Отдельная идентичность конкретного уникального экземпляра, если будущая механика действительно требует различать копии. |

Ключевой вывод: **ItemStack и уникальный физический экземпляр не являются синонимами**. Количество стека может быть больше единицы; операции копирования, разделения и объединения имеют значение для любой модели индивидуального состояния.

Registry ID Minecraft и RPG Definition ID остаются разными смысловыми типами согласно существующему M0 data contract. Instance State не должен выводить один ID из другого.

## 3. Идентичность: рекомендуемый baseline

### 3.1 Не назначать UUID каждому ItemStack по умолчанию

Для первого среза рекомендуется **не вводить обязательный UUID** в каждое RPG-состояние предмета.

Причины:
- обычный Minecraft ItemStack может представлять несколько одинаковых предметов;
- копирование ItemStack копирует данные стека и потенциально создаёт одинаковые идентификаторы;
- разделение стака требует определить, какой из новых стеков сохраняет исходную идентичность;
- объединение двух стеков с разными UUID не имеет очевидного корректного результата;
- UUID сам по себе не предотвращает дублирование через creative, команды, контейнеры, моды или копирование сохранений.

UUID не является защитой от дублирования без серверного реестра владения/уникальности и политики конфликтов.

### 3.2 State identity первого этапа

На первом этапе идентичность RPG-состояния определяется его положением на конкретном ItemStack, а не отдельным глобальным UUID.

- Одинаковые ItemStack с одинаковым типом и равным набором компонентов могут объединяться по штатным правилам Minecraft.
- Различающиеся RPG state должны считаться различающимися данными стека; фактическое поведение vanilla stack compatibility необходимо подтвердить GameTest на целевой версии.
- Если операция меняет состояние только одного предмета внутри стека, стек сначала должен быть разделён до единицы, затем изменён именно этот ItemStack.
- Если предмет должен иметь уникальную историю, имя, владельца, антидублирование или независимое перемещение, он должен стать явно non-stackable либо использовать отдельную проверенную модель уникальной идентичности.

### 3.3 Условия введения Unique Item Identity

Отдельный ID вводится только вместе с конкретной функцией, которая в нём нуждается, и с полным контрактом:
- кто создаёт ID и на какой авторитетной стороне;
- как ID переживает сохранение/загрузку;
- что происходит при copy, split, merge, crafting, loot и import;
- как обнаруживаются дубликаты;
- кто является источником истины при конфликте;
- как обрабатываются переносы между мирами и восстановление backup.

До решения этих вопросов UUID не должен появляться как декоративное поле «на будущее».

## 4. Состав состояния и вычисляемые значения

State хранит только данные, которые являются фактами конкретного экземпляра и должны переживать сохранение.

Кандидаты на будущие persistent facts:
- исходный уровень предмета и его разрешённое развитие;
- накопленное мастерство/история;
- редкость и результат генерации;
- качество и потенциал;
- установленные аффиксы, суффиксы, руны и сокеты;
- состояния: неопознанный, запечатанный, проклятый, пробуждённый и другие;
- индивидуальные roll values / seed, если воспроизводимость требует их сохранения;
- namespaced extension payloads модулей.

Этот перечень **не является финальной схемой**. Каждое поле до добавления обязано определить стабильный ID, тип, единицы, обязательность, диапазон, отсутствие/null semantics, владельца записи и migration policy.

Не дублировать без необходимости:
- vanilla durability/damage и другие уже существующие vanilla components;
- базовые значения Definition/Profile;
- производные характеристики, которые можно детерминированно пересчитать;
- временные вычислительные кэши и UI presentation state.

Derived values рассчитываются из Definition/Profile + Instance State + экипировки/эффектов/правил. Если кэш когда-либо сохраняется ради производительности, он должен иметь явную версию/инвалидацию и не становиться самостоятельной истиной.

## 5. Хранение: рекомендуемый механизм

### 5.1 Vanilla Data Components

Для RPG state конкретного ItemStack основной кандидат — **vanilla Data Components**.

Обоснование:
- данные естественно принадлежат ItemStack;
- сериализация и копирование стека входят в штатную модель предмета;
- данные могут участвовать в совместимости стаков;
- не требуется отдельная глобальная таблица для обычного состояния предмета.

Точный API регистрации компонента, persistent Codec, optional network Codec и поведение в целевой NeoForge версии должны быть подтверждены компилируемым прототипом. Наличие рекомендации в NEOFORGE_API_VERIFICATION.md не является доказательством реализации ModuleRPG.

### 5.2 Не использовать для ItemStack state

- SavedData — не основное хранилище каждого предмета: это создаёт внешний индекс/реестр и проблемы жизненного цикла.
- Entity/Player attachments — не подходят как источник истины для состояния переносимого ItemStack.
- Отдельный файл на каждый предмет — избыточен и усложняет атомарность, резервное копирование и перенос.
- Lore/display name/NBT-произвольные строки — не являются типизированным контрактом состояния.

SavedData или отдельное серверное хранилище могут понадобиться позднее для реестра уникальных ID, антидублирования или глобальных ограничений. Это отдельная функция, не часть базового Item Instance State.

## 6. Codec, schema version и миграции

ModuleRPG-owned persistent state должен быть типизированным и иметь явную версию схемы.

Рекомендуемая форма контракта (не готовый JSON/API):
- стабильный schema_version;
- типизированные поля состояния;
- namespaced module extension data с отдельной версией владельца, если такие расширения будут разрешены;
- отсутствие произвольного Map<String, Object> в runtime-модели.

Правила:
1. Отсутствие компонента означает отсутствие RPG Instance State; vanilla предмет остаётся vanilla.
2. Отсутствующее обязательное поле в поддерживаемой версии — ошибка валидации/декодирования, а не молчаливый default.
3. Default разрешён только для явно optional поля и документируется.
4. Неизвестная более новая schema version не должна автоматически переписываться старой версией ModuleRPG.
5. Миграция выполняется как преобразование старой версии в новую с валидацией результата.
6. Исходные данные не должны перезаписываться до успешного завершения миграции.
7. Неизвестные namespaced extension payloads следует сохранять opaque, если контейнер и механизм миграции позволяют это сделать.
8. Повреждённые или неподдерживаемые данные требуют диагностики и безопасного поведения; нельзя обещать сохранение raw payload до проверки реального пути Minecraft Codec/ItemStack deserialization.

Особенно важно: ошибка Codec при загрузке ItemStack может иметь последствия для самого чтения стека. Поэтому политика quarantine/raw preservation остаётся обязательным предметом прототипа, а не считается автоматически решённой общим принципом.

## 7. Авторитетность и изменение состояния

- Сервер — единственный авторитетный источник изменения persistent RPG state в multiplayer.
- Клиент может отображать синхронизированную projection, но не может самостоятельно подтверждать игровые изменения.
- Все операции изменения проходят через контролируемый доменный API/сервис, а не через произвольную запись отдельных полей из UI.
- Операция должна валидировать исходное состояние, Definition reference, ограничения и результат.
- Изменение одного предмета в стеке сначала изолирует единицу предмета.
- Ошибка операции не должна оставлять частично обновлённый state.
- Случайные результаты генерации создаются на сервере и сохраняются как результат/роллы; повторная загрузка не должна генерировать предмет заново.

## 8. Жизненный цикл ItemStack

Предварительная политика для первого контракта:

| Операция | Baseline поведения |
|---|---|
| Save/load мира | State сохраняется в компоненте ItemStack штатным механизмом; требуется GameTest/restart smoke. |
| Copy/clone | Копируется значение компонента. Это копия состояния, не новая уникальная личность. |
| Split stack | Разделённые стеки получают корректное значение компонента; точная семантика подтверждается GameTest. |
| Merge | Стеки с разным RPG state не должны терять данные или сливаться некорректно; совместимость проверяется на целевой версии. Равные состояния могут объединяться, если vanilla stack rules допускают. |
| Mutation одного предмета | Сначала выделить ItemStack count=1, затем изменить state. |
| Container/inventory transfer | State остаётся с ItemStack; проверить обычные перемещения и нестандартные пути. |
| Drop/pickup | State сохраняется при превращении в item entity и подборе; подтвердить GameTest. |
| Crafting | Выход получает state только по явной recipe/creation policy. Автоматически наследовать state ингредиента нельзя. |
| Loot/generation | Состояние назначается серверной фабрикой после определения итогового предмета и контекста. |
| Repair/durability | Не дублировать vanilla durability. RPG damage/last-stand — отдельные поля только после определения их семантики. |
| Creative/commands/mod integrations | Не считать копирование/выдачу уникальной идентичности безопасным по умолчанию; правила задаются отдельно. |
| World/server transfer | Переносимый state может следовать с ItemStack; глобальная уникальность и anti-duplication между независимыми мирами не гарантируются. |

Таблица — рекомендуемый baseline и план тестов, а не подтверждённое поведение текущего runtime.

## 9. Валидация и диагностика

Проверки разделяются:
- Decode/type: версия, типы, обязательные поля, Codec.
- Structural: диапазоны, количество элементов, длины строк, вложенность и лимиты.
- Semantic: допустимость аффиксов/рун/сокетов для Definition, корректность ссылок и совместимость состояний.
- Advisory: рекомендации баланса и подозрительные, но технически допустимые комбинации.

Diagnostic record использует стабильные code, severity, field path и контекст идентификации доступный в момент ошибки. Локализованный текст отделён от машинного кода. Нельзя придумывать provenance или источник данных, если он недоступен.

Некорректный state не должен применяться к игровому расчёту. Точная стратегия восстановления (fallback, quarantine, сохранение исходного payload или блокировка конкретного предмета) зависит от того, что позволяет безопасно сделать реальный ItemStack load path.

## 10. Первый вертикальный прототип

После ревью этого контракта первый runtime PR должен быть узким и доказательным:

1. Проверить exact NeoForge/Minecraft API для регистрации persistent Data Component и Codec.
2. Добавить минимальную типизированную модель Instance State с версией схемы и одним нейтральным тестовым persistent field; не утверждать окончательную игровую схему по одному полю.
3. Подтвердить absent component и vanilla fallback.
4. Проверить encode/decode round-trip и malformed/unsupported version behavior.
5. Проверить ItemStack copy, split, merge compatibility и mutation после выделения count=1.
6. Проверить сохранение/загрузку в GameTest либо отдельном server restart smoke, если GameTest не покрывает реальный диск.
7. Проверить drop/pickup и container transfer, если они не покрываются штатным ItemStack serialization test.
8. Зафиксировать точные результаты и ограничения в TESTING/VERIFICATION.

Не включать в этот первый срез UUID, генерацию, аффиксы, руны, прочность, боевые эффекты, UI, network protocol или перенос уникальности между мирами.

## 11. Открытые вопросы перед расширением схемы

- Нужна ли конкретной функции Unique Item Identity, и какие правила copy/creative/command/import она требует?
- Какие поля входят в минимальную production schema, а какие принадлежат отдельным модулям?
- Должны ли некоторые типы RPG-предметов принудительно быть non-stackable?
- Какая политика нужна для unknown future schema и raw payload при Codec failure?
- Как обрабатывать предметы, ссылающиеся на удалённый RPG Definition?
- Какой формат module extension payloads и как избежать конфликтов владельцев?
- Нужен ли серверный unique-item registry для отдельных уникальных предметов и anti-duplication?
- Какие операции crafting/repair/upgrade должны наследовать или сбрасывать отдельные поля?

## 12. Статус

**Baseline:** Data Components как основное хранилище; state прикреплён к ItemStack; обязательный UUID не вводится до появления доказанной потребности; изменение одного элемента стака требует предварительного split/isolation; persistent facts отделены от derived values; сервер авторитетен.

**Прототип в PR #30:** добавлены persistent Data Component `modulerpg:item_instance_state`, типизированная схема v1 с provisional `item_level`, Codec и тесты round-trip, ItemStack serialization, copy/split и component compatibility. Это ещё не означает, что ветка скомпилирована или GameTests прошли: локальная проверка владельцем ожидается.

**Открыто:** финальная production schema и semantics item_level, unique identity, stack-size policy для уникальных предметов, migration implementation, unknown/raw payload recovery, network synchronization и фактическое поведение на целевой версии после локального прогона.

**Не реализовано:** gameplay integration, generation, migration между версиями, unique-item registry и anti-duplication. Реализован начальный additive hover tooltip ModuleRPG; полноценные RPG-панели/детальные UI-представления ещё не входят в M0.


## 9. Runtime prototype and persistence verification boundary

PR #30 adds the schema-v1 persistent Data Component modulerpg:item_instance_state. The developer confirmed clean test and runGameTestServer on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta. The GameTest covers component attachment, copy, split, component-aware stack compatibility, registry-aware ItemStack Codec round-trip and vanilla-stack absence.

PR #31 extends the integration test through a vanilla chest BlockEntity. The test stores a state-bearing ItemStack in a chest, captures the block through NeoForge BlockSnapshot, recreates the BlockEntity from its serialized tag, restores the block into the GameTest world, then extracts/transfers part of the stack to another container and verifies both state and counts.

**Evidence boundary:** this exercises the actual BlockEntity full-metadata serialization/recreation path and the vanilla container inventory serialization path. It does **not** simulate writing a world to disk, stopping the server process, and reopening that world. Disk-backed restart persistence remains a separate required verification step. No migration, unique UUID, anti-duplication, client sync, or gameplay semantics are implied.


## 13. PR #31 — container serialization verification

PR #31 is merged to `main` (merge commit `30b86fc7561829571545fe89252dd3f5f4888d3e`). The developer confirmed `clean test` and `runGameTestServer` as `BUILD SUCCESSFUL`; all four ModuleRPG GameTests passed.

The container GameTest stores a state-bearing ItemStack in a vanilla chest, captures the chest through NeoForge BlockSnapshot, recreates the BlockEntity from serialized data, restores it into the active GameTest world, and checks component/count through partial extraction and transfer to a second chest. JVM Codec coverage verifies strict integer semantics for schema version and item level, including fractional and overflow rejection.

**Evidence boundary:** this confirms BlockEntity/container serialization and in-world restoration only. It does not confirm disk-backed chunk/world persistence across process restart. Migration, unknown-schema recovery, network sync, unique identity and gameplay mutation remain open.


## PR #33 — controlled Item Instance State mutation (merged and verified)

- Add typed mutation result with explicit rejection reasons.
- Add `adjustItemLevel`. All validation and overflow checks occur before stack mutation.
- A successful operation changes exactly one item. For a multi-item source, one item is split and receives the new state while the remainder retains its original state. For a single-item source, that stack is updated and remainder is empty.
- Rejected operations leave source count and component unchanged. Covered cases: empty source, missing state, zero delta, level below minimum and integer overflow.
- Developer confirmed `clean test` and `runGameTestServer`: both BUILD SUCCESSFUL; mutation GameTest and four existing ModuleRPG GameTests PASSED.
- PR #33 merged to `main` as `9c3e2e45f5508e5923eb740a02ffd90ca7ae3874`.

**Boundary:** this is a low-level ItemStack mutation service, not an inventory transaction. Caller must invoke it in authoritative server context and safely place both returned stacks. No inventory slot replacement, preflight, rollback, network sync, migration or gameplay effect is implemented. Item level remains provisional.

## Open lifecycle work after PR #33

1. Define and test a network Codec/client projection for the persistent Data Component, without allowing the client to become authoritative.
2. Add an explicit server-authoritative entrypoint or guard around state mutation and inventory transactions; keep the low-level service contract clear.
3. Design schema migration and unknown/future-version recovery before extending the persistent state schema. Do not invent a migration from a version that has never existed.


## Inventory transaction layer — PR #35

PR #35 adds a container-level operation above the low-level ItemStack mutation service. It plans the changed stack and destination using copies before touching live slots.

- A count-one source is replaced in its original slot and needs no spare capacity.
- A multi-item source retains the old-state remainder in its original slot. The changed one-item stack is merged into an exactly item-and-component-compatible stack when capacity exists; otherwise it is placed into an eligible empty slot.
- If no destination exists, the transaction rejects before modifying the container.
- If a slot write fails during commit, the service attempts to restore snapshots of all touched slots and reports whether restoration succeeded.
- The service does not itself enforce logical-server execution; the caller must invoke it from authoritative server-side gameplay code.

**Verification status:** PR #35 GameTests cover empty-slot placement, compatible-stack merge, count-one replacement, full-container rejection and an injected commit failure/rollback. The developer confirmed `clean test` and `runGameTestServer` as `BUILD SUCCESSFUL`; all eight ModuleRPG GameTests passed (framework: `All 9 required tests passed`).

**Limit:** generic `Container` implementations are expected to provide synchronous slot semantics. `ROLLBACK_FAILED` explicitly reports that restoration could not be confirmed; it must not be treated as an ordinary safe rejection. This layer does not implement player interaction/UI, network synchronization, migration or gameplay effects.


## PR #37 — player inventory, drop/pickup and disk-backed restart smoke (merged to main)

- The player-inventory GameTest runs the production inventory transaction service against a ticking survival `GameTestPlayer`, verifying the source remainder (count 3, level 7) and the changed single item (count 1, level 9) in the destination slot.
- The drop/pickup GameTest uses the exact NeoForge 26.4.x `Player.drop(toDrop, true, Prediction.SERVER_ONLY)` path, checks the spawned `ItemEntity` component, and waits for normal pickup into the player inventory.
- Developer confirmed `.\\gradlew.bat clean test` and `.\\gradlew.bat runGameTestServer`: both `BUILD SUCCESSFUL`; all 10 ModuleRPG GameTests passed (framework: `All 11 required tests passed`).
- Manual dedicated-server smoke used the same `run/world`: after clean `save-all` and `stop`, then a new `runServer` process, the chest at `(0, 100, 0)` retained count 5 / level 37 and the player inventory retained count 2 / level 23. The values were read with `/data get` after reconnecting to the restarted server.

**Evidence boundary:** the restart check is a manual local smoke test, not an automated assertion or a guarantee for arbitrary modded containers, crash recovery, backup restoration, schema migration or multiplayer deployment. The PR does not add network synchronization or client projection. The item level remains a provisional test field and has no gameplay/balance effect.


## PR #39 branch — server-authoritative mutation and network component codec (verification pending)

The current PR branch introduces the first public runtime boundary for player-inventory Item Instance State changes:

- `ItemRpgInstanceStateServerService.adjustPlayerInventoryItemLevel(ServerPlayer, slot, delta)` is the public entry point.
- The facade rejects a null player and verifies that execution is on the owning Minecraft server thread before accessing the inventory.
- Low-level mutation and inventory transaction services are package-private. Game code outside the package must use the facade rather than invoking those primitives directly.
- The registered Data Component now supplies a StreamCodec through NeoForge's `networkSynchronized` builder method. The current payload is the positive item level; schema version 1 is implicit in this wire format.
- Mutation preparation creates detached copies of the changed item and remainder. It no longer splits or mutates the supplied live stack before the inventory transaction commits.
- Rollback verification catches runtime exceptions from slot reads and returns the typed `ROLLBACK_FAILED` result instead of allowing the read exception to escape.

**Compatibility rule:** changing the component schema or network payload requires an explicit wire-contract update and tests. The current compact payload is valid only while schema v1 is the sole supported schema.

**Verification pending:** the branch adds a StreamCodec JVM round-trip test and GameTest coverage for the public player facade, detached mutation preparation and rollback read failure. These tests have not yet been run by the developer. A codec round trip is not proof of live server-to-client synchronization; actual client update and late-join behavior remain to be verified with a client-capable run.

**Container boundary:** transaction rollback is best-effort for synchronous slot-based containers with restorable slot contents. It is not a universal atomicity guarantee for arbitrary third-party Container implementations.


### PR #39 automated verification addendum (2026-12-29)

Developer reports `.\\gradlew.bat clean test` and `.\\gradlew.bat runGameTestServer` both `BUILD SUCCESSFUL`; all 11 ModuleRPG GameTests passed (framework: `All 12 required tests passed`). This includes StreamCodec round-trip, public player facade, detached mutation preparation and rollback read-failure coverage. Actual live server-to-client component synchronization and late-join behavior remain unverified; codec serialization coverage alone does not establish client projection.


## Implementation update — PR #39/#40 (2026-12-29)

The current implementation adds:
- `ItemRpgInstanceStateServerService` as the public server-authoritative player-inventory mutation facade;
- null player, ServerLevel and owning server-thread checks;
- package-private low-level mutation/transaction services;
- `ItemRpgInstanceState.STREAM_CODEC` registered with Data Component `networkSynchronized`;
- detached-copy preparation before live inventory writes and typed rollback failure reporting.

A development-only `/modulerpg syncprobe` plus client-only observer tests exercise the actual local client's inventory. Developer-confirmed smoke passed for server update, slot movement, same-player reconnect and full dedicated-server restart persistence.

The current public facade is player-inventory scoped. It is not yet a general client-request/action protocol, universal container mutation API, or anti-cheat boundary. The next stage must validate client intent on the server and add a two-distinct-client observation scenario.


## Architecture review addendum — per-unit identity and future schema (2026-12-30)

The current runtime schema v1 remains unchanged and contains only `schema_version` and provisional `item_level`. It has no RPG Definition ID, unique Instance ID, generated stat values, rarity, affixes or generation provenance.

The agreed future direction requires identity per individualized RPG item. A single ItemStack component cannot assign a different identity to each unit when stack count is greater than one. Before schema expansion, the project must decide whether individualized RPG equipment is non-stackable (count 1) or whether a stack can contain a per-unit state collection with explicit split/merge semantics. Move/save/load must preserve identity; intentional clone/new generation must mint a new identity; split/merge must not duplicate or lose IDs.

No schema v2 is specified here. Migration, unknown-schema recovery, invalid-state handling and network codec/client projection compatibility remain prerequisites. See [ITEM_INSTANCE_GENERATION_MODEL.md](ITEM_INSTANCE_GENERATION_MODEL.md) and [ARCHITECTURE_REVIEW_2026-12-30.md](ARCHITECTURE_REVIEW_2026-12-30.md).


## Confirmed identity invariant — D-092 (2026-12-30)

Every individualized RPG Item Instance occupies exactly one ItemStack with `count = 1`. Distinct instances must never merge into one stack, even when their Definition, generated values, rarity, affixes and effective stats are identical. A component attached to the stack therefore identifies exactly one RPG instance. Moving/transferring and save/load preserve the same Instance ID; generating a new item or an intentional clone creates a new ID. Individualized instances do not support split/merge. Ordinary stacks without individualized RPG identity remain stackable. The current runtime schema v1 is unchanged; this is a future schema/lifecycle invariant, not implemented behavior. Creative duplication, commands, loot and third-party mutation boundaries still require explicit runtime handling.


## Current-main source audit — PR #57 (2026-12-30)

Current `main`: `405e1a1fc620d32b50d82ca51eac084545a72128`. See [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md).

**Important distinction:** Item Instance State v1 is still a provisional stack component containing only schema version and item level; it does not contain Definition ID or unique Instance ID. Current source and legacy GameTests permit state-bearing stacks with count greater than one, split a single item for mutation, and allow merging when item+components match. These behaviors predate D-092 and are not the future individualized-item contract. Under D-092, an individualized RPG Item Instance must always have count=1, and different Instance IDs must never merge. Before M1, update the prototype tests and implement/test creation, clone, copy, split/merge rejection, transfer, save/load and recovery semantics. Do not claim D-092 runtime enforcement today.


## Current M0 hover tooltip slice

PR implementation adds a localized ModuleRPG section to the normal item tooltip when the item type has an RPG archetype/profile Data Map or the ItemStack carries Item Instance State. Vanilla tooltip lines remain visible. The Data Maps are optionally synchronized to supporting clients.

The section can display family, roles, capabilities, ModuleRPG profile base damage/attack speed and the current provisional item level. It is presentation only: profile values do not change combat attributes, and item level remains a test/prototype field. See [ITEM_HOVER_TOOLTIP.md](ITEM_HOVER_TOOLTIP.md).
