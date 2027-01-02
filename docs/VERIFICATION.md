# Текущая проверка — 2027-01-02 (branch-stack checkpoint)

**main на момент аудита:** 41533e10acba2d175a4ef2181190b3f90c184d90. PR #79 → main, #82 → #79, #85 → #82 остаются открытыми Draft; эти проверки относятся к feature heads и не означают merge в main.

## CI evidence

- PR #79 head 65495c4...: runs #132, #133, #136 — success.
- PR #82 head 99e5745...: runs #231, #232 — success.
- PR #85 runtime/test head 3cfe3b2...: run #238 — success; clean test runGameTestServer build, 26/26 required GameTests including exact-source loot pipeline, runSingleplayer --dry-run, JAR artifact.
- PR #85 documentation head cc7af77...: run #240 — success.
- Commit 351e242cdaf3c3bf581f45b578fc7632eb9bffd2 passed GitHub Actions run #241: all 26 required GameTests, unit tests, build, runSingleplayer task registration and JAR upload succeeded. Artifact: ModuleRPG-test-build-351e242cdaf3c3bf581f45b578fc7632eb9bffd2 (expires 2027-01-16). Manual `/modulerpg identityprobe` execution is now confirmed: two Level 1 Common Iron Swords received distinct UUIDv7 values, and the command validated count=1/maxStackSize=1 for both. The next client check is UUID persistence through F6 after a full restart.

## User-confirmed integrated-client evidence

- Crafting: iron sword/boots and iron pickaxe/shovel/axe become RPG gear at level 1; repeated/Shift-click crafting and inventory-full stop behavior were confirmed; arrows remain vanilla.
- Tooltip: /modulerpg gearprobe produced level-43 Common Iron Sword and Diamond Helmet; Ctrl shows current detailed view, Alt the vanilla view. /modulerpg syncprobe produced a Nether Star with no RPG tooltip. Russian text is accepted; English-client visuals are reserved for a later pass.
- Loot: actual zombie kill added level-43 Mythic Iron Sword while retaining rotten flesh; simple-dungeon loot-table output added level-27 Rare Diamond Helmet while retaining the reported vanilla loot; abandoned-mineshaft table remained vanilla-only. The fixture datapack was disabled and /reload returned source-rule count to zero.
- Game log also showed m0_item_instance_state_client_receives_server_component and m0_item_instance_state_client_observes_inventory_slot_move as PASSED. The UBO resize line is informational; runSingleplayer remaining executing while the graphical client is open is expected Gradle lifecycle behavior.

## F6 UUID diagnostic — manual verification completed

- The user visually confirmed the F6 `Instance UUIDv7` row and distinct UUID values for the two identityprobe swords in the same session.
- The user then fully closed and reopened the client, reopened the same world, and confirmed that the UUID of the same observed held item remained unchanged.
- This confirms clean save/close/relaunch/reopen persistence for the observed player-held stack. The report does not establish that both swords were individually rechecked after restart, and it is not evidence for crash recovery, backup/restore, migration or a world-scoped identity registry.
- F6 reads the local client ItemStack's existing `ITEM_INSTANCE_ID`; it does not query the server.

## Boundaries

- The chest smoke used /loot give; no physical chest BlockEntity population has been proven.
- Entity/loot source rules still require explicit fixed_source_level; no character/mob RPG-level resolver exists.
- English-client visual smoke is deliberately postponed.
- Full world-scoped identity registry/claimant reconciliation and crash-consistent cross-owner persistence remain unimplemented.

---

# Source-aware item generation — latest manual evidence (2026-12-31)

The user confirmed normal and Shift-click crafting for iron swords and iron boots in the integrated client, with level-1 RPG tooltips; arrows remain vanilla, and Ctrl/Alt tooltip switching works. The iron sword shows base damage 6.0, attack speed 1.6 and durability 250/250.

That earlier checklist was superseded by subsequent user-confirmed integrated-client tests on 2027-01-02: inventory-full Shift-click behavior, helmet/tool crafting, direct UUID uniqueness and configured non-craft loot generation. The remaining identity check is save/reload comparison using the F6 UUID row.

Automated validation on the previous source branch head is recorded in PR #82; this manual evidence does not imply a new CI run on the next documentation/localization commit.

---

# Актуальная проверка — Windows singleplayer smoke и main после PR #71 (2026-12-31)

