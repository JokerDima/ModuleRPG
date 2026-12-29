# M0 — заметки по реализации Data Pipeline

**Статус:** рабочие технические заметки; не являются окончательным контрактом API или утверждённой реализацией.  
**Дата:** 2026-12-28  
**Этап:** M0 — Bootstrap, Data Pipeline и диагностика.  
**Профильная спецификация:** [DATA_PIPELINE.md](DATA_PIPELINE.md) содержит сводный архитектурный baseline. Item Data Map/profile snapshot lifecycle и typed Definition/Profile validation частично реализованы. Item Instance State schema v1, mutation/transaction, persistence smoke, native network codec, server-authoritative facade и opt-in development-only validated open-container action реализованы в PR #30–#42. PR #42 проверен разработчиком на 12 required GameTests и двух клиентах. Это всё ещё не полный Data Pipeline и не CI verification. Schema migration/recovery, source merge, loader, Generated/Overrides/Review и Scanner/Classifier остаются открытыми. Физические детали собственного storage требуют отдельного прототипа. См. [NEOFORGE_API_VERIFICATION.md](NEOFORGE_API_VERIFICATION.md), [VERIFICATION.md](VERIFICATION.md) и [AUDIT.md](AUDIT.md).

Этот документ сохраняет технические направления, ограничения, вопросы для проверки и план независимого ревью. Его задача — не дать потерять архитектурные выводы между обсуждением, проектированием и реализацией. Если заметка противоречит позднейшему прямому решению пользователя или утверждённой спецификации, приоритет имеет более позднее решение/спецификация, а заметка должна быть обновлена или помечена как устаревшая.

## 1. Основная архитектурная модель

Данные разделяются по происхождению, а изменяемые данные изолируются по области действия (конкретный мир или сервер).

Предполагаемые слои:

1. **Built-in resources** — определения, поставляемые ModuleRPG и другими модами в составе их ресурсов. Мод-владелец отвечает за свои определения.
2. **Owner mod profiles/registrations** — явные профили и регистрации модов, владеющих Minecraft-объектами или добавляющих RPG-контент.
3. **Datapack/build profiles** — профили сборки, загружаемые как ресурсы datapack; применяются в контексте конкретного мира/сервера.
4. **Generated** — результаты Scanner/Classifier. Слой пересоздаваемый; повторное сканирование может менять только его.
5. **Overrides** — явные ручные изменения администратора/автора сборки. Scanner никогда не записывает в этот слой.
6. **Review** — кандидаты и неоднозначные результаты автоматического обнаружения. Это очередь предложений, не активный источник игровых значений.
7. **World/server settings** — настройки RPG конкретного мира или сервера.
8. **Client-local settings** — локальные настройки отображения и интерфейса; не являются источником авторитетных игровых правил.

Слои нельзя смешивать в одну неразличимую папку: происхождение и область действия должны быть видимы из модели загрузки и диагностики.

## 2. Области хранения и авторитетность

Предварительная рекомендация:

- Встроенные ресурсы читать из resource system модов.
- Datapack-данные читать через штатный datapack/resource reload lifecycle Minecraft/NeoForge.
- Долгоживущие серверные overrides и generated-результаты хранить в управляемом ModuleRPG хранилище, привязанном к миру/серверу, а не в одной глобальной папке, общей для всех миров.
- Настройки мира хранить в world scope.
- Для dedicated server серверная конфигурация принадлежит этому экземпляру сервера и не смешивается с конфигурацией другого сервера.
- Для singleplayer authoritative gameplay state остаётся на интегрированном сервере; клиентская часть не должна самостоятельно решать игровые правила.
- Клиентские визуальные настройки хранить локально и не синхронизировать как игровые определения.

**Частично подтверждено по exact-version исходникам:** `MinecraftServer#getDataStorage` относится к server-save scope, `ServerLevel#getDataStorage` — к scope конкретного измерения; `ServerAboutToStartEvent` наступает до загрузки серверных данных; для Scanner предпочтителен retained reload listener с `ListenerKey` и context-aware registry lookup. Data Maps фактически применяются позже — внутри обработчика `TagsUpdatedEvent.ServerDataLoad`; финальную сборку snapshot, читающую Data Maps, следует выполнять после штатного `DataMapLoader.apply`, на `EventPriority.LOWEST`, а не в reload listener apply phase. Подробности и ссылки: [NEOFORGE_API_VERIFICATION.md](NEOFORGE_API_VERIFICATION.md). Физическую раскладку собственного файлового хранилища, backup/restore, права записи и dedicated/integrated behavior всё ещё нужно проверить прототипом.

