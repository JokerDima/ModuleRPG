# ModuleRPG item tooltip

**Status:** default summary / Ctrl detail / Alt vanilla presentation implemented in PR #79; automated CI passed on PR head `45f0360f13523788e369870d09766bda9285df64`. Manual real-client key/visual review remains required.  
**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## Eligibility

Only armor, weapons and tools may become individualized RPG gear. The current allowlist accepts:
- melee/ranged weapon archetypes;
- tool archetypes;
- defensive archetypes such as shields;
- player-wearable armor with the vanilla EQUIPPABLE slot HEAD, CHEST, LEGS or FEET.

Ammunition, arrows, fireworks, snowballs, eggs, throwable potions, ordinary consumables, storage, navigation and other utility items remain regular Minecraft items. They are not assigned an Instance UUID or RPG rarity/affixes/suffixes. A Data Map entry or even injected UUID/Definition components cannot override this eligibility rule.

## Tooltip modes

The client changes only the tooltip of an eligible gear stack carrying ModuleRPG instance-owned data:

- **No modifier:** concise ModuleRPG summary replaces the vanilla tooltip.
- **Ctrl:** detailed ModuleRPG breakdown, including the sources currently available.
- **Alt:** original Minecraft tooltip is left unchanged.
- **Ctrl + Alt:** Ctrl takes precedence and shows the detailed view.

A regular mapped vanilla iron sword without an Instance ID/Definition keeps its normal Minecraft tooltip. The handler is client-only; no keyboard input is read on a dedicated server.

The first line uses `ItemStack.getHoverName()`. This means the future affix/suffix name composer can provide the final display name in one place. RPG rarity color is not yet applied because no persisted RPG rarity component is currently available; the ordinary rarity color mapping is already recorded in D-109. Vanilla rarity must not be mistaken for ModuleRPG rarity.

## Current rendered data

The concise view currently shows only facts that already exist:
- current display name;
- provisional Item Level when the legacy Item Instance State component is present;
- vanilla durability (remaining / maximum);
- the Ctrl/Alt control hint.

The detailed view currently shows:
- Minecraft item registry ID;
- RPG Definition ID and Instance UUID when present;
- item archetype family/roles/capabilities and their Data Map source;
- vanilla player-armor slot source where applicable;
- static ItemRpgProfile base_damage / attack_speed and their Data Map source;
- provisional Item Level and its Data Component source;
- vanilla durability and its ItemStack component source.

Static ItemRpgProfile values are explicitly labelled as source profile values. They are not yet effective final stats, do not claim to represent resolved damage after modifiers, and do not alter vanilla combat. Q-021 remains open; a Stat Resolver and combat integration are not implemented.

## Target summary order

When the relevant systems expose real per-instance facts, the concise view will render:
1. final item name with affix/suffix composition and rarity color;
2. required character stats;
3. required level;
4. effective damage/protection values after calculation;
5. set status and current set bonuses, when applicable;
6. calculated effects and statuses, one effect per line;
7. each rune slot as empty or the installed rune name;
8. other item-specific effects;
9. rarity;
10. durability.

The detailed view will reuse the same resolved values and attach provenance/explain data: source item definition, generated item facts, affixes, set/rune effects, player/context inputs, formula stages and modifier contributions. It must not perform a second or different calculation solely for display.

## Data not yet available

There is no persisted RPG rarity/name-composition component, requirements model, effective-stat snapshot/Stat Resolver, set evaluator, rune-slot state or final effect/status aggregation for an RPG Item Instance. Those sections are therefore omitted rather than filled with placeholders or guessed values. The existing Formula Engine explain trace is a building block, not yet a gameplay Stat Resolver.

## Development-client verification

The Gradle development profiles expose the opt-in commands only when `modulerpg.enableNetworkSmokeTests=true`:

- `/modulerpg gearprobe` creates an individualized iron sword and diamond helmet at level 43 in two free inventory slots. Use these to check the default summary, Ctrl detail and Alt vanilla views. The command uses the same server-side ItemRpgInstanceFactory and does not replace occupied slots.
- `/modulerpg syncprobe` creates a level-42 Nether Star as a non-gear control item. It must keep its normal vanilla tooltip; the old prototype state component alone must not qualify a non-gear item.

An ordinary iron sword without RPG components and arrows are further vanilla-only controls.

## Verification

- Unit test: Control/Alt mode selection and Control precedence.
- GameTests: ordinary mapped items do not activate RPG presentation; individualized eligible gear receives summary/detail data; legacy state and injected identity on ammunition are ignored; the gear allowlist accepts weapons/tools/shields/player armor and rejects arrows, snowballs and ordinary consumables.
- Real-client observer: synchronized Data Maps, ordinary sword fallback, identified RPG sword default summary, detailed profile source and vanilla apple fallback.
- GitHub Actions run `52960651925` passed on PR head `45f0360f13523788e369870d09766bda9285df64`: Java 25, `clean test runGameTestServer build`, `runSingleplayer --dry-run`, JAR upload; GameTestServer reported 21/21 required tests passed.
- Manual client testing is still needed for actual key-hold switching, line wrapping and visual styling on the user's exact client.
