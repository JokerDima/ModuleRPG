# Formula Engine — initial runtime core

**Status:** pure compile/evaluate core and the first datapack catalog/snapshot slice are merged in main (PR #71, merge `396631354a55f1756de7f232450d085b17320a15`); CI passed. Full M1 remains open; manual datapack reload smoke is still pending.  
**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## Scope of this slice

This implementation establishes a small, testable Formula Engine core that is independent of Minecraft world state and gameplay event handling:

- finite typed numeric values;
- a declarative, flat node graph with explicit node IDs;
- named stages and input references;
- a closed set of core arithmetic operations;
- static graph/type/complexity validation;
- deterministic evaluation with an explain trace;
- structured failures for runtime arithmetic errors.

The follow-up datapack slice adds resource discovery, strict bounded JSON decoding, typed compilation, per-server revisioned snapshot publication and last-known-good retention when candidate construction fails. Formula Builder and gameplay integration are not included.

## Typed value domains

The initial closed type vocabulary is:

`damage`, `armor`, `resistance`, `duration`, `attack_speed`, `distance`, `attribute_points`, `resource_amount`, `percent`, `probability`, `multiplier`, `scalar`.

Every value carries one type and a finite Java `double`. Type identity is exact: the engine does not add damage to duration or convert a percent to a multiplier implicitly.

The exact units for several domains, probability normalization, numeric representation evolution and rounding policy remain open M1 design topics. This slice does not silently choose those conventions.

### Percent versus multiplier

- `percent` is expressed in percentage points for the `apply_percent` operation: 25 means 25 percent.
- `multiplier` is a direct factor: 1.25 means multiply by 1.25.
- `apply_percent(value, percent)` computes `value * percent / 100`.
- `multiply_by_multiplier(value, multiplier)` computes `value * multiplier`.

They are separate types and operations. No implicit cast exists.

## Graph representation

A formula definition contains:
- a namespaced formula ID;
- a declared output type;
- one root node ID;
- a finite list of nodes, each with a unique ID.

Node kinds:
- `constant`: a typed finite literal;
- `input`: a typed reference to a runtime input;
- `operation`: an operation ID and an ordered list of operand node IDs;
- `stage`: a stable named stage around one operand.

The flat linked graph represents nested expressions without recursively nested JSON. It also makes missing references, duplicate node IDs and cycles explicit and testable.

## Compile/validation stage

`FormulaCompiler` receives the formula and a declared input schema. It validates:
- unique node IDs and an existing root;
- node shape and reference existence;
- input IDs and exact input types;
- operation arity and dimensional compatibility;
- cycles and output type;
- graph complexity.

Initial hard limits are 64 nodes of evaluation depth and 1,024 declared nodes. The maximum configurable depth is capped at 256 to bound recursive compiler/evaluator stack use. These are conservative initial engineering defaults, not user-facing balance settings.

A failed compilation returns structured diagnostics and no `CompiledFormula`. Invalid formulas cannot be passed to the evaluator through the public compile result.

## Supported operations

The initial closed Core set is:
- `add`, `subtract`, `min`, `max`, `clamp`;
- `negate`, `abs`;
- `multiply_by_multiplier`, `divide_by_multiplier`;
- `apply_percent`;
- `ratio` (same-typed operands produce a multiplier).

No script, reflection, arbitrary function name, user-defined operation or loop is evaluated.

## Evaluation and explain trace

`FormulaEvaluator` accepts a compiled graph and a map of typed runtime input values. It evaluates nodes in deterministic operand order and memoizes shared nodes. The returned trace records node ID, operation/stage, operand values and result in post-order.

Runtime inputs are checked against the compiled input schema. Division by zero, invalid clamp bounds, missing inputs, type mismatch and NaN/Infinity results return structured failures with a partial trace. A failed result is not written to persistent ItemStack/player/entity state.

The evaluator is pure: it does not access a Minecraft world, mutate game objects or generate random values. Deterministic random operations and seeded rolls are not part of this first slice.


## Datapack resource loading and catalog publication

Formula definitions are discovered at:

`data/<namespace>/formulas/<path>.json`

The resource path maps to the formula ID (`<namespace>:<path>`); mismatches are rejected. The version-1 resource shape uses exactly four root fields: `id`, `output_type`, `root` and `nodes`. Node field allowlists are specific to `constant`, `input`, `operation` and `stage`; unknown fields and duplicate JSON object keys are rejected rather than silently ignored. Constant values also have an exact two-field shape.

The retained NeoForge server reload listener parses resources in deterministic ID order and applies hard input budgets (512 resources, 256 Ki characters per resource, 8 Mi characters across one preparation). A single oversized or malformed resource is diagnosed and skipped. Exceeding the total catalog input budget or resource-count limit aborts candidate preparation, so it cannot replace the active catalog. Valid formulas are compiled against one immutable snapshot of the registered typed input schema. A formula with an unknown or mismatched input is excluded with a source-aware diagnostic; valid sibling formulas remain eligible.

Formula inputs are declared by stable namespaced ID and `FormulaValueType` through `FormulaInputSchemaRegistry`. Registration with an existing ID/type is idempotent; conflicting types are rejected atomically. The core currently registers **no gameplay inputs**, and no default gameplay formulas are shipped. This intentionally avoids inventing player, item or combat input contracts before their design is agreed.

After successful resource preparation and server start/reload, the compiled catalog is published as an immutable, monotonically revisioned snapshot scoped to the owning `MinecraftServer`. A failed snapshot candidate does not increment the revision or replace the previous snapshot. Server shutdown clears its store entry. Per-resource decode/compile diagnostics do not invalidate valid sibling formulas.

The loader currently covers only the core formula graph schema and typed input references. It does not yet resolve references between formulas, build a cross-formula dependency graph, provide semantic recommendations, execute scenario suites or connect formulas to gameplay.


### Manual datapack smoke test

This check exercises resource discovery, strict decoding, constant formula compilation and snapshot publication without needing any gameplay input.

Add the following file to an enabled datapack:

`data/modulerpg/formulas/debug/probe.json`

```json
{
  "id": "modulerpg:debug/probe",
  "output_type": "scalar",
  "root": "modulerpg:root",
  "nodes": [
    {
      "id": "modulerpg:root",
      "type": "constant",
      "value": {
        "value_type": "scalar",
        "value": 2.5
      }
    }
  ]
}
```

Run `/reload`. The server log should include:

- `Prepared formula catalog with 1 compiled formulas and 0 diagnostics`
- `Published formula snapshot revision <N> with 1 formulas and 0 diagnostics`

Remove the file (or disable its datapack) and run `/reload` again. The prepared/published catalog should then contain zero formulas. Record the server log and the exact ModuleRPG commit used.

This is a loader/publication smoke test only. The constant formula is not referenced by gameplay and has no player-facing effect. It does not validate formulas with runtime inputs, cross-formula references, failed full-reload recovery or combat integration. No manual result is claimed until this procedure is run in the target Minecraft installation.

## Verification

`FormulaEngineTest` covers:
- typed graph compilation and nested stages;
- deterministic trace output;
- percentage versus multiplier semantics;
- dimensional mismatch and input-schema validation;
- cycles, missing graph references and complexity limits;
- runtime missing/wrongly typed inputs;
- division by zero, overflow and clamp-bound failures;
- Codec round-trip and rejection of unknown operations/non-finite constants.

## Remaining M1 work

This slice does not complete M1. Remaining work includes:
- final units/ranges/rounding and expanded typed value/packet models;
- semantic diagnostics and recommendations;
- richer references, conditions, supported conversions and dependency graph integration;
- cross-formula references/dependency graphs and end-to-end failed Minecraft resource-reload LKG verification;
- formula test/scenario runner using the production evaluator;
- global balance revision and resolver integration;
- integration with item profiles, player/monster stats and the shared combat pipeline;
- profiling and bounded cache/invalidation policy.

Formula Builder and authoring UI remain M1.5, not part of this runtime core.
