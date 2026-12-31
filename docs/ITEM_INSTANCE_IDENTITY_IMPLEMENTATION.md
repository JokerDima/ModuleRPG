# Item Instance identity — first runtime slice

Status: partial runtime foundation; not the complete M1 identity/registry contract.
Platform: Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## What this slice implements

- modulerpg:item_instance_id: persistent and network-synchronized UUIDv7 per individualized ItemStack.
- modulerpg:item_definition_id: persistent and network-synchronized RpgDefinitionId assigned to the instance.
- UUIDv7 generation using the RFC 9562 bit layout and cryptographically strong random bits. Java 25's java.util.UUID exposes v3/v4 factories, not a UUIDv7 factory, so ModuleRPG constructs the UUIDv7 value directly.
- A server-thread-only preparation API that binds an ItemStack to an explicit RPG Definition ID and typed initial Item Instance State, isolates exactly one unit, sets minecraft:max_stack_size to 1 and returns the untouched source remainder. The compatibility overload accepting ItemRpgDefinition uses the Common level-one crafted baseline.
- An explicit intentional-clone API. It copies current item facts but assigns a fresh UUIDv7. Ordinary ItemStack.copy() retains identity because it is also used for defensive snapshots and normal transfer/serialization work.
- GameTests for count-one, non-stackability, Definition linkage, unique IDs, copy-vs-clone semantics and ItemStack Codec round-trip.

The preparation API never mutates a live source stack or publishes an item. Callers must commit the instance and source remainder through a controlled destination transaction.

The factory now applies the RPG gear allowlist: melee/ranged weapon roles, tool role, defensive gear role, or player-wearable armor slots (head/chest/legs/feet). Ammunition, throwable consumables, ordinary consumables and utility/storage items are rejected before identity assignment. Shields are accepted as defensive equipment.

- modulerpg:item_definition explicitly maps 80 built-in eligible items to stable modulerpg:base_items/... Definition IDs. ItemRpgDefinitionResolver also accepts explicit ItemRpgDefinition catalog matches and rejects unresolved, ambiguous or conflicting mappings; it never creates an ID from a registry key.
- Ordinary crafting is connected through the server-side PlayerEvent.ItemCraftedEvent for normal result pickup. Every output unit is individualized with a fresh UUIDv7, explicit Definition ID, level 1, Common rarity and count one. Unsupported item categories are skipped; repeat processing of an already individualized stack is a no-op.
- CraftingMenu shift-click is individualized before vanilla moves the result into player inventory. The mixin prepares count-one RPG instances in the result slot before transfer; post-transfer ItemCraftedEvent payloads are not relied on to mutate already-inserted stacks.
- Multi-count gear outputs become separate instances. The quick-move path checks that there are enough empty player-inventory slots for every unique output before allowing the transfer; extra outputs are inserted separately after the first succeeds. If there is insufficient room, shift-move is declined and the recipe remains available for ordinary pickup.


## Important boundaries

This is not yet a complete production item lifecycle or full item generator:

- There is no world-scoped ACTIVE/RETIRED identity registry.
- There is no active-claim index or duplicate-claimant detection. A raw copy of an individualized ItemStack intentionally retains its ID; conflicts are not yet resolved by this slice.
- There is no retirement/destruction protocol or automatic reconciliation for items in unloaded storage.
- Non-craft generation rules are loaded by exact source-kind/source-ID. A registered Global Loot Modifier connects loot-table output and entity-drop contexts to the common generator. A matching rule must provide `fixed_source_level` until ModuleRPG has runtime character/creature level resolvers; without it the source attempt is skipped. No default non-craft probabilities are enabled. Container population outside loot tables, smithing and furnace result pickup are not connected yet.
- item_instance_state is now schema v2 with Item Level and ordinary rarity. Schema v1 values migrate to the same level with Common rarity. The v2 network projection synchronizes both fields.
- Ordinary rarity is now persisted and selected for crafted/source-generated instances, but no rarity-specific modifier effects, combat attributes, Stat Resolver, affixes, item-level progression or balance rules are applied.

The next identity step is the world-scoped registry and the precise transfer/claim protocol. It must follow the save-lifecycle/crash-consistency experiment; SavedData and ItemStack owner writes have not yet been shown to provide a cross-owner durable transaction. Do not treat this partial slice as the completed M1 identity feature.

## Confirmed lifecycle distinction

- Moving, saving, loading and ordinary defensive copying preserve the same Instance ID.
- An intentional new RPG clone must go through prepareIntentionalClone, which mints a different Instance ID.
- Every newly created individualized instance has count = 1 and a per-stack maximum of 1.
- Ordinary vanilla stacks without the two identity components retain vanilla stack behavior.
