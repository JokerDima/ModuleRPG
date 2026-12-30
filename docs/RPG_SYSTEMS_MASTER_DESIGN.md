# RPG systems master design — consolidated project baseline

**Дата консолидации:** 2026-12-30  
**Основа:** текущий `main` после merge PR #55 (`d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1`), доступный контекст проектных обсуждений и профильные документы репозитория.  
**Статус:** сводный архитектурный документ; не frozen specification и не runtime implementation.

Этот документ объединяет общие архитектурные принципы, предметную модель, генерацию, баланс, прогрессию, идентификацию, мастерство, Echo, стихии, контроль, синергии, монстров и rebalance workflow. Он предназначен быть устойчивой точкой входа, чтобы решения не приходилось восстанавливать из множества чатов.

## 1. Как читать статусы

- **Подтверждено** — прямо согласованное пользователем правило или направление.
- **Baseline** — рекомендуемый технический контракт, который ещё может требовать ревью или прототипа.
- **Черновая идея** — полезная гипотеза, но не окончательное правило/баланс.
- **Открыто** — без отдельного решения реализация не должна предполагать конкретный вариант.
- **Реализовано** — подтверждено кодом и соответствующей проверкой. Документация сама по себе реализацию не доказывает.

При конфликте приоритет имеют последнее прямое решение пользователя, затем подтверждённые записи DECISIONS.md, затем сводная SPEC и профильные документы. Исторические черновики не переопределяют более поздние решения. Этот master document синхронизирует направление, но не отменяет профильные технические контракты.

## 2. Общие принципы ModuleRPG

1. ModuleRPG — расширяемая Action-RPG-платформа для Minecraft, а не закрытая монолитная RPG.
2. Core предоставляет безопасные, типизированные, переиспользуемые механизмы. Конкретный игровой контент и параметры задаются данными, модами и datapack в рамках поддерживаемых Core типов.
3. JSON/datapack не исполняет произвольный Java-код, скрипты или неограниченные вычисления.
4. Все существенные параметры настраиваемы. Значения по умолчанию — конфигурация/пример, а не неизменяемые пределы.
5. Сервер авторитетен для игрового состояния и симуляции; клиент отображает полученное состояние и не является источником истины.
6. Отсутствие RPG-профиля не должно ломать vanilla-поведение Minecraft.
7. Идентификаторы runtime-сущностей и определений — стабильные namespaced IDs. Отображаемые названия и описания локализуются обычными language resources.
8. Системы должны давать диагностику и explain trace там, где это нужно для отладки и объяснения результата.
9. Игровые механики проектируются как связанные системы. Баланс оценивается на полных сценариях, а не по отдельным числам.
10. Идея, baseline, принятое решение и реализованная механика всегда помечаются раздельно.

## 3. Архитектурные слои и каталоги

### 3.1 Core, Modules, Integrations

- **RPG Core:** typed IDs/values, profiles/definitions, instance state, stat/formula processing, combat contracts, damage types, resources, modifiers, effects/statuses, actions/triggers, rarity, affixes, persistence, diagnostics, configuration and APIs.
- **RPG Modules:** optional content/progression such as classes, skills, professions, quests, bosses, mutagens, upgrade rituals and other gameplay systems.
- **Integrations:** optional adapters to other mods. Core must not require them to run.

### 3.2 Каталоги и границы

Логические каталоги могут включать:
- terms / semantic identifiers where runtime lookup is needed;
- damage types and resource types;
- reusable fundamental mechanics;
- typed stats and modifiers;
- effects and statuses;
- actions and triggers;
- rarities;
- affixes and suffixes;
- item definitions/profiles;
- monster/entity definitions and modifiers;
- formulas and rule sets.

Это логические модели, а не требование SQL или отдельной базы данных. Физические источники, precedence, merge rules and reload lifecycle требуют отдельного контракта.

**Fundamental mechanic vs concrete definition:** например, общая операция damage conversion — Core mechanic; physical-to-fire conversion — конкретная typed definition с source/target channels, величиной и правилами. Механика переиспользуется, а конкретные определения не копируют её код.

**Effect vs Status** и **Action vs Trigger** связаны, но не тождественны. Их окончательные схемы и lifecycle остаются открытыми.

