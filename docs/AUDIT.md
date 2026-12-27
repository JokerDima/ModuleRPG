# ModuleRPG — аудит исходного репозитория

**Дата:** 2026-12-27  
**Проверенная ветка:** main (снимок перед подготовкой документации)  
**Целевая платформа подтверждена владельцем проекта:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta.

## 1. Итог

Репозиторий — начальный Gradle/NeoForge bootstrap, а не реализованная RPG-система. Техническая основа уже присутствует. Главная проблема на момент аудита — документация заявляла о замороженной и завершённой SPEC v1.0, хотя ключевые файлы SPEC.md и ARCHITECTURE.md были пустыми. В ROADMAP фундамент был отмечен DONE, что не соответствовало фактическому содержимому репозитория.

## 2. Фактическое состояние файлов

| Путь | Состояние на main до этой ветки |
|---|---|
| README.md | Пустой |
| docs/SPEC.md | Пустой |
| docs/ARCHITECTURE.md | Пустой |
| docs/ROADMAP.md | Содержал M0–M11 и пометку фундаментальной спеки DONE |
| docs/CHANGELOG.md | Содержал запись 0.4.0 с пометкой SPEC v1.0 FROZEN |
| build.gradle | NeoForge ModDevGradle 2.0.151; Java toolchain 25; client/server/GameTestServer runs |
| settings.gradle | Gradle Plugin Portal и Foojay toolchain resolver 1.0.0 |
| gradle.properties | Minecraft 26.4.1, NeoForge 26.4.1.5-beta, mod id modulerpg, version 0.1.0 |
| gradle/wrapper/gradle-wrapper.properties | Gradle 9.2.1 |
| src/main/java/dev/modulerpg/ModuleRPG.java | Минимальный @Mod bootstrap, логирует M0 skeleton |
| src/main/resources/assets/modulerpg/lang/ | Начальные RU/EN локализации |
| src/main/templates/META-INF/neoforge.mods.toml | Шаблон метаданных мода |

## 3. Проверенная техническая конфигурация

- Minecraft: 26.4.1.
- NeoForge: 26.4.1.5-beta.
- Java toolchain: 25.
- Gradle Wrapper: 9.2.1.
- ModDevGradle: 2.0.151.
- mod id: modulerpg.
- mod version: 0.1.0.
- group: dev.modulerpg.
- license: MIT.

Это сведения из файлов репозитория. Фактическая установленная у разработчика Java и успешность локальной сборки этим аудитом не проверялись.

## 4. Обнаруженные несоответствия и риски

### A-001 — ложный статус замороженной спецификации
SPEC.md и ARCHITECTURE.md пусты, но changelog объявлял SPEC v1.0 FROZEN, а roadmap отмечал фундамент как DONE. Исправление: снять статус frozen, восстановить документы и получить подтверждение владельца проекта.

### A-002 — исторические решения разных редакций смешаны
Исторический план содержит несколько конфликтующих вариантов:
- рост уровня предмета за использование и отдельная шкала мастерства;
- разные таблицы бюджета аффиксов/суффиксов;
- разные границы ответственности Core и классового/навыкового модуля;
- разные модели сетов и уникальных комплектов;
- ранние рекомендации Java 21, позже подтверждён Java 25.

Исправление: актуальные пользовательские решения перенесены в SPEC/DECISIONS; неразрешённые варианты помечены OPEN.

### A-003 — требуется проверить обработку templates
Файл neoforge.mods.toml лежит в src/main/templates, а в показанном build.gradle не видно явного блока processResources с expand и явного включения каталога templates. Необходимо проверить поведение конкретной версии ModDevGradle/MDK и итоговый JAR. Не менять путь/Gradle до проверки сборкой.

### A-004 — сборка не проверена
Удалённый просмотр файлов не доказывает, что Gradle проект собирается или что клиент/сервер запускаются. Следующий этап A1 должен проверить Gradle JVM, toolchain 25, build, runClient, runServer и GameTestServer.

### A-005 — gitignore
Текущий .gitignore исключает build/run/.gradle/IDE-файлы. gradle-wrapper.jar не исключён общим правилом, поэтому отдельное отрицательное правило для него не требуется. При дальнейшем изменении .gitignore проверить, что wrapper JAR остаётся в Git.

## 5. Что не проверялось

- Локальная среда Windows, установленная Java, JAVA_HOME и Gradle JVM.
- Успешная сборка и запуск Minecraft.
- Runtime-совместимость NeoForge API 26.4.1.5-beta.
- Совместимость с внешними модами.
- Полнота/актуальность всех historical design decisions за пределами просмотренных материалов.
- Производительность и сохранность мира — игровые механики пока не реализованы.

## 6. Результат документационного этапа

В ветке docs/spec-audit-draft подготовлены:
- README.md — назначение и входная документация;
- docs/SPEC.md — функциональные требования и статусы;
- docs/ARCHITECTURE.md — логические границы и технические контракты;
- docs/DECISIONS.md — утверждённые решения и открытые вопросы;
- docs/ROADMAP.md — план от проверки среды до релиза;
- docs/CHANGELOG.md — корректная история статуса;
- docs/AUDIT.md — этот отчёт.

Эта ветка предназначена для ревью. Она не меняет Java-код, Gradle-конфигурацию или игровые механики.
