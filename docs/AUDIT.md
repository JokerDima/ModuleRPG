# ModuleRPG — аудит репозитория и текущего состояния

**Дата:** 2026-12-28  
**Проверка:** GitHub main до этого PR и локальный вывод PowerShell, предоставленный разработчиком.  
**Целевая платформа:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java toolchain 25.

## 1. Итог

Начальный NeoForge bootstrap прошёл локальную сборку и клиентский smoke test. Gradle 9.2.1 запускался на Java 25; NeoForge обнаружил ModuleRPG 0.1.0, bootstrap выполнился, клиент загрузил мир и штатно завершился.

Это подтверждает только технический запуск минимального мода. Полноценные RPG-механики не реализованы. Dedicated server и GameTestServer не проверены.

## 2. Фактическое состояние

| Компонент | Состояние |
|---|---|
| Minecraft | 26.4.1 |
| NeoForge | 26.4.1.5-beta |
| Java toolchain / Gradle JVM в проверенном запуске | 25 |
| Gradle Wrapper | 9.2.1 |
| ModDevGradle | 2.0.151 |
| mod id / version | modulerpg / 0.1.0 |
| Bootstrap | Минимальный @Mod entrypoint |
| Metadata template | Подключён через processResources и expand |
| Formula Engine / RPG runtime | Не реализованы |

## 3. Проверенные команды

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.5.0.3"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat --stop
java -version
.\gradlew.bat --version
.\gradlew.bat clean build
.\gradlew.bat clean runClient
```

Launcher JVM и Daemon JVM показали Java 25. Разработчик подтвердил успешные clean build и clean runClient. NeoForge обнаружил Minecraft 26.4.1, ModuleRPG 0.1.0 и NeoForge 26.4.1.5-beta; клиент дошёл до мира.

Ошибка Unsupported class file major version 71 возникала при запуске Gradle под Java 27 и исчезла после переключения Gradle на Java 25.

## 4. Реализовано / подтверждено

- Начальная точка входа NeoForge.
- Gradle/NeoForge конфигурация и wrapper.
- Обработка META-INF/neoforge.mods.toml из src/main/templates.
- Начальные RU/EN языковые файлы.
- Успешная локальная сборка.
- Успешный запуск клиента и загрузка мира.

## 5. Не реализовано в runtime

- Scanner/Classifier и RPG data loader.
- Formula/Modifier Engine.
- Профили предметов и существ.
- Характеристики и ресурсы.
- Combat pipeline и монстр-скейлинг.
- Генерация лута, редкости, аффиксы, руны и сеты.
- Прогрессия, HUD, tooltip и команды диагностики.
- Публичный API игровых систем.

## 6. Не проверено

- runServer / dedicated server.
- GameTestServer и GameTests.
- CI build/test.
- Совместимость с внешними модами.
- Производительность и миграции.

## 7. Оставшиеся риски

- Формулы, именованные стадии, типы операций, единицы и explain trace остаются проектным baseline.
- Типизированная модель величин/размерностей, включая проценты и множители, ещё не согласована.
- Gradle сообщает о deprecated features, несовместимых с будущим Gradle 10; источник предупреждений пока не исследован.

Подробный журнал среды и запуска: VERIFICATION.md.

## 8. Следующий этап

Технический bootstrap и client smoke test подтверждены. Следующая задача — согласовать типизированную модель величин и размерностей Formula Engine, затем реализовать M1 с unit tests и explain trace.


## 9. Проектные решения после аудита 2026-12-28

После локально подтверждённого client smoke test согласована архитектура Formula Engine/Builder. См. [FORMULA_ENGINE.md](FORMULA_ENGINE.md) и решения D-074—D-082 в DECISIONS.md. Эти решения относятся к проектной спецификации; они не означают, что Formula Engine, Formula Builder, валидация или тесты уже реализованы.