Открытый вопрос для спецификации: точная физическая раскладка каталогов для singleplayer, LAN и dedicated server. Критерий выбора — строгая изоляция миров/серверов, предсказуемый backup/restore и отсутствие записи клиентом в авторитетное серверное хранилище.

## 3. Приоритеты и field-level merge

Предварительный порядок приоритета (низший → высший):

1. fallback/classifier result;
2. generated profile;
3. ModuleRPG built-in profile;
4. explicit owner-mod profile/registration;
5. datapack/build profile;
6. server/world override.

Порядок должен быть детерминированным и диагностируемым. Нельзя полагаться на порядок обхода файлов, hash map или случайный порядок регистрации.

Рекомендации по merge:

- Merge выполняется по полям, а не заменой всего JSON-профиля целиком.
- Отсутствующее поле означает «не задавать значение на этом слое», а не null/обнуление.
- Явное удаление/отключение требует отдельной однозначной операции (tombstone/disable), а не неоднозначного null.
- Для коллекций режим должен задаваться явно: replace, append/merge или другой ограниченный поддерживаемый режим. Не выводить семантику из формы массива.
- Для map/object merge должен быть определён рекурсивный или атомарный режим на уровне конкретного поля.
- Конфликт нескольких источников одинакового приоритета должен приводить к диагностике; случайный победитель недопустим.
- Нужно определить, как обрабатывается конфликт datapack-паков: опираться на документированный порядок активных packs, а не изобретать собственную сортировку.
- Все операции merge должны быть чистыми и тестируемыми без запуска Minecraft.

Возможная структура итогового объяснения поля: effective value + winning source + overridden sources + merge operation. Не обязательно сохранять полную историю каждого поля внутри каждого игрового объекта; provenance можно вынести в диагностический индекс/сопровождающую модель snapshot.

## 4. Идентичность данных и разделение моделей

- Стабильный ID: namespace:path; display name, локализованная строка, индекс registry или имя файла не являются идентичностью.
- Ссылка на Minecraft-объект должна указывать на его registry ID.
- Разделять **Definition**, **Profile** и **Instance State**:
  - Definition — декларативное определение/тип или переиспользуемая сущность;
  - Profile — RPG-параметры и правила, применяемые к Minecraft-объекту;
  - Instance State — уникальные сохранённые значения конкретного экземпляра (роллы, аффиксы, состояние, прогресс и т.п.).
- Не дублировать неизменяемые профильные данные в каждом ItemStack/entity instance без необходимости.
- Instance State должен переживать reload профилей по явно заданной политике; изменение формулы/профиля не должно молча переписывать persistent facts и историю экземпляра.
- Ссылки между профилями должны разрешаться до публикации snapshot; неизвестные обязательные ссылки и циклы наследования блокируют публикацию затронутого согласованного набора.

## 5. Generated, Overrides и Review

**Generated**
- Только результат автоматического Scanner/Classifier.
- Может быть полностью пересобран.
- Должен иметь версию алгоритма/классификатора или иные данные, позволяющие определить, почему результат изменился.
- Повторный scan не должен менять overrides, datapacks или файлы других модов.
- Запись должна быть атомарной и устойчивой к остановке/сбою процесса.

**Overrides**
- Явный слой пользовательского намерения.
- Никогда не перезаписывается Scanner, включая ситуации, когда Scanner считает override устаревшим или ошибочным.
- Устаревшие ссылки и конфликты отражаются диагностикой; автоматическое исправление не должно уничтожать исходное пользовательское значение.
- Нужны понятные операции просмотра, изменения, экспорта, удаления и отката.

**Review**
- Содержит предложения Scanner с причиной, оценкой уверенности, доказательствами/признаками и ожидаемой категорией.
- Review-запись не влияет на gameplay до явного принятия.
- Принятие должно создавать/обновлять override либо иной явный подтверждённый источник, а не незаметно повышать review в активный профиль.
- Отклонение кандидата желательно учитывать, чтобы повторный scan не создавал бесконечный поток того же предложения.

## 6. Provenance и Explainability

Для каждого итогового поля желательно уметь ответить:

- какое эффективное значение используется;
- какой источник его предоставил;
- какие более низкие значения были перекрыты;
- какой механизм merge применён;
- какой schema version и версия источника использованы;
- для generated — какой scanner/classifier rule и версия алгоритма сформировали значение.

Предварительный подход: хранить provenance в отдельном индексе/метаданных snapshot, а не раздувать каждый gameplay JSON служебными полями. Проверить, чтобы provenance оставался доступным для inspect-команд и экспорта диагностического отчёта.

