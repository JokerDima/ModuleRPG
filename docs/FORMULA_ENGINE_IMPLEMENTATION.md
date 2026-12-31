# Formula Engine — initial runtime core

**Status:** first pure compile/evaluate runtime slice implemented on `feature/formula-engine-core`; full M1 remains open.  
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

This is not yet a full formula datapack loader, catalog publisher, Formula Builder or combat integration.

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
- datapack formula loader, per-server immutable snapshots, atomic publish and last-known-good retention;
- formula test/scenario runner using the production evaluator;
- global balance revision and resolver integration;
- integration with item profiles, player/monster stats and the shared combat pipeline;
- profiling and bounded cache/invalidation policy.

Formula Builder and authoring UI remain M1.5, not part of this runtime core.
