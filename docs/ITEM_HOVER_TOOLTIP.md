# ModuleRPG item tooltip

**Status:** default summary / Ctrl detail / Alt vanilla presentation implemented in the current feature PR; generated RPG stat, rarity, set and rune sources remain future runtime work.  
**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## Eligibility

Only armor, weapons and tools may become individualized RPG gear. The factory uses the current item archetype roles for melee/ranged weapons, tools and defensive equipment, plus the vanilla EQUIPPABLE slot for player armor (head, chest, legs and feet). Shield/defense equipment is included.

Ammunition, arrows, fireworks, snowballs, eggs, throwable potions, ordinary consumables, storage, navigation and other utility items remain regular Minecraft items. They are not assigned an Instance UUID or RPG rarity/affixes/suffixes. An archetype Data Map entry by itself does not make a vanilla item an RPG instance.

## Tooltip modes

The client changes only the tooltip of a concrete stack carrying ModuleRPG instance-owned data:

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

## Verification

- Unit test: Control/Alt mode selection and Control precedence.
- GameTests: ordinary mapped items do not activate RPG presentation; individualized eligible gear receives summary/detail data; legacy state on non-gear (for example an arrow) is ignored.
- Real-client observer: synchronized Data Maps, ordinary sword fallback, identified RPG sword default summary, detailed profile source and vanilla apple fallback.
- Manual client testing is still needed for modifier-key switching, line wrapping and visual styling on the user's exact client.