Не доверять произвольным provenance-метаданным как механизму авторизации. Происхождение помогает диагностике, но права на запись определяются серверным контекстом и разрешениями.

## 7. Отсутствующий мод и удаление источника

- Удаление мода не должно автоматически уничтожать пользовательские overrides или сохранённые instance data.
- Если исходный registry object/namespace больше недоступен, профиль становится orphaned/unresolved и получает диагностику.
- Данные сохраняются в безопасном виде для возможного возврата мода/объекта или ручного экспорта/очистки.
- Нельзя бесконечно пытаться применять профиль к отсутствующему объекту.
- Нужна политика для повторного появления объекта с тем же ID и для случая, когда ID повторно используется с несовместимой семантикой.
- Автоматическое удаление старых generated-профилей допустимо только внутри generated-слоя и с контролем результата; overrides не затрагиваются.

## 8. Schema versioning и миграции

- У каждого сохраняемого формата есть явный schema_version.
- Миграции — последовательные, версионированные и детерминированные преобразования.
- Неизвестная будущая версия схемы не должна молча читаться как текущая или автоматически понижаться.
- Перед миграцией сохраняется резервная копия исходных данных либо используется эквивалентный безопасный механизм восстановления.
- Нужны dry-run/preview, отчёт о каждом преобразовании и возможность понять, какие файлы не мигрировали.
- Ошибка миграции не должна частично перезаписать оригинал.
- Разделять миграцию формата данных и изменение игрового баланса: миграция схемы не должна незаметно менять смысл профиля.
- Тестировать миграции на зафиксированных fixtures старых версий.

## 9. Pipeline загрузки и публикации

Предварительная последовательность:

1. Collect — собрать активные источники и их контекст.
2. Decode — ограниченно декодировать форматы.
3. Schema validation — проверить структуру, типы, обязательные поля и версию схемы.
4. Normalize — привести допустимые эквивалентные формы к канонической модели.
5. Resolve — разрешить registry IDs, references, inheritance и зависимости.
6. Merge — применить приоритеты и field-level semantics.
7. Semantic validation — проверить конфликты, циклы, несовместимые значения и ограничения домена.
8. Build immutable snapshot — построить неизменяемую модель, пригодную для runtime-чтения.
9. Publish atomically — опубликовать целиком согласованный snapshot.
10. Report — предоставить диагностику, provenance и итоговые счётчики.

Требования:

- Runtime не читает и не парсит JSON на каждом ударе/тике.
- Публикация snapshot атомарна: читатель видит либо старую, либо новую целостную версию.
- При ошибке построения новой версии сохраняется last-known-good snapshot.
- Ошибки отдельных независимых записей изолируются, но нельзя публиковать snapshot, если оставшийся граф ссылок/наследования неконсистентен.
- Нужна чёткая политика границ изоляции: запись, профиль, namespace, набор взаимозависимых профилей, весь snapshot.
- Snapshot получает generation/revision ID для диагностики, синхронизации и воспроизводимости.
- Не выбирать заранее конкретный concurrency primitive; достаточно контрактов immutable snapshot + atomic publication. По exact-version исходникам доступен context-aware `SimplePreparableReloadListener`; его prepare/apply phases дают registry lookup и condition context. Точный момент/поток публикации и failure/LKG behavior подтвердить прототипом; см. [NEOFORGE_API_VERIFICATION.md](NEOFORGE_API_VERIFICATION.md).

## 10. Scanner и безопасность

Scanner должен быть read-only относительно реестров и файлов других модов. Он не должен загружать/исполнять произвольные классы, скрипты или код из данных.

Защитные ограничения для внешних данных:

- ограничение размера одного файла и суммарного объёма загрузки;
- ограничение глубины JSON/AST и числа узлов;
- ограничение числа ссылок, длины строк и размера коллекций;
- защита от path traversal и некорректных namespace/path;
- защита от циклических ссылок/наследования;
- безопасное поведение при malformed UTF-8/JSON и неожиданных типах;
- серверные файловые записи только в контролируемые пути и только из авторизованного server/admin контекста;
- клиентский ввод не может задавать произвольный путь на серверной файловой системе;
- никаких произвольных скриптов или исполняемого кода из JSON.

Численные лимиты нужно выбрать и задокументировать до реализации, исходя из реалистичных размеров сборок и тестов; не назначать их произвольно без измерений.

## 11. Диагностика

Разделять как минимум:

- **Error** — запись/снимок нельзя безопасно использовать;
- **Warning** — данные технически допустимы, но есть подозрительная семантика или конфликт;
- **Recommendation** — улучшение качества/баланса, не блокирует загрузку;
- **Review candidate** — неопределённый результат автоматической классификации, требует решения человека.

