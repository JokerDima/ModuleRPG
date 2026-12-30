# Balance Rules, Stat Resolution & Rebalance Workflow

**Статус:** архитектурное направление согласовано; детали ниже разделены на подтверждённые принципы, рекомендуемый baseline и открытые решения. Runtime не реализован.
**Дата ревью:** 2026-12-30.
**Связанные документы:** [ITEM_INSTANCE_GENERATION_MODEL.md](ITEM_INSTANCE_GENERATION_MODEL.md), [FORMULA_ENGINE.md](FORMULA_ENGINE.md), [BALANCE.md](BALANCE.md), [ITEM_INSTANCE_STATE.md](ITEM_INSTANCE_STATE.md), [DATA_PIPELINE.md](DATA_PIPELINE.md).

## 1. Краткий контракт

ModuleRPG должен строить RPG-предметы из типизированных данных и общих Core-механик. У конкретного ItemStack есть индивидуальные сохранённые факты генерации. Его эффективные характеристики вычисляются из этих фактов и применимой версии правил. Изменение правил не должно случайно перегенерировать предмет.

При публикации изменения баланса автор/администратор выбирает один из двух пользовательских scope:
- **Только новые генерации** — новые предметы используют новую версию правила; существующие продолжают использовать совместимую прежнюю версию.
- **Применить к существующим предметам тоже** — существующие экземпляры должны получить новое поведение. Перед применением создаётся reviewable Rebalance Change Request с diff, preview, validation и явным подтверждением.

Эти два scope не означают, что любая операция обязана физически переписывать каждый ItemStack. Способ применения определяется типом изменения (раздел 7).

## 2. Логические каталоги и стабильные ID

Пользовательское слово «таблицы» означает логически разделённые каталоги/наборы определений, а не требование SQL или отдельной базы данных. Физическое размещение (datapack resources, registries, configs, world/server overrides и precedence) пока открыто и должно согласовываться с общим Data Pipeline.

Рекомендуемые категории:

- **Damage Types / Channels** — физический и магический каналы, элементальные/специализированные типы урона и их отношения.
- **Mechanic Definitions** — переиспользуемые фундаментальные операции Core: conversion, periodic damage, absorption, penetration, resource cost, healing, status application/removal и т. п.
- **Stat Definitions** — конкретные типизированные характеристики, их единицы/домены, источники, формулы и связи с механиками.
- **Effect Definitions** — применяемые игровые воздействия и их параметры.
- **Status Definitions** — состояния с lifecycle (duration, stacking, refresh/replace, immunity, expiration); эффект и статус связаны, но не обязаны быть одним типом данных.
- **Action Definitions** — типизированные наборы операций/эффектов, которые могут быть запущены игровым событием.
- **Trigger Definitions** — события и условия, которые инициируют action. Trigger не должен содержать произвольный исполняемый код.
- **Rarity Definitions** — доступность свойств, бюджеты, слоты, веса, ограничения и правила генерации.
- **Affix / Suffix Definitions** — отдельные определения, ссылающиеся на Stats, Effects, Mechanics и условия совместимости.
- **Formula Definitions** — выражения и стадии на общей модели Formula Engine.
- **Vocabulary / Localization** — технические ID отделены от отображаемых названий и описаний. Переводы предпочтительно хранить стандартными language resources; отдельный runtime-каталог терминов нужен только если появится конкретная функциональная потребность.

Все runtime-ссылки используют стабильные namespaced IDs, не локализованные строки. Data definitions могут конфигурировать поддерживаемые Core-операции, но не исполнять произвольный Java/скриптовый код из JSON. Новая комбинация существующих операций должна быть data-only; новая фундаментальная операция требует Core implementation, API, safety review и тестов. Каталоги обязаны сохранять уже принятые таксономические решения ModuleRPG, включая D-018 (physical/magic channels), D-020 (Energy/Chaos/Otherworldly Energy semantics), D-022 (Water/Ice group) и D-023 (Light/Dark pair); новая схема не переопределяет их молча.

## 3. Фундаментальная механика vs конкретная характеристика

Пример:
- фундаментальная механика: `physical_to_magic_conversion`;
- target channel: `magic.fire`;
- конкретная характеристика: `physical_to_fire_conversion`.

Конкретная характеристика ссылается на общую conversion mechanic и передаёт типизированные параметры: source channel, target channel, долю/количество конверсии, ограничения и policy. Для воды, льда или огня не создаются отдельные копии алгоритма.

