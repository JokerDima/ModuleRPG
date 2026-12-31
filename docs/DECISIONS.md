# ModuleRPG — журнал решений

**Статус:** Draft 0.2 — baseline для независимого ревью. Решения ниже не означают, что соответствующая механика реализована.

Статусы:
- **Подтверждено** — прямо согласовано пользователем.
- **Baseline** — рекомендуемое техническое решение для согласования/прототипа.
- **Открыто** — требуется дополнительное решение, тест или прототип.

## Подтверждено

| ID | Решение |
|---|---|
| D-001 | Целевая платформа: Minecraft 26.4.1 + NeoForge 26.4.1.5-beta. |
| D-002 | Java toolchain 25, Gradle Wrapper 9.2.1, ModDevGradle 2.0.151 по текущему проекту. |
| D-003 | Слои: RPG Core, RPG Modules, необязательные Integrations. |
| D-004 | Core работает без необязательных интеграций; адаптеры подключаются при наличии внешнего мода. |
| D-005 | Игровые правила сервер-авторитетны. В одиночной игре их исполняет Integrated Server, в мультиплеере — Dedicated Server; это один и тот же серверный gameplay path. Клиент отвечает за ввод, UI и отображение синхронизированного состояния, но не является источником истины и не присылает готовые результаты игровых изменений. |
| D-006 | Автоклассификация предметов, существ и зачарований обязательна; неизвестные результаты идут в review-list. |
| D-007 | Классификация многоролевая; топор может быть инструментом и оружием, не теряя добывающую функцию. |
| D-008 | Обычные редкости: Обычный, Необычный, Редкий, Мифический, Легендарный. Волшебный предмет — отдельная категория с собственным пулом аффиксов/суффиксов и расходом маны при применении магических свойств; не является ступенью обычной редкости. Волшебный совместим с Уникальным; Уникальность возможна начиная с Редкой обычной редкости. |
| D-009 | Уникальные предметы имеют собственную идентичность; могут быть одиночными или частью явно созданного уникального комплекта. |
| D-010 | Рунный — самостоятельная редкость и путь развития через руны/сокеты; не получает обычные аффиксы/суффиксы, не является Волшебным и не может быть Уникальным. Параметры слотов уточнены в D-110. |
| D-011 | Зачарования самостоятельны; совпадающие бонусы могут складываться, если автор явно не запретил. |
| D-012 | Неопознанность скрывает информацию, но не реальные свойства и износ. |
| D-013 | Запечатанный предмет не использует RPG-свойства; игрок не получает подсказку о причине. Админская диагностика может показывать печать. |
| D-014 | Повреждённый предмет после основной прочности может иметь отдельный ресурс последнего шанса; обычный ремонт не предполагается. |
| D-015 | Предметы могут быть выше максимального уровня игрока; дроп существа ориентируется на уровень источника. |
| D-016 | Уровень предмета и мастерство — независимые шкалы. |
| D-017 | Выносливость — характеристика, стамина — расходуемый ресурс; прочность предмета не зависит от Выносливости. |
| D-018 | Каналы урона: физический и магический; физический не делится на рубящий/колющий/дробящий. |
| D-019 | В массовой атаке основная цель получает полный урон, дополнительные — доли исходного удара. |
| D-020 | Энергия — усилитель помеченных эффектов, не стихия; Хаос — тип урона с отдельным правилом резиста; Потусторонняя энергия — механизм стоимости. |
| D-021 | Кровь по умолчанию физическая; магические варианты допустимы. |
| D-022 | Вода и лёд — одна группа. |
| D-023 | Свет/Тьма — парная система со стартовым балансом 50/50; развитие одного ослабляет другое; в защите есть противоположная уязвимость. Формула открыта. |
| D-024 | Отрицательный урон и проклятие инверсии исключены; физический урон не ниже нуля. |
| D-025 | Core поддерживает произвольное число деревьев развития; классы/навыки/профессии регистрируются модулями. |
| D-026 | Пресеты Легко/Нормально/Сложно; Сложно — эталон; другие облегчают условия игроку; пресеты не отключают системы. |
| D-027 | Сложность не должна строиться на искусственном раздувании HP; сильные билды и эндгейм допустимы. |
| D-028 | Иерархия сетов: Класс → Группа → Ветка → Поколение → предметы. |
| D-029 | Старшие поколения наследуют младшие только внутри своей ветки; младшие не считаются старшими. |
| D-030 | Размер сета определяет автор; шесть — базовая модель четырёх частей брони и двух рук, не лимит. |
| D-031 | В сет засчитываются только экипированные предметы, не инвентарь. |
| D-032 | Один физический предмет = одна часть сета, даже если занимает две руки/несколько слотов. |
| D-033 | Сетовые бонусы могут добавлять эффекты, взаимодействия и менять навыки, а не только повышать статы. |
| D-034 | Русский — основной язык проверки; английский обязателен. |
| D-035 | Вычисления должны быть детерминированными и объяснимыми по источникам; формулы должны быть изменяемы данными/настройками. |
| D-036 | Конверсия переносит долю исходного пакета и по умолчанию сохраняет общий объём; эффективность усиливает долю конверсии. |
| D-037 | Положительные модификаторы атакующего применяются перед отрицательными. |
| D-038 | Автосканер не перезаписывает ручные профили; generated и overrides разделены. |
| D-039 | RPG Character ID отделён от Minecraft player UUID; переносимый экспорт предусмотрен архитектурно. |
| D-040 | Уровень предмета и скрытая шкала мастерства — две независимые шкалы. Пассивный рост уровня от использования по умолчанию ограничен +2; если предмет получает Mastery, число её ступеней генерируется индивидуально из настраиваемого min..max при создании экземпляра. Заполнение ступеней не меняет параметры предмета. Обе шкалы настраиваются и приостанавливаются, пока предмет неопознан. |
| D-041 | Базовый баланс ориентируется на сложный режим: опасность должна быть реальной и для игрока, и для монстров; нельзя делать сложность преимущественно через HP-губки. |
| D-042 | Лут существ ориентируется на уровень существа; обычный лут из сундуков — на игрока, которому он предназначен/который находится рядом; крафт по умолчанию даёт обычный предмет 1 уровня. |
| D-043 | Биомная аффинность повышает/понижает веса тематических аффиксов; базовый ориентир усиления шанса — +30%, с индивидуальными весами по словам и биомам. |
| D-044 | Две шкалы прогрессии предмета не продвигаются до опознания; реальные свойства и износ предмета при этом продолжают действовать. |
| D-045 | Ветки сетов одного класса не смешиваются автоматически; смешивание поколений допускается внутри одной ветки по правилам evaluator. |
| D-046 | Формулы и баланс должны проверяться в совокупности: персонаж/билд против профиля существа в контексте сложности и условий боя. Отдельные тесты предметов не заменяют сценарные тесты. |
| D-047 | Мастерство предмета может продолжать расти независимо от максимального уровня персонажа. |

## Рекомендуемый baseline (требует ревью/прототипа)