Каждое сообщение должно содержать стабильный diagnostic code, severity, source, profile ID/path (если применимо), понятное описание и возможное действие. Тексты локализуются, коды остаются стабильными.

Не превращать рекомендации баланса в жёсткие запреты математического ядра. Обязательные проверки безопасности и типов остаются блокирующими и не отключаются конфигурацией.

## 12. Тестовая матрица M0

Минимальные группы:

**Идентификаторы и schema**
- корректный/некорректный namespaced ID;
- отсутствующая, поддерживаемая, устаревшая и будущая schema version;
- неверный тип, отсутствующее обязательное поле, неизвестное поле по выбранной политике;
- слишком большой файл, слишком глубокая структура, превышение числа узлов.

**Приоритеты и merge**
- низший/высший слой;
- field-level merge;
- явный replace/merge для массивов;
- явное disable/remove;
- конфликт одинакового приоритета;
- детерминизм результата при разном порядке обхода файлов.

**Generated / Overrides / Review**
- повторный scan обновляет generated;
- повторный scan не меняет override;
- отсутствующий mod/registry entry сохраняет override;
- review не влияет на runtime до принятия;
- принятие/отклонение review-кандидата.

**References**
- существующая/отсутствующая ссылка;
- прямая и косвенная циклическая ссылка;
- inheritance chain;
- несколько независимых профилей с одной ошибкой;
- orphaned profile после исчезновения источника.

**Snapshot/reload**
- успешная атомарная публикация;
- неуспешная сборка сохраняет last-known-good;
- независимая ошибка не ломает несвязанные записи;
- ошибка в обязательном графе зависимостей не публикует неконсистентный snapshot;
- конкурентное чтение старого/нового snapshot не наблюдает частичное состояние.

**Миграции и хранение**
- успешная миграция с backup;
- ошибка миграции не повреждает оригинал;
- неизвестная будущая версия;
- изоляция двух миров/двух серверов;
- backup/restore;
- безопасное восстановление после прерванной записи.

**NeoForge integration**
- правильная фаза lifecycle для сбора registry;
- datapack reload и повторная публикация;
- integrated server;
- dedicated server;
- клиент получает только предназначенные для него данные;
- отсутствие RPG-профиля сохраняет vanilla-поведение.

## 13. Результаты независимого экспертного ревью

Получены и сопоставлены четыре независимых заключения: DeepSeek, Qwen, Gemini и ChatGPT. Их выводы интегрированы в [DATA_PIPELINE.md](DATA_PIPELINE.md).

Общий консенсус:
- Generated — производные данные Scanner, Overrides — пользовательское намерение, которое Scanner не изменяет, Review — очередь кандидатов/решений.
- Серверные изменяемые данные изолируются по world/server scope; integrated server и dedicated server authoritative.
- Runtime получает immutable snapshot; публикация атомарна, при ошибке сохраняется совместимый last-known-good.
- Нужны provenance, orphan preservation, schema migrations, resource limits, safe filesystem operations и unit-first testing.
- Scanner не исполняет произвольный код сторонних модов и не пишет в их данные.

Ключевые расхождения и принятый подход:
- Не использовать один общий линейный приоритет для всех механизмов. Datapack packs сохраняют штатную семантику Minecraft; собственный field-level patch в первую очередь применяется к server/world Overrides поверх базового профиля.
- Не считать namespace ownership автоматическим приоритетом Owner Mod profile над Built-in.
- Не применять каждый Generated candidate автоматически: допуск определяется явной policy; неоднозначное попадает в Review.
- Не фиксировать один NeoForge event как универсальную точку готовности всех registry/datapack/tag inputs. Lifecycle проверяется на точной целевой версии.
- Разделять in-memory atomic snapshot publication и filesystem atomic persistence.

Технические утверждения моделей о конкретных API, payload limits, GameTest model и lifecycle не считаются подтверждёнными только на основании ответов. Их нужно проверить по исходникам/артефактам Minecraft 26.4.1 и NeoForge 26.4.1.5-beta.

## 14. Предлагаемый порядок реализации после согласования контракта

1. Использовать уже подтверждённый exact-version reload lifecycle как baseline; прототипом уточнить prepare/apply publication, storage layout и dedicated/integrated behavior.
2. Зафиксировать schema/ID и базовые DTO/value objects.
3. Реализовать чистый decode + schema validation без filesystem side effects.
4. Реализовать merge/priorities и provenance как отдельно тестируемый слой.
5. Реализовать reference resolution и semantic validation.
6. Реализовать immutable snapshot + atomic publish + last-known-good.
7. Подключить datapack reload и server/world storage.
8. Добавить generated/overrides/review и Scanner в read-only режиме к чужим данным.
9. Добавить inspect/validate/rebuild diagnostics.
10. Пройти unit, GameTests и dedicated-server проверки.

