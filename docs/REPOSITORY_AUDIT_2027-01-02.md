# ModuleRPG repository audit — 2027-01-02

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
2. PR #79 tooltip docs were out of sync with current implementation: internal IDs and provenance lines are intentionally not rendered. The profile caveat, current concise/detail fields and controls hint are documented accurately.
3. Opt-in development commands and the F6 diagnostic HUD contained hardcoded English output. They are localized through RU/EN translation keys. The sync probe now chooses a free inventory slot instead of overwriting fixed slot 35. The identity probe creates two same-definition swords in two free slots and validates UUIDv7/count/stack invariants before publishing them.
4. A JUnit localization-resource test is added for valid flat JSON objects, duplicate keys, exact key parity and placeholder parity. A full static scan for legacy hardcoded strings across the repository remains open; no global lint rule is claimed.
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