| ID | Предложение |
|---|---|
| B-001 (исторический baseline, уточнён D-074—D-082) | Первоначальная модель декларативных формул с именованными стадиями. Не использовать как актуальное ограничение структуры или порядка формулы: текущие правила — типизированное дерево выражений, вложенность/скобки и свободный порядок стадий; набор математических операций контролируется Core. |
| B-002 | Increased/reduced группируются аддитивно; more/less применяются отдельными множителями, если формула не задаёт иное. |
| B-003 | Игроки и существа используют общие вычислительные и боевые контракты, где это оправдано; AI и телеграфирование атак учитываются отдельно. |
| B-004 | Полный explain trace формируется по запросу диагностики; runtime использует кэшируемые значения и сокращённый путь. |
| B-005 | Тестовый стенд сравнивает TTK, выживаемость, число попаданий, вклад типов урона/защиты и расход ресурсов. |
| B-006 | Источники данных имеют приоритеты и field-level merge; серверный override — верхний слой. |

## Открытые вопросы

| ID | Вопрос |
|---|---|
| Q-001 | Числовые коэффициенты, кривые роста, rarity factors, word multipliers и caps для каждой характеристики. |
| Q-002 | Точные формулы брони/резистов/блока/уклонения/щита/критов/Poise и исключения из baseline pipeline. |
| Q-003 | Математическая модель абсолютной силы/долей Света и Тьмы. |
| Q-004 | Состав сопротивлений и точная формула защиты от Хаоса, включая отрицательные резисты. |
| Q-005 | Распределение общего бюджета сопротивлений и отдельные бонусы. |
| Q-006 | Кривая XP и темп двух шкал предмета, анти-фарм, требования и штрафы эффективности. |
| Q-007 | Что происходит после заполнения последней ступени Mastery: отдельная награда/способность, пробуждение, ритуал или иное событие. Само накопление ступеней не повышает параметры предмета. |
| Q-008 | Количество аффиксов/суффиксов по редкости, caps и правила семейств. |
| Q-009 | Оставшиеся правила отображения сочетаний Magic/Rune/Unique и правила уникальных сетов. Базовая совместимость: Magical + Unique разрешено; Runic несовместим с обоими. |
| Q-010 | Переход в Echo, свойства и восстановление; связь Echo с last-stand durability. |
| Q-011 | Пороги сетов, full-set бонусы, mixed-tier rules и кривая ценности поколений. |
| Q-012 | Детальная schema для merge массивов, remove/disable и конфликтов равного приоритета. |
| Q-013 | Точные поля JSON и окончательные пути generated/overrides/review после прототипа M0. |
| Q-014 | Таблицы лута, шансы редкостей/неопознанности и точные контекстные веса. |
| Q-015 | Связь стихийных сопротивлений и эффективности лечения. |
| Q-016 | Точные границы HUD, upgrades, classes/skills и других модулей. |
| Q-017 | Переносимые поля каждого модуля и политика импорта при несовпадении модов/версий. |
| Q-018 | Нужен ли защищённый одноразовый перенос персонажа между автономными мирами (anti-duplication). |
| Q-019 | Финальная схема формульных JSON, UI настройки, единицы измерения и расширяемые операции API. |
| Q-020 | Контрольные профили игрока/монстров, целевые диапазоны TTK и метрики сложности. |
| Q-021 | Точная игровая семантика и единицы `base_damage` и `attack_speed` текущего ItemRpgProfile, включая связь с vanilla attributes и будущим combat pipeline. |



## Дополнительный рекомендуемый baseline по M0 Data Pipeline

- **B-010:** Источники разделяются на declarative sources (Built-in, explicit Owner Mod profiles, Datapack), derived outputs (Scanner observations, Generated, indexes/cache), human decisions (Overrides, Review decisions) и runtime/presentation settings. Это разные измерения, а не один неразличимый линейный список.
- **B-011:** Scanner read-only относительно данных других модов и никогда не изменяет Overrides. Review candidate не влияет на gameplay до явного принятия; Generated допускается к runtime только по явно заданной classification policy.
- **B-012:** Штатная datapack pack priority Minecraft сохраняется. Собственный field-level patch в M0 в первую очередь применяется на границе базовый профиль → server/world Override; универсальный cross-source merge не вводится без доказанной необходимости.
- **B-013:** Сам факт владения registry entry не даёт Owner Mod автоматического приоритета над Built-in. Provider contract должен явно различать регистрацию объекта, профиль и интеграцию.
- **B-014:** Изменяемые Overrides, Generated, Review и world/server settings изолируются по конкретному world/server scope. Integrated server и dedicated server authoritative; client-local settings не задают gameplay.
- **B-015:** Runtime читает immutable snapshot; новая версия публикуется атомарно. Неуспешная сборка сохраняет совместимый last-known-good; in-memory publication и disk persistence тестируются отдельно.
- **B-016:** Provenance разделяется на компактные runtime metadata и расширенный diagnostic index/trace; provenance объясняет источник, но не является механизмом авторизации.
- **B-017:** Конкретные Minecraft/NeoForge API, lifecycle events, storage classes, payload limits и GameTest model считаются подтверждёнными только после проверки exact target version и компилируемого прототипа.

- **B-018:** Для Scanner/snapshot builder в NeoForge 26.4.1.5-beta использовать server reload lifecycle через retained `SimplePreparableReloadListener` и `ListenerKey`; `ServerAboutToStartEvent` вызывается до загрузки серверных данных и не является точкой готовности. Если snapshot читает Data Maps, финальное объединение выполнять после `DataMapLoader.apply` в `TagsUpdatedEvent.ServerDataLoad` на `EventPriority.LOWEST`; простая dependency от `NeoForgeReloadListeners.DATA_MAPS` не гарантирует, что maps уже применены.
- **B-019:** Для профилей, прикреплённых к существующим registry entries, рассматривать Data Maps. Для самостоятельных datapack definitions выбирать `worldRegistry` только если достаточно загрузки при старте мира; `reloadableRegistry` — если требуется `/reload`. Учитывать, что reloadable registry не имеет встроенной registry sync и synced Data Maps для него запрещены; клиент получает projection через custom payload.
- **B-020:** Общие данные активного save хранить в server-save scope через `MinecraftServer#getDataStorage`; dimension-specific data — через `ServerLevel#getDataStorage`. ItemStack instance state использовать через Data Components; Player/Entity/Chunk/BlockEntity state — через подходящие attachments. Большой профильный каталог не помещать в SavedData без измерения объёма.
- **B-021:** GameTest в 26.4 использует registries `test_instance`/`test_environment`, но NeoForge Test Framework сохраняет code-first API (`@TestHolder`, `@GameTest`, `DynamicTest#onGameTest`). Конфигурация `gameTestServer` в build.gradle не считается доказательством запуска тестов.
- **B-022:** Minecraft registry object ID и самостоятельный RPG Definition ID — разные смысловые пространства. Текущий Item Data Map профиль адресуется registry ID предмета; отдельный Definition ID для него не синтезируется. Внутренние field IDs стабильны и не локализуются.
- **B-023:** `schema_version` требуется для ModuleRPG-owned persistent formats и форматов с собственной миграцией, но не добавляется механически в каждую запись/текущий NeoForge Item Data Map JSON. Для Data Map codec compatibility действует контракт кода/релиза ModuleRPG; неизвестная будущая persistent schema не перезаписывается.
- **B-024:** Runtime-модели типизированы и имеют явные Codec; универсальный `Map<String, Object>` не используется как runtime-модель. Decode/type, structural, semantic validation и advisory diagnostics разделяются.
- **B-025:** Provenance указывается только при наличии достоверных данных об источнике. Если API предоставляет только effective Data Map value, ModuleRPG не угадывает pack/source по namespace, filename или порядку обхода.
- **B-026:** Diagnostic code и severity — стабильные машинные поля; локализованный текст и display labels не являются идентификаторами.


