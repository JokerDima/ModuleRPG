# Item Instance identity — first runtime slice

Status: partial runtime foundation; not the complete M1 identity/registry contract.
Platform: Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25.

## What this slice implements

- modulerpg:item_instance_id: persistent and network-synchronized UUIDv7 per individualized ItemStack.
- modulerpg:item_definition_id: persistent and network-synchronized RpgDefinitionId assigned to the instance.
- UUIDv7 generation using the RFC 9562 bit layout and cryptographically strong random bits. Java 25's java.util.UUID exposes v3/v4 factories, not a UUIDv7 factory, so ModuleRPG constructs the UUIDv7 value directly.
- A server-thread-only preparation API that binds an ItemStack to a supplied, already validated active ItemRpgDefinition, isolates exactly one unit, sets minecraft:max_stack_size to 1 and returns the untouched source remainder.
- An explicit intentional-clone API. It copies current item facts but assigns a fresh UUIDv7. Ordinary ItemStack.copy() retains identity because it is also used for defensive snapshots and normal transfer/serialization work.
- GameTests for count-one, non-stackability, Definition linkage, unique IDs, copy-vs-clone semantics and ItemStack Codec round-trip.

The preparation API never mutates a live source stack or publishes an item. Callers must commit the instance and source remainder through a controlled destination transaction.

The factory now applies the RPG gear allowlist: melee/ranged weapon roles, tool role, defensive gear role, or player-wearable armor slots (head/chest/legs/feet). Ammunition, throwable consumables, ordinary consumables and utility/storage items are rejected before identity assignment. Shields are accepted as defensive equipment.

## Important boundaries

This is not yet a complete production item lifecycle:

- There is no world-scoped ACTIVE/RETIRED identity registry.
- There is no active-claim index or duplicate-claimant detection. A raw copy of an individualized ItemStack intentionally retains its ID; conflicts are not yet resolved by this slice.
- There is no retirement/destruction protocol or automatic reconciliation for items in unloaded storage.
- The factory does not choose a Definition or invent generation rolls. The caller must pass a definition from the active validated server catalog.
- The provisional item_instance_state v1 remains separate and unchanged. A source carrying that legacy component without identity is rejected instead of being silently promoted.
- No combat attributes, Stat Resolver, rarity, affixes, item-level progression or balance rules are changed.

The next identity step is the world-scoped registry and the precise transfer/claim protocol. It must follow the save-lifecycle/crash-consistency experiment; SavedData and ItemStack owner writes have not yet been shown to provide a cross-owner durable transaction. Do not treat this partial slice as the completed M1 identity feature.

## Confirmed lifecycle distinction

- Moving, saving, loading and ordinary defensive copying preserve the same Instance ID.
- An intentional new RPG clone must go through prepareIntentionalClone, which mints a different Instance ID.
- Every newly created individualized instance has count = 1 and a per-stack maximum of 1.
- Ordinary vanilla stacks without the two identity components retain vanilla stack behavior.
