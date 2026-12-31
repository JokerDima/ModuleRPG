# Item Instance Identity & Generation Model

**Статус:** частичный runtime slice реализован в feature/source-aware-item-generation: явное сопоставление eligible gear → Definition ID, state schema v2 с миграцией и автоматическая индивидуализация обычного крафта. Для не-крафтовых источников реализованы конфигурируемые правила и Global Loot Modifier для точных entity-drop/loot-table источников; сейчас им нужен явный fixed_source_level, поскольку runtime RPG-уровни существа/персонажа ещё отсутствуют. Container/smithing/smelting adapters, numeric stat rolls, affix/suffix и gameplay resolution ещё не реализованы.
**Дата:** 2026-12-30
**Целевая платформа:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## 1. Цель и границы

Документ фиксирует контракт индивидуальной RPG-идентичности ItemStack и настраиваемой генерации фактов экземпляра. Первый source-aware runtime slice генерирует базовый уровень/обычную редкость; он пока не реализует числовые stat rolls, аффиксы/суффиксы, rarity modifiers, боевую систему или применение характеристик к vanilla attributes.

Основная модель: один зарегистрированный Minecraft Item (например, `minecraft:iron_sword`) может представлять множество разных RPG-предметов. Каждый конкретный RPG-экземпляр хранит собственный Definition ID и уникальный Instance ID. Поэтому 100 железных мечей могут быть 100 независимыми RPG-экземплярами, даже если их underlying Minecraft Item одинаков.

Уникальный Instance ID гарантирует идентичность, но сам по себе не гарантирует, что все числовые характеристики двух предметов будут различаться. Гарантия неповторяющихся характеристик — отдельная, пока не принятая механика.

## 2. Термины и ответственность

- **Minecraft Item** — тип зарегистрированного предмета, например `minecraft:iron_sword`.
- **Item Definition** — декларативное описание RPG-типа предмета, включая допустимые параметры и правила генерации. Существующий `ItemRpgDefinition` пока содержит встроенный `ItemRpgProfile`; это текущая реализация, не окончательная модель генерационных данных.
- **RPG Item Instance** — конкретный экземпляр на ItemStack, связанный с одним Definition ID и имеющий Instance ID.
- **Generation Model** — декларативная конфигурация стратегий, ограничений и модификаторов, по которым создаётся экземпляр.
- **Generated State** — сохранённые результаты генерации конкретного экземпляра.
- **Effective Stats** — вычисляемые значения для отображения/игрового применения. Это производные данные, а не повторная генерация.
- **Stat Definition** — типизированное описание характеристики/эффекта с устойчивым техническим ID, типом значения, единицами, ограничениями и правилами агрегации.

Definition описывает, что допустимо создать. Instance хранит, что именно было создано. Resolver вычисляет производные результаты из сохранённых фактов и применимых правил.

## 3. ItemStack identity

Каждый RPG Item Instance должен иметь:
- уникальный стабильный Instance ID;
- RPG Definition ID;
- версию формата сохранённого instance state;
- сохранённые результаты генерации, необходимые для неизменности предмета;
- при наличии конкретной диагностической необходимости — идентификатор/версия первоначальных правил генерации как метаданные только для диагностики. Эти метаданные не являются входом игровых расчётов и не гарантируют воспроизводимость результата.

Связь Definition → ItemStack является per-instance, а не глобальной привязкой к Minecraft Item ID. Несколько Definition ID могут ссылаться на один Minecraft Item ID; разные ItemStack этого типа могут иметь разные Definition ID.

Instance ID не следует выводить из Item ID, позиции в инвентаре, владельца или случайного набора характеристик. Copy/split/clone semantics должны быть явно определены: перенос того же предмета сохраняет идентичность; создание нового RPG-экземпляра получает новую идентичность; дублирование стека не должно случайно создавать два независимых предмета с одним Instance ID. Конкретные правила для creative clone, commands, crafting, stack split и third-party item operations требуют отдельного lifecycle-контракта и тестов.

