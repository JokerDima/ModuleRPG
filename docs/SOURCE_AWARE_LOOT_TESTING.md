# Source-aware live loot pipeline / Проверка генерации через реальные loot-источники

**Status / Статус:** automated GameTest and GitHub Actions CI passed; integrated singleplayer live-source smoke was manually confirmed on 2027-01-02. Physical chest BlockEntity population remains outside this test slice.  
**Platform / Платформа:** Minecraft 26.4.1 · NeoForge 26.4.1.5-beta · Java 25.

## Purpose / Назначение

This test slice verifies the registered ModuleRPG Global Loot Modifier through the normal `LootTable.getRandomItems(LootParams, seed)` entry point, with the exact source IDs used by the source-aware generator. It uses the actual vanilla zombie and simple-dungeon loot tables, a live Zombie/Skeleton entity in GameTest, and the chest/entity loot context parameter sets. It does not call `getRandomItemsRaw`.

Этот этап проверяет зарегистрированный Global Loot Modifier ModuleRPG через штатный метод `LootTable.getRandomItems(LootParams, seed)` и точные ID источников. Используются настоящие ванильные таблицы зомби и простого подземелья, живые существа в GameTest и соответствующие наборы параметров лута. Вызов `getRandomItemsRaw` не используется.

## Automated GameTest / Автоматический тест

**Автоматическая проверка пройдена: 26/26 обязательных GameTests.** Workflow также успешно выполнил `clean test runGameTestServer build`, `runSingleplayer --dry-run` и загрузил mod JAR как artifact. Это подтверждает путь зарегистрированного Global Loot Modifier в GameTest, но не заменяет ручную проверку убийства моба в мире.

The GameTest temporarily swaps the per-server source-rule snapshot on the server thread and restores the original snapshot in a `finally` block. No rules are added to production resources and no default drop probabilities are enabled.

GameTest временно подменяет snapshot правил для конкретного поколения серверных ресурсов и обязательно восстанавливает исходное значение в блоке `finally`. В production data resources правила не добавляются, стандартные вероятности выпадения не включаются.

Deterministic test rules:

| Exact source | Candidate | Item Level | Rarity |
|---|---|---:|---|
| `minecraft:zombie` entity type | Iron Sword | 43 | Mythic |
| `minecraft:chests/simple_dungeon` loot table | Diamond Helmet | 27 | Rare |

