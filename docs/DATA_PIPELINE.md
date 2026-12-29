# ModuleRPG — Data Pipeline Architecture

**Статус:** архитектурный baseline M0; PR #52 merged в `main`. Реализованы world-scoped Item Profile Overrides и отдельный datapack Item Definition catalog. Это два независимых контура; общий source precedence/merge и применение Definition к effective Item Profile пока не реализованы.
**Дата:** 2026-12-28
**Целевая среда:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.
**Связанные документы:** [M0_DATA_CONTRACT.md](M0_DATA_CONTRACT.md) — следующий минимальный контракт ID/schema/value/validation/provenance; [M0_IMPLEMENTATION_NOTES.md](M0_IMPLEMENTATION_NOTES.md), [NEOFORGE_API_VERIFICATION.md](NEOFORGE_API_VERIFICATION.md), [ARCHITECTURE.md](ARCHITECTURE.md), [ENTITY_MODEL.md](ENTITY_MODEL.md), [TESTING.md](TESTING.md), [DECISIONS.md](DECISIONS.md).

Документ сводит четыре независимых экспертных заключения в единый рабочий контракт. Он отделяет устойчивые инварианты от решений, которые требуют проверки на точной версии платформы. Более позднее прямое решение пользователя имеет приоритет; затем синхронизируются спецификация и журнал решений.

## 1. Цель и границы

Data Pipeline отвечает за сбор, проверку, разрешение, объединение, хранение и публикацию RPG-данных так, чтобы игровой runtime получал целостный и объяснимый набор параметров.

Pipeline должен:
- поддерживать данные ModuleRPG, явные интеграции модов, datapacks/build profiles и серверные пользовательские изменения;
- обнаруживать vanilla/modded объекты и предлагать классификацию;
- сохранять пользовательские решения независимо от повторного сканирования;
- изолировать данные разных миров и серверов;
- обеспечивать schema evolution, диагностику, восстановление и воспроизводимость;
- публиковать неизменяемые снимки для быстрого runtime-чтения.

Pipeline не должен:
- парсить JSON или сканировать реестры в боевом hot path;
- исполнять произвольный код из данных или вызывать неизвестные методы сторонних модов;
- заменять штатную систему datapack priority собственным порядком;
- автоматически превращать неоднозначную классификацию в игровое правило;
- позволять клиенту изменять авторитетные серверные данные.

## 2. Модель данных и источников

Происхождение данных, состояние решения и область действия — три независимых измерения, а не один линейный список файлов.

### 2.1 Declarative sources — исходные определения

- **Built-in resources** — определения, поставляемые ModuleRPG.
- **Owner Mod profiles/integrations** — явные RPG-профили или регистрации, предоставленные модом, который добавляет контент либо интегрируется с ним. Сам факт владения registry entry не означает автоматического права переопределять профиль Core.
- **Datapack/build profiles** — данные конкретной сборки/мира, загружаемые через штатную resource/datapack систему Minecraft.

### 2.2 Derived data — результаты вычисления

- **Scanner observations** — найденные registry entries, tags и безопасные метаданные.
- **Classification candidates** — предполагаемые роли/категории с confidence, evidence и версией классификатора.
- **Generated profiles** — пересоздаваемые результаты автоматической генерации, привязанные к версии Scanner/Classifier и fingerprint входных данных.
- **Resolution indexes/caches** — производные индексы для ускорения разрешения ссылок и диагностики.

Derived data можно перестроить. Пересборка не изменяет declarative sources или пользовательские изменения.

### 2.3 Human decisions — пользовательское намерение

- **Overrides** — явные ручные изменения администратора/автора сборки.
- **Review candidates** — неоднозначные предложения Scanner, которые требуют проверки.
- **Review decisions** — принятые/отклонённые решения, нужные для предотвращения повторного потока одинаковых предложений. Это состояние процесса проверки, а не самостоятельный источник игровых параметров.

Scanner никогда не записывает в Overrides, не принимает Review автоматически и не удаляет пользовательские решения при rebuild.

### 2.4 Runtime and presentation settings

- **World/server settings** — авторитетные игровые настройки конкретного мира/сервера.
- **Client-local settings** — визуальные настройки интерфейса, HUD и отображения. Они не определяют игровые правила.

## 3. Scanner и допуск Generated к runtime

Нельзя считать каждый обнаруженный объект готовым RPG-профилем.