## Исторические числовые предложения — не утверждены

Не считать окончательными без отдельного подтверждения и/или измерений: +3 очка характеристик за уровень; коэффициенты характеристик; проценты Easy/Normal/Hard; конкретные rarity factors; точные шансы сетов/неопознанности; коэффициенты биомного резонанса кроме базового ориентира +30%; таблицы аффиксов; формулы Poise/критов/брони; точные штрафы экипировки; конкретные диапазоны mastery XP.

## История

- 2026-12-27 — первичный аудит каркаса и проектной документации.
- 2026-12-27 — сверка с историческим планировочным материалом; восстановлено решение о двух независимых шкалах предмета, уточнены лут, биомные веса, сложность и сетовые ветки.
- 2026-12-27 — добавлен data-driven Formula Engine и комплексная методика баланса как baseline для независимого ревью.
- 2026-12-28 — уточнены бюджеты характеристик существ, полная оплата магических атак, единый player/creature mana-gating и правила конверсии; добавлены regression requirements.\n- 2026-12-28 — локально подтверждены clean build и runClient на Java 25; это техническая проверка bootstrap, не подтверждение реализации RPG runtime.


## Дополнительные решения после обсуждения модели сущностей

- **D-048:** Игрок, существо и предмет — самостоятельные сущности с общими Core-контрактами, но разными definition/instance lifecycle и полями.
- **D-049:** Серверные глобальные настройки авторитетны; scope и политика применения изменений должны быть явными.
- **D-050:** Изменение глобальной формулы не переписывает автоматически persistent facts и историю экземпляров; derived values пересчитываются по объявленной политике.
- **D-051:** Автоклассификация существ различает hostile/friendly/neutral/special/unknown; категория не равна раритету.
- **D-052:** Раритет существ: Обычный, Странный, Редкий, Мифический, Легендарный.
- **D-053:** Boss, Elite, Enchanted/Волшебный и Chimera/Химера — независимые traits поверх раритета; сочетания требуют budgets и compatibility rules.
- **D-054:** Волшебный trait сам по себе не означает ману/заклинания; тематические аффиксы могут добавлять стихийные/контактные эффекты без mana cost. Это правило о trait/эффектах не отменяет отдельное правило D-111 для предметов категории Волшебный.
- **D-055:** Потенциал предмета — расходуемый ограниченный ресурс улучшений; качество — отдельный параметр экземпляра.
- **D-056:** Formula Builder имеет GUI и текстовое представление одной конфигурационной модели; команды дублируют ключевые операции GUI.
- **D-057:** Подсказки параметров показывают назначение, источник, входы/выходы, формирование итога и explain trace.
- **D-058:** On-hit эффекты применяются после подтверждения успешного попадания/прохождения стадии уклонения; уклонённая атака не запускает эффекты попадания, хотя стоимость попытки может быть потрачена.
- **D-059:** Core предоставляет универсальные прогрессивные шкалы и хранит заполнение/число завершённых циклов; внешний мод определяет награду за циклы.
- **D-060:** Unit, GameTests, integration и scenario/regression tests являются частью архитектуры; runner использует production calculation logic.
- **D-061:** GUI, текстовые файлы и команды используют единую конфигурационную модель; применение через draft, validation, diff/preview и rollback.

## Решения по бюджету характеристик существ и магическим атакам

- **D-062:** Раритет существа увеличивает распределяемый бюджет характеристик, а не напрямую умножает здоровье/общий урон.
- **D-063:** Базовые характеристики бюджета существа — Сила и Ловкость; Выносливость условно включается только при реализации связанных механик усталости и критического урона в состоянии усталости. Её точное влияние фиксируется отдельно.
- **D-064:** Магия и мана не обязательны для обычного существа; они появляются только через профиль, trait или модификаторы, если существо использует магические механики.
- **D-065:** Смешанная атака содержит независимые физические и магические компоненты. Физическая часть не требует маны; магическая часть требует достаточной оплаты. Если доступной маны меньше полной стоимости магической части, она не выполняется; частичная оплата/пропорциональный урон запрещены. Стоимость списывается только при полной оплате. Физическая часть сохраняется. Правило едино для игрока и существа.
- **D-066:** Конверсия типа/доли урона и стоимость маны — независимые операции и должны диагностироваться отдельно.
- **D-067:** Элементальные профили могут сочетать сопротивление собственной стихии, стихийную конверсию атак, ману и регенерацию; численные значения остаются настраиваемыми.
- **D-068:** Здоровье не получает скрытого бонуса только от раритета; оно формируется базовым профилем, характеристиками, экипировкой и явными модификаторами.
- **D-069:** Существа могут использовать экипировку; её вклад рассчитывается отдельно от собственных характеристик существа.
- **D-070:** Раритет расширяет допустимое количество/сложность аффиксов и суффиксов. Модификаторы могут быть положительными, отрицательными или смешанными, в том числе вредить самому существу.

- **D-071:** Оплата магического компонента атомарна: при нехватке маны магический компонент полностью пропускается, частичного урона и частичного списания ресурса нет.
- **D-072:** Магический gating общий для игрока и существа; физический компонент смешанной атаки не зависит от доступности маны.
- **D-073:** Сконвертированная в магический тип доля не возвращается в физический урон, если магический компонент не прошёл проверку полной стоимости; остаётся только несконвертированная физическая доля.


## Решения по Formula Engine и Formula Builder

- **D-074:** Formula Engine использует типизированные декларативные деревья выражений; вложенные выражения и произвольные скобочные группировки разрешены, а внутренние ID не зависят от локализации.
- **D-075:** Автор формулы свободно определяет порядок крупных стадий и выражений. Core не навязывает единый универсальный порядок; обязательные типовые, контрактные и числовые проверки остаются неизменяемыми.
- **D-076:** Набор математических операций контролируется ModuleRPG Core. Сторонние авторы не регистрируют произвольные новые математические операции через публичный API; JSON не исполняет произвольный код.
- **D-077:** Игровые определения (включая новые стихии/характеристики) расширяются в пределах контролируемой таксономии Core и собираются из поддерживаемых типов и свойств. Formula Builder динамически показывает совместимые возможности определения.
- **D-078:** Formula Builder разделяет совместимые блоки, рекомендуемые блоки и допустимые, но нерекомендуемые блоки. Семантически подозрительные, но технически допустимые выражения получают предупреждения, а не автоматический запрет.
- **D-079:** Обязательная безопасность вычислений находится в Core и не отключается авторами: защита от деления на ноль, NaN/Infinity, переполнений, несовместимых размерностей, циклов и чрезмерной вычислительной сложности; ошибки изолируются и не сохраняются как persistent facts.
- **D-080:** Конфигурации формул проходят валидацию и атомарную публикацию; при неуспехе сохраняется предыдущий корректный snapshot. Изменение формулы не переписывает автоматически persistent facts/историю экземпляров.
- **D-081:** RU — основная локализация Formula Builder, EN — обязательная базовая; сторонние переводы подключаются языковыми файлами. Стабильные ID (например, base_damage) не переводятся.
- **D-082:** Formula Builder и runtime используют одну модель выражений и один вычислительный/валидационный контракт; GUI не реализует отдельную математику.

## Дополнительный рекомендуемый baseline

