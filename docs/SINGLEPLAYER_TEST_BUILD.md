# ModuleRPG — тестовый запуск в одиночной игре

**Назначение:** проверить текущие реализованные M0-подсистемы непосредственно в Minecraft через Integrated Server. Этот стенд не является демонстрацией готовой Action-RPG: бой, RPG-атрибуты, связь игровых формул с combat/Stat Resolver, лут и прогрессия ещё не реализованы.

## Целевая среда

| Компонент | Версия |
|---|---|
| Minecraft | 26.4.1 |
| NeoForge | 26.4.1.5-beta |
| Java JDK | 25 |
| Gradle Wrapper | 9.2.1 |
| ModDevGradle | 2.0.151 |

Версии проекта сохранены без изменений. ModDevGradle генерирует отдельный запуск `runSingleplayer`, а его game directory находится в `run/singleplayer`; существующие конфигурации client/client2/server/GameTestServer не переиспользуют этот каталог.

## Получение ветки с тестовым запуском

Если репозиторий ещё не клонирован:

```powershell
git clone --branch test/singleplayer-smoke-build https://github.com/JokerDima/ModuleRPG.git
Set-Location .\ModuleRPG
```

Если репозиторий уже существует локально:

```powershell
git fetch origin
git switch test/singleplayer-smoke-build
git pull --ff-only
```

## Сборка и автоматические проверки (PowerShell)

Открой PowerShell в корне клонированного репозитория и проверь Java:

```powershell
java -version
```

Должен использоваться 64-битный JDK 25. Если установлен другой JDK, сначала укажи путь к установленному JDK 25 в `JAVA_HOME` и добавь его `bin` в начало `PATH`.

Затем выполни:

```powershell
.\gradlew.bat --stop
.\gradlew.bat --no-daemon clean test runGameTestServer build
```

Команда последовательно запускает JVM unit tests, NeoForge GameTests и сборку mod JAR. Готовый JAR будет в `build/libs/`.

При первом запуске Gradle потребуется интернет для загрузки Gradle, JDK toolchain (если отсутствует), Minecraft/NeoForge и зависимостей.

## Запуск тестового одиночного мира

```powershell
.\gradlew.bat runSingleplayer
```

При первом старте ModDevGradle подготовит клиентскую среду. После появления главного меню:

1. Создай **новый творческий мир** с включёнными читами. Старые миры не нужны.
2. Убедись, что в настройках управления доступны ModuleRPG hotkeys.
3. Открой чат и выполни:
   ```
   /modulerpg syncprobe
   ```
   Команда создаёт Nether Star с компонентом `modulerpg:item_instance_state`, затем изменяет его уровень на сервере с 41 до 42. Команда доступна в этой development-среде и требует разрешение уровня оператора (в одиночном мире это означает включённые читы).
4. Возьми Nether Star в основную руку и нажми **F6**. Диагностический HUD должен показать ID предмета, наличие компонента, schema v1, item level 42 и количество предметов. Повторный F6 скрывает HUD.

## Проверка контейнерной транзакции и серверной валидации

Чтобы проверить уже реализованный development-only action pipeline:

1. Положи Nether Star уровня 42 в обычный сундук.
2. Открой сундук и, пока его GUI открыт, нажми **F8**. Валидный запрос должен увеличить уровень предмета с 42 до 43. Серверный лог содержит `Container action applied`.
3. Нажми **F9**. Клиент отправляет намеренно устаревшее ожидаемое значение; сервер должен отклонить запрос с причиной `STALE_STATE`.
4. Нажми **F10**. Отправляется запрос с несуществующим menu slot 999; сервер должен отклонить его с причиной `INVALID_MENU_SLOT`.
5. Логи запуска находятся в `run/singleplayer/logs/latest.log`. В них можно найти строки `[ModuleRPG]` и проверить принятие/отклонение запросов.

Если hotkeys не срабатывают, проверь их назначение в Options → Controls → Key Binds → Miscellaneous. Клиентские команды-аналоги, доступные в этой же development-среде:

```text
/modulerpg requestprobe
/modulerpg requestprobe stale
/modulerpg requestprobe invalid-slot
```

## Результат ручного Windows smoke test (2026-12-31)

Разработчик подтвердил успешный запуск `runSingleplayer` на Windows с Java 25 и выполнение сценария в одиночном мире.