## 4. RPG Item Definition, Profile and Instance

### 4.1 Три разных слоя

- **Minecraft Item:** registry ID и vanilla mechanics.
- **RPG Definition/Profile:** глобальное определение предмета, роли, базовые параметры, допустимые диапазоны/пулы, правила генерации, требования, durability, sockets и применимые формулы.
- **RPG Item Instance:** конкретный созданный предмет с Definition ID, Instance ID, сохранёнными результатами генерации, level, rarity, quality, affixes/suffixes, states, mastery potential/progress, sockets и provenance.

Definition не содержит mutable history конкретного экземпляра. Persisted facts экземпляра отделены от derived values. Точное распределение ответственности между текущим минимальным `ItemRpgProfile` и будущим богатым generated item model остаётся открытым.

### 4.2 Индивидуальная идентичность — D-092

Каждый индивидуализированный RPG Item Instance:
- имеет собственный стабильный Instance ID и Definition ID;
- занимает отдельный ItemStack с `count = 1`;
- не объединяется с другим индивидуализированным экземпляром даже при полностью совпадающих параметрах;
- сохраняет Instance ID при обычном перемещении и save/load;
- получает новый Instance ID при создании нового экземпляра или намеренном клонировании;
- не допускает обычного split/merge с другими индивидуализированными экземплярами.

Обычные vanilla/non-individualized stacks остаются stackable. Runtime enforcement clone/creation boundaries, creative/commands/loot/third-party mutations и глобальная область уникальности ID требуют проектирования.

### 4.3 Генерация экземпляра

Генерация выполняется один раз при создании Instance. Сохранённые generated facts — источник истины; seed не является обязательным источником истины. Идентификатор/версия первоначальных правил, если сохраняется, служит только диагностике и не обеспечивает воспроизведение, восстановление или выбор старой формулы. Изменение алгоритма или конфигурации не должно незаметно reroll-ить существующие предметы.

Генерация может учитывать context: player/source level, source entity, biome, dimension, container, difficulty, event, world rules and explicit generator inputs. Уже созданный предмет не должен автоматически перегенерироваться при смене владельца.

Один Minecraft Item ID может соответствовать многим RPG Definition IDs и множеству независимых RPG Instances.

### 4.4 Числовая генерация

Нужен единый typed numeric-generation mechanism с выбором стратегии на уровне отдельного параметра, а не три независимых генератора:

- `CENTERED_RANGE`: базовое/опорное значение, случайное смещение центра и заданная ширина/ограничения.
- `FIXED_RANGE`: автор задаёт min/max; границы интервала не сдвигаются случайно.
- `RANGE_OFFSET`: к обоим концам базового интервала применяется offset, ширина сохраняется.

Стратегии не следует трактовать как автоматический выбор одного числа для каждого удара. Нужно отдельно различать:
1. generation input/range;
2. persisted generated interval or exact fact;
3. optional per-action combat roll range.

Integer/decimal behavior, inclusivity, odd widths, rounding, clamp, random source, deterministic seed and interval semantics остаются контрактными вопросами.

Поддерживаемые modifier families: multiplicative, flat additive, relative/percentage. Порядок применения, units, domains, caps, negative values, rounding and overflow behavior должны быть явными и типизированными.

## 5. Item Level, Rarity, Quality and Potential

Эти оси нельзя сводить к одному скаляру.

### 5.1 Item Level

Item Level — самостоятельная шкала развития/коэффициент влияния на базовые значения. Разные stats могут иметь разные level policies: additive, multiplicative, percentage, bounded conversion or no scaling. Level не обязан усиливать каждую характеристику одинаково.

Предварительный ориентир progression cap: **Item Level ≤ Player Level + 2**, где +2 — настраиваемое допустимое превышение уровня персонажа, а не правило `Item Level ≤ Player Level`. Это отдельная политика развития предмета. Точные исходный уровень, cap timing, offline/owner change behavior и правила для предметов, уже найденных выше player level, требуют уточнения.

Подходящие предметы должны иметь путь развития, чтобы любимая экипировка не становилась автоматически бесполезной. Пассивное повышение уровня — предсказуемое и без случайного выбора параметров.

### 5.2 Rarity and item categories