- **B-007:** Валидацию разделять на обязательные блокирующие проверки Core, семантические предупреждения и рекомендации баланса. Рекомендации не изменяют формулу и могут обновляться независимо.
- **B-008:** Ограничивать глубину дерева, число узлов/ссылок и объём входных данных; не поддерживать пользовательские циклы/неограниченное исполнение. Использовать безопасные числовые операции и явную fallback-политику для runtime-ошибок.
- **B-009:** Формировать полный explain trace по запросу автора/администратора; в runtime использовать оптимизированный путь и кэширование там, где оно не нарушает детерминизм.


## Решения по каталогу Item Profiles

- **D-083:** Runtime Item Profile Catalog строится по всем зарегистрированным предметам, но включает только записи с явным ModuleRPG Item Data Map profile. Отсутствие профиля означает отсутствие записи в RPG snapshot, а не автоматическую классификацию или генерацию.
- **D-084:** Порядок записей Item Profile Catalog детерминирован namespaced registry ID; immutable snapshot должен сохранять этот порядок для воспроизводимой диагностики и потребителей. Каталог остаётся scoped к экземпляру сервера.


## Дополнительный рекомендуемый baseline по типизированным Definition IDs и диагностике

| ID | Предложение |
|---|---|
| B-027 | RPG Definition ID и Minecraft registry object ID представлены разными Java value types, даже если используют один underlying namespaced Identifier. |
| B-028 | Definition validation отделена от decode и получает registry resolver/context извне; pure validator не обращается к глобальному Minecraft registry. |
| B-029 | Diagnostic code/severity/definition ID/field path — машинные поля; localized message text хранится отдельно и не влияет на идентичность диагностики. |

Эти baseline конкретизируются PR #26 и требуют дальнейшего подтверждения через тесты и ревью; они не означают, что полный Data Pipeline реализован.


## Дополнительный рекомендуемый baseline по Item Instance State (2026-12-28)

| ID | Предложение |
|---|---|
| B-030 | ItemStack и уникальный физический экземпляр — разные понятия. Сам факт наличия RPG state не означает уникальную идентичность одного предмета. |
| B-031 | Для обычного RPG state на ItemStack использовать vanilla Data Components с типизированным persistent Codec; exact API подтвердить компилируемым прототипом на целевой версии. |
| B-032 | Не назначать обязательный UUID каждому ItemStack. Unique Item Identity вводить только для конкретной функции с определёнными правилами copy/split/merge, дубликатов, save/load и transfer. |
| B-033 | Если операция меняет только один предмет в стеке, сначала изолировать ItemStack count=1, затем менять его state. |
| B-034 | Persistent facts отделены от Definition/Profile и Derived values; vanilla durability и другие существующие vanilla components не дублируются без отдельной причины. |
| B-035 | ModuleRPG-owned persistent state имеет schema version и migration policy; неизвестная более новая версия не должна автоматически переписываться старой версией. |
| B-036 | Сервер авторитетен для изменений persistent RPG state; клиентская projection не является источником истины. |

Эти пункты — инженерные baseline для ревью, а не прямые пользовательские решения и не реализованные механики. Подробный контракт, lifecycle matrix и открытые вопросы находятся в [ITEM_INSTANCE_STATE.md](ITEM_INSTANCE_STATE.md).

### Открытые вопросы Item Instance State

- Q-022: нужна ли отдельным механикам Unique Item Identity и серверный registry уникальных предметов?
- Q-023: какие поля входят в минимальную production schema Item Instance State?
- Q-024: какие предметы обязаны быть non-stackable и кто задаёт эту политику?
- Q-025: как сохранять/изолировать unknown future schema и raw payload при Codec failure?
- Q-026: какие crafting/repair/upgrade операции наследуют, сбрасывают или изменяют отдельные поля?


## Подтверждено для первого вертикального среза Data Pipeline

| ID | Решение |
|---|---|
| D-048 | Первый полный вертикальный срез Data Pipeline — world-scoped Item Profile Overrides поверх effective NeoForge Item Data Maps. Файл принадлежит сохранению мира и имеет schema version 1. |
| D-049 | В v1 patch изменяет только существующий base ItemRpgProfile; отсутствующее поле наследуется, null запрещён, пустой patch отклоняется. Создание профиля, disable и tombstone semantics не входят в v1. |
| D-050 | Ошибки структуры документа (malformed JSON, duplicate keys, unknown root fields, unsupported schema version) сохраняют LKG snapshot целиком; ошибки отдельной записи изолируются и диагностируются без блокировки остальных корректных записей. |


## PR #52 — implementation baseline (historical; merged and verified as recorded above)

The current implementation branch introduces a server-generation-scoped Item Definition catalog loaded from `data/<namespace>/modulerpg/item_definitions/<path>.json`. Its resource-derived Definition ID must equal the JSON `id`; the existing typed Codec and validator are reused. The catalog remains separate from Item Profile snapshots, and multiple Definition IDs may point to one Minecraft item. Invalid individual resources are diagnosed and isolated. This is an implementation baseline pending local compile/runtime review, not a finalized project-wide source-precedence decision.

## DECISION BASELINE — RPG Item Instance Identity & Generation (2026-12-30)

**Статус:** согласованное направление архитектуры; детали сериализованной schema и runtime API остаются открытыми.

1. RPG Definition назначается конкретному ItemStack, а не только Minecraft Item ID. Один Minecraft Item может представлять разные RPG-предметы.
2. Каждый RPG Item Instance имеет отдельный стабильный Instance ID и Definition ID. Уникальность ID не равна гарантии неповторяющихся характеристик.
3. Генерация и хранение фактов экземпляра отделены от вычисления Effective Stats.
4. Для числовых характеристик применяется единый typed generation mechanism с выбираемой на уровне параметра стратегией: CENTERED_RANGE, FIXED_RANGE или RANGE_OFFSET.
5. Generation range, stored stat interval и combat roll range — разные понятия и не должны смешиваться.
6. Поддерживаются концептуально multiplicative, flat additive и relative/percentage modifiers; их порядок, домены и caps должны быть определены явно.
7. Диапазоны редкостей могут пересекаться; редкость не гарантирует превосходство по каждой отдельной базовой характеристике.
8. Сгенерированные значения сохраняются; Seed/provenance не являются единственным источником истины. Изменение конфигурации/алгоритма не меняет существующие экземпляры автоматически.
9. До расширения Item Instance State schema v1 обязательны migration и unknown-schema recovery design.

Подробный контракт и ограничения: [ITEM_INSTANCE_GENERATION_MODEL.md](ITEM_INSTANCE_GENERATION_MODEL.md). Этот baseline не утверждает конкретный баланс, боевые формулы или готовую реализацию.


## Data-driven stats and balance changes — 2026-12-30

### Подтверждённое направление

- **D-085:** Фундаментальная механика отделяется от конкретной характеристики/эффекта. Например, общая механика physical-to-magic conversion переиспользуется конкретными характеристиками physical-to-fire conversion и physical-to-water conversion; конкретные параметры ссылаются на общий механизм и задают типизированные source/target channels и значения.
- **D-086:** Итоговые характеристики RPG Item Instance являются производными результатами вычисления по сохранённым индивидуальным generated facts и применимым правилам. Сохранённые факты генерации не должны случайно перегенерироваться при reload/restart; derived values пересчитываются при изменении применимых правил.
- **D-087 (superseded by D-115):** Изменение баланса применяется ко всем существующим RPG Item Instances и всем будущим генерациям. Выбора scope нет.
- **D-088:** Игровые определения типов урона, фундаментальных механик, характеристик, эффектов/статусов, действий/триггеров, редкостей, аффиксов/суффиксов и формул должны быть data-driven и ссылаться через устойчивые namespaced IDs. Логический словарь игровых терминов/слов допускается как отдельный каталог, если он нужен механикам; отображаемые названия и описания локализуются отдельно. «Таблицы» — логическая модель данных, не требование SQL/отдельной DB.

