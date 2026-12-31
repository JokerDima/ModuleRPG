# ModuleRPG interface localization policy

**Status:** confirmed user requirement, D-129 (2026-12-31).  
**Priority:** Russian first; English parity is mandatory.

## Scope

All text produced by ModuleRPG for people must be localized, including:

- item names, summaries, tooltips, affix/suffix/set/rune names and descriptions;
- screens, buttons, tabs, labels, fields, placeholders, tooltips, dialogs and validation errors;
- chat output, command feedback, success/failure messages and administrative diagnostics intended for a player/operator;
- configuration and authoring tools, datapack validation messages surfaced to users, progression/quest/loot feedback and future UI.

Minecraft-owned or third-party-owned text that ModuleRPG merely displays unchanged remains owned by that provider. Any text composed or authored by ModuleRPG must use ModuleRPG translation keys.

## Language files and keys

The canonical source files are:

- `src/main/resources/assets/modulerpg/lang/ru_ru.json`
- `src/main/resources/assets/modulerpg/lang/en_us.json`

Every new user-facing key is added to both files in the same commit/change. Do not merge a feature that introduces a user-facing key in only one language.

The Russian wording is designed and reviewed first. English must preserve the same meaning, detail, warnings, affordances and parameter values; it is not acceptable to omit fields or diagnostics in one language.

Use stable namespaced keys, grouped by feature and context, for example:

- `tooltip.modulerpg.*`
- `message.modulerpg.*`
- `screen.modulerpg.*`
- `command.modulerpg.*`
- `config.modulerpg.*`

Follow the key family already used by the target Minecraft/NeoForge API where applicable.

## Runtime rules

- Use Minecraft's translatable components / translation-key APIs for all ModuleRPG-authored player-facing text.
- Do not concatenate translated fragments to create sentences. Use a complete key with positional placeholders so grammar can differ between Russian and English.
- Keep placeholder count, argument meaning, ordering contract and value types consistent between RU and EN. Use locale-appropriate number/date formatting when values are displayed.
- Dynamic names, rarity labels, item property labels, source names, error reasons and state names must be translated at the presentation boundary. Internal IDs and serialized enum names are not user-facing copy.
- Never put natural-language UI text directly in Java, JSON data content shown to a player, or future screen code when a translation key is appropriate.
- For server-generated messages, send translation components and only pass typed arguments; do not pre-render server-side English strings.

## Validation

The project should enforce:

1. JSON syntax validity for both language files.
2. Exact key-set parity between RU and EN, unless a documented Minecraft/third-party compatibility exception applies.
3. Placeholder parity for each key (same placeholders and argument contract).
4. No duplicate keys.
5. Tests/CI coverage for the above checks.
6. Review of new user-visible strings in Russian first, then an equivalent English rendering.

A full legacy-key parity / hardcoded-string audit and automated CI enforcement are planned follow-up work; this policy does not claim that the existing repository already passes those checks.