## 4. Числовая генерация: единый механизм, три стратегии

Система должна иметь общий typed numeric-generation mechanism с выбираемой стратегией. Это не три несвязанных генератора: общий runtime выполняет валидацию, RNG, округление/precision policy, ограничения и запись результата; стратегия задаёт способ построения результата.

### 4.1 CENTERED_RANGE

Задаёт опорное значение, случайное смещение центра и ширину диапазона.

Концептуальные параметры:
- anchor/base value;
- допустимый диапазон смещения центра;
- минимальная и максимальная ширина итогового диапазона;
- numeric domain / step / precision;
- правила округления и границы.

Пример: anchor 7, center offset от −2 до +2, ширина 4. Если выбраны offset +1 и width 4, итоговый диапазон 6–10 вокруг центра 8. Если offset −2 и width 4, результат 3–7 вокруг центра 5.

Ширина — это разница max − min. Валидация должна гарантировать minWidth ≤ width ≤ maxWidth и корректную связь границ с центром. Для целочисленных значений и нечётной ширины нужно явно определить, допускаются ли половинные центры, асимметричное округление или только совместимые пары границ. Это не оставлять неявным.

### 4.2 FIXED_RANGE

Автор задаёт min и max непосредственно. Генератор сохраняет именно этот интервал как диапазон конкретного экземпляра. Это простой режим без дополнительного случайного смещения границ.

Важно: фиксированный интервал не означает случайный выбор одного числа из интервала. Если нужна генерация одного постоянного значения предмета из min..max, это отдельная операция/режим sample-once, а не боевой roll. Если нужно случайное боевое значение при каждом ударе, это также отдельная runtime-механика и не должно смешиваться с генерацией Item Instance.

### 4.3 RANGE_OFFSET

Автор задаёт исходный min/max и диапазон случайной корректировки. Выбранное смещение применяется к обеим границам, сохраняя ширину интервала.

Пример: базовый диапазон 3–11, offset +1 → 4–12; offset −2 → 1–9.

Если в будущем понадобится независимая корректировка min и max, это следует добавить как отдельную явно названную стратегию, а не перегружать смысл RANGE_OFFSET.

### 4.4 Общие правила стратегий

Описанные выше семантики — рекомендуемый стартовый контракт, а не уже проверенные runtime-правила. Их нужно подтвердить на design review до реализации; при необходимости параметры можно уточнить без изменения общего принципа единого механизма.

- Стратегия выбирается на уровне каждого параметра; разные характеристики одного Definition могут использовать разные стратегии.
- Стратегии не должны реализовываться отдельными дублирующими подсистемами.
- Значения, границы, precision, overflow и допустимые числовые типы валидируются до публикации конфигурации.
- Поведение для целых, дробных, процентов, коэффициентов и других доменов задаётся типом Stat Definition и числовой политикой, а не неявными преобразованиями.
- Отсутствие случайности должно поддерживаться: автор может задать детерминированные значения/нулевое смещение/фиксированный интервал.
- Экстремальные значения, например 0–100 или выше, не запрещаются универсальными игровыми предположениями. Их допустимость определяется явными техническими ограничениями и конфигурацией; безопасность от NaN, Infinity, overflow и чрезмерных значений остаётся обязательной.

## 5. Не смешивать три разных вида диапазонов

Нужно различать:
1. **Generation range** — диапазон, из которого генератор выбирает индивидуальные параметры экземпляра.
2. **Stored stat interval** — интервал, который после генерации хранится у экземпляра, например min/max урона.
3. **Combat roll range** — диапазон, из которого боевая система выбирает результат конкретного удара, если такая механика включена.

Они могут быть связаны, но не являются одним понятием. «Среднее» для UI вычисляется из сохранённого интервала по определённой политике; это не обязательно единственное фактическое значение атаки. Аффикс «Точный» может влиять на ширину stored stat interval или на combat roll policy — конкретная семантика будет определена при проектировании эффектов. Не фиксировать преждевременно, что «Точный» всегда означает 7–7.