Это не означает, что любая характеристика — отдельная копия механики. Stat Definition описывает конкретный RPG-смысл и данные; Mechanic Definition выбирает общую операцию Core; Formula Definition связывает входы и стадии.

### Conversion — отдельный семантический контракт

Рекомендуемый baseline для процентной конверсии согласуется с уже подтверждённым D-036: конверсия переносит долю исходного пакета и по умолчанию сохраняет общий объём; эффективность может усиливать долю конверсии. Преобразованная доля вычитается из исходного канала и добавляется в целевой, а не дублируется. Например, 50% physical-to-fire означает 50% исходного физического результата остаётся физическим, 50% становится огненным. Это сохраняет общий объём до отдельно заданных modifiers/resistance.

Нужно отдельно определить до runtime:
- порядок нескольких conversion rules и priority;
- суммирование/ограничение долей и поведение при сумме выше 100%;
- цепочки конверсии и запрет циклов;
- flat conversion vs percentage conversion;
- rounding и интервальную арифметику;
- когда применяются resistance, penetration, mitigation, mana/resource cost и другие стадии.

Конверсия типа урона и оплата ресурса — разные механики. Существующее подтверждённое правило ModuleRPG о полной стоимости маны для магической части остаётся обязательным: при недостатке маны магическая часть целиком пропускается, физическая часть остаётся; сконвертированная доля не возвращается в физический канал.

## 4. Persisted Generated Facts vs Effective Stats

**Persisted Generated State** — индивидуальные факты RPG Item Instance, которые сохраняются в ItemStack:
- будущие Definition ID и Instance ID после утверждения schema migration;
- schema version;
- сгенерированные исходные значения/интервалы;
- выбранные rarity, affixes/suffixes, quality и level, если они являются частью экземпляра;
- индивидуальные постоянные modifiers;
- provenance/version генерации для диагностики и совместимости.

**Rules Snapshot** — применимая версия Definition/Formula/Balance Rules, включая правила scaling, modifiers, dependencies, rarity eligibility и aggregation.

**Effective Stats** — производные результаты общего Formula Engine/Stat Resolution pipeline. Это не новый независимый источник сохранённых характеристик.

Сохранённые generated facts не перегенерируются при reload/restart. Пересчёт effective stats по новым применимым формулам может менять итог без записи в ItemStack. Если же требуется изменить сами persisted facts, это уже migration/instance mutation.

Не каждое значение обязано быть случайным. Стратегия генерации выбирается отдельно для каждого параметра; диапазон генерации, сохранённый интервал и per-action combat roll — разные понятия. Подробности числовых стратегий — в ITEM_INSTANCE_GENERATION_MODEL.md.

## 5. Formula Engine и Stat Resolver

**Не создавать второй Formula Engine.** Уже существующий [FORMULA_ENGINE.md](FORMULA_ENGINE.md) задаёт общую модель выражений, типы, стадии, проверки, explain trace и атомарную публикацию конфигурации.

Рекомендуемое разделение ответственности:
- Formula Engine — парсит/строит и валидирует типизированные выражения, выполняет безопасные Core operations.
- Stat/Definition Resolver — разрешает ссылки на конкретные Definitions и instance facts, собирает входы/контекст и запрашивает Formula Engine.
- Dependency graph — фиксирует зависимости между stat outputs и формульными узлами, проверяет неизвестные ссылки и циклы, задаёт порядок пересчёта.
- Effective Stat Snapshot — необязательный derived result для одного Instance ID + rules revision + необходимого контекста; это вычисляемое представление, не persistent authority.

Изменение одного исходного узла затрагивает его downstream-зависимости. Независимые ветви не меняются. Например, изменение physical damage пересчитывает его результат и conversion result, если conversion ссылается на него; независимые fire bonus damage и DoT остаются прежними. Если формула fire bonus damage сама зависит от physical damage, она должна быть пересчитана — зависимости задаются графом, а не именем характеристики.

Циклы должны отклоняться до публикации, если для конкретного типа циклического расчёта не определена отдельная безопасная семантика. Ошибка не должна частично публиковать новый rules snapshot; last-known-good сохраняется по принципам Formula Engine.

## 6. Пример и проверка арифметики

Условный огненный меч, уровень 50. Числа исключительно иллюстративны.

