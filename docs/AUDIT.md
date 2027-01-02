# Repository audit — 2027-01-02

**Scope:** branch-stack, PR metadata, source/test changes and documentation/evidence audit for current item-instance, tooltip and source-aware loot work. This is an early feature-branch audit requested by the user; it is not a claim that current main was rebuilt or that every legacy Java literal in all subsystems has been statically scanned.

## Repository and PR state

- Current default branch main: 41533e10acba2d175a4ef2181190b3f90c184d90.
- PR #79 (feature/rpg-equipment-tooltip-modes → main) remains open/Draft. GitHub reports mergeable=false and mergeable_state=dirty; exact conflict paths must be diagnosed before merge.
- PR #82 (feature/source-aware-item-generation → PR #79 branch) remains open/Draft and was reported mergeable at this checkpoint.
- PR #85 (feature/live-source-loot-tests → PR #82 branch) remains open/Draft and was reported mergeable at this checkpoint.
- The three PRs are stacked. Their branch checks do not mean these features are already present on main.

## Evidence confirmed

- PR #79 exact head 65495c4...: GitHub Actions runs #132, #133 and #136 passed. The user manually confirmed in Russian: gearprobe creates Iron Sword and Diamond Helmet at level 43/Common; Ctrl opens the current detail view; Alt restores vanilla tooltip; syncprobe Nether Star remains vanilla-only. English-client visual validation is a separate later test.
- PR #82 exact head 99e5745...: GitHub Actions runs #231 and #232 passed. User-confirmed crafting checks cover swords, boots, pickaxe, shovel and axe, Shift-click inventory-full behavior and vanilla arrows.
- PR #85 runtime/test commit 3cfe3b2...: run #238 passed clean test runGameTestServer build, 26/26 required GameTests including exact-source live loot, runSingleplayer --dry-run and artifact upload. Documentation head cc7af77... passed run #240.
- On 2027-01-02 the user completed live loot tests: actual zombie kill produced an additional Iron Sword Level 43 Mythic while rotten flesh remained; simple-dungeon loot-table output produced Diamond Helmet Level 27 Rare and retained vanilla items; abandoned-mineshaft loot remained vanilla-only; disabling the fixture datapack and reloading returned the source-rule catalog to zero rules/zero diagnostics.
- Automated identity GameTest already creates two same-base iron swords and asserts distinct UUIDs, count-one/max-stack-one semantics, normal copy identity preservation and intentional clone re-identification. Direct client inspection of generated UUID strings had not yet been performed at the audit checkpoint.
- Both language resources were parsed and compared: exact key parity and placeholder parity held. Duplicate-key rejection and repeatable CI enforcement were not present; LocalizationFilesTest is added in this branch to enforce JSON/string shape, duplicates, RU/EN key parity and placeholder parity.

## Findings and corrective work in this update

1. Manual loot evidence had been recorded in PR #85 and Issue #83, but documentation locations still incorrectly described the manual smoke as pending. They are reconciled with the 2027-01-02 result.
2. PR #79 tooltip docs were out of sync with the current implementation: internal IDs and provenance lines are intentionally not rendered. The profile caveat, current concise/detail fields and controls hint are documented accurately.
3. Opt-in development commands and the F6 diagnostic HUD contained hardcoded English output. They are localized through RU/EN translation keys. The sync probe now chooses a free inventory slot instead of overwriting fixed slot 35. The identity probe creates two same-definition swords in two free slots and validates UUIDv7/count/stack invariants before publishing them.
4. A JUnit localization-resource test is added for valid flat JSON objects, duplicate keys, exact key parity and placeholder parity. A full static scan for all legacy hardcoded strings across the repository remains open; no global lint rule is claimed.
5. Documentation is updated to distinguish completed crafting/tooltip/live-loot evidence from remaining physical-container, source-level-resolver, identity-registry and English visual work.

## Remaining risks / boundaries