### Рекомендуемый baseline (ещё требует runtime-прототипа)

- **B-037:** Типизированный Stat Resolver вычисляет effective stats из persisted generated facts и immutable rules snapshot. Формулы образуют валидируемый граф зависимостей; изменение узла пересчитывает его downstream-зависимости, а независимые параметры остаются неизменными.
- **B-038:** Ограниченный derived-result cache с rules revision/invalidation используется только после корректной реализации resolver и подтверждения профилированием. Cache не является источником истины; explain trace формируется по запросу.
- **B-039 (superseded by D-115):** Rebalance workflow must apply balance changes globally to all existing and future RPG items. Do not assume formula-version pinning, automatic per-item history, or rollback support inside Item Instance state; world backup and restore are administrator responsibilities.

### Открытые вопросы

- **Q-028:** Какие изменения требуют миграции persisted facts, а какие достаточно пересчитать динамически; как покрыть offline inventories, containers, entities и mod-owned storage.
- **Q-029:** Формат и физическое размещение catalogs/change requests, permissions, preview, approval, rollback и частичные migration recovery.
- **Q-030:** Полный typed schema для mechanics, stats, effects/statuses/actions, rarities, affixes и formulas; правила единиц, округления, интервалов и циклов.

Полный проектный контракт: [BALANCE_RULES_AND_REBALANCE.md](BALANCE_RULES_AND_REBALANCE.md). Runtime не реализован.


## Architecture audit corrections — 2026-12-30

### Подтверждённые направления (не runtime)

- **D-089:** Для каждого индивидуализированного RPG Item Instance требуется собственная стабильная identity. Это не определяет автоматически поведение ItemStack count > 1; stack/split/merge/copy lifecycle остаётся открытым и блокирует schema implementation.
- **B-040:** Для процентной conversion рекомендуемый baseline — перераспределять долю source damage в target channel, а не дублировать её. Точный порядок нескольких conversions, caps, cycles, rounding и взаимодействие с mitigation требуют отдельного контракта.

### Рекомендуемый baseline

- **B-041:** Для индивидуализированных RPG предметов count 1/non-stackable — простейшая безопасная модель identity; альтернативная per-unit state collection в одном stack возможна, но требует более сложной split/merge реализации. Не выбирать без пользовательского решения.
- **B-042:** Vocabulary/display names должны использовать стабильные IDs плюс обычные localization resources; отдельный runtime vocabulary catalog создавать только при функциональной необходимости.
- **B-043:** Cache применять только к bounded derived results после профилирования; не кешировать произвольные attacker/target/environment-dependent результаты без строгой context key/invalidation model.
- **B-044:** Stat/Definition Resolver должен переиспользовать Formula Engine как единый evaluator; Resolver отвечает за разрешение Definition/Instance inputs и dependency graph, но не создаёт второй formula language/runtime.
- **B-045 (superseded by D-115):** Generation-definition, formula/rules and persisted schema/semantic changes may require different technical mechanisms, but every balance change has global scope and applies to all existing and future RPG items.

### Открытые вопросы

- **Q-031:** **Закрыт решением D-092:** индивидуализированный RPG Item Instance всегда имеет `ItemStack count = 1`; разные экземпляры не стакаются даже при полностью совпадающих параметрах. Обычные неиндивидуализированные предметы сохраняют штатную стакуемость.
- **Q-032:** Definition/Profile/Instance responsibility: как минимальный ItemRpgProfile участвует в будущей generated RPG item model.
- **Q-034:** Conversion allocation, priority, multiple targets, cap, cycles, flat vs percentage, rounding и combat stage order.
- **Q-035:** Catalog schemas/physical sources, Effect vs Status, Action vs Trigger и source precedence.
- **Q-036:** Rebalance request persistence, admin permissions, preview, approval, audit, rollback и полное обнаружение ItemStack storage.
- **Q-037:** Formula Engine references to stat outputs and dependency graph integration.

Подробный аудит: [ARCHITECTURE_REVIEW_2026-12-30.md](ARCHITECTURE_REVIEW_2026-12-30.md).


## Подтверждённое решение — 2026-12-30

| ID | Решение |
|---|---|
| D-092 | Индивидуализированный RPG Item Instance всегда занимает отдельный `ItemStack` с `count = 1`. Разные экземпляры никогда не объединяются в один стак, даже если их Definition, generated facts, rarity, affixes и effective stats совпадают. Совпадение характеристик не означает тождество Instance ID. Обычные ItemStack без индивидуальной RPG identity сохраняют обычные правила stackability. Перемещение и save/load сохраняют тот же Instance ID; создание нового экземпляра/намеренного клона создаёт новый ID. Split/merge между индивидуализированными экземплярами не допускаются. |


## Consolidated RPG system decisions and open questions — 2026-12-30

### Confirmed directions

| ID | Decision / direction |
|---|---|
| D-093 | Item Level, Rarity and Quality are independent axes. Item Level and Rarity may use different per-stat policies; neither should be collapsed into one scalar or assumed to monotonically dominate every stat. Quality remains a separate axis where enabled. |
| D-094 | Mastery is a hidden item-specific potential/progression direction. Potential and any generated threshold are fixed at Instance creation; identification never rerolls them. Meaningful-use validation and anti-farm rules are required. Ownership/transfer semantics remain open. |
| D-095 | Identification has a basic and a deep information tier. Both reveal existing facts only and must not mutate or reroll generated state. Basic identification reveals practical item identity and ordinary properties; deep identification reveals hidden properties including Mastery potential/progress where applicable. Knowledge scope/storage remain open. |
| D-096 | Item Level progression should remain available to eligible items. Initial configurable cap direction is Player Level plus a default allowance of 2 levels; this is not a strict Item Level <= Player Level rule. Exact cap timing and penalty formulas remain open. |
| D-097 | Echo appearance chance and Echo power retention are separate parameters. Echo is at most one selected residual property/power fragment, not a copy of the complete item. A deliberate ritual path must enforce at most one attempt per source Instance ID. |
| D-098 | Elemental Interaction is distinct from Elemental Resistance. Light/Dark are conflicting directions, but the scope of exclusivity is unresolved. The proposed Fire/Water/Nature/Air relationship matrix is provisional and must not be treated as final balance. |
| D-099 | A shared Control Resistance/Tenacity stat may cover multiple control effects, but typed control categories can have different coefficients and rules. High resistance or immunity may be category-specific; blanket immunity to all control is not implied. |
| D-100 | Affix/suffix synergies are a valid design direction across one item, equipped items and active effects/skills, but must have explicit source counting, compatibility, caps/soft caps and explainability to prevent unbounded scaling. |
| D-101 | Passive Item Level progression is intended to be predictable and deterministic; Mutagens are the player-choice/experimental path. Mastery and Echo have distinct roles and must not be collapsed into the same upgrade mechanic. |
| D-102 | Monster modifier generation is a separate subsystem from Item Instance State. It may reuse Core primitives and typed mechanics but requires its own context, compatibility, budget, lifecycle and presentation rules. |