Не начинать с GUI, полного Formula Builder, сложного Scanner или всех RPG-профилей сразу. Сначала доказать надёжность data pipeline на небольшом вертикальном срезе.

## 15. Открытые вопросы, оставшиеся после экспертного ревью

1. Точная физическая раскладка файлов и scope для singleplayer/LAN/dedicated server.
2. Политика конфликтов между несколькими datapack одинакового уровня и взаимодействие с vanilla pack priority.
3. Точная семантика merge для каждого класса поля/коллекции.
4. Граница отказа при ошибке: запись, граф зависимостей или весь snapshot.
5. Как представлять tombstone/remove/disable в формате профиля.
6. Политика принятия/отклонения review-кандидатов и хранения пользовательских решений.
7. Формат provenance и объём сохраняемой истории.
8. Точные лимиты входных данных, определённые по реалистичным тестам.
9. Какие изменения требуют server restart, а какие допускают datapack reload.
10. Контракт синхронизации snapshot/диагностики клиенту без передачи лишних серверных данных.

Эти вопросы не блокируют сбор независимого ревью. По каждому можно подготовить рекомендуемый вариант и принять решение на основании API, тестируемости и минимизации риска потери пользовательских данных.


## 16. Первый M0 code slice — Item Data Map → server snapshot

**Статус:** базовый source prototype и исправленный lifecycle находятся в `main`; пользовательский integrated-server smoke test подтвердил initial publication, reload и per-server isolation. Универсальный каталог и его reload lifecycle находятся в `main`; см. PR #15/#19/#20 и `VERIFICATION.md`.

Состав:
- один Data Map для `Registries.ITEM`;
- Data Map содержит встроенные демонстрационные профили `minecraft:diamond_sword` и `minecraft:iron_sword` с `base_damage` и `attack_speed`;
- publisher обходит зарегистрированный `BuiltInRegistries.ITEM` и включает только предметы, у которых реально есть ModuleRPG Item Data Map profile;
- ключи каталога сортируются по строковому namespaced ID; snapshot сохраняет этот порядок и остаётся immutable;
- initial publication через `ServerStartedEvent` с прямым `event.getServer()`;
- datapack reload через `TagsUpdatedEvent.ServerDataLoad` на `EventPriority.LOWEST`, после штатного применения Data Maps;
- общий publisher для startup/reload;
- immutable snapshot, хранящийся отдельно для каждого экземпляра `MinecraftServer`;
- очистка in-memory snapshot при `ServerStoppedEvent`.

Ограничения среза:
- vanilla combat и item attributes не изменяются;
- На момент этого раннего prototype Scanner, Generated, Review, Overrides, persistence и network sync ещё не были реализованы. Это исторический статус PR #14, не текущее состояние main;
- отсутствие профиля не заменяет активный snapshot;
- исправленный lifecycle прошёл пользовательский client/integrated-server smoke test на ветке PR #14: initial revision 1, reload revision 2, новые server instances снова revision 1; подробности в разделе 17 и `VERIFICATION.md`.


## 17. Historical: результат первого локального smoke test и исправление lifecycle

> Исторический срез PR #14. Последующие PR расширили покрытие lifecycle, persistence, network synchronization и server-authoritative actions. Не использовать ограничения ниже как описание текущего main.

Пользовательский latest.log показал:

- клиент успешно запустился и загрузил singleplayer world;
- initial publication была пропущена с сообщением `no active server is available`;
- после `/reload` Data Map для `minecraft:diamond_sword` читался со значениями `base_damage=7.0`, `attack_speed=1.6`;
- повторные reload давали revision 1 → 2;
- разные server instances имели независимые счётчики revision, начинавшиеся с 1.

Это подтверждает Data Map resource, чтение профиля после reload и per-server snapshot isolation в пределах выполненного сценария. Это **не** подтверждает initial publication.

Lifecycle correction в PR #14 добавляет `ServerStartedEvent` для первоначальной публикации и сохраняет `TagsUpdatedEvent.ServerDataLoad` / `LOWEST` для reload.