- PR #79 is not mergeable at this checkpoint (dirty); resolve the branch conflict against current main and rerun checks on the rebased final head before merge.
- CI run #241 passed on commit 351e242cdaf3c3bf581f45b578fc7632eb9bffd2 (unit tests, 26/26 required GameTests, build, runSingleplayer registration and JAR upload). Direct user execution of /modulerpg identityprobe remains pending. Automated UUID tests are already present.
- No physical chest BlockEntity inventory adapter is implemented or tested. The chest test covers loot-table output through /loot give.
- Source rules still require explicit fixed_source_level; player/mob RPG-level resolvers do not exist. No production default drop chances were added.
- Smithing/smelting generation and arbitrary container population are not connected.
- English-client visual validation is intentionally deferred by the user. Russian text and translation-resource integrity are the current acceptance focus.
- Full M1 identity enforcement (world-scoped ACTIVE/RETIRED registry, claimant index, duplicate resolution, retirement and crash-consistent cross-owner persistence) is not complete.

## Audit conclusion

The tested runtime slices are ahead of the project documentation. The immediate documentation/localization gaps are being closed in this branch. The next concrete user test after CI is /modulerpg identityprobe; the PR stack is not ready to merge until PR #79's dirty merge state is resolved and all final-head checks are green.

---

## 2026-12-31 — Live loot pipeline automated verification passed

