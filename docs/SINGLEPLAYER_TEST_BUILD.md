# ModuleRPG — тестовый запуск в одиночной игре

**Назначение:** проверить текущие реализованные M0-подсистемы непосредственно в Minecraft через Integrated Server. Этот стенд не является демонстрацией готовой Action-RPG: бой, RPG-атрибуты, формулы, лут и прогрессия ещё не реализованы.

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
