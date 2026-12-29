# ModuleRPG — полный аудит репозитория

**Дата:** 2026-12-29  
**Проверенная база:** `main` / `590232cdf3199f5868062d31cdd933ad78f60249` (merge PR #43).  
**Предыдущая база:** `d464aaa1ee88ecea7c21613b7534c35bda22f250` (merge PR #42).  
**Область:** GitHub main, история PR #1–#43, merge state, ключевые Java runtime/test-классы M0, Gradle/platform configuration, verification evidence и согласованность документации.  
**Тип аудита:** read-only source/repository audit + документационные исправления. Runtime код и зависимости не менялись; Gradle-команды в рамках аудита не запускались.

## 1. Итог

PR #43 слит в `main`. Текущая контрольная точка — `590232c`; локальное дерево пользователя на этой базе было подтверждено чистым. PR #42 и #43 отмечены GitHub как merged. В просмотренном списке последних PR незавершённых открытых PR не обнаружено. Combined GitHub status для `590232c` не содержит статусов — это **не** означает успешный CI.

Главная находка — документационная рассинхронизация после PR #43: несколько верхних статусных блоков всё ещё называли `d464aaa` актуальным main, а `AGENTS.md`, `docs/VERIFICATION.md` и `docs/TESTING.md` сохраняли утверждения до PR #39–#42. Эти статусы синхронизированы; исторические записи не переписывались задним числом.

## 2. Подтверждённая база и история

| Объект | Результат |
|---|---|
| Текущий main | `590232cdf3199f5868062d31cdd933ad78f60249` |
| Последний merge | PR #43 — documentation audit after PR #42 |
| PR #42 | merged; validated development-only container action + two-client shared-chest observation |
| PR #43 | merged; documentation-only reconciliation |
| Рабочее дерево пользователя | clean, `main...origin/main` (по предоставленному PowerShell выводу) |
| GitHub combined status на 590232c | пустой список статусов; CI success не заявляется |
| Текущие открытые PR | не обнаружены в просмотренном списке последних PR |

История PR #1–#43 включает bootstrap, проектирование, M0 Data Map/profile lifecycle, typed definitions, persistent Item Instance State, mutation/transaction, persistence/client sync, validated client action и документационные аудиты. PR #13 — закрытый revert без merge; не считать его самостоятельной функциональностью main.

## 3. Платформа и сборка

Сверено с `gradle.properties`, `build.gradle` и Gradle Wrapper:

- Minecraft `26.4.1`;
- NeoForge `26.4.1.5-beta`;
- Java toolchain `25`;
- Gradle Wrapper `9.2.1`;
- ModDevGradle `2.0.151`;
- mod id `modulerpg`, version `0.1.0`, package `dev.modulerpg`.

`build.gradle` содержит development run configurations `client`, `client2`, `server` с отдельными каталогами `run/network-smoke/*`, property `modulerpg.enableNetworkSmokeTests=true`, а также `gameTestServer`. Версии в этом аудите не менялись.

## 4. Реализовано в main

### 4.1 Bootstrap и M0 profiles

- NeoForge mod bootstrap и регистрация Item Data Map.
- Item Profile Data Map → per-server snapshot lifecycle.
- Initial publication через `ServerStartedEvent`; reload publication после Data Map apply через `TagsUpdatedEvent.ServerDataLoad` с LOWEST priority.
- Deterministic item-profile collection, revisioned snapshot store, per-server isolation и last-known-good retention при ошибке сбора.
- Typed Item Definition/Profile Codec-модели и pure validator с diagnostics.

**Граница:** это не полный multi-source Data Pipeline. Не реализованы полноценные Definitions/Profiles/Instances resource loading, Generated/Overrides/Review storage, source precedence/field-level merge, Scanner/Classifier и общие inspect/validate/rebuild команды.

### 4.2 Item Instance State

Source inspection подтвердил:

- `ItemRpgInstanceState` — record с `schemaVersion` и `itemLevel`, текущая schema version = 1.
- Persistent Codec требует точные 32-битные целые значения, принимает только schema v1 и положительный item level.
- Неизвестная schema version возвращает Codec error; migration framework, unknown-schema preservation/quarantine/recovery отсутствуют.
- Network `STREAM_CODEC` передаёт только item level; schema v1 подразумевается wire format. Будущее изменение wire contract требует отдельной версии/codec.
- Data Component зарегистрирован с persistent Codec и `networkSynchronized(STREAM_CODEC)`.
- Item level остаётся техническим/provisional полем; gameplay/balance effect не реализован.

### 4.3 Mutation и inventory transaction

- Низкоуровневая mutation primitive package-private; изменённый предмет отделяется в stack count 1, remainder сохраняет исходное состояние.
- Public `ItemRpgInstanceStateServerService` проверяет actor и server thread.
- Transaction планирует placement на копиях, выполняет preflight и пытается восстановить затронутые slots при ошибке.
- Rollback ограничен synchronous slot-based Container semantics и восстанавливаемыми слотами. Произвольные side effects сторонних Container не гарантируются.
- Player inventory facade и development-only open-container action используют серверное разрешение container/menu/slot.

### 4.4 Networking / two-client action

PR #42 реализовал opt-in development-only PLAY payload:
- клиент передаёт только menu slot и observed item level;
- отправитель берётся из `IPayloadContext.player()`;
- сервер разрешает текущее меню, backing container и slot, проверяет допустимость, наличие state и stale observed level;
- итоговый level вычисляется сервером;
- handler и F8/F9/F10 diagnostics gated JVM property `modulerpg.enableNetworkSmokeTests=true`;
- second real client observer подтверждает изменение в общем vanilla chest.

Это узкая тестовая операция, **не** production gameplay action API и не общая anti-cheat гарантия.

## 5. Проверки и доказательства

Developer-provided evidence для PR #42 exact head `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`:

- `.\gradlew.bat clean test` — `BUILD SUCCESSFUL`;
- `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`;
- 12 required GameTests passed;
- intentional `Expected GameTest collection failure` — failure injection в LKG datapack reload test; родительский GameTest завершился PASSED;
- real two-client smoke: F9 → `STALE_STATE`, F8 → level 42→43, F9 → `STALE_STATE`, F10 slot 999 → `INVALID_MENU_SLOT`; second-client observer PASSED.

Предыдущие evidence PR #37–#40 остаются действительными в своих границах: player/drop/pickup lifecycle, clean dedicated-server stop/restart persistence для наблюдавшихся chest/player stacks, client receive, slot move и same-player reconnect/restart. Это пользовательские локальные результаты, не повторённые в ходе этого аудита.

**CI:** GitHub combined status на текущем merge commit не содержит статусов. Для PR #42 на проверенном head GitHub Actions check runs отсутствовали. Не заявлять CI pass.

## 6. Документационные дефекты, найденные в аудите

- README / Roadmap / Audit / Verification / Testing / Item Instance State / API verification ссылались на `d464aaa` как текущий main после того, как PR #43 создал `590232c`.
- `AGENTS.md` описывал network sync и server-authority guard как не реализованные, хотя PR #39–#42 уже реализовали соответствующие ограниченные срезы.
- `VERIFICATION.md` и `TESTING.md` имели вводные абзацы до PR #39–#42, конфликтующие с нижними более новыми evidence-записями.
- `ITEM_INSTANCE_STATE.md` содержал статусные блоки разных дат без ясного разграничения текущей и исторической контрольных точек.
- Навигация не имела отдельной ссылки на полный аудит.

Исправления оформлены новыми текущими статусными блоками и пометками исторических контрольных точек; старые журнальные записи сохранены.

## 7. Открытые риски и пробелы

| Приоритет | Пробел | Почему важен |
|---|---|---|
| Высокий | Schema migration / unknown-schema recovery | Сейчас Codec отвергает schema != 1; неизвестные данные не имеют recovery path |
| Высокий | Полный Data Pipeline | Definition model/validator существуют, но нет загрузчика, source precedence/merge и storage lifecycle |
| Высокий | Scanner/Classifier | Автоматическое обнаружение предметов/существ/зачарований не реализовано |
| Средний | Network protocol versioning | Item Instance State wire codec не несёт schema version явно |
| Средний | Production gameplay action contract | PR #42 action development-only и gated property |
| Средний | Arbitrary third-party Container atomicity | Rollback ограничен синхронной слотной семантикой |
| Средний | Adversarial client validation | Не тестировались forged payloads, creative injection и hostile client |
| Средний | Crash recovery / backup restore | Подтверждён clean restart smoke, не crash/backup recovery |
| Средний | CI | Нет подтверждённого GitHub Actions status/check run |
| Низкий | Gradle deprecation warnings | Ранее наблюдались; отдельный аудит причин/Gradle 10 readiness не выполнен |

## 8. Рекомендуемая последовательность

1. Зафиксировать schema compatibility contract: supported versions, migration chain, unknown-version policy, preservation/quarantine, diagnostics и rollback semantics. Не выдумывать schema v0: исторической v0 в проекте не было.
2. Проверить поведение Minecraft Data Component Codec при decode failure на реальном ItemStack load/save: может ли неизвестная версия быть сохранена, будет ли компонент пропущен/отброшен и что увидит пользователь.
3. Реализовать и протестировать migration/recovery на конкретном подтверждённом механизме.
4. Продолжить Data Pipeline: Definitions/Profiles/Instances, loader, source precedence/field merge, Generated/Overrides/Review, diagnostics.
5. После этого — Registry snapshot и Scanner/Classifier.
6. Formula Engine M1 начинать только после устойчивых M0 data contracts.

## 9. Что не делалось

- Не изменялись Java/runtime код, Gradle scripts, зависимости, Minecraft/NeoForge/Java версии.
- Не запускались `clean test`, `runGameTestServer`, `runClient` или `runServer`.
- Не выполнялись adversarial/security tests, crash recovery, backup restore или production multiplayer validation.
- Не заявляется CI success.
- Локальные пользовательские файлы не менялись напрямую; документационные исправления оформляются отдельным PR.

## 10. После merge

После слияния PR локально выполнить:

```powershell
git switch main
git pull --ff-only origin main
git log -1 --oneline
git status
```

Затем можно начинать отдельный технический PR по schema compatibility после согласования его конкретного контракта.