Обычная редкость (Common → Uncommon → Rare → Mythic → Legendary) — отдельная ось. Волшебный предмет использует собственную категорию пулов аффиксов/суффиксов и расходует ману при предусмотренном использовании, дополнительно к стамине и другим ресурсам. Рунный — отдельная редкость/ветка развития: без обычных аффиксов/суффиксов, без Волшебного и Уникального статусов; развивается через руны и обычно имеет настраиваемые 3–7 универсальных слотов. Для предметов других категорий обычный ориентир — не более двух универсальных рунных слотов. Слот не имеет собственного типа/стихии/специализации и задаёт только вместимость и позицию установки. Волшебный и Уникальный совместимы: предмет может быть Редким (или более высокой обычной редкости), Волшебным и Уникальным одновременно.

**Граница текущей задачи M1:** фиксируются количество универсальных рунных слотов конкретного экземпляра и сохранение установленных рун/их позиций. Комбинации рун по наличию или последовательности, эффекты их взаимного усиления, матрица взаимодействия стихий и детальная система сетов остаются отдельными будущими задачами. Это не отменяет уже описанные общие принципы сетов и стихий; конкретные взаимодействия не следует додумывать в рамках M1.

Rarity — независимая настраиваемая ось.
- модифицировать базовые значения отдельными per-stat policies;
- определять доступность/пулы affixes, suffixes, effects and unique properties;
- влиять на budget, count and complexity of generated properties;
- менять возможности развития и экономическую ценность.

Rarity не обязана напрямую умножать весь урон и не гарантирует, что предмет выше редкостью лучше по каждой отдельной цифре. Диапазоны редкостей могут пересекаться. Предмет меньшей редкости может иметь выше базовый roll, а более редкий — выигрывать за счёт дополнительных эффектов/синергий.

### 5.3 Quality

Quality — отдельная ось индивидуального варианта/качества, если она включена в выбранную генерацию. Она не должна сливаться с rarity or level. Политики влияния quality на stats and mutation remain to be specified.

### 5.4 Potential

Potential — отдельный ограниченный бюджет/ресурс улучшений, не durability и не quality. Его расход/изменение через mutagens and upgrade operations требует собственного контракта. Не путать Potential с Mastery Potential.

## 6. Item progression, requirements and penalties

- Item Level progression и hidden Mastery — независимые шкалы.
- Предмет может развиваться выше уровня персонажа в рамках настроенного превышения (default ориентир +2).
- Requirements (level, attributes, class, mastery and others) проверяются отдельно от actual stats.
- Нехватка требований должна по возможности снижать эффективность процентными/настраиваемыми штрафами, а не автоматически запрещать экипировку.
- Точная формула penalties, stacking of multiple requirement deficits, floors and interaction with already-overlevelled drops остаются открытыми.
- Passive level upgrade is deterministic and predictable; Mutagen is the player-choice/experiment route. Это полезное разделение ответственности, но цены, риски, допустимые поля и rollback semantics ещё проектируются.

## 7. Mastery — hidden item progression

Mastery — необязательная скрытая шкала развития конкретного предмета, независимая от Item Level. Она есть не у каждого предмета; её наличие и индивидуальный порог/объём задаются при создании экземпляра и не генерируются заново при идентификации или загрузке.

- Если предмет получает Mastery, общее количество ступеней генерируется индивидуально из настраиваемого целочисленного диапазона `min..max`. Например, `5..7` даёт предмету 5, 6 или 7 ступеней; `10..10` всегда даёт 10.
- Экземпляр сохраняет сгенерированное общее количество ступеней и текущий прогресс. Это не глобальная настройка, которую следует повторно бросать при каждом чтении.
- Шкала мастерства движется отдельно от Item Level. Заполнение ступеней мастерства само по себе не повышает параметры предмета.
- Уникальные и Рунные предметы не получают шкалу мастерства. Рунные предметы развиваются по отдельной ветке: стартовые значения, уровень предмета и вложенные руны.
- Прогресс должен начисляться за осмысленное использование по назначению, а не за farm простых целей/фиктивные события. Типы событий зависят от категории: meaningful combat/use, appropriate tool actions, actually mitigated armor damage, successful shield blocks etc.
- Anti-farm, minimum target relevance, rate limits and event validation are required.