On exact branch head `3cfe3b28f1a83d225cb3adad64ffa0550b0b869d`, GitHub Actions run [52990572088](https://github.com/JokerDima/ModuleRPG/actions/runs/52990572088) passed: `clean test runGameTestServer build`, 26/26 required GameTests including `m1_item_loot_modifier_exact_source_pipeline`, `runSingleplayer --dry-run` and JAR upload. The automated test confirms exact source handling through the real registered Global Loot Modifier and vanilla loot preservation within one invocation. Manual disposable-world zombie-kill/chest-table verification remains pending; physical chest BlockEntity population remains outside current implementation.

---

## 2026-12-31 — Live loot pipeline integration coverage added

The separate `feature/live-source-loot-tests` branch now adds an automated test for the registered Global Loot Modifier through the real vanilla zombie and simple-dungeon LootTable APIs. It uses a temporary rule snapshot, an observer that compares the original and modified lists during the same modifier invocation (necessary because the simple-dungeon table has its own `random_sequence`), and exact-source negative controls; no production drop rules are enabled. A manual-only test datapack and bilingual instructions are added. CI and disposable-world client verification are pending. This slice does not yet integrate physical chest inventory population, nor does the automated GameTest invoke the full mob death event handler.

Evidence and procedure: [SOURCE_AWARE_LOOT_TESTING.md](SOURCE_AWARE_LOOT_TESTING.md).

---

## 2026-12-31 — Extended crafting verification and localization contract

The developer additionally verified Shift-click crafting to inventory capacity with iron boots: further transfer stopped when full, ingredients remained available, and dropped generated boots retained RPG tooltip and level 1. Iron pickaxe, shovel and axe also received RPG tooltip and level 1 from crafting. The revised Russian tooltip hint was visually confirmed in the rebuilt client.

D-129 now requires every ModuleRPG player-facing interface/message to be localized in Russian and English, with Russian prioritized. New keys are added to both `ru_ru.json` and `en_us.json` in the same change. A complete existing-string audit and automated key-parity enforcement are still pending.

Detailed evidence: [SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md](SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md).

---

## 2026-12-31 — Source-aware generation client checkpoint

PR #82's integrated-client crafting path has now been manually exercised by the developer: iron swords and iron boots receive level-1 RPG instances on normal and Shift-click pickup; the five-item Shift-click outputs receive RPG tooltips; crafted arrows remain vanilla; Ctrl/Alt tooltip mode switching works. The current tooltip label is being localized from Minecraft to Other/Прочее.

Remaining acceptance gaps: inventory-full Shift-click fallback, Shift-click for helmet/pickaxe, manual UUID uniqueness, and a real configured mob-drop/loot-table acquisition. The source rule catalog is empty by design (zero default non-craft chances). No creature/player RPG source-level resolver exists; the loot adapter requires `fixed_source_level`.

Detailed evidence: [SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md](SOURCE_AWARE_GENERATION_MANUAL_VERIFICATION_2026-12-31.md).

---

# ModuleRPG — полный аудит после PR #43 (исторический аудит; актуальное состояние дополнено ниже)

**Исходная дата:** 2026-12-29  
**Исходная база:** `main`, commit `590232cdf3199f5868062d31cdd933ad78f60249`. Этот документ сохраняет исторические findings; актуальный статус после PR #52 добавлен в разделе 12. Полный source audit после PR #52 ещё не выполнялся.

## 1. Итог

M0 закрыл существенный вертикальный срез Item Instance State: persistent ItemStack Data Component, контролируемая мутация, безопасная inventory transaction, player/drop/pickup lifecycle, server-authoritative player-inventory facade, native network StreamCodec и подтверждённая передача состояния настоящему клиенту.

На текущем main присутствуют:
- Item Profile Codec и Item Data Map → per-server immutable revisioned snapshot lifecycle, включая empty catalog publication и last-known-good поведение;
- typed Definition/Registry IDs, Item Definition Codec, pure validation и structured diagnostics;
- persistent `modulerpg:item_instance_state` Data Component, schema v1;
- controlled single-item mutation и component-aware inventory transaction с preflight/rollback;
- public `ItemRpgInstanceStateServerService` facade, player/server-thread guards; low-level mutation/transaction services package-private;
- `ItemRpgInstanceState.STREAM_CODEC`, зарегистрированный через Data Component `networkSynchronized`;
- GameTests для container, player inventory, drop/pickup, server mutation и lifecycle;
- opt-in development-only `/modulerpg syncprobe` и client-only observer tests;
- developer-confirmed real dedicated-server/client smoke: update, slot move, same-player reconnect и full process restart persistence.

**Это ещё не полноценная RPG-система.** Item level — provisional test field без gameplay/balance effect. Нет полноценного Data Pipeline, Scanner/Classifier, Formula Engine, combat, loot, progression и gameplay UI.

## 2. Git и PR состояние

GitHub подтверждает default branch `main`; дерево main имеет commit `58e43706d5d1bb004baf1b733d3d4b7f102bba99`. PR #40 и #39 закрыты с `merged=true`; открытых PR на момент аудита нет.

| PR | Результат |
|---|---|
| #38 | Документационный аудит после #37; merged |
| #39 | Server-authoritative Item Instance State mutation facade и network Data Component codec; merged |
| #40 | Реальный client synchronization smoke contour; merged |

PR #39 merge commit — `bf9278e6c9cbbc70253b2dee6e8fecf9ed09489a`. PR #40 merge commit — `58e43706d5d1bb004baf1b733d3d4b7f102bba99`.

## 3. Реализованные контракты

### 3.1 Item Profile / Data Map
- Item Profile Codec с finite/non-negative `base_damage` и finite/positive `attack_speed`.
- Per-server immutable revisioned snapshots.
- Initial publication и datapack/resource reload; успешный empty catalog публикуется.
- Ошибка сборки snapshot сохраняет last-known-good состояние.
- GameTests покрывают override/removal, empty snapshot и controlled failure injection.

Ограничения: fresh boot с реально пустым effective Data Map и полный отказ Minecraft resource reload не подтверждены отдельными тестами.

### 3.2 Typed Definition / validation
- Раздельные `RpgDefinitionId` и `RegistryObjectId`.
- Typed `ItemRpgDefinition` Codec.
- Pure validation с передаваемым registry resolver и стабильными diagnostic codes.
- Нет полноценного datapack loader/registry, multi-source merge или production content pipeline.

### 3.3 Item Instance State
- Persistent Data Component `modulerpg:item_instance_state`, schema v1.
- State хранится на ItemStack; обязательного UUID каждому стеку нет.
- Codec проверяет schema version и допустимый item level.
- Copy/split/stack compatibility, container serialization, player inventory, drop/pickup и persistence получили тестовое покрытие разных уровней.
- Schema migration framework и schema v2 отсутствуют.

Item level остаётся техническим тестовым полем, не участвует в характеристиках, формулах, бою или балансе.

### 3.4 Server-authoritative mutation
- Публичная точка входа: `ItemRpgInstanceStateServerService.adjustPlayerInventoryItemLevel(ServerPlayer, int, int)`.
- Проверяются null player, ServerLevel и owning server thread.
- Низкоуровневые mutation и inventory transaction services package-private.
- Изменение и остаток готовятся на detached copies до live inventory writes.
- Rollback read-back exceptions переводятся в typed `ROLLBACK_FAILED`.
- Гарантия rollback ограничена синхронными slot-based containers; произвольные сторонние Container side effects не гарантируются.

Текущая фасадная операция покрывает player inventory. Это ещё не универсальный gameplay action API для всех контейнеров и предметных взаимодействий.

### 3.5 Network sync / client observation
- `ItemRpgInstanceState.STREAM_CODEC` зарегистрирован через `DataComponentType.networkSynchronized`.
- Development-only `/modulerpg syncprobe` включается JVM property `modulerpg.enableNetworkSmokeTests=true`; он не является gameplay API.
- Client-only tests наблюдают local client inventory после нормальной сетевой обработки.

Подтверждённый ручной smoke (developer-provided, 2026-12-29):
1. Server создал Nether Star с level 41 и изменил на level 42 через production facade; реальный клиент увидел level 42.
2. После переноса slot 35 → slot 34 client observer test прошёл.
3. После disconnect/reconnect того же игрока оба client observer tests прошли.
4. После полной остановки client/server и повторного запуска того же мира сервер загрузил существующий world; тот же игрок вошёл, оба observer tests прошли, предмет сохранился.

**Граница доказательства:** проверен один игрок и его inventory. Не проверены второй независимый клиент, наблюдение чужого held item/shared container, forged client packets, creative-mode injection или общая anti-cheat граница.

## 4. Проверки

Разработчик подтвердил на Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25:
- PR #39: `.\gradlew.bat clean test` — BUILD SUCCESSFUL; `runGameTestServer` — BUILD SUCCESSFUL; 11 ModuleRPG GameTests passed, framework All 12 required tests passed.
- PR #40: те же команды — BUILD SUCCESSFUL; 11 ModuleRPG GameTests passed, framework All 12 required tests passed.
- Реальный dedicated server/client smoke, slot movement, same-player reconnect и полный process restart подтверждены пользователем.

В рамках этого документационного аудита команды не запускались повторно. CI status не заявляется.

## 5. Текущие ограничения и риски

| Область | Статус |
|---|---|
| Item Profile/Data Map lifecycle | Реализовано; lifecycle GameTests есть |\n| World-scoped Item Profile Overrides | Реализовано и локально проверено (PR #50) |
| Typed Definition/validation | Реализовано как ограниченный model/validator slice |
| Persistent Item Instance State v1 | Реализовано; schema migration отсутствует |
| Inventory transaction | Реализовано с ограниченной rollback guarantee |
| Server-authoritative player inventory facade | Реализовано |
| Native Data Component network codec | Реализовано |
| One-client update/move/reconnect/restart smoke | Проверено вручную |
| Two-client observation / shared container | Проверено в узком development-only PR #42 smoke |
| General client request/action protocol | Не реализован; есть только узкий opt-in development path PR #42 |
| Full Data Pipeline / Scanner / multi-source merge | Частично: world-scoped Item Profile Overrides реализованы в PR #50; остальное не реализовано |
| Formula Engine / combat / loot / progression / UI | Не реализовано |
| Automated disk restart test / CI | Не подтверждено |

## 6. Следующий технический этап

**M0: multi-client synchronization boundary and validated server action path.**

Рекомендуемый следующий крупный вертикальный срез:
1. Добавить controlled server-side action/request path, который принимает только намерение клиента, а не новое значение Item Instance State.
2. Сервер самостоятельно разрешает player/slot/stack, проверяет состояние и игровые preconditions, вызывает существующую server facade и возвращает результат через штатную server→client sync.
3. Добавить реальный smoke с двумя разными клиентами: инициатор видит результат, второй клиент видит состояние в общей точке наблюдения (например, shared container или другой явно выбранный игровой объект).
4. Проверить stale/invalid request и отсутствие изменения при отказе; не заявлять защиту от произвольного modified client до соответствующих adversarial tests.
5. Сохранить Integrated Server и Dedicated Server как один и тот же server-side execution path.

До написания кода сначала проверить точные NeoForge 26.4.1.5-beta networking/event APIs и выбрать минимальный gameplay-neutral action contract. Не вводить Formula Engine M1 и не расширять Item Instance schema только ради тестового протокола.

## 7. Правило актуализации

После каждого крупного PR синхронизировать README, INDEX, ROADMAP, AUDIT, DEVELOPMENT_LOG, VERIFICATION, TESTING и профильные контракты/архитектурные материалы. Статусы всегда разделять на **Реализовано**, **Проверено** и **Запланировано**. Документационный аудит не должен приписывать текущему PR новые тестовые результаты.


## 8. Historical addendum — PR #42 merged into main (2026-12-29)

> Историческая контрольная точка PR #42. Текущий main после PR #43: `590232cdf3199f5868062d31cdd933ad78f60249`; актуальная сводка — раздел 9 и `REPOSITORY_AUDIT_2026-12-29.md`.

**Main immediately after PR #42 merge (historical):** `d464aaa1ee88ecea7c21613b7534c35bda22f250` (merge PR #42). PR #42 is closed with `merged=true`; merge commit is `d464aaa1ee88ecea7c21613b7534c35bda22f250`. The developer's local main is aligned with `origin/main` and the working tree is clean.

### 8.1 New implementation slice

PR #42 adds an opt-in development-only server-bound PLAY action against an item in the sender's currently open non-player container:
- payload carries only the menu slot and client-observed Item Instance State level;
- server derives sender from `IPayloadContext.player()`;
- server resolves the active menu, backing container and backing slot;
- server validates menu/slot eligibility, stack/component presence and stale observed level;
- server computes and applies the new level on the server thread;
- the handler and F8/F9/F10 smoke inputs require `modulerpg.enableNetworkSmokeTests=true`;
- a second real client observes the changed component in its own view of the same shared chest.

### 8.2 Verification evidence

On exact PR HEAD `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`, developer-confirmed:
- `.\\gradlew.bat clean test` — BUILD SUCCESSFUL;
- `.\\gradlew.bat runGameTestServer` — BUILD SUCCESSFUL; all 12 required GameTests passed;
- intentional `Expected GameTest collection failure` log belongs to LKG failure injection; the parent GameTest passed;
- two-client manual smoke: F9 rejected with `STALE_STATE`; F8 applied level 42 → 43; observer test `m0_item_instance_state_second_client_observes_shared_container_action` PASSED; second F9 rejected with `STALE_STATE`; F10 rejected with `INVALID_MENU_SLOT`;
- client diagnostics confirmed each F9/F8/F9/F10 input and request submission.

No GitHub Actions check runs were present for the tested head; automated results are local developer-provided evidence.

### 8.3 Updated evidence boundaries

The previous sections describe the PR #40 baseline and remain as a historical snapshot. After PR #42, the narrow shared-chest/two-client observation and validated development action are verified. Still **not** verified: malicious packet forgery, creative-mode injection, general anti-cheat protection, arbitrary third-party container atomicity, universal gameplay action API, schema migration/unknown-schema recovery, full Data Pipeline, Formula Engine and gameplay systems.

### 8.4 Next M0 work

Do not move to Formula Engine M1 merely because the network smoke is complete. Prioritize a reviewed schema migration/unknown-schema recovery contract before extending persistent Item Instance State, then continue the Definitions/Profiles/Instances pipeline, source precedence/merge, loader diagnostics and Scanner/Classifier.


## 9. Полный аудит после PR #43 — текущая контрольная точка (2026-12-29)

- Текущий main: `590232cdf3199f5868062d31cdd933ad78f60249`; PR #43 merged.
- PR #42 implementation/evidence остаются актуальными; PR #43 не менял runtime.
- Исправлены устаревшие current-status блоки, которые ссылались на `d464aaa` или утверждали, что networking/server-authority ещё отсутствуют. Исторические записи оставлены с явным разграничением статуса.
- Source inspection подтвердил schema v1 strict Codec, implicit schema version in StreamCodec, package-private mutation primitive, server-thread facade, bounded slot transaction rollback и opt-in development-only open-container action.
- На текущем merge commit GitHub combined status не содержит checks; CI pass не заявляется.
- Gradle-команды в рамках этого аудита не запускались. Все PR #42 результаты — developer-provided evidence на exact PR head.
- Следующий технический приоритет: schema compatibility/recovery contract и эксперимент с реальным decode failure; затем Data Pipeline.
- Подробная матрица, риски и границы: [REPOSITORY_AUDIT_2026-12-29.md](REPOSITORY_AUDIT_2026-12-29.md).


## 10. Текущий статус после PR #47 (2026-12-29)

- PR #47 merged в `main` как `80cdfb5163eb974e18783d211d59dd69179f6de4`; добавлен client-only read-only F6 HUD для локально наблюдаемого Item Instance State в main hand.
- На tested head `2918747d4374af4b00d09ec39b14c9908cd27c64` разработчик подтвердил `clean test`, `runGameTestServer` (12/12 required GameTests) и ручной client HUD smoke: empty hand, item без компонента, Nether Star schema v1 / level 42, F6 toggle. F8/F9/F10 development smoke также проверен.
- HUD не является authoritative server display или client/server comparison. Результаты PR #47 локальные, до merge; GitHub Actions status/workflow runs на merge commit отсутствуют.
- Полный актуальный статус и reconciliation после PR #47 отражены в `REPOSITORY_AUDIT_2026-12-29.md` и `VERIFICATION.md`. Исторические разделы этого файла выше не переписываются задним числом.

## 11. Current status after PR #50 merge (2026-12-29; superseded by section 12)

- Current `main`: PR #50 merge commit `02c7b08f47c5144cab698496f64020b90adec3be`.
- PR #50 implements the first world-scoped Item Profile Override slice over effective NeoForge Item Data Maps. It is limited to schema v1, world-local file storage, startup/reload loading, strict document validation, per-record diagnostics, partial-field inheritance and LKG retention.
- Developer-confirmed on final runtime code head `edba4870137a69e44ac4c8007659dd56bb020a86`: `clean test` and `runGameTestServer` succeeded; all 13 required GameTests passed. Dedicated-server startup, hot reload and empty-document reversion were manually verified.
- GitHub Actions checks/runs were absent; no CI pass is claimed.
- The prior section 6 recommendation to build the multi-client action path is historical and superseded: PR #42 already supplied a narrow development-only validated action and two-client shared-container observation. This is not a general gameplay action API or anti-cheat proof.

**Current implementation matrix update:**
- World-scoped Item Profile Overrides: implemented and locally verified (PR #50).
- Two-client shared-container observation: verified for the narrow PR #42 development smoke.
- Full Data Pipeline, general Definitions/Profiles/Instances loading, universal source precedence/merge, Generated/Review workflow and Scanner/Classifier: not implemented.
- Item Instance State schema migration/unknown-schema recovery: not implemented.
- Formula Engine, combat, loot, progression and gameplay UI: not implemented.

**Next technical priority (proposal, not an approved architecture decision):** continue M0 with a narrow ModuleRPG-owned Item Definition/Profile datapack resource loader and deterministic immutable snapshot, after reviewing existing typed models and exact-version NeoForge resource lifecycle. Keep general Scanner/Classifier and Formula Engine out of scope until the loader, validation and source contracts are stable. Design Item Instance State migration/recovery before any persistent schema expansion.


## 12. Post-merge status after PR #52 (2026-12-29)

- Current `main`: PR #52 merge commit `032041266e3262ab7ffeb60d939afa5e5c56cb47`.
- Added datapack Item Definition loader and separate immutable server-generation-scoped catalog at `data/<namespace>/item_definitions/<path>.json`.
- Automated local evidence on code head `86ee71d`: `clean test` and `runGameTestServer` succeeded; all 13 required M0 GameTests passed. The new listener has no dedicated GameTest.
- Dedicated-server smoke verified valid load, reload, malformed JSON and unresolved item-reference isolation, and catalog restoration after invalid resources were removed.
- Item Definition catalog is not merged into Item Profile snapshots and does not affect gameplay attributes.
- World-scoped Item Profile Overrides from PR #50 remain a separate, previously verified pipeline.
- No GitHub Actions CI pass is claimed. Full source audit after PR #52 remains a follow-up; this addendum reconciles known merge/evidence status only.


## 13. Architecture audit after PR #53 — 2026-12-30

- GitHub main HEAD verified as `f9911d611c85feb63175544c0d939f698f006d9b` (PR #53 merge). PR #54 is open and unmerged; it is a documentation-only branch.
- Source inspection confirms ItemRpgDefinition currently embeds only the minimal ItemRpgProfile (base damage, attack speed); Item Definition Catalog is separate from Item Profile Snapshot; ItemRpgInstanceState schema v1 stores only schema_version and provisional item_level.
- No RPG Item Instance ID/Definition ID in runtime state, no generation engine, no Formula Engine runtime, no Stat Resolver, no rebalance processor or migration engine.
- GitHub combined status for main HEAD returned no status entries. No Gradle commands or runtime tests were executed as part of this audit; no new verification is claimed.
- Architecture corrections: reuse Formula Engine (no second evaluator); separate two user-facing rebalance scopes from generation/formula/schema change classes; make per-unit identity vs stack count a blocking lifecycle decision; clarify conversion non-duplication baseline and open ordering/cap/cycle semantics; distinguish localized terms from runtime catalogs; constrain cache context.
- Detailed findings and next design gates: [ARCHITECTURE_REVIEW_2026-12-30.md](ARCHITECTURE_REVIEW_2026-12-30.md).


## 14. User-confirmed identity decision D-092 — 2026-12-30

- User confirmed that each individualized RPG Item Instance occupies its own `ItemStack count = 1`.
- Distinct instances must never stack together, even when all parameters and generated values match; identity is independent of stat equality.
- Ordinary non-individualized ItemStacks remain stackable.
- This closes the former per-unit count>1 vs non-stackable design blocker. Runtime schema v1 remains unchanged; no count enforcement or Instance ID implementation is claimed.
- Move/save/load preserves identity; new generation/intentional clone creates a new ID. Creative, command, loot and third-party mutation enforcement remain design/implementation work.


## 2026-12-30 — Consolidated RPG design update

PR #54 is merged into main at `34794bd3e4752ec776f087fe828640257bb4fd41`. The documentation now includes [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md), D-093—D-102 and Q-038—Q-051.

This update consolidates project discussion and existing repository contracts for Item Level/Rarity/Quality, Mastery, two-tier Identification, Echo, elemental interactions, Control Resistance, affix synergies, Mutagens, and a separate monster modifier generator. It is documentation-only. No Java source, Gradle configuration, runtime behavior or tests were changed or executed by this update. No CI success is claimed.

The current main HEAD at the start of this documentation branch was `34794bd3e4752ec776f087fe828640257bb4fd41`; consult the PR/merge history for the final consolidation commit. Existing M0 verification evidence is unchanged and remains bounded by VERIFICATION.md.


## 15. Post-merge актуализация после PR #55 — 2026-12-30

- GitHub confirms PR #55 merged at `d5ad7e513db40d2caf8f6770d7e1dc5c0e929dd1`. Current `main` HEAD after PR #56: `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74`.
- PR #55 is documentation-only: 13 files changed, including the new `RPG_SYSTEMS_MASTER_DESIGN.md`, decisions D-093—D-102, baselines B-046—B-050 and open questions Q-038—Q-051. No Java source or build configuration changed.
- The current M0 runtime inventory and its evidence are unchanged. Existing local evidence for PR #52 remains evidence for its tested code head; this audit did not rerun it against the current main.
- GitHub combined status is `pending` with zero status entries; check-runs count is zero. No CI pass is claimed.
- No Gradle build, unit tests, GameTests or gameplay smoke were run as part of this post-merge documentation reconciliation.
- Markdown relative-link check across the PR #55 changed files found no broken links; new decision IDs were checked for duplicates.
- Current design entry point: [RPG_SYSTEMS_MASTER_DESIGN.md](RPG_SYSTEMS_MASTER_DESIGN.md). The detailed source audit in [ARCHITECTURE_REVIEW_2026-12-30.md](ARCHITECTURE_REVIEW_2026-12-30.md) remains a historical audit of its stated main/PR #54 checkpoint, not a source audit of the post-PR #55 HEAD.


## 16. Post-merge актуализация после PR #56 — 2026-12-30

- PR #56 `docs: reconcile main after PR #55` merged=true; merge commit и текущий `main` HEAD: `8275b1d2552940bc9036a4b2a8d3d34e2b2cee74`.
- Изменения PR #56 — документационные: 9 файлов, 80 additions, 20 deletions; Java/Gradle/test/runtime source не менялся.
- PR #56 синхронизировал README, INDEX, ROADMAP, master design, AUDIT, CHANGELOG, DEVELOPMENT_LOG, TESTING и VERIFICATION после PR #55.
- GitHub check-runs для merge commit: 0; combined status: 0 entries. Это отсутствие опубликованных checks, а не успешный CI.
- После merge #56 Gradle build, unit tests, GameTests и gameplay smoke не запускались.
- Runtime baseline не меняется: последняя известная runtime feature — PR #52 datapack Item Definition loader; её локальные результаты остаются историческим evidence для точного тестированного code head, не fresh verification текущего main.
- Это post-merge documentation reconciliation, не новый полный source audit. Source-level claims должны сверяться с кодом перед следующим runtime PR.


## 17. Source audit текущего main после PR #57 — 2026-12-30

- Audited revision/current `main`: `405e1a1fc620d32b50d82ca51eac084545a72128`.
- Read-only audit охватил bootstrap, Item Data Maps/profile snapshots/overrides, Definition catalog, Item Instance State, server-authoritative mutation, transaction code, test sources and project contracts.
- M0 остаётся тремя независимыми путями: Item Profile, Item Definition catalog и provisional Item Instance State. Их production integration отсутствует.
- **Critical M1 boundary:** D-092 требует count=1 для individualized instances и запрещает merge разных instances. Текущий prototype без Instance ID допускает state-bearing stacks count>1, splits one item during mutation and merges component-compatible stacks; current GameTests intentionally assert these legacy behaviors. This is not D-092 enforcement. See [SOURCE_AUDIT_2026-12-30.md](SOURCE_AUDIT_2026-12-30.md).
- Item Instance State v1 stores only schema version and provisional item level. No migration/recovery or production identity model exists; network codec assumes schema v1.
- No gameplay consumer was found for the Definition catalog or profile snapshot in the audited code paths; no Formula Engine, Stat Resolver or generated-item pipeline exists.
- PR #57 is documentation-only; no runtime source changed. No Gradle/test/GameTest/runtime commands were run for this audit. GitHub reports zero checks and zero statuses for audited merge commit; no CI success claimed.


## 18. Windows singleplayer verification checkpoint — 2026-12-31

- GitHub `main` at this documentation checkpoint is `8047fd1837b7b1a9b65cf52eb7146cc0eb81dc9b`; PR #71 Formula datapack catalog is merged.
- Developer-provided Windows PowerShell evidence confirms successful `clean test runGameTestServer build`, all 15 required GameTests, and interactive `runSingleplayer` startup with an Integrated Server.
- The interactive M0 smoke path confirms server-to-client Item Instance State delivery, inventory slot-move observation, chest action level 42→43, and server rejection of stale and invalid-slot client intents.
- The run's formula snapshot is empty by design; no gameplay input schema/default formula is registered and there is no Stat Resolver/combat integration. The Formula Engine compile/evaluate core and datapack catalog are implemented, but not connected to RPG gameplay.
- This is a verification/status checkpoint, not a new comprehensive source audit. The user's console capture did not include local `git rev-parse HEAD`; its interactive evidence is not tied to an exact local SHA. Exact-main CI is separately recorded in [VERIFICATION.md](VERIFICATION.md).
- No new runtime source, test source, Gradle configuration, schema or gameplay behavior changed as part of this documentation record. No claim is made for independent second-client connection, formula datapack manual reload, gameplay combat, identity UUID enforcement or crash recovery.
