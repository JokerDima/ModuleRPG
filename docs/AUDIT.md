# ModuleRPG — актуальное состояние проекта

**Актуально на:** 2026-12-28  
**Проверенная база:** `main`, commit `3e3c6569ce714b026a5634452567170a3fd7709c` (до PR #14 lifecycle correction)  
**Область проверки:** исходный код, Gradle-конфигурация, ключевые проектные документы и локальные результаты, предоставленные разработчиком.

## 1. Краткий статус

ModuleRPG находится на стадии **M0: подготовка и первый вертикальный срез безопасного data pipeline**. Технический bootstrap запускается; добавлен минимальный Item Data Map → per-server snapshot prototype. Архитектура Formula Engine согласована на уровне документации, но сам движок ещё не реализован.

Клиентский smoke test подтвердил загрузку мода/мира и часть поведения первого M0-среза. Он выявил дефект initial publication; исправление через `ServerStartedEvent` подготовлено в PR #14 и ожидает повторной локальной проверки. Ни один из этих результатов не подтверждает готовность полного RPG runtime.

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
- Первый узкий M0 source prototype: `ItemRpgProfile` Codec, Item Data Map для `minecraft:diamond_sword`, immutable snapshot per `MinecraftServer` и очистка snapshot при остановке сервера.
- В PR #14 добавлена initial publication через `ServerStartedEvent`; datapack reload остаётся на `TagsUpdatedEvent.ServerDataLoad` / `LOWEST`. Исправленная версия ещё не проверена локально.
- Gradle-конфигурация с Java toolchain 25.
- Подключение `src/main/templates` к main resources.
- Подстановка Gradle properties в `META-INF/neoforge.mods.toml` через `processResources`.
- Начальная локализация RU/EN.
- Успешная локальная команда `clean build` — подтверждена разработчиком 2026-12-28.
- Успешная локальная команда `clean runClient`: NeoForge обнаружил ModuleRPG 0.1.0, выполнил bootstrap, клиент загрузил мир и штатно завершился — подтверждено разработчиком 2026-12-28.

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

**Подтверждено разработчиком:** Java 25 как Gradle JVM, Gradle 9.2.1, clean build и clean runClient, обнаружение мода и загрузка мира.

**Не проверено:**
- повторная compile/runtime проверка lifecycle correction из PR #14;
- dedicated server / `runServer`;
- GameTestServer и GameTests;
- CI build/test;
- совместимость с внешними модами;
- производительность, миграции и сохранение runtime-состояний.

**Результат первого M0 smoke test:** профиль алмазного меча успешно читался после `/reload` (`base_damage=7.0`, `attack_speed=1.6`), revision увеличивалась, разные миры имели отдельные счётчики. Первоначальная публикация была пропущена из-за недоступного `ServerLifecycleHooks.getCurrentServer()`; исправление через `ServerStartedEvent` ожидает повторного теста. Подробности — в `VERIFICATION.md`.

Gradle выводил предупреждение о deprecated features, потенциально несовместимых с Gradle 10. Источник предупреждения отдельно не исследован. Ошибка запуска под Java 27 была устранена переключением Gradle на Java 25; это не является текущей ошибкой проекта.

## 7. Следующий этап

Ближайшая проверка — повторить `clean runClient` на версии из PR #14 и подтвердить initial revision 1 → `/reload` revision 2 → новый мир revision 1. После этого продолжить **M0 Data Pipeline**: загрузка нескольких источников, проверка схем и ссылок, namespace/schema version, приоритеты, диагностика и безопасная атомарная публикация immutable snapshot.

После появления надёжного потока данных начинается **M1 Formula Engine** по уже согласованной спецификации. Formula Builder остаётся этапом M1.5. Критерии и зависимости указаны в [ROADMAP.md](ROADMAP.md).

---
Этот документ фиксирует факты и проверяемый статус. Для правил проектирования используются SPEC и профильные документы; для принятых решений — DECISIONS. Старые формулировки из прежних аудитов не являются источником истины.