Два уровня идентификации остаются информационными операциями: базовый свиток раскрывает практические свойства, дорогой свиток — скрытые сведения, включая наличие Mastery и её индивидуальный порог/текущий прогресс, если шкала существует. Идентификация не создаёт шкалу и не меняет её сгенерированное значение.

**Открыто:** mastery принадлежит предмету как persistent fact, владельцу/персонажу как personal relationship, или использует гибридную модель; кто может продолжить прогресс после передачи предмета; что происходит при смене владельца; как учитывать допустимые категории предметов и server-wide tuning. Уникальные и Рунные предметы исключены из Mastery.

## 8. Identification — two levels of knowledge

Identification раскрывает уже существующее состояние предмета. Это информационная операция, не генерация и не изменение параметров.

### 8.1 Basic identification

Относительно доступный рецепт должен раскрывать:
- настоящий тип/Definition;
- rarity;
- обычные характеристики;
- affixes/suffixes and their visible effects;
- достаточную информацию, чтобы оценить предмет и решить, развивать ли его;
- доступность/возможность обычного Item Level progression.

Basic identification не должен блокировать само использование предмета из-за отсутствия profession, special resource or rare material. До идентификации реальные свойства, требования, проклятия и durability продолжают действовать; скрытость — это knowledge/UI layer, а не выключение механики.

### 8.2 Deep identification

Дорогой, но не чрезмерно дорогой рецепт раскрывает скрытые сведения:
- наличие/отсутствие mastery potential;
- текущий mastery progress and threshold, если применимо;
- hidden properties, unique capabilities, limitations, curses or origin/provenance where defined.

### 8.3 Knowledge and persistence

- Ни один рецепт не создаёт/не меняет generated facts и не вызывает reroll.
- Повторная идентификация не меняет Instance ID, generated stats, rarity, affixes or mastery roll.
- Materials may connect to peaceful professions (trading, mining, farming, alchemy, fishing, exploration), without making basic identification a progression hard gate.

**Открыто:** identification knowledge personal per player or shared server-wide; where Identification State is stored (on item, per-player data, server knowledge record or hybrid); whether deep identification can be shared; exact costs, stations and profession material recipes.

## 9. Echo — destruction, salvage and retained power

Echo is a possible single residual resource/object from an individualized item, not a copy of the full item.

Separate two independent parameters:
- **Chance of Echo:** probability that an eligible destruction operation creates an Echo.
- **Echo Power Retention:** fraction/scale of selected original power retained in the Echo, potentially rarity-dependent.

Illustrative retention values only (not confirmed balance): Legendary 100%, Mythic 90%, Rare 70%, Uncommon 50%. These are not Echo appearance probabilities. The final rarity table and whether Common is included remain open.

Potential Echo content: one selected property or a bounded part of the item's power, such as a numeric stat, affix or special mechanic. It may preserve provenance/origin Instance ID, source rarity, selected property, retention and other audit data. Exact payload and whether it is transferable/stackable/consumable remain open.

Possible use paths:
- use Echo as a Mutagen/experimental input;
- recycle item into guaranteed materials instead.

Player chooses between a probabilistic Echo path and guaranteed salvage materials. Deliberate destruction should require a special workbench/ritual, explicit confirmation and a clear risk warning. One original Instance ID may receive at most one Echo attempt; repeated reroll attempts from the same item are prohibited.

Selection of retained property should be random but weighted by relevance, rarity, property type and usefulness to avoid obviously worthless outcomes. Weighting, minimum quality guarantees and caps are open.

**Open lifecycle distinction:** natural durability reaching zero vs deliberate ritual dismantling; whether Echo can arise from either or only the ritual; last-stand/damaged state interaction; failure outcome; idempotency and crash recovery.

## 10. Elemental system

Elemental Resistance and Elemental Interaction are separate systems.

- **Resistance** mitigates incoming damage/effects of an element.
- **Interaction** describes how two elemental channels/effects relate: amplify, weaken, neutral, convert, conflict or other typed operation.

Light and Dark are intended as conflicting/mutually exclusive directions, but the scope is not settled: within one affix, one item, one effect source, a character build or a wider system. Do not automatically prohibit a character from receiving Light and Dark from different independent sources.