Базовая последовательность:
1. Scanner обнаруживает объект и собирает только безопасные сведения через поддерживаемые API.
2. Classifier формирует candidate с объяснением признаков, confidence и версией правил.
3. Однозначные случаи могут быть преобразованы в Generated profile только в пределах явно заданной политики автоприменения.
4. Неоднозначные, конфликтные или недостаточно подтверждённые случаи попадают в Review и не меняют runtime-параметры.
5. Явное принятие кандидата фиксируется как пользовательское решение: обычно через создание/обновление Override или другого явно авторитетного источника.
6. Отклонённый кандидат может сохраняться как suppression decision, чтобы повторный scan не создавал тот же шум.

**Открыто:** пороги confidence, набор автоприменяемых правил, TTL/лимиты Review и точный формат accepted/rejected decisions. Эти значения должны определяться тестами и UX.

Scanner:
- read-only относительно registry и файлов других модов;
- не вызывает произвольные методы стороннего контента;
- не загружает/исполняет классы, скрипты или код из пользовательских данных;
- не запускается каждый tick;
- пересобирает только собственные Generated/cache outputs;
- выдаёт diagnostic codes и причины изменения результата.

## 4. Scope и авторитетность

### 4.1 Server/world scope

Каждый мир или автономный сервер имеет независимые Overrides, Generated profiles и scanner metadata, Review queue и пользовательские Review decisions, world/server RPG settings, persistent runtime metadata и snapshot revision.

Два мира не разделяют изменяемое состояние. Два dedicated server не разделяют изменяемое состояние. Интегрированный сервер singleplayer является авторитетной стороной для gameplay data.

Datapack resources загружаются в контексте активного мира/сервера через штатный lifecycle. Конкретный физический путь ModuleRPG storage не фиксируется до прототипа и проверки save APIs.

### 4.2 Client scope

Клиент хранит только локальные настройки представления и полученную серверную проекцию данных, необходимую UI. Клиент не является источником истины для RPG-профилей, баланса или persistent instance state.

### 4.3 Build scope

Если появятся глобальные настройки/профили уровня сборки, они должны иметь явный scope и импортироваться в мир контролируемой операцией. Они не должны незаметно превращаться в общее изменяемое хранилище для всех миров.

## 5. Хранение: логические требования

Физическая раскладка каталогов — отдельное решение после проверки Minecraft/NeoForge 26.4.1.5-beta. Обязательные свойства:
- изменяемые серверные данные принадлежат конкретному world/server save;
- built-in и datapack resources не копируются без необходимости в собственное хранилище;
- Generated отделён от Overrides и может безопасно пересобираться;
- Review и пользовательские решения переживают restart;
- backup/restore охватывает авторитетные данные и метаданные миграций;
- запись атомарна настолько, насколько поддерживает выбранный storage backend;
- клиент не пишет в серверное хранилище.

Распределение по механизмам Minecraft/NeoForge — baseline для проверки, не утверждённый API-контракт:
- ItemStack instance state — актуальные Data Components;
- Player/Entity/Chunk/BlockEntity state — подходящий attachment/persistent data mechanism;
- компактные world-level metadata — SavedData или эквивалент;
- каталоги профилей, Overrides, Generated и Review — отдельное файловое/ресурсное хранилище, если оно лучше соответствует объёму и редактированию данных.

Не помещать весь большой каталог профилей в один SavedData blob без измерений. Не выбирать конкретные классы, события, конструкторы и пути до сверки с точными артефактами целевой версии.

## 6. Precedence и merge semantics

### 6.1 Принципы

- Приоритет детерминирован, видим в diagnostics и покрыт тестами.
- Порядок обхода файлов, HashMap iteration или случайный порядок регистрации не определяет победителя.
- Отсутствующее поле означает «этот источник не задаёт поле».
- null не означает удаление. Он допустим только если поле явно nullable по schema; иначе это validation error.
- Удаление и отключение — отдельные типизированные операции remove/tombstone и disable.
- Семантика коллекций задаётся schema/операцией явно: replace, ограниченный append/merge либо специализированная операция.
- Object/map merge объявляется для каждого поля: recursive или atomic replacement.
- Неизвестные операции и несовместимые типы приводят к диагностике, а не к эвристическому преобразованию.

### 6.2 Базовая политика источников

- Fallback/classifier result — самый слабый резервный результат, не подтверждение качества профиля.
- Generated может участвовать в базовом профиле только если его создание/применение разрешено явной политикой классификации.
- Built-in и explicit Owner Mod profiles — декларативные базовые определения. Простое владение registry entry не является автоматическим override; контракт интеграции должен объявлять, что поставляется и как взаимодействует с Core defaults.
- Между активными datapacks действует штатная семантика приоритета pack stack Minecraft. ModuleRPG не переизобретает порядок datapack packs.
- Server/world Override — явный верхний слой пользовательских изменений.