## 6. Модификаторы, редкость, качество и пересекающиеся диапазоны

Общий контракт модификатора должен предусматривать как минимум:
- multiplicative factor (например ×1.10);
- flat additive amount (например +3);
- relative/percentage adjustment (например случайное отклонение ±15%).

Это разные операции с явно заданным порядком применения, числовым доменом, пределами и правилами округления. Не следует неявно трактовать percentage adjustment как multiplicative factor без описания семантики.

Rarity, quality и level — отдельные входы/факторы:
- редкость задаёт доступность/бюджеты/наборы модификаторов и может задавать базовые коэффициенты;
- quality roll — индивидуальное качество экземпляра, если включено конфигурацией;
- item level участвует только в тех параметрах, где явно задана политика scaling.

Диапазоны соседних редкостей могут пересекаться. Предмет более низкой редкости может иметь выше отдельную базовую характеристику, чем предмет более высокой редкости. Более высокая редкость может выигрывать за счёт доступных эффектов, числа модификаторов или других преимуществ. Нельзя предполагать, что rarity multiplier одинаково и обязательно умножает все параметры: каждый Stat Definition/Modifier должен иметь явно заданную policy, включая запрет применения.

Конкретные числовые коэффициенты, диапазоны редкости, шансы и баланс не утверждаются этим документом.

## 7. Affixes, suffixes и Stat Definitions

Аффиксы/суффиксы — самостоятельные data definitions, а не зашитые в код названия. Они ссылаются на типизированные Stat Definition/effect IDs и задают условия доступности, диапазоны, модификаторы и совместимость.

Пример технического ID: `modulerpg:affix.fire`; отображаемые имена «Огненный» / «Flaming» задаются локализацией. Название не является идентификатором механики.

Примеры устойчивых ID параметров:
- `modulerpg:damage.physical`
- `modulerpg:damage.magic.fire`
- `modulerpg:damage.magic.water`
- `modulerpg:damage.dot.poison`
- `modulerpg:conversion.physical_to_fire`
- `modulerpg:resource.mana_cost_per_hit`
- `modulerpg:durability.bonus`

Это иллюстрации нейминга, не утверждённый полный каталог. Stat Definition должен описывать тип значения, единицы, допустимые диапазоны, stacking/aggregation и, если применимо, направление/канал преобразования. Отображаемые названия и локализация отделены от ID.

### 7.1 Category-specific generation facts

- Ordinary-rarity items draw affixes/suffixes from the ordinary word category. Magical items use a separate word category and pay mana for applicable magical use, in addition to stamina and other applicable resources. Magical and Unique may coexist; Unique eligibility begins at ordinary rarity Rare or higher.
- Runic is a separate rarity/development category: no ordinary affixes/suffixes, no Magical or Unique status. Its rune-slot count is generated per instance from configurable min..max, with a default range of 3..7. Other item categories generally have no more than two rune slots. All rune slots are universal: no slot has its own rune type, element or specialization; a slot defines capacity and installation position only. The generated slot count is an instance fact, not the number of runes installed. Installed rune identities and their slot positions are instance state and must survive save/load. Rune combinations (co-presence or sequence-based effects), rune-to-rune synergies and elemental interaction matrices are deferred; this generation model does not define them.
- If an instance receives Mastery, its total number of stages is sampled once from configurable integer min..max and persisted together with current progress. For example, 5..7 yields 5, 6 or 7; 10..10 yields 10. Mastery is independent of Item Level and filling its stages does not itself change item parameters. Unique and Runic instances do not receive Mastery. Runic progression is separate and depends on starting values, item level and installed runes.

## 8. Persistence, determinism и версии

Генерация выполняется при создании RPG Item Instance, а не при каждом чтении tooltip, загрузке мира или ударе. Конкретные сгенерированные значения/интервалы и выбранные модификаторы сохраняются в instance state.