Fire and Water may coexist and interact rather than being universally exclusive.

Draft interaction ideas (not final balance):
- Water weakens Fire.
- Water strengthens Nature.
- Fire weakens Nature.
- Nature weakens Air.
- Air strengthens Fire and Water.

This matrix is provisional only. Do not encode it as final constants.

Typed interaction rules should support at least amplify, weaken, neutral, convert and conflict. Exact magnitude, directionality, precedence, stacking, caps, cycles, timing and interaction with resistance/mitigation are open. Existing D-036 remains the baseline: damage conversion transfers a portion from source channel to target channel rather than duplicating total damage. Existing mana-gating rules remain separate from conversion.

## 11. Control Resistance / Tenacity

A shared Control Resistance/Tenacity stat is the preferred general entry point for resistance to abnormal states/control. It can affect stun, immobilize/root, silence, knockback, fear, slow and future control effects.

Control effects must still be typed by category, for example:
- Hard CC;
- Soft CC;
- Displacement;
- Ability Suppression;
- other extensible categories.

A shared resistance stat does not imply identical reduction for every category. Rules can define category-specific coefficients, duration/strength reduction, diminishing returns, thresholds or immunity. Elite/boss entities may have high resistance or immunity to selected categories without receiving blanket immunity to all control.

Exact formula, category taxonomy, stacking, boss rules and immunity scope are open.

## 12. Affix / suffix synergies

Synergies may arise from:
- multiple related affixes on one item;
- matching affixes/suffixes across equipped items;
- affix/effect interactions with active skills or statuses;
- evolution or upgrade of related modifier families.

Example: two fire-related affixes may produce a modest extra synergy, but the bonus should not scale without limit.

Required design controls:
- source counting and duplicate semantics;
- scope (same item, equipment set, active effects, skill);
- compatibility/exclusion rules;
- thresholds and unique combinations;
- diminishing returns/soft caps/hard caps;
- stacking and ordering;
- explain trace/UI visibility of active synergies.

Synergies should be typed rules using stable IDs, not hardcoded name matching. Exact model and balance remain open.

## 13. Mutagens, upgrades and item operations

Current division of purpose:
- **Passive Item Level progression:** predictable, deterministic, no random stat selection.
- **Mutagen:** player-choice/experiment path that can alter selected permitted properties and may involve cost/risk.
- **Mastery:** optional hidden item progression advanced through meaningful use. Its completion reward/awakening outcome, if any, is a separate open rule; filling stages does not itself increase item parameters.
- **Echo:** residual power/economic resource created through eligible destruction/salvage.

These systems must not collapse into one generic upgrade roll. Each needs explicit inputs, outputs, eligibility, cost, failure behavior, provenance, permission and idempotency.

Mutagen details still open: which facts can change, whether it consumes Echo/Potential/materials, how it affects affix compatibility, whether it can fail or damage the item, and how existing-item rebalance/migration interacts with it.

## 14. Monster / creature modifier generator

Monster modifier generation is a separate subsystem from Item Instance State. It may share Core primitives, typed stats, mechanics, affix definitions and formula infrastructure, but it has its own entity lifecycle, context and validation.

Creature types may receive randomized affixes/suffixes/modifiers, including monster-only properties, e.g. fiery, poisonous, armored, fast, vampiric, cursed, berserk, magic-absorbing. These are examples, not a frozen taxonomy.

Generator must validate:
- base entity/type/tags and behavior;
- region, dimension, biome, level and spawn context;
- role/archetype and rarity/budget;
- modifier compatibility/exclusion and count limits;
- numerical and mechanical budget;
- special interactions such as CC, summon, healing, immunity and resource drain.

Monster Modifier Budget cannot be only a sum of numeric stats. Mechanics must have explicit cost/weight so a control effect, summon, healing loop or immunity cannot be treated as free. AI and vanilla behavior should be extended through adapters/events where possible, not rewritten wholesale without necessity.

Player-facing UI/visual cues should communicate meaningful monster modifiers and threat level. Exact presentation, taxonomy (Affix/Suffix/Mutation), budgets, spawn scaling and behavior adapters remain open.

## 15. Combat, damage and resources — retained constraints

