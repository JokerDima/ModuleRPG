# ModuleRPG — project governance and operating agreement

**Recorded:** 2026-12-30  
**Authority:** explicit user delegation in the project conversation on 2026-12-30.

This document records how the project is managed. It does not replace the game-design decisions in `DECISIONS.md`, and it does not turn design proposals into implemented features.

## 1. Delegated project authority

The user has delegated ongoing technical and repository management of ModuleRPG to the project AI agent. Within the user's confirmed product direction and the repository's documented constraints, the agent may independently:

- inspect and audit the repository, source code, history, issues and pull requests;
- choose and justify technical approaches, architecture details and implementation plans;
- create branches, implement changes, update documentation and tests, and open/update pull requests;
- review diffs, run available checks, investigate failures, and revise the implementation;
- merge pull requests into `main` after the checks and review gates below are satisfied;
- keep project status, roadmap, decision records, verification evidence and development history synchronized.

This is continuing authorization; a separate merge approval is not required for every PR. It does not authorize the agent to override the user's product decisions or silently redefine agreed gameplay behavior.

## 2. Decisions that remain collaborative

Discuss with the user before finalizing decisions that materially change player-facing intent, including:

- gameplay mechanics, balance philosophy, progression, rarity and item behavior;
- meaningful changes to the intended single-player experience;
- non-technical priorities, scope trade-offs and product direction;
- irreversible or high-impact world/save compatibility decisions where player expectations matter.

The agent should bring a concrete recommendation, explain trade-offs in plain language, and identify what decision is actually needed. Routine technical choices within an agreed direction do not need repeated approval.

## 3. Testing responsibilities

The agent owns test design and automated verification: unit tests, GameTests, integration tests, regression tests, static checks and reproducible technical experiments.

Testing is collaborative when evidence requires the user's Minecraft installation, local environment, real clients, interactive gameplay judgment, manual server operation, or physical crash/restart actions that the agent cannot perform in the available environment.

For such tests, the agent must:
1. prepare exact steps and expected outcomes;
2. make the test as narrow and reproducible as practical;
3. state what evidence to capture;
4. interpret the returned logs/results and update the repository;
5. avoid claiming success until the user supplies the result.

The user is not expected to perform routine code review or technical repository administration unless a test or product decision genuinely needs their participation.

## 4. Pull request and merge policy

The agent may merge PRs without asking for a separate per-PR approval, under these conditions:

- inspect the complete PR diff and changed-file scope;
- verify the PR targets the intended base and that its head has not changed unexpectedly;
- check mergeability, reviews, unresolved review threads, CI/status checks and relevant local test evidence;
- do not describe absent checks as passing;
- do not merge runtime/test changes whose required verification is missing or failing;
- use the exact inspected head SHA as the expected head during merge;
- after merge, verify `merged=true`, merge commit SHA and the resulting `main` state;
- record exact evidence boundaries and any remaining limitations.

Documentation-only PRs may be merged after content, links, consistency and scope have been checked. A missing CI run is not a CI pass; for docs-only changes it may be acceptable if the repository has no applicable checks and the manual review is complete.

If a change requires user-run tests, keep the relevant PR unmerged until those tests have been completed, unless the change is explicitly isolated so that merging cannot introduce unverified runtime behavior. Prefer small, reviewable PRs.

## 5. Product and technical safeguards

- The user's latest explicit product decision takes precedence over older notes.
- Preserve the distinction between **Confirmed**, **Baseline**, **Open**, **Implemented** and **Verified**.
- A documented design is not an implementation; a successful compile is not a gameplay test; a clean shutdown is not crash-injection evidence.
- Do not weaken persistence, identity, backup or recovery guarantees to simplify implementation without explicitly documenting the trade-off.
- Do not change Minecraft/NeoForge/Java platform versions or add major dependencies without a technical justification and compatibility review.
- Keep the single-player experience the primary usability target; ensure later dedicated-server support remains a design constraint.
- Do not silently alter established game mechanics. Ask the user when a technical choice would actually determine a player-facing rule.

## 6. Escalation and communication

Escalate when:
- two confirmed project requirements conflict;
- a technical choice would change gameplay, balance, world compatibility or player expectations;
- required test evidence can only be produced by the user;
- the available repository/API evidence is insufficient to make a safe claim;
- a recovery/backup design cannot meet the stated data-integrity requirements.

Otherwise, proceed independently, document the reasoning and report what changed, what was verified, what remains open and the next concrete step.

## 7. Current storage decision relevant to Item Update Pipeline

The user explicitly allows SQLite to become the authoritative current-state store for RPG Item Instances **if** the least-invasive SavedData + ItemStack approach cannot meet the required crash-recovery guarantees.

This is permission to evaluate and select SQLite if evidence warrants it, not a decision to adopt SQLite now.

Required order:
1. audit the exact Minecraft 26.4.1 / NeoForge 26.4.1.5-beta save lifecycle;
2. prototype Option A (SavedData journal + ItemStack receipt/sequence) and test it with deterministic crash injection;
3. accept A only if the required durability and recovery guarantees are demonstrated;
4. if A fails, compare retained redo journal (B) and SQLite canonical storage (C);
5. choose the simplest architecture that satisfies the reliability contract, prioritizing ordinary single-player setup and recovery first, and dedicated-server operation second.

No backend is selected yet. No Item Update Pipeline runtime implementation is authorized by this decision alone; the design gate and crash-injection acceptance criteria still apply.

See [ITEM_UPDATE_CRASH_CONSISTENCY.md](ITEM_UPDATE_CRASH_CONSISTENCY.md) and [DECISIONS.md](DECISIONS.md).