**Ограничение собственного merge:** первый вертикальный срез реализует field-level patch прежде всего на границе «разрешённый базовый профиль → server/world Override». Универсальный cross-source merge engine для всех datapack/resource механизмов не вводится до доказанной необходимости.

### 6.3 Owner Mod и Built-in

Регистрация Minecraft-объекта модом и предоставление RPG-профиля — разные действия. Владелец объекта может только добавить объект в registry, предоставить явный RPG profile, предоставить интеграцию/правило классификации или объявить совместимость/наследование от Core built-in profile.

Точная политика конфликта Built-in vs Owner Mod profile остаётся открытой до формализации provider contract. Нельзя автоматически считать «owner wins» только по namespace.

### 6.4 Datapack conflicts

Конфликты datapack разрешаются штатным активным pack order. ModuleRPG валидирует итоговый ресурс, показывает источник и объясняет выбранный pack, но не подменяет vanilla priority собственной сортировкой.

### 6.5 Equal-priority conflicts

Для собственных источников, где нет штатного порядка, конфликт обнаруживается; выбор задаётся стабильным явным контрактом или конфликт блокирует затронутую запись/группу. Неявный выбор по порядку файлов или времени сканирования запрещён.

## 7. Provenance и explainability

Для эффективного поля diagnostics показывают effective value, winning source и его стабильный ID, overridden/ignored candidates, применённую merge operation, schema/source version, для Generated — scanner/classifier version, rule ID и input fingerprint, snapshot revision/generation ID.

Не требуется дублировать полную историю каждого поля внутри каждого игрового объекта. Разделить:
- **Runtime metadata:** компактные source/revision identifiers, необходимые для работы и синхронизации.
- **Diagnostic provenance:** расширенная карта источников и merge trace, доступная через inspect/report по запросу.

Provenance объясняет происхождение, но не заменяет авторизацию. Права записи определяются серверным контекстом и permissions.

## 8. Identity, references и instance state

- Стабильная идентичность расширяемых данных — namespaced ID namespace:path.
- Registry ID Minecraft-объекта не заменяется display name, translation key или именем файла.
- Разделять Definition, Profile и Instance State; persistent instance facts не перезаписываются автоматически при reload профиля.
- Ссылки и наследование разрешаются до публикации snapshot.
- Циклы, отсутствующие обязательные ссылки и несовместимые версии диагностируются.
- При исчезновении мода/registry object пользовательские Overrides и persistent instance data не удаляются автоматически.
- Orphaned/unresolved данные сохраняются и не применяются к отсутствующему объекту.
- Повторное появление того же ID не гарантирует прежнюю семантику. Автоматический alias/migration допускается только при явном доказательстве совместимости.

## 9. Schema evolution и миграции

Каждый persistent format содержит schema_version. Различать:
1. **Storage/schema migration** — преобразование структуры файла/записи.
2. **Semantic/profile migration** — изменение смысла полей/профиля.
3. **Instance-state migration** — преобразование сохранённых фактов конкретного предмета/существа/игрока.

Требования:
- последовательные детерминированные migration steps;
- fixture tests для каждой поддерживаемой старой версии;
- backup исходного состояния до destructive migration;
- dry-run/preview и отчёт;
- неизвестная будущая schema version — quarantine/read-only, не downgrade и не overwrite;
- ошибка миграции не повреждает оригинал;
- миграция формата не меняет игровой баланс незаметно;
- повторный запуск migration безопасен или явно отклоняется как уже выполненный.

## 10. Pipeline lifecycle

Логическая последовательность:
1. **Collect** — собрать активные built-in/owner/datapack/world inputs и контекст текущего сервера.
2. **Decode** — ограниченно декодировать входы.
3. **Schema validation** — проверить версию, типы, обязательные поля и ограничения.
4. **Normalize** — привести допустимые формы к канонической внутренней модели.
5. **Discover/classify** — получить registry observations и classification candidates на корректной фазе lifecycle.
6. **Resolve** — разрешить IDs, references, inheritance и зависимости.
7. **Merge** — применить объявленные source/patch semantics.
8. **Semantic validation** — проверить совместимость, конфликты, циклы и доменные инварианты.
9. **Build snapshot** — построить неизменяемую runtime-модель и диагностический provenance index.
10. **Persist derived outputs** — безопасно сохранить Generated/cache/Review changes отдельно от Overrides.
11. **Publish atomically** — переключить активную версию целиком.
12. **Sync projection** — отправить клиенту только необходимые данные/DTO.
13. **Report** — сохранить diagnostics, counts, source fingerprint и revision.