- Player and creature use shared attack/defense contracts; context differs through typed inputs, profile and AI, not duplicated formulas.
- Damage channels and elemental types are typed data.
- Physical-to-element conversion redistributes source damage; it does not duplicate it (D-036).
- Conversion and mana payment are separate stages. If a magical component requires a full mana cost and the resource is insufficient, that magical component is skipped as a whole; no partial mana cost or partial magic damage. Physical damage remains independent. This rule applies consistently to player and creature.
- A converted magical component does not revert to physical damage if its mana gate fails.
- Resistances, mitigation, conversion, control effects, post-hit effects and resource costs need explicit pipeline ordering and explainability.
- Existing mana and conversion decisions D-066—D-073 remain in force unless superseded by a later explicit decision.

## 16. Formula Engine, Stat Resolver and dependency graph

- Formula Engine owns typed expression representation, construction, validation and evaluation.
- Stat/Definition Resolver resolves definitions and persisted instance facts into typed formula inputs, selects applicable rule snapshots and manages dependency outputs. It must not create a second formula language/evaluator.
- Formulas form a validated dependency graph. When an input node changes, downstream dependent values are recalculated; independent values remain unchanged.
- Effective stats are derived from the one current persisted Item Instance state and applicable active rules. Persist the generated facts and other irreducible instance state; do not persist a second immutable full-generation snapshot or a per-item history of formula outputs.
- An original generation-rules identifier/version may be retained as diagnostic metadata only. It does not select runtime formulas, support restoration or rollback, or require old formula implementations to remain available.
- Cache is optional and bounded; key stable derived results by instance/state revision and active rules revision. Context-sensitive combat values must include sufficient context or be evaluated at the event boundary. Cache is never source of truth.
- Explain trace should be available on demand; hot path should remain optimized and deterministic.
- Typed arithmetic must define units, numeric domains, rounding, overflow, caps, cycle handling and invalid-input behavior.

## 17. Rebalance and existing-item changes

User-facing scope is selected by the main administrator for each balance change:
1. **NEW_GENERATIONS_ONLY** — the change applies to future generated items; existing items are not included in that balance update.
2. **EXISTING_INSTANCES_TOO** — the change is also applied to existing items through an explicitly selected administrative operation.

Internally distinguish generation-definition changes, formula/balance-rule changes and persisted schema/semantic changes because they affect different kinds of data and may require different operations.

The Core does not maintain two full states per item, a per-item history of formula versions or an item-level rollback mechanism. An original generation-rules identifier/version may be retained for diagnostics only and must not act as runtime formula pinning. Old formula implementations are not required to remain available for restoration or recalculation. The administrator is responsible for taking a world backup before a balance change and restoring it if the change causes unacceptable results.

The exact technical application of EXISTING_INSTANCES_TOO, including discovery of offline players, containers, entities and mod-owned storage, remains open. The behavior of an old item that is later mutated while NEW_GENERATIONS_ONLY is active also remains open; this must be resolved without silently reintroducing mandatory old-formula retention.

## 18. Existing code baseline — do not overstate implementation

This master design was consolidated in PR #55 and is included in main at `d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1`.

Implemented and previously verified slices include:
- NeoForge bootstrap and M0 Item Profile/Data Map lifecycle;
- world-scoped Item Profile Overrides schema v1;
- separate datapack Item Definition resource loader/catalog with typed decode/validation and per-resource diagnostics;
- Item Instance State schema v1 prototype and server-authoritative mutation/synchronization slices described in VERIFICATION.md and TESTING.md.

Current limitations:
- ItemRpgDefinition embeds a minimal ItemRpgProfile (baseDamage, attackSpeed); Definition catalog is not assigned to RPG ItemStacks and has no gameplay consumer.
- ItemProfileSnapshot/overrides remain separate and keyed by Minecraft Item ID.
- ItemRpgInstanceState schema v1 is not the future full generated item model; historical implementation contains schema version and provisional item level only.
- D-092 is a design decision; runtime enforcement for all creation/clone/mutation boundaries is not established by that decision alone.
- Full Formula Engine/Stat Resolver, generated RPG item model, rarity/affix/suffix/effect catalogs, mastery, identification, Echo, elemental interaction, control resistance, synergies, mutagen workflows, monster modifier generator and rebalance processor are not implemented unless a specific verification record says otherwise.
- No CI success should be inferred from empty/no workflow runs. Consult VERIFICATION.md for evidence and boundaries.