Persisted facts:
- physical base interval: 3–11;
- fire conversion share: 50%;
- fire bonus interval: 3–5;
- fire DoT interval: 1–2.

Предполагаемые формулы:
- physical damage: `(3..11) + 50 × 1.01 = 53.5..61.5`;
- converted physical-to-fire: `physical damage × 0.5 = 26.75..30.75`;
- remaining physical: `physical damage × 0.5 = 26.75..30.75`.

В исходном примере множители были записаны как `10.1`, но ожидаемые результаты `165..275` и `50.5..101` соответствуют другим множителям:
- `(3..5) × 50 × 1.1 = 165..275`;
- `(1..2) × 50 × 1.01 = 50.5..101`.

Если же множитель действительно `10.1`, результаты будут:
- `(3..5) × 50 × 10.1 = 1515..2525`;
- `(1..2) × 50 × 10.1 = 505..1010`.

До утверждения боевой формулы нужно зафиксировать скобки, единицы, интервальную арифметику и порядок стадий. Этот пример не задаёт production formula или баланс.

## 7. Изменение баланса: два scope, три технических класса

Пользовательский выбор остаётся двухвариантным: **NEW_GENERATIONS_ONLY** или **ALL_EXISTING_INSTANCES**. Перед применением система классифицирует diff:

### A. Generation-definition change

Изменился диапазон/стратегия/шанс генерации, но не runtime meaning уже сохранённых фактов.

- NEW_GENERATIONS_ONLY: новые предметы генерируются по новой Definition version; старые сохраняют собственные generated facts и прежний provenance.
- ALL_EXISTING_INSTANCES: нужна явная migration policy, преобразующая существующие generated facts. Нельзя просто заменить всем диапазон и стереть индивидуальные результаты без согласованной трансформации.

### B. Formula / balance-rule change

Изменилась формула или коэффициент, который вычисляет effective stat из persisted facts.

- NEW_GENERATIONS_ONLY: новые предметы используют новую rules version; старые продолжают вычисляться по совместимой старой version.
- ALL_EXISTING_INSTANCES: новая rules version становится применимой и к старым экземплярам; derived results пересчитываются/кеш инвалидируется. Запись каждого ItemStack обычно не нужна, если persisted facts и их семантика не меняются.

### C. Persisted schema / semantic change

Изменилась структура или смысл сохранённых instance facts так, что старые данные нельзя корректно прочитать прежним resolver.

Для ALL_EXISTING_INSTANCES требуется настоящая versioned migration. Это отдельная операция, не обычный formula reload.

Режим NEW_GENERATIONS_ONLY для formula changes требует versioned rule retention или другого явного механизма сохранить старую семантику. Нельзя обещать этот режим, если старые rules definitions уже удалены. Политика retention, deprecation и migration на новую версию остаётся открытой.

## 8. Rebalance Change Request и подтверждение

Когда выбран ALL_EXISTING_INSTANCES, создаётся reviewable **Rebalance Change Request** — сохраняемый запрос/артефакт; его физический формат (datapack resource, world file, admin-managed record или UI workflow) открыт. Не обязательно это отдельный JSON-файл, но запрос должен переживать перезапуск и иметь audit trail, если он влияет на сохранённые миры.

Минимальное содержание:
- request ID, author/source, timestamp, target rules/schema revision;
- изменённые Definition/Stat/Formula/Mechanic IDs;
- old/new diff и выбранный scope;
- classification A/B/C из раздела 7;
- dependency graph и список downstream outputs;
- preview на репрезентативных предметах/диапазонах и diagnostics;
- оценка затронутых экземпляров, если их можно надёжно обнаружить;
- validation, compatibility, backup/rollback/recovery plan;
- статусы draft → validated → awaiting approval → approved → applying → completed либо failed/rolled back.

Для ALL_EXISTING_INSTANCES требуется явное подтверждение уполномоченного администратора. Обычный datapack reload не должен молча выполнять destructive migration. Права, аудит и защита от повторного применения обязательны.

Preview должен показывать не только новые значения, но и разницу с текущими: какие stats меняются, какие downstream outputs меняются, какие не затрагиваются и почему.

## 9. Применение, миграции и пределы гарантии

Если меняется только formula/rules snapshot, применение может состоять из атомарной активации новой immutable revision и invalidation derived cache. Это логически массовое изменение поведения, но не обязательно физический обход ItemStacks.

