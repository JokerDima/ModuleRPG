# Source-aware live loot pipeline / Проверка генерации через реальные loot-источники

**Status / Статус:** implementation and automated coverage added; CI and disposable-world client smoke are pending.  
**Platform / Платформа:** Minecraft 26.4.1 · NeoForge 26.4.1.5-beta · Java 25.

## Purpose / Назначение

This test slice verifies the registered ModuleRPG Global Loot Modifier through the normal `LootTable.getRandomItems(LootParams, seed)` entry point, with the exact source IDs used by the source-aware generator. It uses the actual vanilla zombie and simple-dungeon loot tables, a live Zombie/Skeleton entity in GameTest, and the chest/entity loot context parameter sets. It does not call `getRandomItemsRaw`.

Этот этап проверяет зарегистрированный Global Loot Modifier ModuleRPG через штатный метод `LootTable.getRandomItems(LootParams, seed)` и точные ID источников. Используются настоящие ванильные таблицы зомби и простого подземелья, живые существа в GameTest и соответствующие наборы параметров лута. Вызов `getRandomItemsRaw` не используется.

## Automated GameTest / Автоматический тест

The GameTest temporarily swaps the per-server source-rule snapshot on the server thread and restores the original snapshot in a `finally` block. No rules are added to production resources and no default drop probabilities are enabled.

GameTest временно подменяет snapshot правил для конкретного поколения серверных ресурсов и обязательно восстанавливает исходное значение в блоке `finally`. В production data resources правила не добавляются, стандартные вероятности выпадения не включаются.

Deterministic test rules:

| Exact source | Candidate | Item Level | Rarity |
|---|---|---:|---|
| `minecraft:zombie` entity type | Iron Sword | 43 | Mythic |
| `minecraft:chests/simple_dungeon` loot table | Diamond Helmet | 27 | Rare |

The test:
- rolls each vanilla table once with an empty source-rule catalog and selects a seed that produces vanilla loot;
- rolls the same table with the same seed while the matching test rule is active;
- checks that all vanilla item counts are retained and exactly one configured RPG item is added;
- checks the explicit RPG Definition, fresh Instance ID, Item Level, rarity, count=1 and max-stack=1;
- confirms that a Skeleton and an unrelated chest loot table do not match either rule;
- restores the original server rule snapshot even when an assertion fails.

Тест:
- сначала генерирует ванильный лут с пустым каталогом правил и выбирает seed, при котором исходная таблица выдаёт предметы;
- повторяет генерацию с тем же seed при активном тестовом правиле;
- проверяет сохранность количества всех исходных предметов и добавление ровно одного RPG-предмета;
- проверяет явный RPG Definition, новую Instance ID, уровень, редкость, count=1 и max-stack=1;
- проверяет, что скелет и другая таблица сундука не подходят под правила;
- восстанавливает исходный серверный snapshot правил даже при ошибке проверки.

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
