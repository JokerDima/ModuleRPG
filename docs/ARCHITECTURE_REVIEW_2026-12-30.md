# Architecture and repository audit — 2026-12-30

**Audited main:** `f9911d611c85feb63175544c0d939f698f006d9b` (PR #53 merge).
**Design branch reviewed:** `docs/item-instance-generation-contract`, head before D-092 reconciliation `c2516f90e69951dde775166f169951d442e3de97` (PR #54, open, not merged).
**Scope:** Git state, current main source tree and key data classes, current architecture documents, PR #54 generation/balance documents, internal consistency and arithmetic examples.
**Not performed:** no source edits, Gradle build, unit tests, GameTests, client/server launch, runtime profiling or CI execution as part of this audit.

## 1. Executive result

The direction is sound: per-ItemStack RPG identity; individual generated facts persisted; reusable typed Core mechanics; concrete data definitions; effective stats derived through the existing Formula Engine; and explicit balance-change scope with preview/approval when existing instances are affected.

PR #54 is not ready to merge as the final architecture record without corrections. The review found gaps that could lead to incorrect runtime design if left implicit:
1. Formula Engine vs Stat Resolver responsibilities were not sharply separated.
2. Two user-facing balance scopes concealed three materially different change classes.
3. NEW_GENERATIONS_ONLY requires old rule/definition version retention; this dependency was mentioned but not made an operational contract.
4. Unique per-item identity conflicts with a stack count greater than one; user has now resolved this by requiring count=1 for every individualized RPG item.
5. Conversion semantics need a non-duplication baseline and explicit ordering/cap/cycle questions.
6. Catalog categories need clearer boundaries: localized vocabulary is not necessarily a runtime catalog; effect/status and action/trigger are related but distinct concepts.
7. Cache guidance needed to separate stable derived stats from rapidly changing combat context.
8. The numeric example had a mismatch between written multipliers and expected results.

These corrections are recorded in the revised BALANCE_RULES_AND_REBALANCE.md and the addenda listed below. Open questions remain deliberately open; this audit does not pretend they have been solved.

## 2. Git and PR state

- GitHub default branch: `main`.
- Main HEAD at audit: `f9911d611c85feb63175544c0d939f698f006d9b`, merge PR #53.
- PR #54: open, `merged=false`; base main at `f9911d611c85feb63175544c0d939f698f006d9b`; design branch head at audit `132bcfe859bd472022b1579a1678170e9fe4c638`.
- PR #54 is documentation-only. No runtime implementation is part of it.
- GitHub combined status for main HEAD returned no status entries. Do not claim CI pass.

## 3. Main source inspection

Inspected current main source tree and these implementation types:
- `ItemRpgDefinition`: `RpgDefinitionId`, Minecraft item registry ID, embedded `ItemRpgProfile`.
- `ItemDefinitionCatalog`: immutable map keyed by RPG Definition ID.
- `ItemDefinitionCatalogLoader`: strict resource decode/validation and per-resource diagnostics.
- `ItemRpgProfile`: current fields are only `baseDamage` and `attackSpeed`.
- `ItemProfileSnapshot`: immutable effective profiles keyed by Minecraft Item ID.
- `ItemProfileOverrideLoader`: world-scoped patch document applied to base profiles.
- `ItemRpgInstanceState`: Data Component schema v1 with only `schemaVersion` and `itemLevel`; the wire codec currently carries the level and assumes schema v1.

Confirmed boundaries:
- Item Definition Catalog is not assigned to ItemStacks and has no gameplay consumer.
- Item Profile Snapshot / world overrides are separate from Definition Catalog.
- Item Instance State v1 has no Definition ID or unique Instance ID.
- Item level is provisional and has no gameplay/balance effect.
- No runtime Formula Engine, Stat Resolver, generated RPG item state, rarity/affix/effect/action catalog, rebalance processor or schema migration engine exists.

The previous developer-provided PR #52 verification remains evidence from its tested code head; this audit did not rerun it. The exact evidence boundary is in VERIFICATION.md.

## 4. Logical conclusions: retained

The following principles remain correct:
- RPG Definition assignment is per individualized ItemStack, not merely per Minecraft item type.
- Many stacks of the same Minecraft item type may represent different RPG Definitions/Instances.
- Each individualized RPG Item Instance needs a stable identity, subject to unresolved count/copy/split rules.
- Generation happens once for an instance; persisted generated facts, not Seed alone, are authoritative.
- Generation range, persisted interval/value and per-action combat roll are separate.
- Numeric generation should be one shared typed mechanism with per-stat strategy, not three duplicated generator subsystems.
- Rarity need not monotonically dominate every base stat; rarity can affect eligibility, budgets, affix/effect access and other explicit properties.
- Formula changes should recompute derived outputs and downstream dependencies, not rewrite unrelated persisted facts.
- Cache is optional optimization, not authoritative state.
- Existing-instance changes need review, preview, explicit approval and audit.
- A formula-only rebalance may activate a new rules snapshot and invalidate derived cache; it need not rewrite every ItemStack.
- A persisted-fact/schema change requires an actual migration with recovery semantics.

## 5. Corrections and refinements

### 5.1 Reuse Formula Engine

Stat Resolver must not become a parallel formula evaluator. Formula Engine owns typed expression construction, validation and execution. Resolver maps Definition IDs and instance facts to formula inputs and dependency outputs.

### 5.2 Two user-facing scopes, three technical change classes

The user-facing choice remains:
- new generations only;
- existing instances too.

Internally classify the diff:
- generation-definition change;
- formula/balance-rule change;
- persisted schema/semantic change.

They have different application mechanisms. Generation-definition changes applied to old items need an explicit transformation of persisted facts. Formula-only changes can dynamically change effective values. Schema/semantic changes require migration.

### 5.3 Version retention

For new-only formula changes, old instances must continue to use the old compatible rules. This requires versioned Definition/Formula/Rules retention or another explicit compatibility mechanism. A system cannot offer new-only semantics while deleting the old rules needed to calculate old items. Retention/deprecation policy is still open.

### 5.4 Stack identity

One unique Instance ID per individualized item cannot be represented unambiguously by one component attached to a stack with count > 1. Before implementation, choose:
- individualized RPG equipment is non-stackable (count 1); or
- one stack can carry a collection of per-unit instance records and has explicit split/merge semantics.

Copy/move/persistence of the same item should preserve identity; intentional clone/generation must create a new identity. Split/merge must never silently duplicate an identity. This is a blocking schema/lifecycle decision before adding Instance ID.

### 5.5 Conversion

Recommended baseline, consistent with existing confirmed decision D-036: conversion reallocates a portion from source channel to target channel rather than duplicating damage. E.g. 50% physical-to-fire leaves 50% physical and makes 50% fire before other modifiers. Existing D-066—D-073 also keep conversion and mana payment separate. Multiple conversions, priorities, caps, cycles, flat conversion and stage order remain open and must be typed/tested.

### 5.6 Catalog boundaries

Use stable IDs for runtime references and normal language resources for display strings. Do not create a special runtime Vocabulary table without a concrete need. Keep Effect vs Status and Action vs Trigger conceptually distinct; final schemas remain open. Data definitions may configure supported Core primitives, not execute arbitrary code.

### 5.7 Cache

Do not cache arbitrary attacker/target/environment-dependent results without a bounded context model. Cache stable derived stats keyed by instance/state revision and rules revision only where profiling supports it. Dynamic combat context is evaluated at the relevant event boundary. Cache cardinality and invalidation need measurement.

### 5.8 Arithmetic

For the example:
- `(3..11) + 50 × 1.01 = 53.5..61.5`;
- 50% conversion = 26.75..30.75 fire and 26.75..30.75 remaining physical;
- `(3..5) × 50 × 1.1 = 165..275`;
- `(1..2) × 50 × 1.01 = 50.5..101`.

If the latter two multipliers are both 10.1, outputs are 1515..2525 and 505..1010. Original written factors and expected outputs did not match; corrected doc shows both interpretations.

## 6. Existing architecture integration

Do not replace or conflate:
- Item Definition Catalog — available declarative item definitions;
- Item Profile Snapshot — current effective profile keyed by Minecraft Item ID;
- Item Instance State — future per-instance persisted facts;
- Formula Engine — shared typed expression engine;
- Stat Resolver — orchestration/resolution over definitions, instance facts and Formula Engine.

The current M0 Definition model embeds a small ItemRpgProfile. Future richer RPG item generation must define how/if that profile participates; do not assume it already is the generated stat model. Definition → Profile precedence and multi-source merge remain a separate M0 design task.

## 7. Remaining blocking decisions before runtime

1. Definition/Profile/Instance responsibilities and schema migration/recovery.
2. Item Instance State schema migration and unknown-schema recovery.
3. Definition/Profile responsibility and precedence, including whether ItemRpgProfile is a base equipment profile, a legacy M0 layer, or an input to the future instance generator.
4. Definition/Formula version pinning and retention for new-only scope.
5. Conversion ordering, conservation, caps, multiple targets and cycle rules.
6. Typed schema, units/dimensions, interval arithmetic, rounding and overflow.
7. Effect/status and action/trigger contracts.
8. Catalog physical sources, precedence, namespace collision and publication semantics.
9. Rebalance request storage, permissions, preview, approval, audit and rollback.
10. Full migration discovery coverage across all ItemStack storage locations.
11. Cache context and profiling criteria.

## 8. Next sequence (design only)

1. Define clone/creation and mutation-boundary enforcement for the confirmed count=1 identity invariant.
2. Resolve Definition vs Profile vs Instance responsibilities and schema migration.
3. Specify Formula Engine integration and conversion semantics.
4. Specify version retention and the three technical rebalance classes under the two user-facing scopes.
5. Specify catalog schemas and source precedence.
6. Specify Rebalance Change Request lifecycle and migration coverage/recovery.
7. Only after these contracts are reviewed, plan implementation slices.

The user has confirmed D-092: individualized RPG items are always count=1 and never stack with other instances, even when their data is identical. This closes the stack-cardinality blocker. Remaining lifecycle work includes enforcing count=1 at all mutation boundaries and defining intentional clone/creation behavior. Other architecture gates remain open. This audit is a documentation review, not an implementation or verification run.


## 9. Confirmed decision after user review — D-092

Individualized RPG Item Instances are strictly non-stackable (`ItemStack count = 1`). Different Instance IDs must never merge, including when every visible and generated parameter matches. Ordinary non-individualized stacks remain stackable. This makes one stack component sufficient to identify one RPG instance. Move/save/load preserves identity; new generation or intentional clone mints a new ID. Runtime enforcement and clone ingress semantics remain unimplemented.
