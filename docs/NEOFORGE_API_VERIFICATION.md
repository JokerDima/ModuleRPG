# ModuleRPG — NeoForge 26.4.1.5-beta API verification

**Статус:** source-level проверка исходников точной целевой версии; PR #52 с retained Item Definition reload listener скомпилирован и прошёл локальный dedicated-server smoke. Source-level API inspection и runtime evidence имеют разные границы.  
**Дата проверки:** 2026-12-28  
**Целевая среда:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.  
**Исходный baseline NeoForge:** commit `827c61cfc12318b2618280233699b9c28a8983be` (merge PR #3814).  
**Исторический baseline ModuleRPG:** `main` на `f2ef3ef256c3f61e4f602a36112d3b6aac33db` (merge PR #9). Текущий main после PR #52: `032041266e3262ab7ffeb60d939afa5e5c56cb47`.

Этот документ фиксирует то, что удалось подтвердить непосредственно по исходникам целевой версии NeoForge. Он уточняет техническую сторону [DATA_PIPELINE.md](DATA_PIPELINE.md), но не заменяет его архитектурные инварианты.

## 1. Метод и границы проверки

Официальный Maven changelog для `26.4.1.5-beta` указывает PR #3814 как изменение этой версии. PR #3814 в репозитории NeoForge объединён commit `827c61cfc12318b2618280233699b9c28a8983be`. Поэтому API-сверка выполнялась по исходникам именно этого commit, а не по текущей ветке `26.4.x` и не по Javadocs более поздних beta-сборок.

Проверены исходники NeoForge, патчи Minecraft, документация Test Framework и текущий `build.gradle` ModuleRPG. Это source-level verification: API-контракты и lifecycle изучены, но отдельный прототип ещё не написан и не скомпилирован.

**Не утверждается:** что runtime Data Pipeline уже существует, что dedicated server/GameTests прошли или что все нижеописанные решения уже подтверждены запуском игры.

## 2. Server lifecycle и точка запуска Scanner

### 2.1 События запуска сервера

- `ServerAboutToStartEvent` вызывается **до начала загрузки чего-либо сервером**. Это не точка, в которой можно считать datapack registries, tags и серверные ресурсы готовыми. Использовать его как универсальную точку запуска Scanner нельзя.
- `ServerStartedEvent` вызывается после `ServerStartingEvent`, когда сервер доступен и готов к игре. Он пригоден для действий, которым нужен уже запущенный сервер, но не заменяет reload pipeline и не является подходящим местом для построения данных, зависящих от каждой перезагрузки datapack.
- Следовательно, предложение сканировать реестры в `ServerAboutToStartEvent` отклоняется. Для Scanner, зависящего от datapack/tags/data maps, предпочтителен server reload lifecycle.

### 2.2 `AddServerReloadListenersEvent`

Подтверждено в целевой версии:

- Событие вызывается на NeoForge game event bus при создании серверных ресурсов, в том числе при каждом datapack reload.
- В событие передаётся текущий `ReloadableServerResources`.
- Listener добавляется через `addListener` либо `addRetainedListener(ListenerKey, listener)`.
- Retained listener доступен через соответствующий `ReloadableServerResources#getListener(ListenerKey)` в рамках текущего поколения серверных ресурсов.
- Для порядка выполнения существует граф зависимостей `addDependency(first, second)`. По умолчанию добавленный модом listener выполняется после vanilla listeners; для зависимости от другого mod listener порядок следует объявлять явно.
- Цикл в графе зависимостей приводит к ошибке сортировки reload listeners.

Это подходит для повторяемого построения нового snapshot при первом запуске мира и при `/reload`.

### 2.3 Registry/tag context внутри reload listener

NeoForge предоставляет `ContextAwareReloadListener`. В нём доступны:

- `getRegistryLookup()` — `HolderLookup.Provider` текущего reload с обновлённым tag context;
- `getContext()` — condition context текущей загрузки.

`SimplePreparableReloadListener` в целевой версии расширяет `ContextAwareReloadListener`. Поэтому контекст доступен в обеих фазах — `prepare` и `apply`. После завершения reload NeoForge очищает context-aware listener context. Нельзя сохранять lookup/context как долгоживущий глобальный объект и использовать его после reload.

Рекомендуемая граница:

1. В `prepare` — читать/декодировать ресурсы, получать данные через предоставленный lookup и строить независимый подготовленный результат.
2. Выполнять чистую валидацию и сборку immutable candidate snapshot.
3. В `apply` — завершить операции, которым нужен безопасный game/server executor, и опубликовать результат только после успешной проверки.
4. При ошибке не заменять активный snapshot; сохранить LKG.

Точный поток публикации и поведение при исключениях необходимо подтвердить минимальным прототипом. Нельзя считать, что любое событие reload означает, что весь reload уже полностью завершён.

### 2.4 Фактический момент применения NeoForge Data Maps

NeoForge регистрирует собственный reload listener `DataMapLoader` с ключом `NeoForgeReloadListeners.DATA_MAPS`. Однако важно различать его reload/preparation и фактическое применение данных к registry:

1. `DataMapLoader.reload(...)` загружает/подготавливает map resources и сохраняет подготовленный результат в самом listener.
2. После завершения resource reload `ReloadableServerResources.updateComponentsAndStaticRegistryTags()` применяет postponed tags и публикует `TagsUpdatedEvent.ServerDataLoad`.
3. Обработчик NeoForge `NeoForgeEventHandler.tagsUpdated` на стандартном приоритете получает retained `DataMapLoader` и вызывает `apply(event.getRegistries())`.
4. `DataMapLoader.apply` записывает Data Maps в соответствующие registry и публикует `DataMapsUpdatedEvent.SERVER_RELOAD` для обновляемых registry.

Следовательно, зависимость `addDependency(NeoForgeReloadListeners.DATA_MAPS, ...)` сама по себе **не гарантирует**, что Data Maps уже применены к registry во время `prepare` или `apply` другого reload listener. Она упорядочивает reload listeners, но фактическое применение Data Maps происходит позже — при обработке `TagsUpdatedEvent.ServerDataLoad`.

Для сборки полного snapshot, который читает уже применённые Data Maps, рекомендуемая точка — обработчик `TagsUpdatedEvent.ServerDataLoad` с приоритетом `EventPriority.LOWEST` (этот приоритет выполняется последним; обработчик NeoForge использует стандартный `NORMAL`). Так ModuleRPG запускается после штатного `DataMapLoader.apply`. Это нужно подтвердить GameTest, особенно если сторонние моды также меняют registry data в этом событии.

`DataMapsUpdatedEvent.SERVER_RELOAD` полезен для per-registry cache/update hooks, но событие возникает внутри применения Data Maps и не означает, что весь набор registry maps уже обработан. Не использовать его как общий «все Data Maps готовы» сигнал без явного учёта всех нужных registry.

Собственный `SimplePreparableReloadListener` всё ещё подходит для подготовки ModuleRPG resource inputs, Scanner observations и decode/validation. Но финальное объединение с Data Maps и публикацию snapshot следует выполнять после их фактического применения, не читая Data Maps преждевременно в reload listener.

## 3. Datapack registries и Data Maps

### 3.1 Два режима datapack registry

В `NewDatapackRegistryEvent` целевая версия явно различает:

| API | Загрузка | Подходит для |
|---|---|---|
| `worldRegistry(...)` | Один раз при запуске мира | Определений, которые не обязаны обновляться через `/reload` |
| `reloadableRegistry(...)` | При запуске и при `/reload` | Определений, которые должны перезагружаться вместе с datapack |

Это не одно и то же. Если ModuleRPG требует обновления профилей без перезапуска мира, нужно рассматривать `reloadableRegistry` или обычный reloadable resource/Data Map, а не world registry по умолчанию.

### 3.2 Ограничения синхронизации datapack registries

- `worldRegistry` может быть зарегистрирован с отдельным network Codec. В этом случае клиенты должны поддерживать этот registry, а данные доступны через клиентский registry access.
- `worldRegistry` без network Codec не требует наличия такого registry у клиента и не синхронизирует его данные.
- `reloadableRegistry` в этой версии не поддерживает встроенную синхронизацию registry.
- `RegisterDataMapTypesEvent` явно запрещает synced Data Map для reloadable datapack registry, а также для world registry, который сам не синхронизируется.

Следствие для ModuleRPG: серверные reloadable определения могут оставаться server-authoritative, а клиентский UI получает только отдельную компактную projection/DTO через custom payload. Не следует проектировать всю модель так, будто любой custom datapack registry автоматически появится на клиенте.

### 3.3 Data Maps

Подтверждено:

- Data Map types регистрируются через `RegisterDataMapTypesEvent` на mod event bus.
- Data Map описывает данные, прикреплённые к объектам конкретного registry.
- Поддерживаются обычные built-in registries и datapack registries.
- Формат ресурса поддерживает pack-level `replace`, значения для registry IDs/tags и явные `remove`.
- Для синхронизации у Data Map задаётся отдельный network Codec через `synced(...)`; возможность sync ограничена типом registry, как указано выше.
- Для сложной семантики объединения существует расширенный Data Map type/merger; это не означает, что ModuleRPG должен создавать универсальный merge engine поверх всей системы ресурсов.

Рекомендуемое применение в M0:

- Data Map — кандидат для базовых RPG-данных, прикреплённых к существующим Minecraft registry entries (например, базовый профиль предмета).
- Отдельный reloadable datapack registry — кандидат для самостоятельных определений (например, наборов/аффиксов/рун), если им нужны registry identity, Codec и штатный reload.
- Server/world Override остаётся отдельным пользовательским слоем ModuleRPG и не должен записываться в datapack ресурсы.

Окончательный выбор между Data Map и custom registry нужно сделать на вертикальном срезе по реальному shape данных, ссылкам и требованиям синхронизации.

## 4. Persistence и scope

### 4.1 SavedData в целевой версии

- `SavedDataType` имеет трёхаргументный конструктор `(Identifier, Supplier, Codec)`; NeoForge делает `DataFixTypes` nullable, поскольку моды не могут предоставить vanilla data-fixer type.
- Изменение NeoForge 26.4.0.8 отдельно удалило прежний level context из `SavedData`. Не копировать старые примеры с четырёхаргументным конструктором или предположениями о старом контексте.
- После изменения SavedData требуется корректно помечать dirty state через `setDirty()`, иначе изменения не будут сохранены.

### 4.2 Server save vs dimension save

Исходники NeoForge используют оба уровня:

- `MinecraftServer#getDataStorage()` — хранилище уровня server save. Внутренний пример `ServerSessionData` использует его для серверных session attachments.
- `ServerLevel#getDataStorage()` — хранилище конкретного уровня/dimension. Внутренний `LevelAttachmentsSavedData` использует его для level attachments.

Для ModuleRPG данные, общие для всего мира/сервера и не привязанные к измерению, следует сначала рассматривать в server save scope. Dimension-specific data должна храниться в соответствующем `ServerLevel` scope. Это позволяет не привязывать общие RPG Overrides к Nether/End случайно.

NeoForge test source для server session attachments указывает файл под `server.getWorldPath(LevelResource.DATA)`; это подтверждает связь server-level SavedData с каталогом активного save. Не следует вручную конструировать путь по догадке: использовать предоставленный Minecraft storage API.

### 4.3 Выбор механизма

- ItemStack instance state — vanilla Data Components.
- Player/Entity/Chunk/BlockEntity state — подходящие NeoForge attachments с явно заданной persistence/sync policy.
- Небольшие world/server metadata, revision и компактные настройки — SavedData.
- Большие каталоги профилей/Generated/Review не помещать автоматически в один SavedData blob. Для них оценить отдельные файлы под world save data directory с безопасной записью, manifest/generation и backup.

Путь, формат и атомарность собственного файлового хранилища ModuleRPG всё ещё требуют прототипа на Windows и dedicated server.

## 5. Networking и синхронизация

### 5.1 Payload registration

- Custom payloads регистрируются на mod event bus через `RegisterPayloadHandlersEvent` и `PayloadRegistrar`.
- Payload должен быть зарегистрирован до отправки и может передаваться только в protocol phase, для которой зарегистрирован.
- По умолчанию handlers выполняются на main thread.
- Payload всегда сериализуется, включая integrated/LAN memory connections. Singleplayer не позволяет игнорировать сериализацию и Codec.
- `OnDatapackSyncEvent` вызывается при подключении игрока и при `/reload`, до отправки tags и recipes. Он предоставляет `getRelevantPlayers()`: одного входящего игрока или всех игроков при общей синхронизации.

Рекомендуемая модель: сервер публикует snapshot; при join/reload отправляет клиенту только необходимую projection/DTO с revision/hash. Сервер не отправляет полный каталог файлов, private Overrides или диагностическую историю.

### 5.2 Размеры пакетов

Не подтверждены универсальные ограничения «клиент 1 MiB» или «сервер 32 KiB» как общий контракт NeoForge 26.4.1.5-beta.

В целевой версии есть Generic Packet Splitter для oversized packets; его локальная конфигурация задаёт предел размера собранного split packet по умолчанию 128 MiB (диапазон настройки 1–2048 MiB). Это защитный механизм транспорта, а не рекомендуемый бюджет ModuleRPG. ModuleRPG всё равно обязан установить собственные намного меньшие лимиты для DTO, числа элементов, строк, вложенности и времени обработки.

Конкретный payload budget определяется после замеров вертикального среза; значения не копировать из неподтверждённых экспертных ответов.

## 6. GameTests и существующая конфигурация проекта

### 6.1 Модель NeoForge 26.4.1.5-beta

- `RegisterGameTestsEvent` вызывается на mod event bus при загрузке registry data, когда GameTests включены.
- В Minecraft есть registries `test_environment` и `test_instance`; они участвуют в загрузке тестовых определений.
- Это не означает, что поддерживается только ручное создание datapack JSON-тестов.
- NeoForge Test Framework сохраняет code-first API: `@TestHolder`, `@GameTest`, `@EmptyTemplate`, `DynamicTest#onGameTest` и `ExtendedGameTestHelper`.
- Документация `NEOGAMETESTS.md` целевой ветки содержит рабочий code-based путь регистрации/автоматизации тестов.

Поэтому утверждение «старый `@GameTest` полностью заменён datapack test_instance/test_environment» некорректно. Registry model участвует в регистрации, но NeoForge Test Framework предоставляет актуальную аннотационную/code-first интеграцию.

### 6.2 ModuleRPG

В `build.gradle` объявлен ModDevGradle run configuration `gameTestServer` с `type = "gameTestServer"` и namespace ModuleRPG. Точное имя Gradle task подтверждено командой `gradlew tasks`: `runGameTestServer`. После добавления Test Framework запуск подтверждён разработчиком для PR #19 и #20; см. `VERIFICATION.md`.

## 7. Рекомендуемая техническая схема M0

Предварительная схема, которую следует проверить вертикальным прототипом:

1. Зарегистрировать один Data Map для базового профиля одного предмета (например, `minecraft:diamond_sword`) либо выбрать custom reloadable registry, если тест покажет, что profile shape лучше ему соответствует.
2. Зарегистрировать retained `SimplePreparableReloadListener` с `ListenerKey` через `AddServerReloadListenersEvent`. Использовать его для загрузки собственных ModuleRPG resources, decode/validation и подготовки Scanner observations.
3. Не читать уже применённые Data Maps из prepare/apply этого listener: `DataMapLoader.apply` вызывается позже, внутри обработки `TagsUpdatedEvent.ServerDataLoad`.
4. Подписаться на `TagsUpdatedEvent.ServerDataLoad` с `EventPriority.LOWEST`. В этом обработчике получить prepared ModuleRPG inputs через `event.getServerResources().getListener(MODULE_RPG_LISTENER_KEY)`, а актуальные registry/tags/Data Maps — через `event.getRegistries()`. На этом этапе объединить источники и собрать final candidate snapshot.
5. Проверить порядок обработчиков тестом: NeoForge `tagsUpdated` listener использует стандартный `NORMAL`, а `LOWEST` выполняется последним. Если сторонние моды также изменяют registry data в этом событии, определить и задокументировать совместимый порядок.
6. Выполнить semantic validation и опубликовать целый immutable snapshot только после успешной сборки; при ошибке оставить LKG. Измерить стоимость финальной сборки в event handler. Тяжёлую независимую работу по возможности подготовить раньше.
7. Хранить server/world Overrides и revision в server-save scope; отдельно проверить необходимость файлового каталога для Generated/Review.
8. Для клиентского интерфейса использовать native synced Data Maps там, где они подходят, и custom payload projection для данных reloadable registry/Overrides.
9. Синхронизировать projection при join и reload, проверять revision/hash, не считать клиент авторитетом.
10. Добавить unit tests для pure core и GameTests для reload/persistence/sync, затем проверить dedicated server.

## 8. Что остаётся непроверенным

1. Компиляция минимального listener/Data Map/registry adapter непосредственно в ModuleRPG.
2. Реальное поведение первого server load и повторного `/reload` с несколькими datapacks, tags и ошибочной записью.
3. Точный момент и поток публикации snapshot, включая rollback/LKG при исключении в prepare/apply.
4. Сохранение/загрузка Override и Generated на двух разных мирах, restart и dedicated server.
5. Проверка порядка `TagsUpdatedEvent.ServerDataLoad` при `EventPriority.LOWEST` в присутствии других модов, подписанных на тот же event.
6. Клиентская регистрация payload handler, реальный sync join/reload и обработка несовместимого клиента.
7. Выбор Data Map vs reloadable registry на конкретном profile schema.
8. Безопасное файловое хранилище ModuleRPG: path traversal/symlink, atomic replace, crash recovery, disk-full.
9. Точные hard limits для JSON/Codec и custom DTO.
10. Запуск существующего `gameTestServer` run configuration и получение достоверного результата тестов.

Эти пункты требуют небольшого компилируемого прототипа и тестов, а не дополнительных общих архитектурных заключений.

## 9. Источники и проверенные исходники

### Точная версия и commit
- [NeoForge 26.4.1.5-beta Maven directory/changelog](https://maven.neoforged.net/releases/net/neoforged/neoforge/26.4.1.5-beta/)
- [NeoForge PR #3814 — merge commit 827c61c](https://github.com/neoforged/NeoForge/pull/3814)
- [NeoForge exact source commit 827c61c](https://github.com/neoforged/NeoForge/tree/827c61cfc12318b2618280233699b9c28a8983be)

### Ключевые файлы исходников на exact commit
- [TagsUpdatedEvent.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/event/TagsUpdatedEvent.java)
- [NeoForgeEventHandler.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/common/NeoForgeEventHandler.java)
- [ReloadableServerResources.java.patch](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/patches/net/minecraft/server/ReloadableServerResources.java.patch)
- [EventPriority.java](https://github.com/neoforged/Bus/blob/main/src/main/java/net/neoforged/bus/api/EventPriority.java)
- [AddServerReloadListenersEvent.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/event/AddServerReloadListenersEvent.java)
- [ContextAwareReloadListener.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/resource/ContextAwareReloadListener.java)
- [NeoForgeReloadListeners.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/resource/NeoForgeReloadListeners.java)
- [DataMapLoader.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/registries/DataMapLoader.java)
- [NewDatapackRegistryEvent.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/registries/NewDatapackRegistryEvent.java)
- [DataMapType.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/registries/datamaps/DataMapType.java)
- [RegisterDataMapTypesEvent.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/registries/datamaps/RegisterDataMapTypesEvent.java)
- [ServerAboutToStartEvent.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/event/server/ServerAboutToStartEvent.java)
- [ServerStartedEvent.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/event/server/ServerStartedEvent.java)
- [OnDatapackSyncEvent.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/event/OnDatapackSyncEvent.java)
- [RegisterPayloadHandlersEvent.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/network/event/RegisterPayloadHandlersEvent.java)
- [ServerSessionData.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/attachment/ServerSessionData.java)
- [LevelAttachmentsSavedData.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/attachment/LevelAttachmentsSavedData.java)
- [RegisterGameTestsEvent.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/event/RegisterGameTestsEvent.java)
- [NeoForge Test Framework GameTest guide](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/docs/NEOGAMETESTS.md)

### ModuleRPG
- [build.gradle on main](https://github.com/JokerDima/ModuleRPG/blob/main/build.gradle)
- [DATA_PIPELINE.md](DATA_PIPELINE.md)

## 10. Первый кодовый вертикальный срез

В рабочей ветке добавлен минимальный source prototype для проверки цепочки:

`ItemRpgProfile Codec → Item Data Map → TagsUpdatedEvent.ServerDataLoad (LOWEST) → immutable per-server snapshot`.

Кодовые элементы:

- `ItemRpgProfile` — минимальная структура `base_damage` / `attack_speed` с числовой Codec validation.
- `ItemRpgDataMaps` — регистрация Data Map для `Registries.ITEM`.
- `data/modulerpg/data_maps/item/item_profile.json` — встроенный профиль `minecraft:diamond_sword`.
- `ProfileSnapshotLifecycle` — чтение Data Map после штатного применения и публикация snapshot.
- `ProfileSnapshotStore` — immutable snapshot cache, разделённый по экземплярам MinecraftServer и очищаемый при `ServerStoppedEvent`.

Это только загрузка/публикация данных. M0 prototype **не меняет** vanilla damage/attack speed и не реализует Scanner, Generated, Review, Overrides, SavedData persistence или network sync. Позднее source code был скомпилирован и запущен; NeoForge GameTestServer проверил initial catalog и datapack reload lifecycle в PR #19/#20. Это не означает, что весь Data Pipeline или RPG runtime реализован.

### Локальная проверка владельцем

После получения ветки PR:

1. `.\gradlew.bat clean runClient`
2. Создать/открыть singleplayer world.
3. В latest.log найти сообщение `Published M0 item-profile snapshot revision 1: minecraft:diamond_sword base_damage=7.0, attack_speed=1.6`.
4. Выполнить `/reload`; ожидать revision 2 с теми же значениями.
5. Закрыть мир и открыть другой; для нового server instance revision должен начинаться с 1.

Если профиль не загружается, snapshot не публикуется, а предыдущий корректный snapshot остаётся активным. Ни один из этих шагов пока не выполнен в целевой среде.


## 10. Фактическое подтверждение GameTestServer и Item Profile reload (2026-12-28)

Gradle task `runGameTestServer` существует и был запущен разработчиком. PR #19 подтвердил initial effective catalog; PR #20 подтвердил реальный world-datapack reload, изменение профиля, удаление одной и всех Data Map entries, empty snapshot publication, controlled LKG failure injection и cleanup. Подробные результаты и ограничения доказательства находятся в `docs/VERIFICATION.md`. Эти runtime tests подтверждают ModuleRPG integration на точной версии Minecraft 26.4.1 / NeoForge 26.4.1.5-beta, но не обычный dedicated `runServer` и не полный multi-source pipeline.


## 11. ItemStack Data Components — exact-version source verification (2026-12-28)

The target NeoForge branch `26.4.x` was inspected at upstream commit `025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d`. The following API path is present in that exact branch:

- `DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, modId)` creates a specialized Data Component deferred register.
- `registerComponentType(name, builder -> builder.persistent(codec))` registers a typed persistent component.
- The deferred register is attached to the mod event bus with `register(modBus)`.
- NeoForge's own test fixture `EnergyTests.TestMod` uses the same registration path and adds `.networkSynchronized(ByteBufCodecs.VAR_INT)` when a network codec is desired.
- `ItemStack.CODEC` is used by NeoForge's `AttachmentTests.dynamicDataContentSerialization`; the test constructs registry-aware serialization ops from `server.registryAccess().createSerializationContext(NbtOps.INSTANCE)`.
- NeoForge source uses `ItemStack.isSameItemSameComponents` as the item+component compatibility predicate in transfer and inventory paths.

Upstream source references (all at commit `025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d`):
- [DeferredRegister.java — DataComponents and registerComponentType](https://github.com/neoforged/NeoForge/blob/025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d/src/main/java/net/neoforged/neoforge/registries/DeferredRegister.java)
- [EnergyTests.java — persistent and optional network Codec](https://github.com/neoforged/NeoForge/blob/025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d/tests/src/junit/java/net/neoforged/neoforge/unittest/transfer/EnergyTests.java)
- [AttachmentTests.java — ItemStack.CODEC with registry-aware NBT ops](https://github.com/neoforged/NeoForge/blob/025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d/tests/src/main/java/net/neoforged/neoforge/debug/attachment/AttachmentTests.java)
- [ItemStack.java.patch — component comparison usage](https://github.com/neoforged/NeoForge/blob/025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d/patches/net/minecraft/world/item/ItemStack.java.patch)

This confirms the upstream API shape, not ModuleRPG compilation or runtime behavior. **Status superseded by PR #39:** current ModuleRPG main now registers both the persistent Codec and `ItemRpgInstanceState.STREAM_CODEC` through `.networkSynchronized(...)`; PR #40 subsequently verified the component on a real client. See the implementation update below. The custom-payload APIs in section 13 are now used by the development-only implementation in PR #42; their current compile and runtime verification status is recorded in that PR.


## 12. BlockEntity inventory serialization path — exact-version source check (2026-12-28)

For the NeoForge 26.4.x source commit 025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d:

- NeoForge BlockSnapshot captures block-entity data with BlockEntity.saveWithFullMetadata(level.registryAccess()).
- BlockSnapshot.recreateBlockEntity(provider) delegates to BlockEntity.loadStatic(pos, state, tag, provider).
- BlockSnapshot.restoreBlockEntity(level, pos) recreates the live block entity and calls loadWithComponents(TagValueInput.create(...)).
- LevelChunk serialization also calls saveWithFullMetadata for live block entities.

Sources:
- https://github.com/neoforged/NeoForge/blob/025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d/src/main/java/net/neoforged/neoforge/common/util/BlockSnapshot.java
- https://github.com/neoforged/NeoForge/blob/025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d/patches/net/minecraft/world/level/block/entity/BlockEntity.java.patch
- https://github.com/neoforged/NeoForge/blob/025fa8fb1ce8e1c89f0eb0175d4406e1da8a271d/patches/net/minecraft/world/level/chunk/LevelChunk.java.patch

This confirms the serialization API path used by the PR #31 GameTest. It does **not** prove disk write/read durability or process-restart behavior; the GameTest does not perform those operations.


## 13. Custom play payload API — exact target branch source check (2026-12-29)

The repository's `gradle.properties` targets Minecraft `26.4.1` and NeoForge `26.4.1.5-beta`. The upstream source baseline recorded above (`827c61cfc12318b2618280233699b9c28a8983be`) was inspected for the following custom networking APIs:

- `RegisterPayloadHandlersEvent` is an `IModBusEvent`; register a listener on the mod event bus and create a registrar with a non-empty network version.
- `PayloadRegistrar.playToServer(type, codec, handler)` registers a server-bound PLAY payload.
- `PayloadRegistrar.playToClient(type, codec, handler)` registers a client-bound PLAY payload.
- The default handler thread is MAIN; `executesOn(HandlerThread)` can change it. Keep gameplay validation and mutation on the server main thread.
- `IPayloadContext.player()` returns the sending `ServerPlayer` for server-bound PLAY payloads; `enqueueWork` is available when a handler is deliberately configured off-main-thread.
- `ClientPacketDistributor.sendToServer(payload)` is the client-side send API.
- `PacketDistributor.sendToPlayer(player, payload)`, `sendToPlayersNear(...)`, `sendToPlayersTrackingEntity(...)` and `sendToAllPlayers(...)` are server-side distribution options. The correct audience must be selected deliberately; broadcasting is not a substitute for a state ownership/visibility model.
- Payloads are always serialized, including memory connections (singleplayer/LAN); the payload ID is not written by the payload StreamCodec; payloads must be registered before send and only in their registered protocol phase.

Source references at commit `827c61cfc12318b2618280233699b9c28a8983be`:
- [RegisterPayloadHandlersEvent.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/network/event/RegisterPayloadHandlersEvent.java)
- [PayloadRegistrar.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/network/registration/PayloadRegistrar.java)
- [IPayloadHandler.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/network/handling/IPayloadHandler.java)
- [IPayloadContext.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/network/handling/IPayloadContext.java)
- [ClientPacketDistributor.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/client/java/net/neoforged/neoforge/client/network/ClientPacketDistributor.java)
- [PacketDistributor.java](https://github.com/neoforged/NeoForge/blob/827c61cfc12318b2618280233699b9c28a8983be/src/main/java/net/neoforged/neoforge/network/PacketDistributor.java)

**Historical implementation guidance for the next M0 slice (implemented in PR #42 below):** define a small server-bound intent payload with bounded primitive fields only (for example a requested inventory slot and an action enum/id). Derive the actor exclusively from `IPayloadContext.player()`; never accept a client-supplied player UUID, authoritative item level, result state, or arbitrary item payload. Validate slot bounds, current stack/component, request preconditions and any cooldown/permission policy on the server main thread, then call the existing public server facade. Send an explicit typed result to the initiating client if needed. For two-client testing, select a shared observable context and use the narrowest correct distribution path; do not claim global state replication merely because the sender's own inventory synchronizes.

This section is a historical source/API verification record. **PR #42 was merged into `main`** (актуальная база после PR #43: `590232cdf3199f5868062d31cdd933ad78f60249`; merge PR #42: `d464aaa1ee88ecea7c21613b7534c35bda22f250`). It integrates the API as a development-only server-bound PLAY payload. The request codec and registration compile on the target toolchain; the handler uses the default MAIN-thread registrar, derives the actor from `IPayloadContext.player()`, resolves the open menu/container/backing slot server-side, validates stale observed level and slot eligibility, and is gated by `modulerpg.enableNetworkSmokeTests`.

Developer-confirmed verification on PR HEAD `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`: `.\\gradlew.bat clean test` and `.\\gradlew.bat runGameTestServer` both BUILD SUCCESSFUL; all 12 required GameTests passed. A real two-client dedicated-server smoke confirmed a successful shared-chest mutation (level 42 → 43), stale-state rejections before and after mutation, invalid menu slot rejection, and a PASSED second-client observer test.

The result verifies this narrow request/handler/container flow on the exact target version. It does not establish modified-client packet-forgery resistance, creative-mode injection protection, a general anti-cheat boundary, or arbitrary third-party container atomicity.


## PR #50 — world override lifecycle integration

Source-level verification for the target NeoForge 26.4.1.5-beta build was performed against its exact source commit 827c61cfc12318b2618280233699b9c28a8983be.

- ServerStartedEvent is the initial publication boundary after the server is started.
- TagsUpdatedEvent.ServerDataLoad is the datapack/server-data reload boundary. The ModuleRPG listener remains at EventPriority.LOWEST so the effective Data Maps have been applied first.
- MinecraftServer.getWorldPath(LevelResource.DATA) is the world-scoped data directory used for the override document.
- These API observations establish the intended integration points; compilation and runtime behavior must still be verified against the project build.

## PR #50 runtime evidence update — 2026-12-29

The exact-version lifecycle/API source review remains tied to NeoForge 26.4.1.5-beta. Developer runtime evidence confirms the integration on the project toolchain: dedicated-server startup loaded the world-scoped override, and a live `/reload` after editing the JSON published the new effective profile without restarting the server. A subsequent empty override document restored the effective Data Map base value. These are local developer-confirmed results; no GitHub Actions run/status is present for the PR head.


## PR #52 — reload listener source check (2026-12-29)

Для текущего implementation branch повторно проверены исходники NeoForge baseline `827c61cfc12318b2618280233699b9c28a8983be`:

- `AddServerReloadListenersEvent` находится на `NeoForge.EVENT_BUS`, передаёт текущий `ReloadableServerResources` и предоставляет `addRetainedListener(ListenerKey, listener)`.
- Патч `ReloadableServerResources` показывает map retained listeners, метод `getListener(ListenerKey)`, построение списка listeners при создании нового поколения ресурсов и очистку ContextAware context после завершения reload.
- `ContextAwareReloadListener` предоставляет registry/condition context на время reload. Item Definition loader не сохраняет эти временные объекты.
- `TagsUpdatedEvent.ServerDataLoad` относится к более поздней точке после применения postponed tags. Для независимого Definition resource catalog выбран отдельный retained reload listener, а не публикация через существующий Item Profile lifecycle.
- Loader использует `SimplePreparableReloadListener`: resource enumeration и decode происходят в prepare, immutable candidate устанавливается в apply.

**Границы подтверждения:** source-level API inspection не заменяет компиляцию против установленного Gradle dependency и запуск. Семантика успешного/неуспешного полного reload, priority одинаковых resource paths и listener retrieval должны быть подтверждены ручным smoke/GameTest на целевой сборке. До этого LKG across failed reload не объявляется проверенным.


## PR #52 runtime confirmation (2026-12-29)

The Item Definition retained reload listener compiled against the target project toolchain and was exercised on a dedicated server. A valid datapack resource was discovered and published at startup and after `/reload`; malformed JSON and unresolved item references were isolated to their resources while a valid sibling remained. This confirms the basic listener registration, resource enumeration, decode/validation and publication path. It does not verify cross-pack priority conflicts or last-known-good behavior after a complete failed Minecraft resource reload. See `TESTING.md` for the exact manual evidence and limitations.