Наблюдавшийся успешный путь:
- `/modulerpg syncprobe` создал Nether Star с Item Instance State level 42; клиентский тест `m0_item_instance_state_client_receives_server_component` перешёл в `PASSED`.
- После переноса в слоты инвентаря клиентский тест `m0_item_instance_state_client_observes_inventory_slot_move` перешёл в `PASSED`.
- После помещения звезды в верхний слот обычного сундука F8 отправил `menuSlot=0, expectedLevel=42`; сервер записал `Container action applied ... level 42 -> 43`.
- Observer GameTest `m0_item_instance_state_second_client_observes_shared_container_action` сообщил `PASSED` после обновления слота сундука. В этом сценарии проверялся один integrated client; это не подтверждает отдельное подключение второго клиента.
- F9 был отправлен с ожидаемым уровнем 44 для фактического уровня 43 и отклонён с `STALE_STATE`.
- F10 с menu slot 999 отклонён с `INVALID_MENU_SLOT`.
- Разработчик подтвердил, что HUD показывает звезду уровня 43.

Ранние нажатия F8/F9 до помещения предмета в слот самого сундука корректно не отправляли запрос: клиент не находил подходящий предмет в открытом non-player container. После помещения звезды в слот сундука запрос прошёл. Это ожидаемая защита от изменения предметов из инвентаря игрока.

**Вывод:** запуск одиночного клиента, получение компонента, перемещение, server-authoritative container mutation и проверки двух негативных запросов вручную подтверждены. Это подтверждает только текущий узкий M0 smoke path, не полный RPG gameplay.

---

## Проверка Item Profile Data Map

Встроенный datapack содержит два примера профилей:

- `minecraft:diamond_sword`: base damage 7.0, attack speed 1.6;
- `minecraft:iron_sword`: base damage 6.0, attack speed 1.6.

После входа в мир выполни `/reload`, затем проверь `latest.log` на публикацию `M0 item-profile snapshot` и перечисленные значения. Это проверяет загрузку и публикацию data-driven snapshot, **но не меняет** фактические атрибуты мечей или расчёт урона: consumer этих данных пока не реализован.

## Ограничения этого билда

- `Item Instance State` — прототипный Data Component schema v1 с полями schema version и item level; уровень пока не влияет на характеристики или бой.
- F6 HUD и F8–F10 являются development-only инструментами. Они включаются только в Gradle test run через `modulerpg.enableNetworkSmokeTests=true`; не использовать их в качестве публичного игрового API.
- `/modulerpg syncprobe` создаёт диагностическую Nether Star, а не полноценный сгенерированный RPG-предмет.
- Item Profile Data Maps и Item Definition catalog загружают данные, но не соединены в полный pipeline генерации/применения характеристик.
- В этом билде нет RPG боя, навыков, монстров ModuleRPG, affix/rarity, лута или прогрессии.

## Результат автоматической проверки (2026-12-31)

GitHub Actions на ветке `test/singleplayer-smoke-build`, commit `9d680096b8834b62aed9d41b3ce164b361dcba55`, завершился успешно в PR run `52927389308` и push run `52927384193`. Выполнены `clean test runGameTestServer build`; GameTestServer сообщил `All 13 required tests passed`. JAR был сформирован и опубликован как Actions artifact. Это подтверждает автоматические тесты и Gradle build, но не заменяет ручной интерактивный запуск графического клиента на Windows.

Скачанный JAR — обычный собранный мод. F6 HUD и F8–F10 smoke-инструменты включаются только JVM property `modulerpg.enableNetworkSmokeTests=true`, которую задаёт Gradle-профиль `runSingleplayer`. Поэтому для описанного интерактивного smoke-сценария запускай `runSingleplayer`, а не просто копируй JAR в обычный `mods` каталог.

## CI artifact

Workflow `.github/workflows/test-build.yml` выполняет те же автоматические проверки для PR/push в `main` и публикует JAR как GitHub Actions artifact с именем `ModuleRPG-test-build-<commit-sha>` на 14 дней. Локальный запуск `runSingleplayer` остаётся отдельной ручной проверкой: CI не запускает графический Minecraft-клиент и не доказывает визуальное или интерактивное поведение одиночного мира.


---

## Повторная локальная проверка Windows — 2026-12-31

Разработчик предоставил полный вывод PowerShell с локального checkout проекта в `C:\Users\Admin\Documents\git\ModuleRPG`.