The test (CI passed on 2026-12-31, workflow run [#238](https://github.com/JokerDima/ModuleRPG/actions/runs/52990572088)):
- enables two temporary exact-source rules for a real zombie entity context and the real simple-dungeon chest loot table;
- calls each actual vanilla table once through `LootTable.getRandomItems(LootParams, seed)`, which invokes the registered Global Loot Modifier;
- uses a package-private GameTest observer inside that same `doApply` invocation to capture the vanilla list immediately before the ModuleRPG rule and the resulting list immediately after it;
- verifies that every original vanilla item count is still present and exactly one configured RPG stack was appended;
- checks the explicit RPG Definition, fresh Instance ID, Item Level, rarity, count=1 and max-stack=1;
- confirms that a Skeleton and an unrelated chest loot table do not match either rule;
- restores both the previous rule snapshot and observer even when an assertion fails.

The chest table `minecraft:chests/simple_dungeon` defines its own `random_sequence`. Consequently, making two independent calls with the same numeric seed is not a valid equality baseline for this table. The test deliberately compares the input and output of the *same modifier invocation* instead of rerolling the chest table.

Тест:
- включает два временных правила с точным совпадением: для реального контекста зомби и для настоящей таблицы сундука simple-dungeon;
- один раз вызывает каждую ванильную таблицу через `LootTable.getRandomItems(LootParams, seed)`, который запускает зарегистрированный Global Loot Modifier;
- использует package-private observer в рамках того же вызова `doApply`: фиксирует ванильный список непосредственно до применения правила ModuleRPG и итоговый список сразу после него;
- проверяет, что количество каждого исходного ванильного предмета сохранилось и добавлен ровно один RPG-стак;
- проверяет явный RPG Definition, новую Instance ID, уровень, редкость, count=1 и max-stack=1;
- проверяет, что скелет и другая таблица сундука не подходят под правила;
- восстанавливает исходный snapshot правил и observer даже при ошибке проверки.

Таблица `minecraft:chests/simple_dungeon` объявляет собственную `random_sequence`. Поэтому два независимых вызова с одинаковым числовым seed не являются корректной базой для сравнения этой таблицы. Тест сравнивает входной и выходной списки *в рамках одного вызова модификатора*, не выполняя повторный бросок таблицы.

This GameTest exercises the real registered modifier and loot-table invocation, but it does not simulate the complete vanilla entity-death event or the physical chest block-entity population lifecycle. The disposable-world steps below cover an actual mob kill and the command-driven exact chest-table path. Container population outside loot-table output remains a separate integration.

Этот GameTest запускает настоящий зарегистрированный модификатор при вызове таблицы лута, но не имитирует целиком событие смерти существа и заполнение физического сундука через BlockEntity. Шаги ниже отдельно проверяют реальное убийство моба и вызов точной таблицы сундука командой. Заполнение контейнеров вне выхода loot table остаётся отдельной интеграцией.

## Disposable singleplayer world smoke / Ручная проверка в отдельном мире

**Use a disposable test world only.** The fixture intentionally guarantees a test RPG item for the two configured sources.

**Используйте только временный тестовый мир.** Тестовые правила намеренно гарантируют выдачу RPG-предмета из двух настроенных источников.

1. Copy the folder `test-fixtures/live-source-loot-pack` from the repository into:
   `run/singleplayer/saves/<WorldName>/datapacks/ModuleRPG-LiveLootTest/`.
2. In that world, run `/datapack enable "file/ModuleRPG-LiveLootTest"`, then `/reload`.
3. Check the server log for `Published 2 source-specific item generation rules with 0 diagnostics`.
4. Summon a zombie with `/summon minecraft:zombie ~ ~ ~` and kill it normally. Its original vanilla drops must remain, and the configured extra Iron Sword must show Item Level 43 and Mythic rarity.
5. Run `/loot give @s loot minecraft:chests/simple_dungeon`. Vanilla chest loot must remain, and the configured Diamond Helmet must show Item Level 27 and Rare rarity.
6. As a negative control, run `/loot give @s loot minecraft:chests/abandoned_mineshaft`. It must not create an RPG test item.
7. Disable the pack with `/datapack disable "file/ModuleRPG-LiveLootTest"`, run `/reload`, and confirm the source-rule count returns to zero. Remove the test pack folder from the world.

1. Скопируйте папку `test-fixtures/live-source-loot-pack` из репозитория в:
   `run/singleplayer/saves/<WorldName>/datapacks/ModuleRPG-LiveLootTest/`.
2. В этом мире выполните `/datapack enable "file/ModuleRPG-LiveLootTest"`, затем `/reload`.
3. В серверном логе проверьте сообщение `Published 2 source-specific item generation rules with 0 diagnostics`.
4. Создайте зомби командой `/summon minecraft:zombie ~ ~ ~` и убейте обычным способом. Его ванильный дроп должен сохраниться; дополнительный железный меч должен иметь Item Level 43 и редкость Mythic.
5. Выполните `/loot give @s loot minecraft:chests/simple_dungeon`. Ванильный лут таблицы должен сохраниться; дополнительный алмазный шлем должен иметь Item Level 27 и редкость Rare.
6. Для отрицательного контроля выполните `/loot give @s loot minecraft:chests/abandoned_mineshaft`. RPG-предмет из тестового правила появляться не должен.
7. Отключите пакет командой `/datapack disable "file/ModuleRPG-LiveLootTest"`, выполните `/reload` и убедитесь, что число активных source rules вернулось к нулю. Удалите папку тестового пакета из мира.

The chest check invokes the exact vanilla chest loot table. It is not a test of opening a physical chest inventory; the separate container adapter is not implemented yet.

Проверка сундука вызывает точную ванильную loot table. Она не является проверкой открытия физического сундука и заполнения его инвентаря: отдельный container adapter пока не реализован.


## Manual integrated-singleplayer result — 2027-01-02

The user installed the isolated fixture in a disposable world. After /reload, ModuleRPG published two source-specific rules with zero diagnostics. Observations:

| Scenario | Result |
|---|---|
| Actual zombie kill | Additional Iron Sword, Item Level 43, Mythic; vanilla rotten flesh remained. |
| /loot give @s loot minecraft:chests/simple_dungeon | Additional Diamond Helmet, Item Level 27, Rare; reported vanilla bones, gold ingots, name tags, bread, pumpkin seeds and iron ingots remained. |
| /loot give @s loot minecraft:chests/abandoned_mineshaft | Vanilla beetroot seeds, melon seeds, torches and rails only; no RPG gear was added. |
| Disable fixture datapack and /reload | ModuleRPG reported zero source-specific rules and zero diagnostics. |

The client visibly rendered Mythic purple and Rare blue. These are user observations, not automated color assertions. The test world remained open during the later tooltip probe; the datapack itself had already been disabled and reloaded. The fixture is not production resource data; no production drop chance was enabled.

**Boundary:** zombie path was tested by killing a real in-world zombie. The chest path used the real loot table through /loot give; filling an already-placed physical chest BlockEntity was not tested and is not implemented by this adapter.