### Recommended baseline

| ID | Baseline |
|---|---|
| B-046 | Monster Modifier Budget must account for mechanical impact (CC, summon, healing, immunity, resource drain), not only numeric stat totals. |
| B-047 | Elemental interactions, control categories and affix synergies should be represented as typed rules with stable namespaced IDs, explicit ordering/stacking and diagnostics, not name-based hardcoded conditionals. |
| B-048 | Identification should be modeled as a knowledge/projection layer over immutable item facts; player-specific knowledge should not require duplicating or mutating the authoritative generated item payload. The final persistence model remains open. |
| B-049 | Echo creation and salvage should be modeled as explicit, idempotent item operations with provenance and a durable one-attempt guard keyed by source Instance ID. |
| B-050 | Monster generation should extend existing Minecraft entity behavior through narrow adapters/events where possible rather than replacing vanilla AI wholesale. |

### Open questions

- **Q-038:** Does Mastery belong to the item, its current owner/character, the original owner, or a hybrid relationship? What happens on trade, transfer, death, clone or ownership change?
- **Q-039:** Is Identification knowledge personal per player, shared server-wide, or configurable/hybrid? Where is it persisted and how can it be shared?
- **Q-040:** What exact level cap timing and formula apply to Player Level + configurable allowance? How do requirement deficits combine, and what happens to items generated above the current player cap?
- **Q-041:** Can Echo arise from natural durability exhaustion, ritual dismantling, or both? How does last-stand/damaged state affect eligibility?
- **Q-042:** What is the Echo payload/provenance schema, property-selection weighting, minimum usefulness guarantee, failure outcome and retention scaling?
- **Q-043:** At what scope are Light and Dark mutually exclusive (affix, item, effect source, character build or other)?
- **Q-044:** What is the final elemental interaction matrix, magnitude, directionality, priority, caps, cycles and ordering relative to resistance/mitigation?
- **Q-045:** What are the Control Resistance categories, per-category coefficients, duration/strength formula, diminishing returns and boss immunity rules?
- **Q-046:** How are affix/suffix synergies counted across items/effects/skills, how do duplicates and evolutions interact, and what are the soft/hard caps?
- **Q-047:** What is the monster modifier taxonomy (Affix/Suffix/Mutation), budget weights for mechanics, count/compatibility exclusions and region/level/role constraints?
- **Q-048:** What are the exact basic/deep identification recipes, stations, material costs and profession hooks while keeping basic identification accessible?
- **Q-049:** Which facts can Mutagens change, what costs/risks/failure outcomes apply, and how do Mutagens interact with Potential, Echo, Rarity and existing-item rebalance?
- **Q-050:** How do Item Level, Rarity and Quality each affect every stat family, effect eligibility, generation budget and downstream formulas without collapsing into a single scalar?
- **Q-051:** How are natural item destruction, ritual dismantling, guaranteed salvage and Echo-attempt state persisted atomically and recovered after interruption?

Подробная сводка и контекст: [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md). Эти записи фиксируют направления, а не окончательные числовые настройки или runtime-реализацию.


## M1 item identity, mutable state and rarity — 2026-12-30

### Подтверждённые направления

| ID | Решение |
|---|---|
| D-103 | Реестр индивидуализированных предметов отвечает за стабильную идентичность и жизненный статус экземпляра, но не обязан хранить полную историю игровых событий. ACTIVE/RETIRED — lifecycle-состояния для контроля ID, а не журнал изменений. |
| D-104 | Изменение текущих RPG-параметров существующего предмета (генерация/сборка, прогрессия уровня, износ, мастерство и другие игровые изменения) само по себе не создаёт новый экземпляр. UUID сохраняется, пока сохраняется логическая идентичность того же предмета. |
| D-105 | Мастерство — необязательная скрытая шкала прогрессии предмета, а не эффект, который создаётся рецептом. Дорогой свиток глубокой идентификации раскрывает, есть ли у предмета шкала, её общее число ступеней и текущий прогресс. Свиток не создаёт и не reroll-ит мастерство. Продвижение шкалы изменяет состояние того же экземпляра и сохраняет UUID; само заполнение ступеней не повышает параметры предмета. |
| D-106 | Обычная редкость (Обычный, Необычный, Редкий, Мифический, Легендарный) и статус Уникальный — разные измерения. Уникальность добавляет преимущества к преимуществам обычной редкости, а не заменяет её. Уникальный предмет сохраняет базовую/результирующую редкость, необходимую для бюджета и множителей; точная схема полей и формулы открыты. |
| D-107 | При определении уникального результата: Необычный может перейти в Редкий, Мифический или Легендарный, с наибольшим весом Редкого; Редкий может остаться Редким или перейти в Мифический/Легендарный, с наибольшим весом сохранения Редкого и меньшими весами повышения; Мифический преимущественно остаётся Мифическим и имеет небольшой шанс стать Легендарным; Легендарный остаётся Легендарным. Точные вероятности и относительные веса не заданы. Уникальные бонусы добавляются поверх бонусов результирующей обычной редкости. |
| D-108 | Предпочтительный способ пользовательского именования предмета — штатное custom name/anvil naming Minecraft. Имя не определяет идентичность и не заменяет UUID; предмет без пользовательского имени остаётся индивидуализированным экземпляром. |
| D-109 | Цвета обычной редкости: Обычный — серый, Необычный — зелёный, Редкий — синий, Мифический — фиолетовый, Легендарный — золотой/жёлтый. Статус Уникальный использует красный цвет, не стирая базовую редкость. Волшебный не меняет цвет обычной редкости. Цвет Рунного не утверждён. Точная композиция цветов/индикаторов в UI открыта. |
| D-110 | Рунный — самостоятельная редкость/ветка развития. Рунный предмет не получает обычные аффиксы/суффиксы, не является Волшебным и не может быть Уникальным. Его развитие идёт через руны; число рунных слотов генерируется для экземпляра в настраиваемом диапазоне, default 3..7. У предметов других категорий обычно не более 2 рунных слотов. Количество слотов — отдельный факт экземпляра, не число установленных рун. |
| D-111 | Волшебный предмет использует отдельную категорию пулов аффиксов/суффиксов и расходует ману при предусмотренном использовании дополнительно к стамине и иным применимым ресурсам. Волшебный не является ступенью обычной редкости и совместим с Уникальным. Уникальность возможна начиная с Редкой обычной редкости. |
| D-112 | Если предмет получает шкалу Mastery, её общее число ступеней генерируется один раз для экземпляра из настраиваемого целочисленного min..max (например, 5..7 → 5/6/7; 10..10 → 10). Общее число ступеней и текущий прогресс сохраняются в состоянии экземпляра. Уникальные и Рунные предметы Mastery не получают. Рунные предметы развиваются через стартовые значения, уровень и вложенные руны. |
| D-113 | Все рунные слоты универсальны: слот не имеет собственного типа, стихии или специализации и не ограничивает допустимую руну. Слоты задают только вместимость и позицию установки. Комбинации рун, активация эффектов по набору или последовательности рун и их взаимное взаимодействие не входят в текущую задачу и проектируются отдельно. |
| D-114 | У RPG Item Instance одно актуальное сохраняемое состояние; отдельный неизменяемый Generation Snapshot и история промежуточных состояний не требуются. Версия/идентификатор первоначальных правил генерации может сохраняться только как диагностическая метаинформация: она не участвует в игровых расчётах, восстановлении или откате и не обязывает поддерживать старые формулы. Резервные копии мира перед изменением баланса и восстановление из них — ответственность администратора, не отдельная система отката предметов в Core. |
| D-115 | Любое изменение баланса применяется ко всем существующим RPG Item Instances и ко всем будущим генерациям. Режима «только новые предметы» и административного выбора scope нет. Существующие предметы должны быть пересчитаны/обновлены в рамках глобального изменения баланса. Перед таким изменением администратор отвечает за резервную копию мира; Core не предоставляет отдельный механизм отката предметов. |