Конкретное разделение между registry lifecycle, reload listener prepare/apply и scanner execution подтверждается по NeoForge 26.4.1.5-beta. Не считать ServerAboutToStartEvent, ServerStartedEvent или любой один event универсальной точкой готовности всех registry/datapack/tag inputs.

Reload должен быть повторяемым и безопасным. Работа, требующая серверного контекста, выполняется в допустимой фазе/потоке согласно проверенному API.

## 11. Snapshot publication и отказоустойчивость

- Runtime читает только опубликованный immutable snapshot.
- Читатель видит либо целую предыдущую, либо целую новую версию; частичная публикация запрещена.
- Построение нового snapshot не мутирует текущий.
- При неуспешной сборке сохраняется last-known-good (LKG), если он совместим с текущими schema, mod set и registry context.
- In-memory atomic publication и disk atomic persistence — разные гарантии; обе проектируются и тестируются отдельно.
- Для Generated допустимы generation directories/manifest + переключение активного поколения, если это обеспечивает безопасное восстановление.
- Независимая ошибочная запись может быть изолирована.
- Ошибка в обязательном dependency graph блокирует соответствующую связанную группу.
- Глобально неконсистентный snapshot не публикуется.
- Будущая/неизвестная schema не перезаписывается LKG или migration автоматически.

Точная граница отказа (record/profile/dependency group/whole snapshot) задаётся schema dependency model и тестами.

## 11.1 M0 Item Data Map snapshot semantics

This subsection defines the first runtime contract for the registered-item profile catalog. It applies after NeoForge has successfully applied the effective Data Maps and the ModuleRPG collector has completed.

### Successful empty catalog is authoritative

- A successfully collected catalog containing zero RPG item profiles is a valid result, not a load failure.
- Publish it as a new immutable empty snapshot and advance that server's revision.
- This allows datapacks or configuration changes that remove every profile to take effect instead of leaving stale profiles active indefinitely.
- The first successful empty load publishes revision 1 with an empty map. A later successful reload that is also empty publishes the next revision, just like any other successful reload.
- A successful reload publishes its collected result even if it is equal to the previous contents. Content-hash-based revision suppression is not part of this initial contract.

### Entry removal and objects without profiles

- The snapshot contains only registry items for which the effective ITEM_PROFILE Data Map lookup returns a profile.
- An item whose effective profile is absent is omitted. Runtime consumers must treat absence as “no ModuleRPG item profile” and preserve vanilla behavior.
- When a previously present effective Data Map entry is removed by the active resource/datapack result, the next successful snapshot omits that item. It must not silently retain the previous entry.
- ModuleRPG reads the effective Data Map result after NeoForge applies it; it does not parse Data Map JSON or reimplement datapack pack priority/removal semantics.

### Failure and last-known-good behavior

- An actual collection, decoding, validation, or snapshot-construction failure is different from a successful empty result.
- If a previous snapshot exists, a failed build leaves that exact snapshot active: no partial publication and no revision increment.
- If no snapshot exists yet, a failed initial build leaves the store empty; it must not fabricate a successful empty snapshot.
- Failure must be diagnosed with a stable, actionable log/diagnostic message. The failure path must not be implemented as “if map is empty”.
- A successful empty catalog replaces the previous non-empty snapshot. LKG is retained only when building the new result fails, not when the result is empty.

### Publication boundary

Collection and validation must finish before publication. Publication remains one atomic operation per server instance. Readers observe either the previous complete snapshot or the new complete snapshot; never a partially filled map.

This contract is partially implemented by the current M0 Item Profile slice: successful empty-catalog publication and LKG retention on collection/publication failure are covered by JVM unit tests and the PR #20 GameTest. The GameTest exercises a real world-datapack reload for override/removal/empty-result behavior and deterministic failure injection at the production publication boundary. It does not prove a full Minecraft resource-reload failure or ordinary dedicated-server behavior; broader multi-source merge and persistence remain future work.

## 12. Security и resource limits

Все внешние данные считаются недоверенными, даже если поставляются модом/datapack.

Обязательные меры:
- ограничение размера одного файла и суммарного объёма;
- лимиты глубины, числа узлов, длины строк, количества коллекций и ссылок;
- нормализация и проверка namespace/path;
- защита от path traversal, абсолютных путей, separator variants и небезопасных symlink;
- безопасная обработка malformed UTF-8/JSON;
- cycle detection для references/inheritance с выводом полного цикла;
- atomic temp-write/replace и backup согласно возможностям файловой системы;
- отсутствие произвольного исполнения кода, reflection callbacks и скриптов из данных;
- write permissions только у server/admin workflow;
- клиентские payloads валидируются и не считаются источником авторитетного состояния.