Если меняются persisted facts, требуется migration:
- migration ID и source/target schema/rules version;
- idempotent operation;
- bounded batches, progress/checkpoints и audit;
- backup/recovery/rollback strategy;
- crash-safe commit boundaries;
- повторный запуск не применяет трансформацию второй раз;
- invalid item не теряется молча.

Нельзя заранее обещать полный охват каждого ItemStack. Нужно отдельно исследовать offline player data, inventories, chests/containers, entities, item entities, dimensions, nested containers и mod-owned storage. Атомарность всего мира может быть недостижима; границы пакета и recovery при остановке сервера должны быть явными.

## 10. Cache и производительность

Не хранить в памяти бесконечные диапазоны, результаты или explain traces. Но сами несколько чисел/диапазонов на ItemStack не являются основанием ожидать переполнение памяти.

Рекомендуемый baseline:
- immutable compiled rules snapshot;
- вычисление effective stats при необходимости на границе игрового события;
- bounded cache только для повторно используемых context-free или строго определённых derived results;
- cache key включает Instance ID/state revision, rules revision и только необходимые context dimensions;
- invalidation при изменении instance state/rules;
- eviction и size limit;
- explain trace строится по запросу, а не хранится постоянно.

Не кешировать без измерений результаты, зависящие от быстро меняющихся attacker/target/status/environment contexts: это может вызвать рост cardinality и неверное переиспользование. Сначала корректность, затем профилирование и кеш. Cache никогда не является источником истины.

## 11. Что уже существует в main и чего нет

На проверенном main commit `f9911d611c85feb63175544c0d939f698f006d9b`:
- `ItemRpgDefinition` содержит Definition ID, Minecraft Item ID и `ItemRpgProfile`; текущий профиль — только base damage и attack speed.
- `ItemDefinitionCatalog` — immutable catalog keyed by RPG Definition ID, загружается отдельным datapack reload listener из `data/<namespace>/item_definitions/<path>.json`.
- `ItemProfileSnapshot` keyed by Minecraft Item ID и world-scoped Item Profile Overrides — отдельный контур.
- `ItemRpgInstanceState` Data Component schema v1 содержит только `schema_version` и provisional `item_level`; Instance ID и Definition ID там ещё отсутствуют.
- Definition Catalog пока не назначается ItemStack и не влияет на gameplay attributes/combat.
- Полный Data Pipeline, universal source precedence/merge, Scanner/Classifier, Formula Engine runtime, Stat Resolver, generation engine, rarity/affix/status/action catalogs, rebalance request processor и migration engine не реализованы.

Эти слои не объединять:
1. Definition Catalog — какие RPG definitions существуют;
2. Item Profile Snapshot — effective profile по Minecraft Item ID в текущем M0;
3. Item Instance State — будущие индивидуальные persisted facts конкретного RPG предмета.

## 12. Открытые решения перед runtime

- Identity cardinality is resolved by D-092: each individualized RPG ItemStack is non-stackable (`count = 1`), and distinct instances never merge even when their data is identical. Remaining lifecycle work: enforce this invariant across all mutation boundaries and define intentional clone/creation semantics.
- Version retention для NEW_GENERATIONS_ONLY и правила удаления старых Definition/Formula versions.
- Точные формулы conversion: priority, multi-target allocation, cap, cycles, flat/percentage, rounding, resistance ordering.
- Typed schema и domains для Stats/Mechanics/Effects/Statuses/Actions/Triggers/Rarities/Affixes.
- Relationship между Effect и Status и между Action и Trigger.
- Catalog physical layout, source precedence, overrides, namespace collisions и resource conflict policy.
- Как Formula Engine выражает ссылку на stat output и как dependency graph строится/валидируется без второго вычислительного движка.
- Что требует migration persisted facts и как охватить все места хранения ItemStacks.
- Approval permissions, UI/commands, durable request storage, backup/rollback и partial migration recovery.
- Cache cardinality/context, профилирование и точная invalidation policy.

## 13. Статус реализации

Этот документ — архитектурное направление и проектный контракт. Он не утверждает наличие runtime Stat Resolver, dependency graph, catalogs, cache, Rebalance Change Request processor, migration engine или gameplay formulas. Согласование концепции не заменяет schema/API design, implementation PR и подтверждённые тесты.


## Consolidated cross-system context

For the current cross-system decisions and open questions affecting this document, see [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md). This profile document remains authoritative for its detailed local contract; the master document provides shared context and does not imply runtime implementation.