**Текущий GitHub main на момент фиксации:** `8047fd1837b7b1a9b65cf52eb7146cc0eb81dc9b` (PR #71 уже merged). Ниже отдельно разделены пользовательское локальное свидетельство и GitHub Actions evidence.

## Локальная проверка разработчиком — 2026-12-31

- Среда: Windows PowerShell; 64-bit Java `25.0.5.0.3` LTS; рабочий каталог `C:\Users\Admin\Documents\git\ModuleRPG`.
- Команда `.\gradlew.bat --no-daemon clean test runGameTestServer build` завершилась `BUILD SUCCESSFUL in 28s`; Gradle сообщил 10 actionable tasks executed.
- GameTestServer обнаружил 14 именованных ModuleRPG tests; все они завершились `Passed`. Общий итог framework: `All 15 required tests passed` (включая Minecraft default test).
- `.\gradlew.bat runSingleplayer` успешно запустил клиент и Integrated Server на целевых версиях Minecraft 26.4.1 / NeoForge 26.4.1.5-beta. Игра создала новый мир в `run\singleplayer`.
- Startup snapshots: 2 Item Profiles, 98 Item Archetypes и пустой Formula catalog (0 formulas / 0 diagnostics). Пустой Formula catalog ожидаем: игровые input IDs и default formulas ещё не объявлены.
- `/modulerpg syncprobe` создал Nether Star с уровнем 42. Клиентские тесты получения server component и inventory slot move перешли в `PASSED`.
- F8 в открытом сундуке применил server-authoritative mutation: menu slot 0, container slot 0, item level 42 → 43.
- `m0_item_instance_state_second_client_observes_shared_container_action` перешёл в `PASSED`; в данном прогоне это framework observer test, а не доказательство отдельного подключения второго реального клиента.
- F9 отклонён сервером с `STALE_STATE`; F10 с menu slot 999 отклонён с `INVALID_MENU_SLOT`.
- Во время прогона видны intentional LKG/invalid-document failure-injection stack traces; соответствующие GameTests имеют статус `PASSED`. Они не являются падением всего тестового запуска.
- Процесс Gradle оставался на `85% EXECUTING` для `:runSingleplayer`, пока клиент Minecraft был открыт. Это нормальный lifecycle run task; закрытие клиента штатно завершает задачу.
- Точный local Git HEAD не был включён в предоставленный console capture. Не приписывать пользовательский local smoke конкретному SHA до отдельной записи `git rev-parse HEAD`. CI evidence ниже привязано к точному SHA.

## GitHub Actions — post-merge main evidence

- Exact main commit: `8047fd1837b7b1a9b65cf52eb7146cc0eb81dc9b`.
- Workflow run: [52939388969](https://github.com/JokerDima/ModuleRPG/actions/runs/52939388969), conclusion `success`.
- Выполнены `clean test runGameTestServer build`; лог содержит `All 15 required tests passed` и `BUILD SUCCESSFUL`.
- `runSingleplayer --dry-run` завершился `BUILD SUCCESSFUL`; это подтверждает регистрацию Gradle run task, но не графический запуск клиента.
- JAR artifact ID `18318664078`, name `ModuleRPG-test-build-8047fd1837b7b1a9b65cf52eb7146cc0eb81dc9b`, SHA-256 `affb0e9b1deb8f041dbb3922b09905ff0791c3c10d7da107da7d41052127a603`, expiry `2027-01-14T09:27:04Z`.

## Точная граница подтверждения

Подтверждены локальная компиляция/сборочный Gradle command, все 15 required GameTests, запуск integrated client/server и указанный server-authoritative Item Instance State smoke path. Не подтверждены визуальный F6 HUD этим конкретным console capture, ручное редактирование formula datapack + `/reload`, gameplay integration формул/статов/боя, независимое подключение второго клиента в этом запуске, Item Update Pipeline, UUID identity enforcement и crash recovery.

Предыдущая верхняя запись после PR #59 и все более ранние сведения ниже остаются историческими evidence checkpoints; они не переопределяют проверку 2026-12-31.

---

# Актуальная проверка после PR #59 — 2026-12-30

Свежая локальная проверка выполнена разработчиком на документационной ветке PR #60, точный проверенный code head: `f645df8986a5fc8330f14ccef89050c946d47d12`. На Windows PowerShell 5.1 / Java 25.0.5.0.3 LTS:

- `.\gradlew.bat clean test` — `BUILD SUCCESSFUL` (10 s).
- `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL` (25 s).
- GameTestServer: `All 13 required tests passed`; summary содержит 12 именованных ModuleRPG M0 tests, все Passed.
- Полный протокол, включая intentional malformed-JSON/LKG failure injection и ограничения, — [LOCAL_BASELINE_VERIFICATION_2026-12-30.md](LOCAL_BASELINE_VERIFICATION_2026-12-30.md).

Это свежий local regression baseline текущего M0 кода на указанном commit. Это не проверка Item Update Pipeline/M1, UUID, balance revision, retry/idempotency или crash recovery. GitHub Actions/CI pass не заявляется. Gradle сообщил о deprecated features, несовместимых с Gradle 10; источник предупреждения отдельно не исследован.



# Текущий статус проверки (2026-12-29; main 032041266e3262ab7ffeb60d939afa5e5c56cb47)

Последний runtime merge — PR #52, datapack Item Definition loader. На проверенном кодовом head `86ee71d` разработчик подтвердил `clean test` и `runGameTestServer` — BUILD SUCCESSFUL; все 13 required GameTests прошли. Dedicated-server smoke подтвердил valid Definition load, `/reload`, per-resource isolation для malformed JSON и unresolved item reference, а также чистую публикацию после удаления ошибочных ресурсов. Новый listener не имеет отдельного GameTest; перечисленные GameTests — M0 regression suite. CI pass не заявляется.

PR #52 merged в `main` как `032041266e3262ab7ffeb60d939afa5e5c56cb47`. Definition catalog остаётся отдельным от effective Item Profile snapshot и пока не влияет на gameplay attributes.
## PR #42 — validated development container action and two-client smoke (verified; merged)

- Exact tested head: `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`.
- `clean test` — `BUILD SUCCESSFUL`.
- `runGameTestServer` — `BUILD SUCCESSFUL`; 12 required GameTests passed.
- Intentional `Expected GameTest collection failure` log is failure injection in LKG datapack reload coverage; the GameTest passed.
- Two clients kept the same chest open. Server logs: F9 rejected `STALE_STATE`; F8 applied level 42→43; F9 rejected `STALE_STATE` again; F10 rejected menu slot 999 as `INVALID_MENU_SLOT`.
- `m0_item_instance_state_second_client_observes_shared_container_action` reported PASSED on the observing client.
- No GitHub Actions check runs were present for the tested PR head.

## PR #37 — player lifecycle and dedicated-server disk persistence (verified; merged to main)

**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta, Java 25, Windows PowerShell.

### Automated verification

- Developer confirmed `.\\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- Developer confirmed `.\\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- Ten ModuleRPG GameTests passed; framework summary: `All 11 required tests passed` including the Minecraft default test.
- Added tests cover a ticking survival GameTestPlayer inventory transaction and the real `Player.drop(..., Prediction.SERVER_ONLY)` → ItemEntity → normal pickup lifecycle.

### Manual dedicated-server restart smoke

- Dedicated server used `C:\\Users\\Admin\\Documents\\git\\ModuleRPG\\run` and world `world`.
- **First cycle:** server saved at 22:55:11 and stopped cleanly at 22:55:23; logs include player, world and all-dimension chunk saving. After reconnect at 22:56:12, chest `(0, 100, 0)` still contained 5 diamonds with `modulerpg:item_instance_state={schema_version:1,item_level:37}` (query at 22:56:44).
- **Second cycle:** two diamonds with `modulerpg:item_instance_state={schema_version:1,item_level:23}` were issued at 22:58:05; save at 22:58:12 and stop at 22:58:16. A new `runServer` process started at 22:58:27, loaded the same world and reached `Done` at 22:58:39. After reconnect at 22:58:43, player inventory still contained count 2 / level 23 (query at 22:58:48).

**Conclusion:** the persistent Data Component was observed surviving a clean dedicated-server process stop and reopening of the same world on both a chest-held stack and a player-inventory stack.

**Limits:** manual local smoke only; not an automated assertion, crash-recovery test, backup-restore test, migration test, arbitrary third-party container test or network synchronization test. The server startup emitted log rotation warnings while the client still held shared files under `run/logs`; the server nevertheless started and both post-restart queries succeeded. The user subsequently stopped both client and server. PR #37 is merged to `main` as `d3ebe070c9b1e2294337ed839b237b072feb7a12`.

---

# ModuleRPG — техническая проверка локальной среды

**Дата проверки:** 2026-12-28  
**Подтверждение:** вывод PowerShell, предоставленный разработчиком.  
**Цель:** зафиксировать фактическую проверку bootstrap; это не заявление о готовности RPG runtime.

## Среда

- Windows 11, PowerShell 5.1.
- Java 25.0.5.0.3 (Oracle).
- Gradle Wrapper 9.2.1; Launcher JVM и Daemon JVM — Java 25.
- Minecraft 26.4.1.
- NeoForge 26.4.1.5-beta.
- ModDevGradle 2.0.151.
- mod id modulerpg, version 0.1.0.

## Проверенные команды

PowerShell из корня репозитория:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.5.0.3"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat --stop
java -version
.\gradlew.bat --version
.\gradlew.bat clean build
.\gradlew.bat clean runClient
```

Разработчик сообщил об успешном завершении clean build и clean runClient. В runClient NeoForge обнаружил ModuleRPG 0.1.0, выполнил bootstrap listener, клиент загрузил мир и штатно завершился.

## Исправление конфигурации ресурсов

Файл META-INF/neoforge.mods.toml находится в src/main/templates. Для dev run и упаковки он должен попадать в main resources и проходить expand с Gradle properties. В build.gradle добавлены:
- src/main/templates как resource source для main;
- обработка processResources с подстановкой mod_id, mod_name, mod_license, mod_version, neo_version и minecraft_version_range.

До исправления NeoForge сообщал, что build/classes/java/main не является корректным mod file; после исправления шаблона и переключения Gradle JVM на Java 25 запуск прошёл успешно. Ошибка Unsupported class file major version 71 возникала при запуске Gradle под Java 27 и исчезла после переключения Gradle на Java 25.

## Подтверждено

- Gradle build.
- Обнаружение ModuleRPG 0.1.0 загрузчиком NeoForge.
- Выполнение минимального bootstrap.
- Запуск клиента и загрузка мира.

## Не проверено в рамках первоначальной bootstrap-проверки

- runServer / dedicated server.
- GameTestServer и GameTests на тот момент; последующие результаты PR #19/#20 приведены ниже.
- CI pipeline.
- RPG runtime: Formula Engine, Scanner/Classifier, характеристики, бой, лут, прогрессия, HUD и прочие системы — они не реализованы.

Gradle сообщил о deprecated features, которые могут быть несовместимы с Gradle 10. Это предупреждение не блокировало текущую сборку; его источник пока отдельно не исследован.


## M0 Item Data Map prototype — первый локальный smoke test

**Результат предоставленного разработчиком latest.log (2026-12-28):**

- Клиент успешно загрузил ModuleRPG и открыл singleplayer world.
- При начальном открытии мира публикация snapshot была пропущена: `no active server is available`.
- После `/reload` профиль `minecraft:diamond_sword` был прочитан: `base_damage=7.0`, `attack_speed=1.6`; snapshot опубликован с revision 1, повторный reload дал revision 2.
- Во втором мире счётчик начинался с revision 1; при возврате в первый мир новый server instance также начинал с revision 1. Это подтверждает разделение runtime snapshot по экземплярам сервера в пределах выполненного сценария.
- Следовательно, проверка подтвердила Data Map resource, чтение профиля после reload и per-server revision lifecycle, но выявила дефект initial publication.

**Повторная проверка исправленного lifecycle (latest.log, 2026-12-28, ветка PR #14):**

- Клиент загрузил ModuleRPG 0.1.0 на Minecraft 26.4.1 / NeoForge 26.4.1.5-beta; bootstrap выполнен.
- При запуске каждого нового integrated server сразу опубликован snapshot revision 1 с `minecraft:diamond_sword base_damage=7.0, attack_speed=1.6`.
- После каждого выполненного `/reload` опубликован revision 2 с теми же ожидаемыми значениями.
- Проверены оба мира (`Новый мир` и `Новый мир 2`), повторные открытия миров и повторные reload: каждый новый экземпляр сервера начинал с revision 1, reload повышал revision до 2.
- Прежнее сообщение `Skipping profile snapshot: no active server is available` отсутствует.
- Интегрированный сервер штатно останавливался; в предоставленном фрагменте нет ошибки ModuleRPG или аварийного завершения.

Это подтверждает исправленную initial publication, reload publication и per-server snapshot isolation в клиентском/integrated-server сценарии. Лог подтверждает фактический запуск изменённого кода, но отдельный вывод Gradle `BUILD SUCCESSFUL` в предоставленном фрагменте отсутствует, поэтому clean build отдельно здесь не заявляется.

**На момент этого smoke test ещё не были проверены:** dedicated server / `runServer`, GameTestServer/GameTests, CI и полный RPG runtime. GameTestServer/GameTests были подтверждены позднее в PR #19/#20; dedicated server, CI и RPG runtime остаются открытыми.


## Универсальный каталог Item Profiles — PR #15 слит после integrated-server smoke test

**Статус:** PR #15 слит в `main` 2026-12-28 после пользовательского client/integrated-server smoke test; результат зафиксирован по предоставленному latest.log.

Изменения:
- publisher обходит весь зарегистрированный `BuiltInRegistries.ITEM`;
- в snapshot попадают только registry entries с ModuleRPG Item Data Map;
- тестовые данные содержат diamond sword (`7.0 / 1.6`) и iron sword (`6.0 / 1.6`);
- snapshot сортирует namespaced IDs и предоставляет immutable map с детерминированным порядком;
- startup/reload lifecycle и per-server store не менялись.

**Фактически подтверждено latest.log:**
- Initial publish в `Новый мир`: revision 1, 2 item profiles.
- В snapshot присутствуют только два заданных fixture: `minecraft:diamond_sword` (`7.0 / 1.6`) и `minecraft:iron_sword` (`6.0 / 1.6`).
- После `/reload`: revision 2 с теми же двумя профилями и значениями.
- Во втором мире initial revision снова 1, после `/reload` — revision 2.
- Повторное открытие первого и второго миров снова начинало с revision 1; последующий reload давал revision 2.
- Интегрированный сервер штатно останавливался; в предоставленном фрагменте нет ошибок ModuleRPG.

Это подтверждает registry iteration, Data Map lookup для нескольких предметов, initial/reload publication и per-server isolation в клиентском/integrated-server сценарии. Лог показывает запуск изменённого runtime-кода, но отдельный Gradle `BUILD SUCCESSFUL` в присланном фрагменте отсутствует — clean build отдельно не заявляется.

**Не проверено:** dedicated server / `runServer`, GameTestServer/GameTests, CI, LKG failure path и полный RPG runtime. Предметы без Data Map не перечислены в данном fixture-наборе; общий принцип их пропуска следует из кода publisher.


## M0 revisioned snapshot contracts — PR #16 merged

**PR:** https://github.com/JokerDima/ModuleRPG/pull/16  
**Merge commit:** 7bf5d96d598bc30e45f8b3b7c58b89ba881af2eb

Разработчик подтвердил на Windows 11 / PowerShell:
- `.gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- `.gradlew.bat clean build` — `BUILD SUCCESSFUL`.

Проверены JVM unit contracts для revision sequence, owner isolation, clear/reset, failure retention, revision mismatch, concurrent publication, defensive copy, immutable snapshot map и deterministic ID ordering. Это не dedicated-server/GameTest verification.

После merge разработчик обновил локальную `main` fast-forward до `7bf5d96` и повторно выполнил `.gradlew.bat clean build` — `BUILD SUCCESSFUL`.

## M0 empty item-profile snapshot publisher — PR #18 local JVM verification passed

В ветке `fix/m0-empty-item-profile-snapshot-2026-12-28`:
- publisher публикует пустой каталог после успешного сбора;
- RuntimeException во время сбора/публикации диагностируется, предыдущий snapshot остаётся активным;
- добавлены unit tests для пустого snapshot, перехода populated → empty и failed initial build.

Разработчик подтвердил на Windows 11 / PowerShell:
- ` .\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- ` .\gradlew.bat clean build` — `BUILD SUCCESSFUL`.

В `compileJava` осталось предупреждение о deprecated API в `ProfileSnapshotLifecycle`; оно не блокирует сборку. Это JVM unit/build verification, не запуск игрового клиента или сервера. Dedicated-server/GameTest проверка также остаётся открытой.


## M0 NeoForge GameTest bootstrap — initial catalog test passed

В отдельной ветке добавлены:
- инициализация NeoForge Test Framework из ModuleRPG с использованием FrameworkConfiguration и текущего ModContainer;
- enabled GameTest m0_item_profile_initial_effective_catalog, проверяющий опубликованный начальный snapshot: два ожидаемых item profiles и отсутствие apple без профиля;
- использование существующего gameTestServer run configuration.

Локальные команды Windows PowerShell:

```powershell
git fetch origin
git switch --track origin/test/m0-item-profile-gametest-bootstrap-2026-12-28
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

**Итоговая локальная проверка разработчиком (2026-12-28):** `.\gradlew.bat clean test` и `.\gradlew.bat runGameTestServer` завершились с `BUILD SUCCESSFUL`. GameTest Framework обнаружил `m0_item_profile_initial_effective_catalog`; сам тест получил статус `PASSED`, итоговая строка сервера — `All 2 required tests passed`. Summary записан в `run/logs/tests/modulerpg_tests/summary_20261228170848.md` (путь относительно GameTest run directory; в логе указан `logs\\tests\\modulerpg_tests\\summary_20261228170848.md`).

Тест не меняет datapack во время работы и не проверяет /reload removal. Контролируемый datapack reload fixture для удаления одной записи и полного опустошения каталога остаётся следующим отдельным интеграционным шагом.

Для Test Framework добавлена отдельная зависимость `net.neoforged:testframework:${project.neo_version}` как `implementation`. В ходе проверки также исправлен import аннотации на `net.neoforged.testframework.gametest.GameTest`. После этих исправлений компиляция и GameTestServer успешно прошли.


### Повторная попытка после добавления Test Framework dependency

Разработчик выполнил `.\gradlew.bat clean test` и `.\gradlew.bat runGameTestServer`; обе команды остановились на `compileJava`. Импорт `net.neoforged.testframework.*` теперь разрешается, но `net.minecraft.gametest.framework.GameTest` отсутствует в Minecraft 26.4.1.

Причина установлена по исходнику NeoForge 26.4.x: используемая в этой версии аннотация находится в `net.neoforged.testframework.gametest.GameTest`. Импорт исправлен в рабочей ветке PR #19. Основание: NeoForge `tests/src/main/java/net/neoforged/neoforge/debug/item/ItemTests.java` использует `net.neoforged.testframework.gametest.GameTest` вместе с `@TestHolder` и `@EmptyTemplate`.

**Историческая причина:** первая попытка после добавления зависимости выявила неверный пакет `@GameTest`; import был исправлен, после чего последующая локальная проверка прошла. PR #19 остаётся Draft.


### Подтверждённый результат GameTest (2026-12-28)

Команды, выполненные разработчиком на Windows 11 / PowerShell 5.1, Java 25, Minecraft 26.4.1 и NeoForge 26.4.1.5-beta:

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

Результаты:
- `clean test` — `BUILD SUCCESSFUL` (6 actionable tasks).
- `runGameTestServer` — `BUILD SUCCESSFUL` (6 actionable tasks).
- В списке модов присутствовали ModuleRPG 0.1.0, NeoForge 26.4.1.5-beta и Test Framework 26.4.1.5-beta.
- Framework сообщил `Found 1 tests: m0_item_profile_initial_effective_catalog`.
- GameTest server опубликовал начальный snapshot revision 1 с двумя item profiles.
- `m0_item_profile_initial_effective_catalog` получил `status changed to [result=PASSED]`; summary отметил `Passed`.
- Сервер сообщил `All 2 required tests passed` и штатно завершился.

Это подтверждает компиляцию, JVM unit tests, запуск dedicated GameTestServer и успешное выполнение одного ModuleRPG GameTest для начального effective item-profile snapshot. Это не проверяет datapack `/reload` removal, пустой effective catalog через реальную замену datapack, LKG failure в серверном lifecycle, production dedicated-server run configuration, CI или RPG runtime.


## PR #20 — controlled item-profile datapack reload GameTest (merged and locally verified)

**PR:** https://github.com/JokerDima/ModuleRPG/pull/20  
**Merge commit:** `ba5160ece67d4489e6350db1d88b08923cc85d72`  
**Merged into:** `main`, 2026-12-28.

Разработчик выполнил на ветке PR #20:

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

Обе команды завершились `BUILD SUCCESSFUL`. GameTest `m0_item_profile_datapack_reload_lifecycle` получил `PASSED`; сервер сообщил `All 2 required tests passed`. В логе присутствует `IllegalStateException: Expected GameTest collection failure` — это намеренная инъекция ошибки для проверки LKG, а не провал теста.

**Подтверждённые сценарии:**
1. Начальный effective catalog содержит два встроенных Item Profiles.
2. Временный world datapack загружается через штатный `PackRepository` и `MinecraftServer.reloadResources`.
3. Diamond sword profile меняется на `9.0 / 1.7`; iron sword entry удаляется из эффективного snapshot.
4. Controlled collector failure на production publication boundary сохраняет тот же LKG snapshot object и revision.
5. Следующий успешный reload удаляет все entries и публикует empty snapshot с новой revision.
6. В `finally` временный datapack удаляется, исходный selected-pack set восстанавливается, встроенный каталог снова публикуется (revision 4, два профиля).

**Граница доказательства:** это не проверка полного отказа Minecraft resource reload. NeoForge 26.4.1.5-beta обрабатывает ошибки чтения отдельного Data Map resource внутри DataMapLoader и продолжает загрузку; поэтому malformed JSON не используется как надёжный сценарий общего reload failure.

После merge PR #20 разработчик подтвердил локальную `main` чистой и синхронизированной с `origin/main`; локальный `HEAD` совпал с merge commit.

**Остаётся не проверено:** обычный dedicated server через `runServer`, CI build/test, полный multi-source Data Pipeline и RPG runtime. GameTestServer/GameTests для описанного M0 lifecycle подтверждены.


## Дополнительные M0 проверки — PR #23 и #24 (2026-12-28)

### PR #23 — production ItemRpgProfile Codec

Разработчик выполнил на ветке PR #23:

```powershell
.\gradlew.bat clean test
```

Результат: `BUILD SUCCESSFUL in 3s`. Тесты проверяют valid decode/encode round-trip, обязательность `base_damage` и `attack_speed`, неверные типы, конечность и знаковые ограничения; `base_damage=0` разрешён, `attack_speed=0` запрещён. PR #23 слит в main: `dc6cd45d3cedd53f2809c08c2bb13a29678ae8a7`.

### PR #24 — initial empty publication path

Разработчик выполнил на ветке PR #24:

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

Обе команды завершились `BUILD SUCCESSFUL` (соответственно 4s и 9s). GameTest Framework обнаружил:
- `m0_item_profile_datapack_reload_lifecycle` — `PASSED`;
- `m0_item_profile_initial_empty_catalog_publication` — `PASSED`.

Итог: `All 3 required tests passed` (включая стандартный framework test). Empty-publication сценарий очищает per-server snapshot store, вызывает production initial-publication entry point с пустым collector, проверяет empty snapshot revision 1 и восстанавливает исходный snapshot. Он не меняет уже загруженные Data Map resources и не подтверждает fresh server boot с реально пустым effective Data Map.

В логе присутствует ожидаемая `IllegalStateException: Expected GameTest collection failure` из controlled LKG failure injection PR #20; после неё соответствующий GameTest завершился PASSED.

PR #24 слит в main merge commit `473638a81039c7d09dc498aa00b4ca67a4dcaf59`; разработчик подтвердил чистую локальную `main...origin/main` и совпадающий HEAD.

## Текущие непроверенные сценарии

- Fresh dedicated/game test server boot с реально пустым effective Data Map.
- Полный Minecraft resource reload failure и LKG при таком отказе.
- Обычный dedicated `runServer`.
- CI pipeline.


## PR #26 — typed Item Definition and validation (локально проверено и merged)

**PR:** https://github.com/JokerDima/ModuleRPG/pull/26  
**Merge commit / main SHA:** `fe982948fd0a4c64bcb4920ab7fe78992ac82354`  
**Ветка:** `feat/m0-item-definition-validation-2026-12-28`.

Разработчик подтвердил на Windows / PowerShell:

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

Обе команды завершились `BUILD SUCCESSFUL`.

`clean test` подтверждает компиляцию и прохождение JVM unit test suite, включая тесты ID codecs, `ItemRpgDefinition` Codec, обязательных полей, вложенного профиля, duplicate IDs, unresolved item references, стабильных диагностик, deterministic ordering, defensive copy и constructor-level invariants `ItemRpgProfile`.

`runGameTestServer` обнаружил и успешно выполнил оба существующих ModuleRPG GameTests:
- `m0_item_profile_datapack_reload_lifecycle` — PASSED;
- `m0_item_profile_initial_empty_catalog_publication` — PASSED.

Итог Test Framework: `All 3 required tests passed` (включая стандартный framework test). В логе `Expected GameTest collection failure` — ожидаемая искусственная ошибка, используемая lifecycle GameTest для проверки LKG retention; тест после неё получил PASSED.

Компиляция выдала предупреждение о deprecated API в `ProfileSnapshotLifecycle`; оно не блокировало сборку и не является новым провалом проверки.

Эти результаты подтверждают typed Definition/validation JVM slice и отсутствие регрессии в существующих GameTests. Они **не** подтверждают datapack loader/registry для новых Definitions, multi-source merge, persistence, Item Instance State, dedicated `runServer`, CI или gameplay integration. GameTests здесь — regression coverage существующего Item Profile lifecycle, а не отдельные GameTests нового Definition validator.


## PR #30 — Item Instance State Data Component prototype (merged and locally verified)

**Branch:** feat/m0-item-instance-state-component-2026-12-28.  
**Merge commit:** 7499a5daaaaf1b1990e6d17b1180e7edfb1c49d7.

Developer confirmed:
- .\\gradlew.bat clean test — BUILD SUCCESSFUL.
- .\\gradlew.bat runGameTestServer — BUILD SUCCESSFUL.
- ModuleRPG tests m0_item_instance_state_stack_lifecycle, m0_item_profile_datapack_reload_lifecycle, and m0_item_profile_initial_empty_catalog_publication all PASSED; framework reported All 4 required tests passed.

The instance-state test covers attachment, copy, split, component-aware stack compatibility, registry-aware ItemStack Codec round-trip, and vanilla absence. The LKG injected collection failure is expected and its parent GameTest passed.

**Still not confirmed:** disk-backed world save/load across process restart, network sync, migration, dedicated runServer smoke test and gameplay integration.


## PR #31 — Item Instance State container serialization lifecycle (locally verified; PR open)

**PR:** https://github.com/JokerDima/ModuleRPG/pull/31  
**Branch:** test/m0-item-instance-state-container-persistence-2026-12-28.  
**Base:** 7499a5daaaaf1b1990e6d17b1180e7edfb1c49d7.  
**Verified head:** e0091c413ef11a670a42d295f995f9602aec7161.

Разработчик подтвердил на Windows / PowerShell 5.1, Java 25, Minecraft 26.4.1 и NeoForge 26.4.1.5-beta:

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

Обе команды завершились **BUILD SUCCESSFUL**. `clean test` успешно скомпилировал production/test код и выполнил JVM suite. `runGameTestServer` обнаружил и выполнил четыре ModuleRPG GameTests:
- `m0_item_instance_state_container_save_load` — PASSED;
- `m0_item_instance_state_stack_lifecycle` — PASSED;
- `m0_item_profile_datapack_reload_lifecycle` — PASSED;
- `m0_item_profile_initial_empty_catalog_publication` — PASSED.

Итог Test Framework: `All 5 required tests passed` (включая framework test). Сообщение `Expected GameTest collection failure` — намеренная инъекция ошибки для проверки LKG retention в Item Profile lifecycle; соответствующий GameTest завершился PASSED.

В ходе проверки обнаружилась и была исправлена строгость числового Codec: `Codec.intRange` принимал дробные JSON-числа через числовое преобразование. Поля `schema_version` и `item_level` теперь используют строгий 32-битный integer Codec: дробные и выходящие за диапазон значения отклоняются; целые числовые значения принимаются и кодируются как целые. Исправленная реализация компилируется и прошла локальный JVM suite.

GameTest проводит ItemStack через vanilla chest BlockEntity serialization/recreation с NeoForge BlockSnapshot, затем проверяет извлечение части стека, сохранение state у остатка и перенос в другой контейнер.

**Evidence boundary:** это подтверждает сериализацию/восстановление BlockEntity и инвентаря контейнера внутри работающего GameTest world. Это **не** проверка записи chunk/world на диск, остановки процесса и повторного открытия мира. Disk-backed restart persistence, network sync, migration и gameplay semantics остаются вне объёма PR #31. PR ещё открыт и не слит в main.


## PR #31 — Item Instance State container serialization (2026-12-28)

**Merged:** PR #31, merge commit `30b86fc7561829571545fe89252dd3f5f4888d3e`; developer confirmed local `main` clean and synchronized to this SHA.

**Commands confirmed by developer:**

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

Both completed `BUILD SUCCESSFUL`. Four ModuleRPG GameTests passed: `m0_item_instance_state_container_save_load`, `m0_item_instance_state_stack_lifecycle`, `m0_item_profile_datapack_reload_lifecycle`, and `m0_item_profile_initial_empty_catalog_publication`; Test Framework reported `All 5 required tests passed`. The `Expected GameTest collection failure` log is intentional LKG failure injection, and its parent GameTest passed.

PR #31 also tightened integer decoding for `schema_version` and `item_level`: fractional and out-of-range values are rejected, integral numeric values accepted and encoded as integers. The chest GameTest exercises NeoForge BlockSnapshot BlockEntity serialization/recreation, in-world restoration, partial extraction, remainder retention and transfer to another container.

**Not verified:** disk-backed chunk/world save, server process restart and world reopen; schema migration; network synchronization; gameplay effects; ordinary dedicated `runServer`; CI.


## PR #33 — controlled Item Instance State mutation (verified)

**Platform:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

Developer-provided local results:

- `.\\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- `.\\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- ModuleRPG tests PASSED: `m0_item_instance_state_mutation_lifecycle`, `m0_item_instance_state_container_save_load`, `m0_item_instance_state_stack_lifecycle`, `m0_item_profile_datapack_reload_lifecycle`, `m0_item_profile_initial_empty_catalog_publication`.
- Framework summary: `All 6 required tests passed` (five ModuleRPG tests and one Minecraft default test).

The mutation test verifies one-item isolation from a multi-item stack, single-item mutation, component compatibility, and rejection without source mutation for empty source, missing state, zero delta, below-minimum level and integer overflow. The `Expected GameTest collection failure` stack trace is deliberate LKG failure injection in the Item Profile lifecycle test; that test reports PASSED.

**Limits:** the mutation service is not an inventory transaction and delegates safe placement of both returned stacks to its caller. No rollback/full-inventory test, disk-backed world restart, network sync, migration or gameplay integration is established by this PR. Existing deprecated API note in ProfileSnapshotLifecycle does not fail compilation.


## PR #39 branch — server-authoritative Item Instance State (pending developer verification)

**Branch:** `feat/m0-server-authoritative-instance-state-2026-12-29`  
**Base:** `main` `49ceac028041eaaf50fb70ac5e994e341c9e50d3`.

The branch introduces a server-thread-checked player-inventory facade, package-private low-level mutation/transaction primitives, a network StreamCodec registered with the Item Instance State Data Component, detached mutation preparation, and guarded rollback read-back verification.

**Pending:** developer has not yet reported `clean test` or `runGameTestServer` results. Actual client synchronization and late-join behavior are also not yet verified. The StreamCodec unit test is only a serialization contract test, not a client/server integration test.

No build, GameTest, integrated-server or dedicated-server success is claimed for this branch at this point.


## PR #39 — automated verification confirmed (2026-12-29)

**Branch:** `feat/m0-server-authoritative-instance-state-2026-12-29`; base main `49ceac028041eaaf50fb70ac5e994e341c9e50d3`.

Developer-provided local verification on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25:

- `.\\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- `.\\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- 11 ModuleRPG GameTests PASSED; framework summary: `All 12 required tests passed` (including one Minecraft default test).
- New rollback read-failure, public player-facade, detached mutation and StreamCodec tests passed with the regression suite.

The `Expected GameTest collection failure` trace is intentional LKG failure injection; the parent Item Profile lifecycle GameTest reports PASSED. Actual live server-to-client synchronization, late-join synchronization and integrated-client behavior remain unverified. A StreamCodec round-trip is not an actual client/server session.


## PR #39 + PR #40 — automated and live client synchronization verification (2026-12-29)

**Local automated verification (developer-provided, Java 25):**

- `\.\\gradlew.bat clean test` — `BUILD SUCCESSFUL`.
- `\.\\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`.
- 11 ModuleRPG GameTests PASSED; Test Framework summary: `All 12 required tests passed`.
- Client run discovered 13 tests in total (11 server-side + 2 client-side); both client-only synchronization tests reported PASSED during the smoke procedure.

**Dedicated-server + real-client smoke:**

- Server command `/modulerpg syncprobe` created a Nether Star with Item Instance State level 42 in player inventory slot 35 through the public server facade.
- Client test `m0_item_instance_state_client_receives_server_component` PASSED after the client observed the expected component on its local inventory.
- After moving the item from slot 35 to slot 34, `m0_item_instance_state_client_observes_inventory_slot_move` PASSED.
- After disconnecting and reconnecting the same player while retaining the item, both client tests PASSED again, confirming initial inventory synchronization on reconnect.
- **Full server/client process restart:** after stopping both processes and starting them again, the server loaded the existing `world`, the same player logged in, and both client tests PASSED. This is additional evidence that the level-42 component remained in the saved player inventory across a dedicated-server restart and was synchronized after login.

**Evidence boundary:** this is actual live server-to-client evidence for one player's inventory, same-player reconnect, and saved player-inventory persistence across a full dedicated-server restart. It does not establish second-client observation of another player's held item/shared container, malicious packet resistance, creative-mode injection protection, or a general anti-cheat boundary. The dev probe command is gated by `modulerpg.enableNetworkSmokeTests=true`; the Gradle `client` and `server` development runs set this property. PR #39 was subsequently merged into `main`; PR #40 remains open and is being retargeted onto the updated `main`.


## 2026-12-29 — PR #39/#40 server authority and real-client sync

**Base:** `main` commit `58e43706d5d1bb004baf1b733d3d4b7f102bba99`.

### Automated verification (developer-confirmed)
For PR #39 and PR #40 on Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25:
- `.\gradlew.bat clean test` — BUILD SUCCESSFUL.
- `.\gradlew.bat runGameTestServer` — BUILD SUCCESSFUL.
- 11 ModuleRPG GameTests passed; Test Framework: All 12 required tests passed.

### Real dedicated-server/client smoke (developer-confirmed)
- `/modulerpg syncprobe` created a Nether Star with level 42 through the production server facade; local client observer test passed.
- Moving the stack from inventory slot 35 to 34 preserved and exposed the component on the real client.
- Same-player disconnect/reconnect: both client observer tests passed.
- Full process restart: client and dedicated server stopped and restarted; existing world loaded; same player rejoined; both client observer tests passed and item state remained present.

### Limits
One player's inventory and one real client were observed. This does not verify a second distinct client, another player's held item, shared-container observation, malicious packet forgery, creative-mode component injection, or a general anti-cheat boundary. The documentation audit itself did not rerun Gradle and does not claim CI status.


## Historical verification record — PR #42 container action and two-client smoke (2026-12-29; merged at the time)

**Repository status:** PR #42 merged into `main` as `d464aaa1ee88ecea7c21613b7534c35bda22f250`. The tested branch HEAD was `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`; the developer confirmed local HEAD and origin branch matched, with a clean working tree before merge.

**Automated verification (developer-confirmed on the exact PR HEAD):**
- `.\\gradlew.bat clean test` — `BUILD SUCCESSFUL`; `compileJava` completed.
- `.\\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`; all 12 required GameTests passed.
- The `Expected GameTest collection failure` exception is intentional failure injection in `ItemProfileDataMapGameTests.datapackReloadLifecycle`; that GameTest reported PASSED. It is not a failed GameTest.
- No GitHub Actions check runs were present for the tested commit. These results are local developer-provided results, not CI evidence.

**Manual two-client dedicated-server smoke (developer-provided logs):**
1. First client created the level-42 Nether Star probe and moved it into a chest; both clients opened the same chest and kept the container UI open.
2. F9 before mutation sent expected level 43 while server state was 42; server rejected with `STALE_STATE`.
3. F8 sent expected level 42; server applied `menuSlot=0, containerSlot=0, level 42 -> 43`.
4. The second-client observer test `m0_item_instance_state_second_client_observes_shared_container_action` reported PASSED.
5. F9 after mutation sent expected level 44 while server state was 43; server rejected with `STALE_STATE`.
6. F10 sent invalid menu slot 999; server rejected with `INVALID_MENU_SLOT`.
7. Client log confirmed each F9/F8/F9/F10 input was recognized and the request was sent.

**What this establishes:** the development-only server-bound PLAY request path, server-side sender/menu/container/slot resolution, stale-state and invalid-slot rejection, server-side mutation, and a second real client observing the changed Item Instance State through the same vanilla chest.

**What this does not establish:** malicious packet forgery resistance, creative-mode injection protection, a general anti-cheat boundary, universal container transaction atomicity, arbitrary third-party container compatibility, or a production gameplay action API. The smoke path is opt-in via `modulerpg.enableNetworkSmokeTests=true`.

The PR branch was merged only after the above automated and manual evidence was reviewed.


## 2026-12-29 — Client Item Instance State Debug HUD prototype

A client-only F6 diagnostic overlay was added in a separate development branch. It reads the local main-hand ItemStack component and displays the item ID, count, component presence, schema version and level. It is gated by the existing `modulerpg.enableNetworkSmokeTests=true` property and does not add a payload or server mutation path.

**Verification status:** pending. No Gradle compile/test, GameTestServer or live-client result is claimed for this change. The HUD shows client-observed state only; compare it with server logs to determine whether a server-side mutation reached the client. See [CLIENT_DEBUG_HUD.md](CLIENT_DEBUG_HUD.md).


## PR #50 — world Item Profile Overrides (initial pending state; historical)

The implementation branch adds schema-v1 world overrides at <world>/data/modulerpg/item_profile_overrides.json, applied after effective Item Data Maps on server startup and datapack reload.

No local build, JUnit run, GameTest run, client test or dedicated-server persistence smoke has been reported for PR #50 yet. Do not treat source creation or GitHub PR creation as verification.

After the branch is pulled, run:

~~~powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
~~~

Then perform the manual /reload and restart checks listed in TESTING.md. Record exact output and distinguish local developer checks from GitHub Actions status.

## PR #50 — verified local evidence (2026-12-29)

**Developer-confirmed automated results**
- `.\gradlew.bat clean test` — `BUILD SUCCESSFUL`; 6 actionable tasks executed.
- `.\gradlew.bat runGameTestServer` — `BUILD SUCCESSFUL`; all 13 required GameTests passed, including `m0_item_profile_world_override_reload_lkg`.

**Developer-confirmed dedicated-server results**
- Startup log: 2 effective item profiles, 0 override diagnostics; diamond sword damage 12.0 and inherited attack speed 1.6; iron sword damage 6.0.
- Editing the world override file from 12.0 to 15.0 while the server remained online, then issuing `/reload`, published revision 3 with diamond sword damage 15.0.
- Replacing the override document with a valid empty overrides object and issuing `/reload` published revision 4 and restored diamond sword base damage 7.0; iron sword remained 6.0.
- Malformed JSON/LKG retention was tested in GameTest, not manually in the dedicated-server session.

**Evidence limits:** these are local developer-confirmed results. The current PR head has no GitHub Actions workflow run or status check; no CI pass is claimed. At this historical checkpoint PR #50 was open and unmerged; the later merge is recorded below.


**Historical final-head gate (closed):** the developer subsequently reran `clean test` and `runGameTestServer` on `edba487`; both succeeded and all 13 required GameTests passed. See the final-head and post-merge records below.


## PR #50 final-head verification — 2026-12-29

Final feature-branch HEAD `edba4870137a69e44ac4c8007659dd56bb020a86` was rechecked by the developer after the `Files.notExists` hardening change:

- `clean test`: `BUILD SUCCESSFUL`.
- `runGameTestServer`: `BUILD SUCCESSFUL`; all 13 required tests passed, including the world override reload/LKG GameTest and all existing Item Instance State tests.
- The expected malformed-JSON failure injection logged an exception while retaining the previous snapshot; its enclosing GameTest finished `PASSED`.

This closes the final-head local automated-test gate. No GitHub Actions status is reported for this commit; local verification is not CI. Manual dedicated-server override startup, hot reload and empty-document reversion were separately confirmed earlier on the branch.

## PR #50 — post-merge verification record (2026-12-29)

- PR #50 merged into `main` as `02c7b08f47c5144cab698496f64020b90adec3be`; merge parent includes feature head `5c3385897ddc06093be1a326c8626e2e6db33981`.
- The final runtime code (including the `Files.notExists` hardening) was locally tested on ancestor `edba4870137a69e44ac4c8007659dd56bb020a86`; subsequent PR-head commits were documentation-only.
- Developer-confirmed `.\\gradlew.bat clean test`: BUILD SUCCESSFUL.
- Developer-confirmed `.\\gradlew.bat runGameTestServer`: BUILD SUCCESSFUL; all 13 required tests passed, including `m0_item_profile_world_override_reload_lkg` and existing Item Instance State regression tests.
- Dedicated-server startup/reload/reversion smoke: startup loaded diamond sword damage 12.0 and inherited attack speed 1.6; changing the override to 15.0 and issuing `/reload` published 15.0; a valid empty overrides document restored base damage 7.0. Iron sword remained 6.0.
- Malformed JSON rejection with LKG retention is covered by GameTest. The manual dedicated-server session did not separately test malformed JSON or a process restart after editing the file.
- GitHub Actions checks/runs were absent. All listed verification is local developer-provided evidence, not CI.


## PR #52 — datapack Item Definition loader (verified; merged)

- Merge commit: `032041266e3262ab7ffeb60d939afa5e5c56cb47`; tested code head: `86ee71d`.
- Developer-confirmed ` .\\gradlew.bat clean test`: BUILD SUCCESSFUL.
- Developer-confirmed ` .\\gradlew.bat runGameTestServer`: BUILD SUCCESSFUL; all 13 required GameTests passed. These are M0 regression tests; no dedicated GameTest for the new Item Definition reload listener was added.
- Dedicated-server smoke used `run/network-smoke/server/world/datapacks/mrpg-definition-smoke/data/modulerpg/item_definitions/weapons/iron_sword.json`.
- Startup discovered the datapack and published one valid Definition with zero diagnostics; `/reload` republished the same catalog.
- An unresolved item reference was isolated while the valid sibling remained; malformed JSON was isolated with `definition_resource.invalid_json`; the unresolved item used `definition_resource.unresolved_item_reference`.
- After deleting invalid resources and reloading, the catalog returned to one Definition and zero diagnostics. Effective M0 Item Profile snapshot remained separate and unchanged.
- Not verified: conflicting resource-path priority across two packs, full resource reload failure/LKG across generations, and dedicated listener GameTest.
- No GitHub Actions checks/runs are claimed; evidence is developer-provided local verification.

## Post-merge verification status — PR #55 (2026-12-30)

- PR #55 merged into `main` at `d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1`.
- PR #55 was documentation-only; no Java source, Gradle configuration, test source or runtime behavior changed.
- No Gradle command, unit test, GameTest or gameplay smoke was run after this documentation merge.
- GitHub combined status for the merge commit returned `pending` with zero status entries; check-runs count was zero. No CI pass is claimed.
- The latest recorded local automated/runtime evidence remains the PR #52 evidence above, tied to tested code head `86ee71d` and its merge history. It must not be presented as a fresh run against PR #55 main.
- Current design documentation is [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md); this file remains the evidence ledger for what has actually been checked.


## Current-main verification boundary — PR #56 (2026-12-30)

- Current `main` HEAD: `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74`; PR #56 is merged.
- PR #56 changed documentation only (9 files); no runtime source, build configuration or test source changed.
- No Gradle build, unit test, GameTest or gameplay smoke was run after merge.
- GitHub check-runs count is zero; combined status contains zero entries. No CI success is claimed.
- Latest recorded local runtime evidence remains the PR #52 datapack loader verification, scoped to tested code head `86ee71d`. It is historical evidence, not a fresh run against current main.
- This update is a documentation reconciliation, not a new source-level implementation audit.


## Current-main source audit — PR #57 (2026-12-30)

- Audited current `main` HEAD: `405e1a1fc620d32b50d82ca51eac084545a72128`.
- PR #57 is documentation-only; no runtime source or test source changed.
- This audit was read-only. No Gradle build, unit tests, GameTests or gameplay smoke were run.
- GitHub check-runs count is zero and combined status has zero entries; no CI success is claimed.
- Historical PR #52 evidence remains tied to tested code head `86ee71d`; it is not fresh verification of current main.
- Source findings and M1 blockers are recorded in [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md).


## Current-main boundary after PR #59 — 2026-12-30

- Current main: fc053c9b6206dd8936845d449da4adb1f3b0704a (PR #59 merge).
- PR #59 is documentation-only; no runtime or test source changed.
- The current Item Instance State prototype still has no Instance UUID or applied balance revision. No global request queue or Item Update Pipeline runtime exists.
- Existing M0 JUnit/GameTest evidence remains historical and scoped to the exact code heads recorded earlier in this file; it is not a fresh test run against PR #59 main.
- No Gradle build, JUnit tests, GameTests or gameplay smoke were executed after PR #59. GitHub reported zero check runs and zero status entries for the merge commit; no CI pass is claimed.
- The Item Update Pipeline test plan is in [ITEM_UPDATE_PIPELINE_DESIGN.md](ITEM_UPDATE_PIPELINE_DESIGN.md) and [TESTING.md](TESTING.md). Its tests are planned acceptance criteria, not passing evidence.


## Item Update Pipeline crash consistency — design only (2026-12-30)

[ITEM_UPDATE_CRASH_CONSISTENCY.md](ITEM_UPDATE_CRASH_CONSISTENCY.md) records the crash-window analysis and three persistence architecture options. Exact-version API notes confirm SavedData scope and dirty marking, but do not prove durable ordering between ItemStack-owning storage and a world journal. No runtime prototype, abrupt-crash test, backend selection or crash-recovery verification exists. Existing clean restart evidence must not be interpreted as proof of this guarantee.


## Target-version save lifecycle audit — source evidence only (2026-12-30)

- Audited pinned NeoForge source commit `827c61cfc12318b2618280233699b9c28a8983be`.
- Confirmed SavedData writes use NeoForge `IOUtilities.atomicWrite`: temporary file, `FileChannel.force(true)`, then move (atomic where supported, replace-existing fallback otherwise).
- Confirmed ChunkMap save path includes asynchronous serialization/write stages.
- Confirmed `LevelEvent.Save` is posted after `entityManager.autoSave()`; it is not a cross-owner completion callback.
- Confirmed PlayerList delegates player persistence to a separate `PlayerDataStorage` owner.
- These source facts do not prove a common barrier between ItemStack owner and server SavedData. Mojira MC-314624 remains Unconfirmed and has not been reproduced by this project.
- Full vanilla method-body audit and runtime delayed-write/crash experiment remain pending.
- No runtime code changed, no Gradle/GameTest/crash test was run, and no persistence backend was selected.

Details: [ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md](ITEM_UPDATE_SAVE_LIFECYCLE_AUDIT_2026-12-30.md).


## Exact source provenance — 2026-12-30

- Verified NeoForge pinned source commit `827c61cfc12318b2618280233699b9c28a8983be` declares Minecraft 26.4.1, NeoForm version 1 and Java 25.
- Verified official NeoForm tag `v26.4.1-1` resolves to `fd68c702096a2a8bfc168a23b73ed31e5a038070`, commit message `Update to 26.4.1`.
- Inspected ModDevGradle source showing `createMinecraftArtifacts` generates a `gameSourcesWithNeoForge` artifact under `build/moddev/artifacts`; NeoFormRuntime cache defaults to `%USERPROFILE%\.gradle\caches\neoformruntime`.
- Exact local generated sources have not yet been inspected; vanilla save-method call graph remains pending.

Details: [NEOFORM_EXACT_SOURCE_ACQUISITION.md](NEOFORM_EXACT_SOURCE_ACQUISITION.md).


## Save lifecycle audit — evidence provenance correction (2026-12-30)

The complete NeoForge IOUtilities.java source was pasted by the user and directly reviewed. Its atomicWrite writes a temporary sibling file, calls FileChannel.force(true), then attempts ATOMIC_MOVE with REPLACE_EXISTING fallback. The supplied method has no explicit parent-directory fsync and does not provide a multi-file transaction.

The user confirmed successful local extraction of two vanilla source ZIPs, but did not attach the ZIPs. Their contents have therefore not been independently reviewed in this session. Previously stated vanilla method-body details remain provisional pending attachment and line-by-line inspection. See [ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md](ITEM_UPDATE_EXPERIMENT_PLAN_2026-12-30.md).

No runtime harness, delayed-write experiment, abrupt process termination test or crash-recovery verification has been run. No persistence backend has been selected. Existing clean restart evidence is not evidence of cross-owner crash consistency.


## Item Instance fresh-identity smoke — 2027-01-02

**User-confirmed integrated development-client result:** `/modulerpg identityprobe` completed successfully in the `runSingleplayer` client. The command created two same-definition Iron Sword RPG instances at Item Level 1, Common rarity, in two free inventory slots and printed their UUIDs:

| Slot | Item | Level | Rarity | Instance UUID |
|---:|---|---:|---|---|
| 0 | Iron Sword | 1 | Common | `01a2d674-cfb0-7442-9407-16cfa312d36b` |
| 1 | Iron Sword | 1 | Common | `01a2d674-cfb0-76c5-86a9-d6af82df3200` |

Both values are distinct UUIDv7 identifiers. The command reported success only after validating UUIDv7, identity uniqueness, `count=1` and `maxStackSize=1` for both items. This confirms fresh instance creation and individual non-stackability in the live client. The manual command does not test the separate lifecycle rules for ordinary copy identity preservation, intentional clone re-identification, save/reload or world-scoped duplicate ownership; those remain separate test scopes. No runtime source was changed for this evidence.

The detailed branch-stack context and remaining merge gate are recorded in [REPOSITORY_AUDIT_2027-01-02.md](REPOSITORY_AUDIT_2027-01-02.md).


## F6 Instance UUIDv7 display — implementation added 2027-01-02

The opt-in F6 client HUD now reads `ITEM_INSTANCE_ID` from the main-hand ItemStack and renders the canonical UUIDv7, or an explicit absent state. The display is local/read-only and adds no networking or persistence behavior. The player-facing summary and detailed tooltips continue to omit internal identifiers; the obsolete tooltip UUID translation key was removed.

**Verification update — 2027-01-02:** GitHub Actions run #53301468451 passed on commit `34755d0dd75806bfad41de7d3558b676c8c8f3bb`. The user confirmed in the integrated client that F6 displays the UUIDv7 row and that the two identityprobe swords show different UUID values. This closes the visual display and live uniqueness checks. Still pending: compare each same sword's UUID before and after a full save/exit/restart/reopen cycle. Do not treat the identityprobe creation result as save/reload evidence.