# ModuleRPG — актуальное состояние проекта

**Актуально на:** 2026-12-28  
**Проверенная база:** `main` после merge PR #19 (`051d5291693bfbf8e3660e23badc248d947521c3`). PR #19 содержит первый NeoForge GameTest, локально скомпилированный и успешно выполненный разработчиком 2026-12-28. PR #20 в отдельной ветке прошёл локальную компиляцию и GameTestServer verification разработчиком 2026-12-28; PR ещё не слит в main.  
**Область проверки:** исходный код, Gradle-конфигурация, ключевые проектные документы и локальные результаты, предоставленные разработчиком.

## 1. Краткий статус

ModuleRPG находится на стадии **M0: подготовка и первый вертикальный срез безопасного data pipeline**. Технический bootstrap запускается; добавлен минимальный Item Data Map → per-server snapshot prototype. Архитектура Formula Engine согласована на уровне документации, но сам движок ещё не реализован.

Пользовательские integrated-server smoke tests подтвердили исправленный initial publication lifecycle и универсальный каталог Item Profiles: два явных профиля, revision 1 при запуске мира, revision 2 после `/reload`, независимый счётчик для каждого нового server instance. PR #14 и PR #15 слиты в `main`. Это не подтверждает готовность полного Data Pipeline или RPG runtime.

## 2. Техническая база

| Компонент | Текущее значение |
|---|---|
| Minecraft | 26.4.1 |
| NeoForge | 26.4.1.5-beta |
| Java toolchain | 25 |
| Gradle Wrapper | 9.2.1 |
| ModDevGradle | 2.0.151 |
| Mod ID / version | `modulerpg` / `0.1.0` |
| Java package | `dev.modulerpg` |
| Git default branch | `main` |

Версии платформы зафиксированы как текущая проектная база. Их обновление требует отдельной проверки совместимости; само наличие более новой версии плагина не является основанием для автоматического обновления.

## 3. Что фактически реализовано

- Минимальный NeoForge entrypoint в `ModuleRPG.java`.
- M0 source prototype: `ItemRpgProfile` Codec, Item Data Map и immutable snapshot per `MinecraftServer` с очисткой при остановке сервера.
- PR #14 исправил initial publication через `ServerStartedEvent`; datapack reload выполняется через `TagsUpdatedEvent.ServerDataLoad` / `LOWEST`.
- PR #15 убрал hardcoded diamond-sword lookup: publisher обходит `BuiltInRegistries.ITEM` и включает только entries с явным Item Data Map profile. Snapshot детерминирован по namespaced ID; fixtures — diamond sword и iron sword.
- Gradle-конфигурация с Java toolchain 25.
- Подключение `src/main/templates` к main resources.
- Подстановка Gradle properties в `META-INF/neoforge.mods.toml` через `processResources`.
- Начальная локализация RU/EN.
- Успешная локальная команда `clean build` — подтверждена разработчиком 2026-12-28.
- Успешная локальная команда `clean runClient`: NeoForge обнаружил ModuleRPG 0.1.0, выполнил bootstrap, клиент загрузил мир и штатно завершился — подтверждено разработчиком 2026-12-28.

- Подключён NeoForge Test Framework как отдельная зависимость и добавлен первый GameTest начального effective item-profile catalog; `clean test` и `runGameTestServer` завершились `BUILD SUCCESSFUL`, тест обнаружен и получил `PASSED`.
- PR #19 слит в `main` merge commit `051d5291693bfbf8e3660e23badc248d947521c3`; локальная `main` подтверждена разработчиком чистой и синхронизированной.
- В ветке PR #20 добавлен временный world-datapack reload fixture для удаления одной записи, полного empty catalog и LKG failure injection; локально проверен разработчиком: `clean test` и `runGameTestServer` — `BUILD SUCCESSFUL`, `m0_item_profile_datapack_reload_lifecycle` — `PASSED`.

## 4. Что согласовано в документации, но ещё не реализовано

- Data-driven профили предметов и существ, Scanner/Classifier.
- Типизированный Formula Engine с декларативным AST, вложенными выражениями, скобками и свободным порядком стадий.
- Контролируемый Core набор математических операций; сторонние авторы не регистрируют произвольные операции.
- Типовая/числовая безопасность, семантические предупреждения, explain trace, atomic publish и сохранение последнего корректного snapshot.
- Formula Builder, использующий ту же модель и валидацию, что и runtime.
- Общие контракты характеристик, ресурсов, боя, эффектов, лута и прогрессии.

Актуальный источник правил Formula Engine: [FORMULA_ENGINE.md](FORMULA_ENGINE.md). Решения D-074—D-082 зафиксированы в [DECISIONS.md](DECISIONS.md).

## 5. Что ещё не реализовано в runtime

- Полный Data Pipeline: агрегация нескольких источников, schema/version handling, source priorities, field-level merge, диагностика и полный lifecycle snapshot. Наличие узкого Data Map prototype не означает реализацию полного loader/pipeline.
- Scanner/Classifier.
- Formula/Modifier Engine и explain trace.
- RPG-профили и экземпляры предметов/существ.
- Характеристики, ресурсы, эффекты и боевой pipeline.
- Сопротивления, стихии и конверсия урона.
- Редкости, аффиксы/суффиксы, руны, сокеты и сеты.
- Лут, прогрессия, мастерство и мутации.
- HUD, tooltip, команды, GUI и публичный RPG API.

## 6. Проверки и ограничения достоверности

**Подтверждено разработчиком:** Java 25 как Gradle JVM, Gradle 9.2.1, clean build и первоначальный clean runClient; latest.log ветки PR #14 подтвердил исправленный lifecycle; latest.log ветки PR #15 подтвердил универсальный каталог, чтение двух профилей, initial/reload publication и per-server isolation.

**Не проверено:**
- отдельный Gradle `BUILD SUCCESSFUL` именно для PR #15 (в предоставленном latest.log нет финального Gradle summary);
- dedicated server / `runServer`;
- обычный dedicated server через `runServer`;
- CI build/test и полный Data Pipeline/RPG runtime;
- CI build/test;
- совместимость с внешними модами;
- производительность, миграции и сохранение runtime-состояний.

**Результат M0 smoke test:** `minecraft:diamond_sword` (`base_damage=7.0`, `attack_speed=1.6`) и `minecraft:iron_sword` (`base_damage=6.0`, `attack_speed=1.6`) опубликованы в snapshot. Для каждого нового server instance initial revision равна 1; после `/reload` — revision 2. Несколько последовательных открытий обоих миров подтвердили независимость revision. Подробности — в `VERIFICATION.md`.

Gradle выводил предупреждение о deprecated features, потенциально несовместимых с Gradle 10. Источник предупреждения отдельно не исследован. Ошибка запуска под Java 27 была устранена переключением Gradle на Java 25; это не является текущей ошибкой проекта.

## 7. Следующий этап

Следующий технический шаг — укрепить M0 Data Pipeline тестируемыми чистыми контрактами: registry/profile model, schema/version handling, source provenance, validation и атомарная публикация. Scanner/Classifier, Generated, Overrides и Review пока не реализованы. Отдельно остаются проверки dedicated server и GameTestServer.

После появления надёжного потока данных начинается **M1 Formula Engine** по уже согласованной спецификации. Formula Builder остаётся этапом M1.5. Критерии и зависимости указаны в [ROADMAP.md](ROADMAP.md).

---
Этот документ фиксирует факты и проверяемый статус. Для правил проектирования используются SPEC и профильные документы; для принятых решений — DECISIONS. Старые формулировки из прежних аудитов не являются источником истины.