## 19. Open design gates

Before implementing the full RPG Item Instance schema:
- Definition/Profile/Instance responsibilities and compatibility with current minimal ItemRpgProfile;
- exact persisted generated facts and derived-value boundaries;
- Instance ID uniqueness scope and all clone/creation/mutation boundaries;
- schema migration, unknown future schema, Codec failure recovery/quarantine and preservation;
- generation strategy semantics, interval/sample distinction, arithmetic and rounding;
- behavior of an existing item that is later mutated while NEW_GENERATIONS_ONLY is active, without mandatory retention of old formula implementations.

Before implementing progression and identity knowledge:
- Mastery ownership and transfer behavior;
- Identification knowledge scope and storage;
- exact level cap and requirements penalty formulas;
- passive upgrades and mutagen operation contracts.

Before implementing Echo:
- natural break vs ritual dismantling;
- Chance of Echo vs retention values;
- Echo payload, provenance, property selection, failure and one-attempt enforcement.

Before implementing combat subsystems:
- elemental conflict scope and final interaction matrix;
- interaction vs resistance order, magnitudes, caps and cycles;
- control categories and tenacity formulas;
- synergy scope, counting, compatibility, soft caps and explain trace.

Before implementing monster generation:
- modifier taxonomy, budgets for numeric and mechanical effects, compatibility/exclusions, spawn context, visual communication and vanilla AI integration.

Before implementing rebalance:
- change request persistence, permissions, preview, approval, audit, rollback and storage discovery/migration coverage.

## 20. Recommended reading order

1. [DECISIONS.md](DECISIONS.md) — confirmed decisions, baseline and open questions.
2. [SPEC.md](SPEC.md) — functional game rules.
3. [ITEM_INSTANCE_GENERATION_MODEL.md](ITEM_INSTANCE_GENERATION_MODEL.md) — per-item identity and generation details.
4. [ITEM_INSTANCE_STATE.md](ITEM_INSTANCE_STATE.md) — persistence, Data Components, lifecycle and migration.
5. [BALANCE_RULES_AND_REBALANCE.md](BALANCE_RULES_AND_REBALANCE.md) — typed stats, Formula Engine/Resolver and rebalance.
6. [FORMULA_ENGINE.md](FORMULA_ENGINE.md) and [BALANCE.md](BALANCE.md) — math and combat.
7. [MONSTERS.md](MONSTERS.md) and [ENTITY_MODEL.md](ENTITY_MODEL.md) — creature model and modifiers.
8. [ROADMAP.md](ROADMAP.md), [TESTING.md](TESTING.md), [VERIFICATION.md](VERIFICATION.md) — implementation sequence and evidence.

---


## Post-merge status — PR #55

This document is part of main after PR #55 merge commit `d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1`. PR #55 changed documentation only. No runtime source, build configuration or verification evidence was added by that merge. GitHub reports no check runs/status entries for the merge commit; no CI success is claimed. See [VERIFICATION.md](VERIFICATION.md) and [TESTING.md](TESTING.md) for the exact existing local evidence and its boundaries.


## Current repository checkpoint — PR #56

This design document is included in `main` at `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74` after PR #56. PR #56 changed documentation only; it did not implement any system described here. No fresh build, unit test, GameTest or runtime smoke was run after this merge. The implementation/evidence boundary remains defined by VERIFICATION.md and TESTING.md.


## Source-audit reconciliation — PR #57 (2026-12-30)

The current repository baseline is `405e1a1fc620d32b50d82ca51eac084545a72128`; see [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md) for a read-only source audit. The key implementation boundary is D-092: individualized RPG instances must have ItemStack count 1 and distinct instances must never merge, even when all other properties match. The current Item Instance State v1 prototype has no Instance ID and its existing stack/split/merge behavior is not enforcement of D-092. It must be treated as legacy prototype behavior until the M1 identity schema and all lifecycle boundaries are implemented and tested. No RPG systems described in this document were implemented by PR #57.