### Открытые вопросы

- **Q-052:** Нужно ли хранить отдельно исходную редкость до Unique-оценки и результирующую обычную редкость после неё; как эти значения участвуют в бюджете/множителях и сохраняются при будущих изменениях правил.
- **Q-053:** Точные вероятности и веса переходов редкости при получении статуса Unique.
- **Q-054:** Как именно статус Unique визуально сочетается с цветом базовой редкости (название, рамка, иконка, tooltip и т.п.).
- **Q-055:** Как визуально показывать сочетание Волшебного и Уникального; какой цвет использовать для Рунного.
- **Q-056:** Точный момент и условия, при которых игрок получает возможность переименовать предмет; предполагается использовать ванильную систему имени.
- **Q-057:** Для каких категорий, кроме Уникальных и Рунных (которые исключены), может генерироваться Mastery; как прогресс Mastery переносится между владельцами.
- **Q-058:** Может ли Обычный предмет стать Уникальным; если да, какая для него допустимая результирующая обычная редкость и вероятности? Пользовательские примеры переходов пока начинаются с Необычного.
- **Q-059:** Правила комбинаций рун: эффекты от совместного наличия определённых рун, эффекты от последовательности, пересечения комбинаций и приоритеты. Это отдельный будущий этап; универсальность слотов уже подтверждена.
- **Q-060:** Матрица взаимодействия стихий, включая взаимное усиление/ослабление и реакции. До отдельного проектирования не выводить такие эффекты автоматически из наличия нескольких стихий.


Эти решения уточняют дизайн, но не означают, что механики реализованы. Подробные identity/persistence правила и оговорки находятся в M1_IDENTITY_CONTRACT.md и M1_PERSISTENCE_CONTRACT.md.


## Item Update Pipeline — 2026-12-30

### Подтверждённые пользовательские правила

| ID | Решение |
|---|---|
| D-116 | Для баланса используется один глобальный текущий revision/identifier. Каждый RPG Item Instance хранит только одну текущую применённую версию баланса; список предыдущих версий и per-item balance history не сохраняются. |
| D-117 | Изменения состояния RPG Item Instance должны проходить через общую модель запросов и ответов. Изменение баланса — первый потребитель; будущие мутагены и другие изменения состояния должны иметь возможность использовать тот же механизм. |
| D-118 | RPG-характеристики предмета должны быть актуализированы до их использования через ModuleRPG. Если обработка временно не удалась, старые характеристики могут использоваться до исчерпания ограниченного числа попыток. После исчерпания попыток RPG-взаимодействия с предметом блокируются до восстановления/диагностики; предмет не уничтожается. |
| D-119 | Повторные попытки должны быть ограниченными (ориентир пользователя — 2–3 попытки) и разделяться настраиваемым интервалом (предварительный ориентир — 3–5 минут), без постоянного спама. Точные границы и подсчёт первой попытки уточняются техническим контрактом. |
| D-120 | В одиночной/integrated игре первичное обнаружение и обработка предметов начинается при загрузке мира; предметы, обнаруженные позднее, также проверяются. Для сервера обновление может инициироваться перезапуском мира либо административной командой обновления баланса. |
| D-121 | Желаемая область охвата — все RPG Item Instances с UUID независимо от места хранения, включая сторонние моды. Немедленное обновление в непрозрачном стороннем хранилище без API/интеграции не гарантируется; обязательна проверка до использования RPG-характеристик через ModuleRPG после возвращения предмета в доступную среду. |
| D-122 | При конфликте UUID система обнаруживает и диагностирует конфликт, не выбирает автоматически «оригинал», не уничтожает копии и блокирует RPG-операции для конфликтующих экземпляров до разрешения. |

### Рекомендуемый технический baseline (не frozen API/schema)

- **B-051:** Отделить обнаружение/доступ к ItemStack от обработки запросов. UUID является ключом идентичности, но сам по себе не является глобальным локатором во всех Minecraft и сторонних хранилищах.
- **B-052:** Использовать одно world-scoped persistent queue/operation journal для запросов, статусов, повторов, подтверждений и диагностики; ItemStack хранит собственную identity/current state и единственную applied balance revision. Не хранить полную историю операций в ItemStack.
- **B-053:** Операции одного Instance UUID выполнять последовательно. Повторная доставка одного request ID не должна повторно применять мутаген/улучшение. Слияние запросов разрешено только при доказанной семантической эквивалентности; устаревшие global-balance requests могут сводиться к последней активной версии, не перескакивая через персональные изменения.
- **B-054:** Предложенный начальный retry baseline — три попытки всего, включая первую, с настраиваемым интервалом в диапазоне около 3–5 минут. Это предложение, а не окончательно утверждённое число/тайминг.
- **B-055:** Временная ошибка не блокирует RPG-использование до исчерпания retry budget; после исчерпания блокируются RPG-операции ModuleRPG. Обычное перемещение/сохранение предмета рекомендуется оставить доступным для восстановления.
- **B-056:** Для одиночной игры выполнять первичную обработку постепенно и затем поддерживать актуальность событийно. Не force-load все чанки мира исключительно ради сканирования без отдельного измерения и решения.
- **B-057:** Queue/operation payloads должны быть типизированными и версионируемыми; не использовать универсальный `Map<String,Object>` как runtime-контракт.
- **B-058:** Успешный ответ означает committed operation, а не только завершившийся расчёт или удаление из очереди. Crash-safe протокол между сохранением ItemStack и world-owned journal должен быть доказан тестами; атомарность между ними не предполагается автоматически.

### Открытые вопросы

- **Q-061:** Представление global balance revision, правила активации и публикации новой версии.
- **Q-062:** Backend и точный lifecycle persistent request queue/operation journal.
- **Q-063:** Crash consistency и idempotency protocol между ItemStack state и world-owned queue; восстановление на каждом промежуточном шаге.
- **Q-064:** Retention/compaction завершённых request receipts без потери защиты от повторной доставки.
- **Q-065:** Точная схема typed operation payloads, регистрация типов и их schema evolution.
- **Q-066:** Какие balance requests можно coalesce, а какие операции требуют строгого последовательного исполнения.
- **Q-067:** Точная политика 2 или 3 попыток, включает ли лимит первую попытку, backoff и ручной retry.
- **Q-068:** Точная граница блокировки: какие vanilla действия могут косвенно использовать RPG-характеристики.
- **Q-069:** Точные discovery hooks для online/offline players, chunks, block entities, entities, dropped items и сторонних хранилищ.
- **Q-070:** Контракт third-party storage adapter и диагностируемое поведение при непрозрачном хранилище.
- **Q-071:** Команда администратора, permissions, preview/activation, progress, cancellation и безопасное применение live balance revision.
- **Q-072:** Возможности начального сканирования одиночного мира без принудительной загрузки всех чанков.

