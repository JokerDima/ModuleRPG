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
- Automated identity GameTest creates two same-base iron swords and asserts distinct UUIDs, count-one/max-stack-one semantics, normal copy identity preservation and intentional clone re-identification. The user then ran `/modulerpg identityprobe` in the integrated development client on 2027-01-02: two Level 1 Common Iron Swords were created in slots 0 and 1 with distinct UUIDv7 values (`01a2d674-cfb0-7442-9407-16cfa312d36b` and `01a2d674-cfb0-76c5-86a9-d6af82df3200`). The command's success message confirms its UUID-version, uniqueness, count=1 and max-stack=1 assertions all passed.
- Both language resources were parsed and compared: exact key parity and placeholder parity held. Duplicate-key rejection and repeatable CI enforcement were not present; LocalizationFilesTest is added in this branch to enforce JSON/string shape, duplicates, RU/EN key parity and placeholder parity.

## Findings and corrective work in this update

1. Manual loot evidence had been recorded in PR #85 and Issue #83, but documentation locations still incorrectly described the manual smoke as pending. They are reconciled with the 2027-01-02 result.
2. PR #79 tooltip docs were out of sync with current implementation: internal IDs and provenance lines are intentionally not rendered. The profile caveat, current concise/detail fields and controls hint are documented accurately.
3. Opt-in development commands and the F6 diagnostic HUD contained hardcoded English output. They are localized through RU/EN translation keys. The sync probe now chooses a free inventory slot instead of overwriting fixed slot 35. The identity probe creates two same-definition swords in two free slots and validates UUIDv7/count/stack invariants before publishing them.
4. A JUnit localization-resource test is added for valid flat JSON objects, duplicate keys, exact key parity and placeholder parity. A full static scan for legacy hardcoded strings across the repository remains open; no global lint rule is claimed.
5. Documentation is updated to distinguish completed crafting/tooltip/live-loot evidence from remaining physical-container, source-level-resolver, identity-registry and English visual work.

## Remaining risks / boundaries

- PR #79 is not mergeable at this checkpoint (dirty); resolve the branch conflict against current main and rerun checks on the rebased final head before merge.
- CI run #241 passed on commit 351e242cdaf3c3bf581f45b578fc7632eb9bffd2 (unit tests, 26/26 required GameTests, build, runSingleplayer registration and JAR upload); documentation-head CI run #242 also passed. Direct user execution of `/modulerpg identityprobe` is now confirmed successful, in addition to the automated UUID tests.
- No physical chest BlockEntity inventory adapter is implemented or tested. The chest test covers loot-table output through /loot give.
- Source rules still require explicit fixed_source_level; player/mob RPG-level resolvers do not exist. No production default drop chances were added.
- Smithing/smelting generation and arbitrary container population are not connected.
- English-client visual validation is intentionally deferred by the user. Russian text and translation-resource integrity are the current acceptance focus.
- Full M1 identity enforcement (world-scoped ACTIVE/RETIRED registry, claimant index, duplicate resolution, retirement and crash-consistent cross-owner persistence) is not complete.

## Audit conclusion

The tested runtime slices are ahead of the project documentation. The direct identity smoke now passes alongside crafting, tooltip and live-loot checks. Remaining identity work is lifecycle-level (ordinary copies must preserve identity while intentional clones receive a new identity, including save/reload behavior); the command above verifies fresh creation and non-stackability, not the full lifecycle registry. The PR stack is still not ready to merge until PR #79's dirty merge state is resolved and final-head checks are green.


## Manual identity smoke — 2027-01-02

The user executed `/modulerpg identityprobe` in the integrated `runSingleplayer` development client after loading the test world. The command returned its success message and placed two new Iron Sword RPG instances into empty slots 0 and 1:

| Slot | Item | Item Level | Rarity | Instance UUID |
|---:|---|---:|---|---|
| 0 | Iron Sword | 1 | Common | `01a2d674-cfb0-7442-9407-16cfa312d36b` |
| 1 | Iron Sword | 1 | Common | `01a2d674-cfb0-76c5-86a9-d6af82df3200` |

Both UUIDs encode version 7 and are distinct. The command only publishes the items after checking both instances; its success message confirms each item has count 1 and maximum stack size 1. This is user-confirmed runtime evidence for fresh-instance identity and non-stackability. It does not test identity preservation through ordinary copies, intentional clone re-identification, save/reload, or global duplicate-claim resolution; those remain separate lifecycle concerns. No code change was made for this manual test.


## F6 identity diagnostics follow-up — 2027-01-02

The user clarified that Instance UUIDs must remain absent from the player-facing detailed tooltip and should instead be available through the development-only F6 HUD. The tooltip builder already follows this rule; the obsolete `tooltip.modulerpg.detail.instance_id` translation key has now been removed from both language files.

The F6 overlay is extended to display the local main-hand `ITEM_INSTANCE_ID` value as canonical UUIDv7 text, or an explicit absent state. This is read-only and uses the existing client-synchronized Data Component; no server request, network payload, storage schema or gameplay behavior is added. Russian and English labels are paired. GitHub Actions run #53301468451 passed on commit `34755d0dd75806bfad41de7d3558b676c8c8f3bb`. The user confirmed that the UUID row is visible in F6 and that the two identityprobe swords show different values. Persistence across a full save/exit/restart/reopen cycle remains unverified.

## F6 UUID persistence follow-up — 2027-01-02

- After visually confirming that F6 displayed the UUID row and that the two identityprobe swords had distinct UUIDv7 values in the same session, the user fully closed and reopened the client and reopened the same world.
- The user confirmed that the UUID for the same observed held item remained unchanged after reopening. This is manual evidence of clean-restart persistence for that player-held stack.
- The report does not independently confirm post-restart inspection of both swords. It does not cover crash recovery, backup/restore, migration, cross-owner consistency or a world-scoped identity registry.