Численные лимиты фиксируются после измерений. Начальные значения должны иметь hard upper bounds и тесты на ресурсное истощение.

## 13. Network synchronization

Сервер остаётся authoritative. Клиент получает компактную projection/DTO, а не весь каталог файлов, private settings, административные Overrides или полный provenance.

Базовые требования:
- sync после подключения и при изменении релевантного snapshot;
- revision/hash для пропуска идентичной версии;
- явная политика chunking/size limits, если данные велики;
- безопасная обработка устаревших/неполных payloads;
- клиентский cache очищается/обновляется при logout и смене сервера;
- конкретные payload APIs, event hooks и лимиты пакетов подтверждаются на целевой версии.

## 14. Diagnostics и developer workflow

Diagnostic severity:
- **Error** — запись/группа/snapshot не может безопасно применяться;
- **Warning** — допустимые данные имеют подозрительную семантику/конфликт;
- **Recommendation** — необязательное улучшение баланса или качества;
- **Review candidate** — автоматическое решение недостаточно уверенное и требует человека.

Каждая запись диагностики содержит stable code, severity, source, profile ID, понятное описание, evidence/context и возможное действие. Рекомендации баланса не превращаются в жёсткие запреты Core; обязательные type/security/safety checks остаются блокирующими.

Предусмотреть административные операции (названия предварительные): inspect — показать эффективный профиль и provenance; validate — проверить входы без публикации; rebuild — пересобрать derived Generated/cache; review — принять/отклонить candidate; snapshot — показать revision/LKG; export/restore — перенос и восстановление с проверкой schema.

Rebuild не перезаписывает Overrides. Preview/dry-run доступен до destructive пользовательских операций.

## 15. Testing strategy и M0 vertical slice

### 15.1 Pure unit tests

Без Minecraft runtime:
- IDs, codecs, schema versions и validation;
- patch/merge semantics и deterministic conflict detection;
- references, inheritance и cycle detection;
- classification rules на фиксированных fixtures;
- provenance и explain output;
- migrations и backup behavior;
- path safety, resource limits и atomic file operations;
- snapshot build, LKG и failure isolation;
- повторная сборка идентичного входа даёт идентичный результат.

### 15.2 NeoForge integration/GameTests

- корректная доступность registry/datapack inputs;
- reload и повторная публикация;
- integrated server и dedicated server;
- sync on join/reload;
- persistence/restart;
- изоляция двух миров/серверов;
- отсутствие client-only class loading на dedicated server;
- предмет/существо без RPG-профиля сохраняет vanilla behavior.

### 15.3 Минимальный vertical slice

Начать с одного объекта, например minecraft:diamond_sword:
1. Built-in базовый профиль;
2. один Generated candidate из безопасного scanner input;
3. один datapack patch через штатный datapack mechanism;
4. один server/world Override с field-level patch;
5. разрешение effective profile и provenance;
6. immutable snapshot + revision;
7. persistence/reload;
8. минимальная server-to-client projection;
9. inspect/validate diagnostics.

Это доказывает архитектуру на реальном пути, не требуя сразу реализовывать все типы предметов, монстров и RPG-механики.

### 15.4 M0 Definition of Done

- pure core покрыт unit tests;
- один вертикальный профиль проходит полный lifecycle;
- повторный scan не меняет Override;
- Review candidate не влияет на runtime без явной policy/acceptance;
- datapack priority остаётся штатной;
- два мира изолированы;
- невалидный reload не теряет LKG;
- persistence/migration/restore имеют тесты;
- dedicated server smoke и client sync проверены;
- диагностика объясняет источник effective fields;
- фактическая версия/commit и команды проверок записаны в VERIFICATION.md.

## 16. NeoForge API verification gate

**Статус:** исходники NeoForge 26.4.1.5-beta частично сверены; компилируемый прототип и runtime-проверка ещё не выполнены. Подробный отчёт: [NEOFORGE_API_VERIFICATION.md](NEOFORGE_API_VERIFICATION.md).

Подтверждено по исходному commit NeoForge `827c61cfc12318b2618280233699b9c28a8983be`, соответствующему релизу 26.4.1.5-beta:

- `ServerAboutToStartEvent` вызывается до начала загрузки сервера и не подходит для Scanner, зависящего от datapack/tags/registry data.
- `AddServerReloadListenersEvent` вызывается при загрузке и reload серверных ресурсов; retained listener регистрируется через `ListenerKey`.
- `SimplePreparableReloadListener` наследует `ContextAwareReloadListener`; registry lookup и condition context доступны во время prepare/apply.
- Фактическое применение Data Maps происходит после resource reload внутри обработчика `TagsUpdatedEvent.ServerDataLoad`; для чтения полного набора после штатного применения использовать обработчик с `EventPriority.LOWEST`. `DataMapsUpdatedEvent.SERVER_RELOAD` вызывается per-registry и не означает завершения всех map updates.
- `worldRegistry` загружается один раз при старте мира, `reloadableRegistry` — также при `/reload`. У reloadable registry нет встроенной registry sync; synced Data Maps для него запрещены.
- `MinecraftServer#getDataStorage` и `ServerLevel#getDataStorage` дают разные scope; `SavedDataType` использует трёхаргументный constructor.
- Custom payloads регистрируются через `RegisterPayloadHandlersEvent`; `OnDatapackSyncEvent` вызывается при join/reload. Payload сериализуется и на memory connection.
- NeoForge 26.4 сохраняет code-first GameTest API через Test Framework (`@TestHolder`, `@GameTest`, `DynamicTest#onGameTest`).

**Технический baseline M0:** собственные ресурсы ModuleRPG можно готовить через server reload listener, но окончательное объединение с Data Maps и публикацию snapshot следует выполнять после штатного `DataMapLoader.apply` — в `TagsUpdatedEvent.ServerDataLoad` с `EventPriority.LOWEST`. `ServerAboutToStartEvent` не подходит. Клиенту отправляется компактная projection; server/world overrides остаются серверными.

**Ещё требуется проверить прототипом:**

- compile-time сигнатуры в самом ModuleRPG;
- точный порядок/потоки prepare/apply, порядок обработчиков `TagsUpdatedEvent.ServerDataLoad` и атомарную публикацию snapshot;
- первый load, повторный `/reload`, tags, Data Maps и failure/LKG behavior;
- storage/restart/two-world isolation на integrated и dedicated server;
- payload registration/sync, custom limits и клиентскую очистку cache;
- фактический запуск `gameTestServer` и результаты GameTests;
- физическую структуру собственного файлового хранилища и crash recovery.

Не фиксировать непроверенные payload limits или конкретные файловые пути по ответам нейросетей. Все детали — в техническом отчёте с exact-version source links.

## 17. Открытые решения перед полной реализацией

1. Owner Mod provider contract и его взаимодействие с Built-in.
2. Точная policy Generated auto-apply, confidence и классификационные исключения.
3. Формат и UX accepted/rejected Review decisions, suppression, TTL и caps.
4. Точный scope и physical layout storage для singleplayer/LAN/dedicated.
5. Полная schema patch operations, в том числе массивы, nested objects, remove и disable.
6. Failure boundaries для независимых записей и связанных dependency groups.
7. Численные hard limits на объём/глубину/узлы/ссылки.
8. Формат provenance и срок хранения диагностической истории.
9. Orphan lifecycle и безопасное восстановление после повторного появления registry ID.
10. Точные NeoForge lifecycle, persistence, sync и GameTest APIs целевой версии.

Эти вопросы не блокируют unit-testable core contracts, но соответствующие адаптеры и физические форматы нельзя объявлять завершёнными до их разрешения.

## 18. Реализационный порядок

1. Проверить exact-version lifecycle/API и подготовить минимальный NeoForge prototype.
2. Зафиксировать минимальные ID/schema/value/diagnostic contracts для первого вертикального среза — см. [M0_DATA_CONTRACT.md](M0_DATA_CONTRACT.md).
3. Реализовать typed Codec decode и pure validation; не вводить универсальный JSON object model.
4. Реализовать patch semantics и deterministic resolution.
5. Реализовать references, provenance и semantic validation.
6. Реализовать immutable snapshot, atomic publication и LKG.
7. Подключить server/world storage и migration.
8. Подключить datapack/resource lifecycle.
9. Добавить Scanner/Generated/Review с read-only границами.
10. Добавить sync projection и diagnostics commands.
11. Пройти vertical slice, dedicated server, GameTests и recovery tests.

Не начинать M0 с GUI, полного Scanner heuristics, большого набора RPG-профилей или балансировочных формул. Сначала доказать надёжность data lifecycle.

## 19. Итоговые инварианты