Полный рабочий контракт и тестовая матрица: [ITEM_UPDATE_PIPELINE_DESIGN.md](ITEM_UPDATE_PIPELINE_DESIGN.md). Все пункты выше — дизайн; runtime pipeline не реализован.


## Crash consistency — technical design gate (2026-12-30)

**Status:** open technical architecture; no persistence backend selected.

- **CC-01 (open):** Is ItemStack the canonical current-state owner, or may a transactional world database become authoritative?
- **CC-02 (open):** Does the exact Minecraft 26.4.1 / NeoForge 26.4.1.5-beta save lifecycle expose a usable durability barrier for a SavedData journal + ItemStack receipt?
- **CC-03 (open):** If no barrier exists, is retained redo/recovery state acceptable, or should SQLite be evaluated as the canonical store?
- **CC-04 (open):** What receipt/recovery-snapshot retention and compaction policy is safe?
- **CC-05 (open):** Which operations have external participants (consumed items/resources, entity spawns, third-party storage) and what transaction scope do they require?

**Proposed backend-independent baseline, not frozen:** stable operation ID, per-item monotonic sequence, one in-flight operation per Instance UUID, typed/versioned payload, pure preparation, guarded state replacement, duplicate sequence as no-op and sequence gaps deferred/diagnosed. This sequence is distinct from the global balance revision.

**Analysis:** [ITEM_UPDATE_CRASH_CONSISTENCY.md](ITEM_UPDATE_CRASH_CONSISTENCY.md) compares SavedData journal + ItemStack receipt, retained redo journal and a transactional canonical store. It lists crash windows and a deterministic crash-injection matrix.

The exact target-version API audit confirms SavedData dirty marking and server-save scope, but does not prove cross-owner write ordering or a durable barrier. The analysis recommends prototyping the least invasive option first and rejecting it if crash injection cannot prove the guarantee. No runtime code or crash-recovery tests are implemented.


## Project governance and persistence fallback — 2026-12-30

### Подтверждённые пользовательские решения

| ID | Решение |
|---|---|
| D-123 | Пользователь делегировал агенту постоянное техническое управление ModuleRPG и репозиторием: техническое проектирование, реализацию в рамках согласованных продуктовых требований, документацию, тесты, PR и самостоятельный merge после выполнения проверок. Отдельное разрешение на каждый merge не требуется. Изменения игровых правил, баланса, пользовательского опыта и другие существенные продуктовые решения обсуждаются совместно. Тесты, требующие реальной Minecraft-среды или ручного участия пользователя, организуются и выполняются совместно. Подробные границы и merge gates — в [PROJECT_GOVERNANCE.md](PROJECT_GOVERNANCE.md). |
| D-124 | SQLite разрешён как возможное авторитетное хранилище текущего состояния RPG Item Instances, если вариант A (SavedData journal + ItemStack receipt/sequence) не докажет необходимые crash-recovery гарантии. Это не выбор SQLite заранее: сначала аудит точного save lifecycle и crash-injection prototype A; при неудаче сравнить B (retained redo journal) и C (SQLite) и выбрать наиболее простое надёжное решение. Приоритет удобства и восстановления одиночного мира, затем dedicated server. |

D-123/D-124 фиксируют полномочия и направление исследования, но не означают, что Item Update Pipeline реализован или что persistence backend выбран.

## RPG gear eligibility and tooltip presentation — 2026-12-31

### Подтверждённые пользовательские правила

| ID | Решение |
|---|---|
| D-125 | Индивидуальными RPG-предметами могут быть только броня, оружие и инструменты. Боеприпасы, стрелы, снаряды, метательные расходники, обычные расходуемые и utility-предметы остаются обычными предметами Minecraft: они не получают Instance UUID, RPG-редкость, аффиксы или суффиксы. Щиты относятся к допустимому защитному снаряжению. |
| D-126 | Для конкретного RPG Item Instance стандартная подсказка заменяется кратким ModuleRPG summary. Удержание Ctrl показывает подробное описание с источниками и разбором расчётов. Удержание Alt показывает исходную подсказку Minecraft без изменений. Если одновременно нажаты Ctrl и Alt, приоритет у Ctrl. Обычный ванильный предмет не меняет tooltip только потому, что его тип классифицирован в Data Map. |
| D-127 | Краткая сводка RPG-предмета должна содержать в заданном порядке: имя с аффиксами/суффиксами и цветом редкости; требования характеристик; требуемый уровень; итоговые эффективные damage/protection параметры; если есть — статус сета и его бонусы; итоговые эффекты/статусы по одному на строку; статус каждого рунного слота (пусто или имя руны); другие дополнительные эффекты предмета; редкость; прочность. Подробный режим раскрывает происхождение и разложение каждого отображаемого значения по источникам/этапам вычисления. Отсутствующие данные не подменяются догадками или статическими профилями. |

Эти решения определяют категорию RPG-снаряжения и пользовательское поведение tooltip. Они не означают, что все перечисленные поля уже имеют runtime-модель или что Stat Resolver/наборы/руны/эффекты реализованы.


## Item acquisition and baseline crafted gear — 2026-12-31

### Подтверждённое пользовательское решение

| ID | Решение |
|---|---|
| D-128 | Крафт любого предмета, прошедшего RPG-eligibility policy как снаряжение (оружие, броня или инструмент), автоматически создаёт новый RPG Item Instance 1-го уровня, обычной редкости Common, без аффикса и суффикса. Каждый созданный экземпляр получает собственную идентичность и соблюдает count=1. Для остальных источников получения не применяется craft-baseline: генератор по активным настройкам и контексту источника определяет, какой предмет будет создан как RPG-экземпляр и какие условия/параметры генерации к нему применить. |

D-128 уточняет D-042: крафт создаёт базовый RPG-экземпляр, а не только обычный ванильный предмет 1-го уровня. Для остальных источников не задаются неявные вероятности или свойства: они определяются конфигурацией генератора. Eligibility policy остаётся обязательной — боеприпасы, расходники и утилитарные предметы не становятся RPG-снаряжением только из-за факта крафта.



## Interface localization — 2026-12-31

### Подтверждённое пользовательское решение

| ID | Решение |
|---|---|
| D-129 | Весь пользовательский интерфейс ModuleRPG и все выводимые игроку/администратору сообщения должны быть доступны на русском и английском языках. Русский язык имеет приоритет при проектировании, полноте и проверке формулировок; английский обязан иметь эквивалентный перевод. Каждая новая пользовательская строка оформляется через локализационный ключ Minecraft и добавляется одновременно в `assets/modulerpg/lang/ru_ru.json` и `assets/modulerpg/lang/en_us.json`. Новые hardcoded пользовательские строки в Java/UI не допускаются, кроме текста, которым владеет Minecraft или внешний мод и который ModuleRPG не формирует. |

D-129 распространяется на подсказки, GUI, названия/описания, чат, команды и их ошибки/подтверждения, системные уведомления, настройки, диагностику, интерфейсы авторов сборок и будущие экраны. Плейсхолдеры и порядок параметров должны совпадать в RU/EN. Русская формулировка считается исходной при проектировании; английский перевод не должен терять смысл или поля. Правило не означает, что весь текущий интерфейс уже прошёл аудит: нужен отдельный inventory/coverage test.
