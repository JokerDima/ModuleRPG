# M0 — контракт идентификаторов, схем и значений

**Статус:** рекомендуемый технический baseline для следующего вертикального среза; не является подтверждённым пользовательским решением и не означает реализованный runtime.  
**Дата:** 2026-12-28  
**Целевая среда:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.  
**Связанные документы:** [DATA_PIPELINE.md](DATA_PIPELINE.md), [M0_IMPLEMENTATION_NOTES.md](M0_IMPLEMENTATION_NOTES.md), [DECISIONS.md](DECISIONS.md), [SPEC.md](SPEC.md), [TESTING.md](TESTING.md).

## 1. Назначение и границы

Документ сужает общую архитектуру Data Pipeline до минимальных контрактов, которые можно реализовать и проверить до Scanner, Generated, Overrides, Review и собственного persistence.

Первый следующий срез должен доказать:
- устойчивую идентичность объекта и RPG-определения;
- типизированную структуру профиля и предсказуемое декодирование;
- отделение структурной ошибки от семантической ошибки и рекомендации;
- стабильную машинно-читаемую диагностику;
- отсутствие выдуманного provenance, когда API не предоставляет источник.

Не входит в этот срез:
- универсальный JSON object model или собственный язык данных;
- полный multi-source merge engine;
- Scanner/Classifier и автоматическая генерация профилей;
- физическое хранилище Overrides/Generated/Review;
- миграции persistent данных, сетевой DTO и UI диагностики;
- изменение vanilla attributes, combat или других игровых эффектов.

## 2. Идентификаторы

### 2.1 Minecraft registry object ID

- Использовать namespaced ID Minecraft (тип Identifier, формат namespace:path) для ссылки на зарегистрированный объект.
- Для текущего Item Data Map ключ профиля — именно ID предмета из ITEM registry.
- Registry ID не заменяется display name, translation key, Java class name, порядком обхода или индексом массива.
- Отсутствие registry entry означает unresolved/orphaned reference, а не повод подбирать похожий объект.

### 2.2 RPG definition ID

- Самостоятельные RPG definitions в будущем получают собственный namespaced ID.
- Definition ID и Minecraft registry object ID — разные смысловые пространства, даже если строковое представление совпадает.
- Нельзя автоматически выводить Definition ID из registry ID или наоборот.
- В текущем Item Data Map prototype отдельного Definition ID нет: профиль прикреплён непосредственно к ID предмета.
- Не вводить обёртки/иерархию ID только ради абстракции. Раздельные типы вводить тогда, когда API одновременно принимает несколько семантически разных ID и компилятор должен предотвращать их смешение.

### 2.3 Field ID и source identity

- Внутренние ID полей стабильны, машинно-читаемы и не локализуются; рекомендуемый стиль — lowercase snake_case.
- Display labels и описания локализуются отдельно.
- Source identity должна быть структурированной: тип источника, владелец/namespace, ключ ресурса и scope — отдельные поля, а не одна строка, собранная конкатенацией.
- Точная модель Source ID и включение pack ID остаются открытыми до прототипа получения provenance из штатного resource pipeline.

## 3. Schema versioning

- schema_version обязателен для ModuleRPG-owned persistent formats и самостоятельных форматов, для которых ModuleRPG отвечает за миграцию.
- Не добавлять schema_version механически в каждую запись и в текущий NeoForge Item Data Map JSON: его структура декодируется зарегистрированным Codec, а совместимость этого контракта управляется версией/релизом ModuleRPG и проверкой Codec.
- Если для отдельного datapack definition format будет нужен независимый жизненный цикл совместимости, его versioning задаётся на уровне соответствующего формата/manifest после отдельного решения.
- Неизвестная будущая версия persistent schema — read-only/quarantine + диагностика; автоматический downgrade или перезапись запрещены.
- Breaking schema changes должны иметь явный migration path либо явный отказ с сохранением исходных данных. Молчаливая интерпретация старых полей запрещена.