Seed/provenance не являются источником истины и не нужны для восстановления или воспроизведения. Если сохраняется идентификатор/версия первоначальных правил, он служит только диагностике; конкретные сгенерированные факты сохраняются непосредственно.

Изменения Definition, generation config и применимых формул/балансных правил имеют глобальный scope: они должны учитываться для всех существующих RPG Item Instances и всех будущих генераций. Для существующих экземпляров это означает обновление/пересчёт по актуальным правилам, а не сохранение старой формулы по версии первоначальной генерации. При этом сохранённые индивидуальные generated facts не перегенерируются молча: меняются только те persisted facts, которые по смыслу требуют явной миграции/операции, а производные значения пересчитываются из текущего состояния и актуальных правил. Конкретный механизм обнаружения и обновления всех экземпляров, включая offline players, containers, entities и mod-owned storage, остаётся отдельной задачей проектирования.

До расширения persistent Item Instance State schema необходимо спроектировать migration, unknown-schema recovery, invalid-state handling и совместимость network Codec/client projection. Текущий schema v1 нельзя расширять без этого контракта.

## 9. Совместимость с текущим M0

Текущее состояние main:
- Item Definition catalog keyed by RPG Definition ID;
- Item Profile snapshot keyed by Minecraft Item ID;
- world Item Profile Overrides keyed by Minecraft Item ID;
- persistent Item Instance State schema v1 уже существует;
- Definition catalog пока не назначает Definition конкретному ItemStack и не применяется к gameplay stats.

Эти структуры не следует объединять в одну карту. Definition Catalog описывает доступные типы; Item Profile Snapshot остаётся effective profile по Minecraft Item ID; Item Instance State хранит факты конкретного экземпляра. Связь между ними должна быть явной.

## 9.1. Implemented creation slice — 2026-12-31

The confirmed source policy D-128 and configured non-craft generation rules now have an initial server-side implementation:

- The modulerpg:item_definition Data Map is stored at data/modulerpg/data_maps/item/item_definition.json. The built-in mapping currently covers 80 eligible base items: weapons, shields, tools and player wearable armor. IDs are authored explicitly; they are not synthesized from Minecraft registry IDs.
- A data-pack or owning mod may provide its own explicit mapping. Eligible items without a resolvable mapping are rejected with a diagnostic and remain vanilla; the resolver never fabricates a Definition ID.
- ItemRpgInstanceState schema v2 adds ordinary_rarity. Version 1 state decodes to the same Item Level with Common rarity, and is written back in v2 form on the next save. The network projection includes the rarity value.
- The server-side ordinary crafting event calls one generation service. Each unit in a crafted eligible output receives a fresh UUIDv7, its explicit Definition ID, Item Level 1, Common rarity and count=1/max-stack-size=1. Affix and suffix collections do not exist yet, so the baseline produces neither.
- Multi-count recipe outputs are split into independent instances; extra instances are put in the player's inventory and dropped if inventory space is unavailable.
- The source stack is not modified during preparation. Existing individualized stacks are skipped instead of being assigned a second identity.
- Ammunition and consumables are excluded before Definition resolution, so crafted arrows and apples remain normal stackable vanilla items.

Not yet covered: crafting is connected through PlayerEvent.ItemCraftedEvent. The non-craft rule catalog and generator are loaded per server-resource generation; a Global Loot Modifier now checks exact entity-type and loot-table IDs and applies matching rules. Since no RPG character/creature level resolver exists, loot/entity rules currently require an explicit fixed_source_level. No default probabilities or rarity weights are enabled. Container population outside loot-table output, smithing and smelting adapters remain separate integrations.


## 10. Предлагаемая последовательность реализации