**Среда:** Windows PowerShell, 64-bit Java `25.0.5.0.3` LTS, Minecraft 26.4.1, NeoForge 26.4.1.5-beta, Gradle Wrapper 9.2.1, ModDevGradle 2.0.151.

**Автоматический запуск:**

```powershell
.\gradlew.bat --stop
.\gradlew.bat --no-daemon clean test runGameTestServer build
```

Команда завершилась `BUILD SUCCESSFUL in 28s`; Gradle сообщил `10 actionable tasks: 10 executed`. GameTestServer обнаружил 14 тестов ModuleRPG, запустил все тестовые сценарии и завершил прогон сообщением `All 15 required tests passed`. В итоговой сводке все 14 именованных ModuleRPG tests имеют `Passed`; пятнадцатый required test — стандартный Minecraft test. Отдельное количество JUnit assertions в предоставленном терминальном capture не указано.

**Запуск клиента:**

```powershell
.\gradlew.bat runSingleplayer
```

Клиент успешно открылся, загрузил Minecraft 26.4.1, NeoForge 26.4.1.5-beta, ModuleRPG 0.1.0 и Test Framework 26.4.1.5-beta. Игра создала новый мир и запустила Integrated Server. Лог показал:
- Item Profile snapshot revision 1: два встроенных профиля — diamond sword (base damage 7.0, attack speed 1.6) и iron sword (6.0, 1.6).
- Item Archetype snapshot revision 1: 98 классифицированных предметов.
- Formula snapshot revision 1: 0 игровых формул и 0 diagnostics. Пустой каталог ожидаем: core пока не объявляет gameplay input IDs и не поставляет формулы по умолчанию.

**Реальный клиентский smoke path:**
1. `/modulerpg syncprobe` создал Nether Star с Item Instance State level 42.
2. Клиентский тест `m0_item_instance_state_client_receives_server_component` перешёл в `PASSED`.
3. После перемещения предмета клиентский тест `m0_item_instance_state_client_observes_inventory_slot_move` перешёл в `PASSED`.
4. После помещения звезды в верхний слот сундука F8 отправил запрос для menu slot 0. Сервер подтвердил `Container action applied ... level 42 -> 43`.
5. `m0_item_instance_state_second_client_observes_shared_container_action` сообщил `PASSED`. Это framework observer test в запуске с одним integrated client; отдельное реальное второе клиентское подключение этим прогоном не подтверждается.
6. F9 был отклонён сервером с `STALE_STATE` (ожидаемый уровень 44 при фактическом 43).
7. F10 был отклонён сервером с `INVALID_MENU_SLOT` для menu slot 999.

Таким образом, предоставленный лог непосредственно подтверждает startup, загрузку каталогов, передачу компонента настоящему клиенту, наблюдение перемещения предмета, server-authoritative container mutation и оба отрицательных server-validation сценария. В предоставленном текстовом capture нет отдельного доказательства визуального рендеринга F6 HUD; прежняя запись о ручной проверке HUD выше сохраняется как отдельное developer-provided наблюдение.

**Поведение Gradle при открытой игре:** вывод закончился на `85% EXECUTING` для `:runSingleplayer`, когда Minecraft продолжал работать. Это ожидаемо: Gradle task остаётся активной, пока запущен клиент. Закрой Minecraft штатно, чтобы задача завершилась; отсутствие `BUILD SUCCESSFUL` до закрытия клиента не означает ошибку запуска.

**Ожидаемые тестовые сообщения:** в GameTest log встречаются `ERROR` сообщения от намеренно внедрённых отказов сборки snapshot и malformed override JSON. Соответствующие LKG/validation GameTests завершились `PASSED`; эти строки — проверяемые негативные сценарии, а не провал всего GameTest suite.

**Граница evidence:** точный локальный Git HEAD не был напечатан в предоставленном console capture. Поэтому этот local smoke записан как проверка checkout в указанном рабочем каталоге без неподтверждённой привязки к SHA. На момент этой документационной записи GitHub `main` находился на `8047fd1837b7b1a9b65cf52eb7146cc0eb81dc9b`; CI на этом exact main commit отдельно завершился успешно (15/15 required GameTests). Перед следующей привязкой локальных тестов к коду полезно записать `git rev-parse HEAD` и `git status --short --branch`.

**Не подтверждено этим прогоном:** ручное редактирование formula datapack с последующим `/reload`, применение RPG-формул к бою/характеристикам, полноценный RPG gameplay, отдельное подключение второго клиента и crash-recovery гарантии.