## 4. Typed values и Codec contract

- Каждая runtime-модель — типизированный Java record/class с явным Codec; не использовать произвольный Map<String, Object> или универсальный JSON tree как runtime-модель.
- Каждое поле документирует: стабильный ID, тип, смысл/единицу, обязательность, допустимый диапазон, null/absence semantics и merge policy (когда merge появится).
- Отсутствующее обязательное поле — ошибка декодирования. Отсутствующее необязательное поле получает только явно объявленный default.
- null не является remove/disable. Для nullable-поля он допустим только при явном контракте.
- Числовые значения должны быть конечными; ограничения знака и диапазона задаются конкретным полем. Не вводить произвольные верхние пределы без доменного обоснования.
- Значения и единицы измерения не должны зависеть от локализации.

### 4.1 Текущий ItemRpgProfile

Фактический код на базе PR #20:
- base_damage: finite double, значение не меньше нуля;
- attack_speed: finite double, значение строго больше нуля;
- оба поля обязательны в текущем Codec;
- профиль декодируется из Item Data Map и публикуется в per-server immutable snapshot.

Это пока контракт декодирования, а не окончательная игровая семантика. Точные единицы/интерпретация attack_speed, связь base_damage с vanilla attribute и правила применения к RPG combat остаются открытыми. Эти значения пока не меняют поведение предмета и не должны трактоваться как готовый боевой pipeline.

## 5. Валидация

Разделять четыре уровня:

1. **Decode/type validation** — формат, типы, обязательные поля, корректность ID и Codec decode.
2. **Structural validation** — ограничения значений, допустимые варианты, размер/глубина и форма коллекций.
3. **Semantic validation** — ссылки, совместимость типов, зависимости, циклы и доменные инварианты.
4. **Advisory diagnostics** — рекомендации баланса и качества настройки; сами по себе не блокируют публикацию.

Обязательные ошибки Core блокируют затронутую запись или согласованную dependency group; глобально неконсистентный snapshot не публикуется. Предупреждения и рекомендации не должны незаметно менять входные значения.

Точная граница изоляции ошибки (record/profile/group/snapshot) задаётся конкретным форматом и тестами. Нельзя обещать изоляцию записи, если underlying loader уже отбросил её до того, как ModuleRPG получил результат.

## 6. Diagnostics и provenance

Минимальная машинно-читаемая диагностика:
- стабильный code, не зависящий от текста сообщения;
- severity;
- ID ресурса/профиля и field path, если применимо;
- source identity только если источник достоверно известен;
- параметры контекста для локализованного сообщения;
- понятное действие/рекомендация, если оно существует.

Текст сообщения локализуется и не используется как ключ логики или теста.

Provenance разделяется на:
- компактные runtime metadata, если они нужны для применения/синхронизации;
- расширенный diagnostic provenance/merge trace, который можно запрашивать отдельно.

**Запрет на выдуманный provenance:** если effective Data Map API предоставляет только итоговое значение и не сообщает победивший pack/resource, ModuleRPG не должен подставлять предполагаемый pack по имени файла, namespace или порядку обхода. До подтверждения точного API источник помечается как неизвестный/непредоставленный, а не как Built-in или Datapack по догадке.

Provenance объясняет происхождение, но не предоставляет права на изменение данных.

## 7. Минимальный план тестирования

Pure unit tests:
- валидный Codec round-trip;
- отсутствующее обязательное поле;
- неправильный тип;
- NaN/Infinity и граничные значения;
- некорректный namespaced ID и unresolved reference там, где он разрешается;
- стабильность diagnostic code при изменении локализованного текста;
- неизвестная schema version и migration fixtures для будущих persistent formats;
- отсутствие неявного преобразования null в remove/disable.