**Повторный пользовательский latest.log (2026-12-28, ветка PR #14) подтвердил:**
- initial publication при запуске каждого integrated server: revision 1;
- публикацию revision 2 после `/reload`;
- ожидаемые значения профиля `minecraft:diamond_sword`: `base_damage=7.0`, `attack_speed=1.6`;
- независимость двух миров и повторно открытых server instances: каждый новый экземпляр начинает с revision 1;
- отсутствие прежнего сообщения `Skipping profile snapshot: no active server is available`;
- штатную остановку integrated server.

Итог: исправленный lifecycle прошёл client/integrated-server runtime smoke test. Это не подтверждает dedicated-server behavior, GameTests, CI или полный RPG runtime. В предоставленном логе нет отдельного вывода Gradle `BUILD SUCCESSFUL`, поэтому отдельная чистая сборка не заявляется.



## 18. Универсальный каталог Item Profiles — PR #15 (слит в main)

Цель среза — устранить привязку publisher к одному `minecraft:diamond_sword`.

Реализация:
- перебираются зарегистрированные значения `BuiltInRegistries.ITEM`;
- для каждого предмета читается `ItemRpgDataMaps.ITEM_PROFILE` из registry holder;
- отсутствующие профили пропускаются, а не генерируются и не классифицируются;
- snapshot упорядочивается по строковому namespaced ID и сохраняет порядок итерации;
- публикация остаётся атомарной заменой immutable snapshot в per-server store;
- в Data Map добавлен `minecraft:iron_sword` как второй fixture.

Границы:
- это каталог явных профилей, а не Scanner/Classifier;
- предметы без профиля не попадают в snapshot и сохраняют vanilla behavior;
- schema профиля не меняется;
- storage, Generated, Overrides, Review, network sync и gameplay effects не добавляются;
- автоматические GameTests в этом срезе не заявляются: требуется отдельная exact-version integration-проверка lifecycle и registry iteration.

Результат пользовательской проверки (latest.log, 2026-12-28):
1. В первом мире initial snapshot опубликован как revision 1 с двумя профилями.
2. В логе присутствуют `minecraft:diamond_sword` (`base_damage=7.0`, `attack_speed=1.6`) и `minecraft:iron_sword` (`base_damage=6.0`, `attack_speed=1.6`).
3. После `/reload` опубликован revision 2 с теми же двумя профилями.
4. Во втором мире initial revision снова 1, после `/reload` — revision 2.
5. Повторные открытия обоих миров снова начинали последовательность с revision 1.
6. Integrated server штатно завершал работу.

Отдельный Gradle `BUILD SUCCESSFUL` в предоставленном фрагменте отсутствует, поэтому clean build не заявляется. Dedicated server, GameTests, CI и LKG failure path остаются непроверенными.

Ожидаемые демонстрационные значения:
- `minecraft:diamond_sword`: `base_damage=7.0`, `attack_speed=1.6`;
- `minecraft:iron_sword`: `base_damage=6.0`, `attack_speed=1.6`.


## 19. Revisioned snapshot store — тестируемый контракт (PR #16 слит в main)

Цель среза — вынести revision allocation/publication из Minecraft-specific static store в обычный JVM-компонент и закрепить поведение автоматическими тестами.

Реализация:
- `RevisionedSnapshotStore<K, V>` не зависит от Minecraft/NeoForge и хранит snapshots отдельно по owner key;
- `publishNext` вычисляет следующую revision и публикует новый snapshot внутри per-key atomic `ConcurrentHashMap.compute`;
- первая публикация для owner получает revision 1; последующие публикации увеличивают revision через `Math.incrementExact`;
- factory обязана вернуть ненулевой snapshot с ожидаемой revision; исключение или несоответствие revision не заменяет предыдущий snapshot;
- `ProfileSnapshotStore` становится Minecraft-адаптером, используя `MinecraftServer` как owner key;
- очистка owner удаляет snapshot, а следующая публикация начинает revision с 1.

Автоматические JVM unit tests покрывают:
- revision 1 при первой публикации и увеличение при следующих;
- независимые последовательности разных owner keys;
- clear/reset;
- сохранение предыдущего snapshot при ошибке factory;
- отклонение snapshot с неверной revision;
- конкурентные публикации одного owner без повторяющихся revision;
- defensive copy, immutable map и стабильный порядок `ItemProfileSnapshot`.

Границы:
- тесты локально пройдены: `clean test` и `clean build` завершились `BUILD SUCCESSFUL`;
- generic store обеспечивает атомарность по одному owner key; сборка содержимого snapshot должна оставаться короткой и не выполнять рекурсивную публикацию того же owner;
- это не filesystem atomicity, не persistence и не доказательство NeoForge event ordering;
- empty catalog и LKG publication-boundary failure дополнительно закреплены PR #18 и PR #20;
- dedicated server, sync, Scanner, Generated, Overrides и Review не добавлены; M0 GameTests добавлены отдельно в PR #19/#20.

Команды проверки:
```powershell
.\gradlew.bat clean test
.\gradlew.bat clean build
```


## 2026-12-28 — Item Data Map empty-catalog and LKG contract

Следующий узкий срез M0 фиксирует различие между корректным пустым результатом и ошибкой построения snapshot.

Принятый рабочий контракт:
- Успешная загрузка/сборка каталога с нулём профилей — валидное состояние. Публикуется пустой immutable snapshot с новой revision.
- Если эффективный Data Map профиль предмета исчез, предмет отсутствует в следующем snapshot. Старый профиль не удерживается только потому, что новый каталог непустым не оказался.
- Предмет без эффективного ITEM_PROFILE не включается в каталог; отсутствие профиля означает vanilla behavior.
- Успешное пустое состояние заменяет предыдущий непустой snapshot. LKG сохраняется только при реальной ошибке сбора, декодирования, валидации или построения snapshot.
- При ошибке существующий snapshot и его revision остаются без изменений. Если initial build завершился ошибкой, snapshot не появляется.
- ModuleRPG читает итоговый Data Map после штатного применения NeoForge и не дублирует datapack merge/remove semantics.

**Состояние baseline и текущего исправления:** в main на момент создания этого code PR publisher пропускал публикацию при profiles.isEmpty() и оставлял предыдущий snapshot. В PR #18 этот guard удалён: успешный пустой каталог публикуется, а RuntimeException до публикации диагностируется с сохранением LKG. Исправление и новые unit tests локально проверены разработчиком: `clean test` и `clean build` завершились с `BUILD SUCCESSFUL`. NeoForge integration/GameTest проверка была закрыта последующим PR #20 для реального datapack reload, удаления entries и empty catalog; полный resource-reload failure остаётся непроверенным.

План тестов: empty initial publish; non-empty → empty; removal одного из нескольких entries; объект без Data Map; failed build после валидного snapshot сохраняет ту же ссылку/revision; failed initial build не создаёт snapshot; последующий успешный reload восстанавливает публикацию. Проверки publisher unit-level отделить от NeoForge GameTest проверки фактического применения Data Maps.


## 2026-12-28 — Empty item-profile catalog publication implementation

The publisher no longer treats profiles.isEmpty() as a failure. After successful registry/Data Map collection it always publishes the resulting immutable snapshot, including an empty one. This makes removal of all effective profiles observable to runtime consumers and prevents stale catalog entries from remaining active.

Collection and publication are guarded against RuntimeException. If collection or snapshot creation fails before publication, the failure is logged and the previous per-server snapshot/revision remains active through the existing atomic RevisionedSnapshotStore behavior. A failed initial build leaves no snapshot.

Unit tests now cover empty snapshot immutability, non-empty-to-empty replacement/revision advance and failed initial build. NeoForge integration/GameTest behavior remains unverified until separately run.


## 20. Текущее состояние M0 после PR #24 (2026-12-28)

PR #20 и PR #24 слиты в `main`; актуальная база PR #24 — `473638a81039c7d09dc498aa00b4ca67a4dcaf59`. Разработчик подтвердил `clean test` и `runGameTestServer` на PR #24 (`BUILD SUCCESSFUL`); `m0_item_profile_datapack_reload_lifecycle` и `m0_item_profile_initial_empty_catalog_publication` получили `PASSED`.

Подтверждено: initial effective catalog; реальный world-datapack reload; override Item Profile; удаление одной записи; публикация пустого snapshot после удаления всех записей; controlled collector failure на production publication boundary с сохранением LKG object/revision; cleanup и восстановление встроенного каталога.

Initial-empty publication-path test PR #24 очищает store и вызывает startup entry point с пустым collector; это не fresh-boot/effective-empty test. Не следует расширять результаты до утверждения о проверке полного отказа Minecraft resource reload, обычного dedicated `runServer`, CI или полного multi-source Data Pipeline. Следующий рекомендуемый срез — чистые schema/ID/value contracts и provenance/validation без Scanner и persistence до согласования merge semantics.


## 10. Следующий вертикальный срез: ID, schema, values и validation

Рекомендуемый контракт вынесен в [M0_DATA_CONTRACT.md](M0_DATA_CONTRACT.md). Это baseline для реализации и тестирования, не подтверждение готового Data Pipeline.

Порядок работ:
1. Не менять текущий Item Data Map → per-server snapshot lifecycle без необходимости.
2. Зафиксировать различие Minecraft registry ID и самостоятельного RPG Definition ID; текущий Item Data Map profile остаётся keyed by item registry ID.
3. Сохранить типизированный Codec-подход; расширять ограничения только при наличии доменного смысла и тестов.
4. Разделить decode/type, structural, semantic validation и advisory diagnostics.
5. Ввести стабильные diagnostic codes; не использовать локализованный текст как машинный ключ.
6. Установить честную границу provenance: не приписывать Data Map entry конкретному pack, если exact-version API не даёт победивший источник.
7. Не вводить persistent schema/migration layer до появления ModuleRPG-owned persistent format.

Текущие поля base_damage и attack_speed имеют проверяемые Codec constraints (finite non-negative и finite positive соответственно), но их окончательная игровая семантика/единицы и связь с vanilla attributes ещё открыты. Они пока только загружаются и публикуются, не меняя gameplay.

**Не включать в этот срез:** Scanner, Generated, Overrides, Review, универсальный cross-source merge, собственное storage, network sync и Formula Engine.

Остающиеся M0 lifecycle follow-ups: fresh server boot с реально пустым effective Data Map, реальный полный resource-reload failure, ordinary dedicated runServer и CI. PR #24 добавляет более узкую проверку initial-publication entry point: после очистки per-server store GameTest подаёт успешный пустой collector, проверяет empty snapshot revision 1 и восстанавливает исходный каталог. Это не является fresh-boot/effective-Data-Map проверкой.


## 21. PR #26 — typed Item Definition and validation (merged)

Цель — ввести первый самостоятельный RPG Definition model, не меняя существующий Item Data Map lifecycle и не создавая преждевременно loader/persistence.

Состав PR:
- `RpgDefinitionId` и `RegistryObjectId` как разные типы над namespaced Identifier;
- `ItemRpgDefinition(id, item, profile)` с явным Codec;
- `DiagnosticCode`, `DiagnosticSeverity`, `RpgDiagnostic`, immutable `ValidationResult`;
- pure validator с передаваемым registry resolver: duplicate definition IDs и unresolved item references;
- constructor-level enforcement существующих finite/sign constraints `ItemRpgProfile`;
- JVM tests на codec, validation, stable diagnostics и immutability.

**Не входит:** Instance State, storage/migration, datapack registry/loader, multi-source merge, provenance, Scanner, network и gameplay consumer. Эти границы намеренны: конкретная identity/persistence модель экземпляров требует отдельного решения.

Статус: PR #26 merged в `main` (`fe982948fd0a4c64bcb4920ab7fe78992ac82354`). Разработчик подтвердил `clean test` и `runGameTestServer` — обе команды `BUILD SUCCESSFUL`; оба существующих ModuleRPG GameTests PASSED. Подробности и ограничения записаны в `VERIFICATION.md`.


## Historical snapshot — M0 status after PR #39/#40 (superseded by PR #42 addendum)

PR #39 and #40 are merged. The main branch now includes the server-authoritative player-inventory facade, native Data Component network codec, development-only sync probe and client-side observer tests. Developer-confirmed automated checks passed (11 ModuleRPG GameTests; framework All 12 required tests passed), and a real dedicated-server/client smoke passed for update, slot movement, same-player reconnect and full process restart persistence.

Do not overstate the evidence: only one client and one player's inventory were observed. Two-client synchronization, shared-container observation, malicious packet forgery and creative-mode injection remain untested. The next technical slice is a validated server action path accepting client intent plus a two-client observation smoke, not Formula Engine M1.


## 2026-12-29 — Historical M0 status immediately after PR #42 (merged)

PR #42 was merged into `main` at `d464aaa1ee88ecea7c21613b7534c35bda22f250`; PR #43 subsequently advanced main to `590232cdf3199f5868062d31cdd933ad78f60249`. The development-only validated client action and two-client shared-container observer are implemented and manually verified. The exact tested head was `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`.

Developer-confirmed verification:
- `.\\gradlew.bat clean test` — BUILD SUCCESSFUL.
- `.\\gradlew.bat runGameTestServer` — BUILD SUCCESSFUL; all 12 required GameTests passed.
- Real two-client dedicated-server smoke: F9 stale rejection before mutation; F8 applies 42 → 43; observer client test PASSED; F9 stale rejection after mutation; F10 invalid menu slot 999 rejected.

The request contains only a menu slot and client-observed level. The server derives the sender, resolves the currently open menu/container/slot and computes the new value. The opt-in development path is not a general production action API or anti-cheat boundary. Modified-client packet forgery, creative-mode injection and arbitrary third-party container behavior remain untested.

The next M0 work is not Formula Engine M1 yet: define schema migration/unknown-schema recovery before expanding persistent state, then continue the Definitions/Profiles/Instances data pipeline, source precedence/merge, loader diagnostics and Scanner/Classifier.
