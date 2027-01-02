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

The language-file contract above is now enforced by LocalizationFilesTest. A complete repository-wide static scan for legacy hardcoded player-facing Java strings remains a follow-up; no global source-lint rule is claimed yet.


## Automated validation (implemented 2027-01-02)

The JUnit suite LocalizationFilesTest loads both shipped language resources and checks strict JSON object syntax, string-valued entries, duplicate-key rejection, exact RU/EN key-set parity and placeholder parity for every key. At the branch checkpoint that introduced the test, each language file contained 120 keys. The F6 UUID diagnostic extension removes one obsolete tooltip UUID key and adds two paired diagnostic keys, bringing the current branch resources to 121 keys per language. The test runs under clean test and the repository CI test build. The opt-in gearprobe, syncprobe and identityprobe command feedback and the F6 item-state debug HUD are localized through paired RU/EN keys.

Russian wording remains the design/acceptance priority. English-client visual validation is deliberately a separate later check. This test does not claim a repository-wide static scan of every legacy hardcoded Java string; a general source-lint rule remains a follow-up.


**CI evidence:** LocalizationFilesTest passed as part of GitHub Actions run #241 on commit 351e242cdaf3c3bf581f45b578fc7632eb9bffd2. The run completed unit tests, all 26 required GameTests, build, runSingleplayer task registration and JAR upload successfully.
