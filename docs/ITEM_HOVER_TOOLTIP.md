# ModuleRPG item tooltip

**Status:** summary/detail modes, persisted ordinary rarity colors and the one-line Ctrl/Alt hint are implemented. The user has confirmed Ctrl/Alt behavior and the revised RU wording (`Прочее`) in the rebuilt real client. Both RU and EN labels are committed.  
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

- **No modifier:** concise RPG item summary replaces the vanilla tooltip.
- **Ctrl:** detailed RPG item information, including the profile calculation caveat.
- **Alt:** original Minecraft tooltip is left unchanged.
- **Ctrl + Alt:** Ctrl takes precedence and shows the detailed view.

A regular mapped vanilla iron sword without an Instance ID/Definition keeps its normal Minecraft tooltip. The handler is client-only; no keyboard input is read on a dedicated server.

The first line uses `ItemStack.getHoverName()`. This means the future affix/suffix name composer can provide the final display name in one place. The persisted ordinary rarity is rendered using the D-109 colors: Common gray, Uncommon green, Rare blue, Mythic purple and Legendary gold. Vanilla item rarity is not used as a substitute for RPG rarity.

## Current rendered data

The concise view currently shows facts that exist in the stack or item profile:
- current display name;
- base damage and attack speed when an Item Profile Data Map exists;
- Item Level when instance state exists;
- ordinary RPG rarity when instance state exists;
- vanilla durability (remaining / maximum).

The detailed view shows the same values plus the detailed-information heading and a note that profile values are source values, not calculated final stats. Internal registry IDs, Definition IDs, Instance UUIDs, archetype classification, capabilities and data-source diagnostics are intentionally hidden. The development-only F6 HUD is the diagnostic surface for inspecting the local client's Instance UUIDv7; it is not part of either player-facing tooltip mode.

Both modes end with one muted line: `Ctrl — подроб. · Alt — Прочее` in RU and `Ctrl — details · Alt — Other` in EN.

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

Ordinary rarity is now persisted in Item Instance State schema v2 (legacy v1 items migrate to Common). There is not yet a generated-name composition for affixes/suffixes, requirements model, effective-stat snapshot/Stat Resolver, set evaluator, rune-slot state or final effect/status aggregation. Those sections are omitted rather than filled with placeholders or guessed values. The existing Formula Engine explain trace is a building block, not yet a gameplay Stat Resolver.

## Development-client verification

The Gradle development profiles expose the opt-in commands only when `modulerpg.enableNetworkSmokeTests=true`:

- `/modulerpg gearprobe` creates an individualized iron sword and diamond helmet at level 43 in two free inventory slots. Use these to check the default summary, Ctrl detail and Alt vanilla views. The command uses the same server-side ItemRpgInstanceFactory and does not replace occupied slots.
- `/modulerpg syncprobe` creates a level-42 Nether Star as a non-gear control item. It must keep its normal vanilla tooltip; the old prototype state component alone must not qualify a non-gear item.

An ordinary iron sword without RPG components and arrows are further vanilla-only controls.

## Verification

- Unit test: Control/Alt mode selection and Control precedence.
- GameTests: ordinary mapped items do not activate RPG presentation; individualized eligible gear receives summary/detail data; legacy state and injected identity on ammunition are ignored; the gear allowlist accepts weapons/tools/shields/player armor and rejects arrows, snowballs and ordinary consumables.
- Real-client observer: synchronized Data Maps, ordinary sword fallback, identified RPG sword default summary, detailed profile values and vanilla apple fallback.
- GitHub Actions run `52960651925` passed on PR head `45f0360f13523788e369870d09766bda9285df64`: Java 25, `clean test runGameTestServer build`, `runSingleplayer --dry-run`, JAR upload; GameTestServer reported 21/21 required tests passed.
- On 2027-01-02 the user confirmed /modulerpg gearprobe: Iron Sword and Diamond Helmet were created as level-43 Common RPG gear; Ctrl showed the current detail view; Alt restored the vanilla Minecraft tooltip. The user accepted the Russian wording. /modulerpg syncprobe produced a Nether Star with no RPG tooltip, confirming the non-gear fallback.
- The hint Ctrl — подроб. · Alt — Прочее and the three modes are accepted on the Russian client. The English-client visual smoke is deliberately deferred to a separate localization pass.