NeoForge tests:
- сохранить текущие GameTests Item Data Map lifecycle;
- отдельно проверить initial empty effective catalog;
- проверить, что профиль без RPG Data Map не меняет vanilla item behavior (когда появится consumer);
- не приписывать Data Map source provenance, пока точная возможность не подтверждена API/prototype.

## 8. Критерии выхода этого этапа

Этап считается завершённым, когда:
- контракты ID/schema/value описаны без смешения registry IDs и RPG definition IDs;
- текущий ItemRpgProfile имеет однозначно тестируемые Codec constraints;
- diagnostics имеют стабильные codes и разделены по уровням;
- source provenance не выдумывается;
- unit tests покрывают декодирование и валидацию;
- NeoForge GameTests подтверждают интеграцию с фактическим lifecycle;
- документация и VERIFICATION.md отражают только реально проверенные результаты.

До выполнения этих критериев нельзя объявлять полный Data Pipeline готовым.


## 9. Первый типизированный Definition slice — PR #26

**Статус:** реализация находится в PR #26 и ожидает локальной проверки; merge и успешные тесты пока не заявляются.

Срез вводит:
- отдельные value types `RpgDefinitionId` и `RegistryObjectId`, оба основаны на namespaced `Identifier`, но не взаимозаменяемы на уровне Java;
- `ItemRpgDefinition`: самостоятельный RPG Definition ID, ссылка на Minecraft item registry object и типизированный `ItemRpgProfile`;
- стабильные `DiagnosticCode` и `DiagnosticSeverity`, структурированный `RpgDiagnostic` и immutable `ValidationResult`;
- чистый `ItemRpgDefinitionValidator`, который получает predicate разрешения registry reference от вызывающей стороны, выявляет повторные Definition IDs и unresolved item references, сортирует диагностики детерминированно.

Валидация не обращается к глобальному Minecraft registry сама: это сохраняет pure-JVM тестируемость и позволяет вызывать её с registry view нужного контекста. Она не угадывает provenance.

**Граница среза:** это модель и валидатор, не datapack registry, resource loader, multi-source merge, persistence, network sync, localization UI или gameplay consumer. Item Instance State не добавляется: его persistent identity/lifecycle и schema требуют отдельного контракта. Текущий Item Data Map → per-server snapshot lifecycle остаётся независимым.

`ItemRpgProfile` также получает constructor-level проверки тех же finite/sign invariants, которые уже обеспечивал Codec. Это не меняет игровые значения, а запрещает создать некорректный объект обходом Codec.


## World Item Profile Override schema v1 (PR #50)

Согласованный первый runtime consumer контракта — частичный world-scoped patch поверх effective Item Data Maps.

- File: <world>/data/modulerpg/item_profile_overrides.json.
- Root: только schema_version: 1 и объект overrides.
- Override key: namespaced item registry ID, который уже имеет effective base ItemRpgProfile.
- Allowed patch fields: base_damage (finite, >= 0) и attack_speed (finite, > 0).
- Missing field = inherit from base; explicit null is invalid; empty patch is invalid.
- Unknown root field, malformed JSON, duplicate JSON key, invalid document shape or unknown schema version rejects the whole document and retains LKG.
- Unknown patch field, invalid value, invalid item ID or missing base profile rejects that record only and emits a stable diagnostic; other valid records still apply.
- Removing a record or the file reverts to the base profile. V1 does not create profiles, disable profiles, or define tombstones.
- The file belongs to one world save. No global config or client-side authority is introduced.
- The runtime snapshot publishes the effective profiles and deterministic diagnostics together.

This schema contract is implemented by PR #50, merged into `main` as `02c7b08f47c5144cab698496f64020b90adec3be`. The developer confirmed `clean test`, all 13 required GameTests and dedicated-server startup/reload/reversion smoke on the final runtime code head. This implementation evidence does not imply that the broader Definitions/Profiles/Instances pipeline, Scanner/Classifier or universal source merge is complete.