1. Завершить и согласовать persistent instance identity/migration contract.
2. Добавить Definition ID и Instance ID в версионированный Item Instance State после утверждения migration/recovery.
3. Определить typed Stat Definition и numeric domains.
4. Реализовать общий numeric-generation mechanism с тремя стратегиями и unit/property tests.
5. Определить modifier pipeline и порядок применения.
6. Добавить единое актуальное instance state с сохранёнными generated facts и изменяемыми полями; не вводить отдельный immutable Generation Snapshot или per-item event history.
7. Только затем вводить реальные rarity/affix/suffix definitions и gameplay consumers.

## 11. Что не утверждено этим документом

- конкретные формулы боевого урона и случайности при ударе;
- числовой баланс редкостей, уровней и качества;
- гарантированная уникальность характеристик;
- окончательные copy/split/clone semantics;
- полный Stat Definition registry и все типы эффектов;
- порядок modifier stages beyond the need to define one explicitly;
- конкретная сериализованная schema и migration algorithm;
- runtime generation, affix/rarity engine, Formula Engine или gameplay integration.

Любой переход от предложенного baseline к runtime требует отдельного design review, implementation PR и подтверждённых тестов.


## 12. Audit addendum — identity and stack lifecycle (2026-12-30)

Уникальный Instance ID на каждый индивидуализированный предмет нельзя однозначно хранить в одном Data Component на ItemStack с count > 1: один компонент относится ко всему stack, а не к каждой единице внутри него.

**Подтверждённый контракт (D-092):** каждый индивидуализированный RPG Item Instance занимает отдельный ItemStack с `count = 1`. Два разных экземпляра никогда не объединяются в один стак, даже если все их параметры совпадают. Совпадающие generated facts не делают экземпляры одной identity.

Один ItemStack component поэтому однозначно представляет один Instance ID. Перемещение и save/load сохраняют ID. Создание нового сгенерированного предмета или намеренного клона создаёт новый ID; простое перемещение/передача существующего предмета не создаёт новый. Индивидуализированные экземпляры не участвуют в split/merge; попытка увеличить count выше 1 должна быть отклонена или нормализована на границе создания/мутации. Обычные предметы без RPG Instance ID могут оставаться stackable.

**Статус:** count=1/non-stackable подтверждено. Конкретные правила выдачи/клонирования через creative, команды, loot и сторонние моды, а также защита invariant на всех mutation boundaries остаются частью lifecycle/API design до runtime.

## 13. Audit addendum — generation and rebalance boundaries (2026-12-30)

У RPG Item Instance существует одно актуальное сохраняемое состояние. Отдельный immutable Generation Snapshot, per-item formula history и история промежуточных расчётов не создаются. Сохранённые generated facts не должны случайно перегенерироваться при reload/restart или обычном чтении предмета.

Идентификатор/версия первоначальных правил генерации, если сохраняется, служит только диагностике происхождения. Он не выбирает формулу для runtime, не обеспечивает восстановление и не требует сохранения старых реализаций формул. Перед изменением баланса администратор отвечает за резервную копию мира и при необходимости восстанавливает её; Core не вводит отдельную систему отката предметов.

**Любое изменение баланса применяется глобально** ко всем существующим RPG Item Instances и будущим генерациям. Режима «только новые предметы» и административного выбора scope нет. Существующие экземпляры должны быть обновлены/пересчитаны по актуальным правилам, при этом индивидуальные generated facts не reroll-ятся. Точный технический контракт обнаружения и обновления всех экземпляров (включая offline players, containers, entities и mod-owned storage) остаётся предметом отдельного проектирования.

Для проектирования реализации различаются изменения generation definitions, formula/balance rules и persisted schema/semantics: они могут требовать разных технических процедур, но не меняют глобальный scope баланса.

Числовые стратегии CENTERED_RANGE, FIXED_RANGE и RANGE_OFFSET остаются рекомендуемым typed baseline; точная семантика integer/fractional widths, rounding и numeric domains требует design review до кода.


## Consolidated cross-system context

For the current cross-system decisions and open questions affecting this document, see [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md). This profile document remains authoritative for its detailed local contract; the master document provides shared context and does not imply runtime implementation.
