# ModuleRPG item hover tooltip

**Status:** implementation merged to the PR branch; Java 25 CI passed on code commit `b44b37574e1005e7938e7e142ab21d17c80f9c5a` and final PR head `072beaa3e5a07d061ef86946be807903cd02a267`; real-client visual verification pending.
**Target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## Behaviour

The tooltip keeps the regular Minecraft item name, enchantments, durability, attributes, lore and other vanilla lines. When the hovered stack has ModuleRPG data, an additional localized `ModuleRPG` section is appended below the vanilla content.

An item is treated as ModuleRPG-related when at least one of these sources is present:

- `ITEM_ARCHETYPE` Data Map: family, roles and capabilities for the registered item type;
- `ITEM_PROFILE` Data Map: ModuleRPG profile base damage and attack speed;
- `ITEM_INSTANCE_STATE` Data Component: current per-stack item level.

A vanilla or third-party item without any of these sources gets no ModuleRPG section; its existing tooltip remains unchanged.

## Displayed values and limits

- Archetype: localized family, roles and capabilities.
- Profile: base damage and attack speed values labelled as ModuleRPG profile data.
- Instance component: current item level.

The current `ItemRpgProfile` data is not applied to vanilla attributes or combat. The M0 `item_level` field remains provisional and does not affect gameplay or balance. The tooltip only displays data that already exists; it does not generate, mutate, identify or persist an item.

The tooltip is deliberately additive rather than replacing vanilla content, so vanilla details remain available for RPG-classified items.

## Client data availability

The archetype and profile Data Maps are optionally synchronized to supporting clients with `mandatory=false`. This is required because the tooltip is assembled client-side from the hovered ItemStack and its registry holder. It does not force vanilla or non-supporting clients to install ModuleRPG.

The handler uses the normal `ItemTooltipEvent` path and is independent of the current player, so it also tolerates tooltip generation during startup/search-tree population.

## Verification

Automated server GameTests cover:
- an unclassified apple receives no ModuleRPG lines and retains its vanilla name;
- a mapped iron sword receives family, role, capability and profile lines while retaining its vanilla name;
- an ItemStack carrying only Item Instance State receives the ModuleRPG section and item-level line.

A client-only observer test waits for the server-synced item Data Maps and verifies the real client-side `ItemStack.getTooltipLines` result for mapped, vanilla and state-bearing items.

A manual hover check is still required in the user's client for visual placement and both RU/EN language presentation. Recommended samples:
- iron sword: archetype + profile;
- apple: vanilla-only fallback;
- Nether Star with the existing level-42 debug component: instance-state line.

The automated client observer does not replace a visual review of tooltip wrapping, screen-edge placement or interaction with other tooltip-modifying mods.


## Automated verification record

GitHub Actions PR run `52949338165` passed on PR head `072beaa3e5a07d061ef86946be807903cd02a267` (31 December 2026). Java 25 setup, `clean test runGameTestServer build`, `runSingleplayer --dry-run` and JAR upload all succeeded. GameTestServer reported all 19 required tests passed; both `m0_item_hover_tooltip_classification_and_profile` and `m0_item_hover_tooltip_instance_state` are explicitly PASSED. The client-only observer is compiled in the build but is not executed by the server-only GameTestServer workflow. Manual real-client hover and wrapping checks remain open.