1. Scanner никогда не перезаписывает Overrides или чужие данные.
2. Review candidate не является автоматически принятым gameplay rule.
3. Datapack pack priority не заменяется собственным порядком ModuleRPG.
4. Server/world mutable data изолированы друг от друга.
5. Клиент не является авторитетом gameplay data.
6. Runtime читает только immutable published snapshot.
7. Неуспешная сборка не заменяет корректный LKG.
8. Неизвестная schema version не перезаписывается.
9. Orphaned user data сохраняется.
10. Provenance позволяет объяснить effective value.
11. Destructive operation имеет preview/backup/recovery policy.
12. API-контракты сверяются по исходникам exact target version; compile/runtime поведение считается подтверждённым только после прототипа и тестов.


## 10. Реализуемый первый вертикальный срез: world Item Profile Overrides

**Статус:** реализовано и merged в `main` через PR #50 (`02c7b08f47c5144cab698496f64020b90adec3be`); локальные automated и dedicated-server checks подтверждены разработчиком. Это только первый world-scoped override slice, не полный Data Pipeline.

- Base — эффективные ItemRpgProfile из NeoForge Item Data Maps после штатного datapack priority.
- World override document: <world>/data/modulerpg/item_profile_overrides.json.
- Schema v1: корневые поля schema_version и overrides; ключи overrides — namespaced item IDs; значения — частичные patches base_damage и/или attack_speed.
- Отсутствующее поле наследуется из effective base profile. null запрещён. Пустой patch, неизвестное поле, неверное значение и отсутствующая base profile отклоняют только соответствующую запись и дают стабильную диагностику.
- Повреждённый JSON, повторяющиеся JSON keys, неизвестные корневые поля и неподдерживаемая schema version отклоняют весь документ; предыдущий immutable snapshot сохраняется.
- Отсутствующий документ эквивалентен пустому набору overrides. Удаление файла или записи возвращает соответствующее значение к base.
- Профили без base не создаются; remove/tombstone и disable semantics не вводятся.
- Документ читается на server startup и после datapack reload; клиент не читает и не редактирует его.
- Runtime snapshot хранит упорядоченные diagnostics вместе с результатом публикации. Provenance сообщает world override field/path; победивший datapack для effective Data Map не выдумывается.

Пример:

~~~json
{
  "schema_version": 1,
  "overrides": {
    "minecraft:diamond_sword": { "base_damage": 8.0 },
    "minecraft:iron_sword": { "base_damage": 7.0, "attack_speed": 1.8 }
  }
}
~~~

PR #50 не реализует Scanner/Classifier, универсальную систему источников, редактор/команды, изменение gameplay attributes или миграции beyond schema v1.

## PR #50 implementation and verification status — merged 2026-12-29

PR #50 merged into `main` as `02c7b08f47c5144cab698496f64020b90adec3be`. The world-scoped Item Profile Override slice is implemented at `<world>/data/modulerpg/item_profile_overrides.json`, schema v1.

Developer-confirmed evidence on final runtime code head `edba4870137a69e44ac4c8007659dd56bb020a86`:
- `clean test`: BUILD SUCCESSFUL.
- `runGameTestServer`: BUILD SUCCESSFUL; all 13 required tests passed, including world override reload/LKG behavior.
- Dedicated-server startup loaded diamond sword `base_damage=12.0`, inherited `attack_speed=1.6`, and iron sword `base_damage=6.0`.
- Without restarting the server, changing the override to 15.0 then issuing `/reload` published revision 3 with diamond sword 15.0.
- A valid empty overrides document followed by `/reload` published revision 4 and restored base damage 7.0; iron sword remained 6.0.
- Malformed-document LKG retention was verified by GameTest, not by a separate manual malformed-file exercise.

The missing-file check uses `Files.notExists`: only definite non-existence is treated as an absent optional document. If existence cannot be determined, loading proceeds and an I/O failure prevents candidate publication, retaining the last-known-good snapshot.

The tested code head `edba4870137a69e44ac4c8007659dd56bb020a86` is an ancestor of PR head `5c3385897ddc06093be1a326c8626e2e6db33981`; subsequent changes were documentation-only. No GitHub Actions workflow run or status check was present. These are local developer-confirmed results, not CI.

**Scope boundary:** PR #50 does not implement Scanner/Classifier, universal multi-source merge, Generated/Review workflow, a general Definitions/Profiles/Instances loader, editor/commands, gameplay attribute application or migrations beyond schema v1.


## PR #52 — datapack Item Definition resource loading (merged 2026-12-29)

**Статус:** реализовано и merged в `main` через PR #52 (`032041266e3262ab7ffeb60d939afa5e5c56cb47`). Разработчик подтвердил `clean test` и `runGameTestServer` на кодовом head `86ee71d`; все 13 required GameTests прошли. Это M0 regression suite, а не специальные GameTests нового reload listener. Dedicated-server smoke подтвердил загрузку одной валидной записи, публикацию после `/reload`, изоляцию malformed JSON и unresolved item reference и возврат к одному валидному ресурсу после удаления ошибочных файлов. CI pass не заявляется.

