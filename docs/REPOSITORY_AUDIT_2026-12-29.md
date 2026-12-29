# ModuleRPG — полный аудит репозитория

**Дата:** 2026-12-29  
**Исходная проверенная база:** `main` / `590232cdf3199f5868062d31cdd933ad78f60249` (merge PR #43); документационный follow-up PR #44 merged в `cc2ffff18619a6e95ce1225dc074f5fed98710ac`; PR #45 merged в `6634e18a257a7a0b43571ec5d4718d0e66b6bcce`.  
**Предыдущая база:** `d464aaa1ee88ecea7c21613b7534c35bda22f250` (merge PR #42).  
**Область исходного аудита:** GitHub main, история PR #1–#43, merge state, ключевые Java runtime/test-классы M0, Gradle/platform configuration, verification evidence и согласованность документации. PR #44 — документационный follow-up по результатам повторной проверки.  
**Тип аудита:** read-only source/repository audit + документационные исправления. Runtime код и зависимости не менялись; Gradle-команды в рамках аудита не запускались.

## 1. Итог

PR #43 слит в `main` на исходной базе `590232c`; затем PR #44 с документационным follow-up слит в `main` как `cc2ffff18619a6e95ce1225dc074f5fed98710ac`, а PR #45 обновил текущие указатели документации (merge `6634e18a257a7a0b43571ec5d4718d0e66b6bcce`). PR #42–#44 отмечены GitHub как merged. Combined GitHub status и workflow runs для `cc2ffff` не содержат результатов — CI success не заявляется. Локальное дерево после merge PR #44 пользователем ещё не подтверждено.

Главная находка — документационная рассинхронизация после PR #43: несколько верхних статусных блоков всё ещё называли `d464aaa` актуальным main, а `AGENTS.md`, `docs/VERIFICATION.md` и `docs/TESTING.md` сохраняли утверждения до PR #39–#42. Эти статусы синхронизированы; исторические записи не переписывались задним числом.

## 2. Подтверждённая база и история

| Объект | Результат |
|---|---|
| Текущий main после PR #44 | `cc2ffff18619a6e95ce1225dc074f5fed98710ac` |
| Исходная база source audit | `590232cdf3199f5868062d31cdd933ad78f60249` |
| Последний merge | PR #44 — documentation audit follow-up |
| PR #42 | merged; validated development-only container action + two-client shared-chest observation |
| PR #43 | merged; documentation-only reconciliation |
| PR #44 | merged; documentation-only full-audit reconciliation |
| Рабочее дерево пользователя | clean, `main...origin/main` (по предоставленному PowerShell выводу) |
| GitHub combined status на cc2ffff | пустой список статусов и workflow runs; CI success не заявляется |
| Текущие открытые PR | после merge PR #44 не обнаружены в последнем просмотренном списке |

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

## 10. Повторная проверка после merge PR #44

- PR #44 merged successfully; merge commit `cc2ffff18619a6e95ce1225dc074f5fed98710ac`.
- PR #44 затронул только 13 документационных файлов; runtime Java, Gradle scripts, dependencies и platform versions не менялись.
- При post-merge повторном чтении 19 ключевых файлов (README, AGENTS, docs index/roadmap/audit/testing/verification/architecture/data contracts и Gradle configuration) обнаружены исторические упоминания `d464aaa` и `590232c`. Они относятся к точкам merge PR #42/#43, а не к текущему main. Верхние текущие статусы README/ROADMAP обновлены на `cc2ffff`.
- Старые формулировки в исторических журналах PR #42/#14 сохранены как исторические контрольные точки; они не должны трактоваться как текущий статус.
- GitHub combined status и workflow runs на `cc2ffff` пусты. Gradle tests не запускались, поскольку PR #44 документационный.
- Рабочее дерево локального клона после merge не проверено: требуется `git pull --ff-only` и `git status` на стороне пользователя.

## 11. Последняя документационная сверка после PR #45

- PR #45 merged successfully at `6634e18a257a7a0b43571ec5d4718d0e66b6bcce`; он изменил только README, ROADMAP, CHANGELOG и этот audit report.
- README/ROADMAP теперь различают исходный source-audit baseline (`590232c`) и post-merge documentation checkpoint (`cc2ffff`); PR #45 зафиксирован как последующий documentation-only merge.
- PR #44 и #45 не меняли runtime, Gradle, dependencies или платформенные версии.
- GitHub status/workflow results на PR #44/#45 отсутствуют; CI success не заявляется.
- Пользовательский локальный clone после этих merge ещё должен быть fast-forward обновлён и проверен.

## 12. После merge

После слияния PR локально выполнить:

```powershell
git switch main
git pull --ff-only origin main
git log -1 --oneline
git status
```

Затем можно начинать отдельный технический PR по schema compatibility после согласования его конкретного контракта.


## 13. Post-merge reconciliation after PR #47 (2026-12-29)

- PR #47 (`feat(client): add isolated Item Instance State debug HUD`) merged into `main` at `80cdfb5163eb974e18783d211d59dd69179f6de4`; tested PR head was `2918747d4374af4b00d09ec39b14c9908cd27c64`.
- Changed files: `docs/CHANGELOG.md`, `docs/CLIENT_DEBUG_HUD.md`, `docs/DEVELOPMENT_LOG.md`, `docs/INDEX.md`, `docs/TESTING.md`, `docs/VERIFICATION.md`, and `src/main/java/dev/modulerpg/client/debug/ItemInstanceStateDebugHud.java`.
- HUD is client-only, read-only, F6-toggled, gated by `modulerpg.enableNetworkSmokeTests=true`, and displays only the locally observed main-hand ItemStack state. It does not add payloads, server handlers, persistence, mutation, dependencies or platform changes.
- Developer-confirmed local evidence on the PR head: `.\\gradlew.bat clean test` succeeded; `.\\gradlew.bat runGameTestServer` succeeded with 12/12 required GameTests passed; manual client checks covered empty hand, iron sword with absent component, Nether Star with component schema v1 / level 42, and F6 toggle. RunClient smoke also recorded F8 level 42→43, F9 `STALE_STATE`, and F10 invalid-menu rejection.
- The `Expected GameTest collection failure` log is intentional failure injection in the datapack reload LKG test; that test passed. The runClient summary reported client component receive and observer test cases PASSED, but this does not establish a new live two-client session. The separate live two-client shared-chest smoke remains the PR #42 evidence.
- GitHub combined status and push workflow runs for merge commit #47 were empty; no CI success is claimed. Tests were run locally on the PR head before merge.
- PR #47 does not change the existing schema v1 migration/recovery gap, Data Pipeline incompleteness, Scanner/Classifier, Formula Engine or gameplay systems. HUD is diagnostic only, not an authoritative server/client comparison or security boundary.
- Documentation status was reconciled across README, ROADMAP, INDEX, DEVELOPMENT_LOG, VERIFICATION, TESTING, CHANGELOG, CLIENT_DEBUG_HUD and this audit. No architecture contract or platform baseline changed.

## 14. Post-merge reconciliation after PR #50 (2026-12-29)

- PR #50 (`feat(data): add world-scoped item profile overrides`) merged into `main` at `02c7b08f47c5144cab698496f64020b90adec3be`; GitHub reports `merged=true`, and the `main` branch points to this commit.
- Merge parents: prior main `a019ea35ac23d8221860a870b8bcbbcdd0ec5679` and feature head `5c3385897ddc06093be1a326c8626e2e6db33981`.
- The PR changed 20 files (runtime implementation, tests and supporting documentation). It adds the first implemented world-scoped Item Profile Override slice over effective NeoForge Item Data Maps.
- Developer-confirmed automated evidence on final runtime code head `edba4870137a69e44ac4c8007659dd56bb020a86`: `clean test` and `runGameTestServer` both completed BUILD SUCCESSFUL; all 13 required GameTests passed.
- Dedicated-server manual evidence: startup override loaded; changing diamond sword damage from 12.0 to 15.0 and issuing `/reload` published 15.0; a valid empty overrides document restored base damage 7.0. Inherited attack speed 1.6 and iron sword damage 6.0 remained unchanged.
- Malformed-document LKG retention is covered by GameTest, not a separate manual malformed-file run. A process restart after editing the override was not recorded.
- The final runtime code head `edba4870137a69e44ac4c8007659dd56bb020a86` is an ancestor of PR head `5c3385897ddc06093be1a326c8626e2e6db33981`; the commits after it were documentation-only. No code changes followed the final automated verification.
- GitHub Actions check runs and commit statuses for the PR head were empty. No CI success is claimed; the verification above is developer-provided local evidence.
- PR #50 does not complete the full Data Pipeline: general Definitions/Profiles/Instances loading, universal source precedence/merge, Generated/Review workflow, Registry snapshot, Scanner/Classifier, Formula Engine and gameplay systems remain open.

### Recommended next work (planning proposal)

1. Reconcile the now-implemented world override contract with the broader Data Pipeline and typed M0 Definition/Profile models.
2. Design a narrow ModuleRPG-owned Item Definition/Profile datapack resource loader: exact resource ID/path rules, typed validation, deterministic diagnostics, duplicate/conflict semantics and immutable per-server snapshot publication. Verify all lifecycle/API assumptions against NeoForge 26.4.1.5-beta before implementation.
3. Keep Scanner/Classifier read-only and separate from human-owned Overrides; add Generated/Review only after source and storage contracts are explicit.
4. Design Item Instance State migration/unknown-schema recovery before expanding its persistent schema.
5. Start Formula Engine M1 only after M0 data contracts and loading lifecycle are stable.

This audit addendum is documentation-only. No new build, GameTest or runtime verification was performed during this reconciliation; it records existing developer-provided evidence and the observed GitHub merge state.


## 15. Post-merge addendum after PR #52 (2026-12-29)

PR #52 merged into `main` as `032041266e3262ab7ffeb60d939afa5e5c56cb47`. It adds a datapack Item Definition loader and a separate immutable catalog scoped to one retained server-resource generation. Physical resources use `data/<namespace>/item_definitions/<path>.json`; semantic Definition ID is derived from the resource path and must match JSON `id`.

Developer-confirmed local evidence on code head `86ee71d`:
- `clean test` — BUILD SUCCESSFUL.
- `runGameTestServer` — BUILD SUCCESSFUL; all 13 required M0 GameTests passed. The new reload listener does not yet have a dedicated GameTest.
- Dedicated-server startup and `/reload` smoke loaded one valid definition. An unknown item reference and malformed JSON were independently isolated while the valid sibling remained. Removing invalid resources and reloading restored a one-definition, zero-diagnostic catalog.
- The existing M0 Item Profile snapshot remained separate and unchanged by Definition loading.

This addendum updates merge and evidence status; it is not a full source audit of PR #52. It does not establish cross-generation LKG behavior after a complete resource reload failure, cross-pack priority behavior, or application of Definition data to effective Item Profiles/gameplay. No GitHub Actions CI pass is claimed.