Контракт текущего среза:

- Physical resource path: `data/<namespace>/item_definitions/<path>.json`.
- ResourceManager directory: `item_definitions`; resource ID: `<namespace>:item_definitions/<path>.json`.
- Semantic Definition ID: `<namespace>:<path>` (часть пути после `item_definitions/` и без `.json`).
- JSON `id` обязан точно совпадать с semantic Definition ID; mismatch отклоняет только ресурс.
- Используется существующий `ItemRpgDefinition.CODEC` и `ItemRpgDefinitionValidator`; root-поля строго ограничены `id`, `item`, `profile`, profile — `base_damage`, `attack_speed`.
- Datapack priority для одинакового resource path оставляется штатному `ResourceManager.listResources`.
- Неизвестная ссылка на item, malformed JSON/shape и unknown field изолируются на уровне ресурса.
- Разные Definition IDs могут ссылаться на один Minecraft Item ID и остаются отдельными записями.
- Успешная пустая загрузка даёт пустой каталог. Каталог immutable, детерминированно упорядочен и принадлежит retained listener конкретного поколения `ReloadableServerResources`.
- Неожиданная ошибка prepare не публикует candidate. LKG при полном неуспешном Minecraft resource reload отдельно не проверен.

**Scope boundary:** PR #52 не меняет `ItemProfileSnapshot`, не применяет definition profile к игровым атрибутам, не объединяет Definition с Item Data Maps/world overrides и не реализует общий source-precedence engine, Scanner/Classifier или Formula Engine.

### Подтверждённый ручной smoke

Физический путь проверенного файла:

`run/network-smoke/server/world/datapacks/mrpg-definition-smoke/data/modulerpg/item_definitions/weapons/iron_sword.json`

На dedicated server datapack был обнаружен; каталог из 1 Definition и 0 diagnostics публиковался при старте и после `/reload`. Неизвестная item-ссылка и malformed JSON независимо изолировались, валидная sibling Definition сохранялась. После удаления ошибочных файлов и `/reload` снова опубликован каталог из 1 Definition и 0 diagnostics. M0 Item Profile snapshot остался отдельным и неизменным.

## Item Instance Identity & Generation Model — agreed design baseline (2026-12-30)

The next M0 contract separates three existing/new responsibilities:
- Item Definition Catalog: available RPG definitions, keyed by RPG Definition ID.
- Item Profile Snapshot: effective profile keyed by Minecraft Item ID.
- Item Instance State: per-ItemStack RPG identity and persisted generated facts.

A Definition is assigned to a concrete ItemStack. Multiple RPG Item Instances based on the same Minecraft Item may reference different Definition IDs. The catalog and profile snapshot must not be collapsed into one store.

Numeric generation uses one shared typed mechanism with three per-parameter strategies: CENTERED_RANGE, FIXED_RANGE and RANGE_OFFSET. Generation range, stored stat interval and combat roll range are separate concepts. Generated facts are persisted; a seed is diagnostic/reproducibility metadata, not the sole source of truth.

Full contract: [ITEM_INSTANCE_GENERATION_MODEL.md](ITEM_INSTANCE_GENERATION_MODEL.md). This is a design baseline only. Runtime implementation, schema migration, unknown-schema recovery, modifier ordering and gameplay integration remain pending.


## Architecture review addendum — preserve M0 data boundaries (2026-12-30)

The future data-driven RPG stat catalogs do not replace the current M0 data sources and must not be merged into one generic map by assumption.

- Item Definition Catalog describes available declarative definitions and is currently keyed by RPG Definition ID.
- Item Profile Snapshot is an effective M0 profile keyed by Minecraft Item ID, with world-scoped Item Profile Overrides applied through its existing pipeline.
- Item Instance State v1 is a separate per-ItemStack component and currently stores only provisional item level.
- Future generated per-instance facts and effective stat resolution are not implemented.

The current ItemRpgDefinition embeds the minimal ItemRpgProfile (base damage and attack speed). Its future relationship to richer RPG Definition/Stat data must be decided explicitly. Definition → Profile precedence, field-level merge and source precedence remain separate M0 architecture work; PR #54 does not implement them.

Future catalogs should reuse the existing Formula Engine for expressions. Stat Resolver is an orchestration/resolution layer, not a second formula language/runtime. Physical resource layout and precedence for the future catalogs remain open.
