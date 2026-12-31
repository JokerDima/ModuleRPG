package dev.modulerpg.data.instance;

import dev.modulerpg.data.archetype.ItemRpgItemEligibility;
import dev.modulerpg.data.definition.ItemRpgDefinition;
import dev.modulerpg.data.definition.RegistryObjectId;
import dev.modulerpg.data.definition.RpgDefinitionId;
import dev.modulerpg.data.profile.ItemRpgProfile;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/** GameTests for the first production Item Instance identity/factory slice. */
final class ItemRpgInstanceIdentityGameTests {
    private static final RpgDefinitionId TEST_DEFINITION_ID = new RpgDefinitionId(
            Identifier.fromNamespaceAndPath("modulerpg", "test/iron_sword")
    );
    private static final ItemRpgDefinition TEST_DEFINITION = new ItemRpgDefinition(
            TEST_DEFINITION_ID,
            new RegistryObjectId(Identifier.fromNamespaceAndPath("minecraft", "iron_sword")),
            new ItemRpgProfile(6.0, 1.6)
    );

    private ItemRpgInstanceIdentityGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_item_instance_identity_creation_and_clone",
            title = "M1 item instance identity creation and clone",
            description = "Creates count-one definition-linked gear, checks UUIDv7, no-merge, copy and intentional clone semantics.",
            enabledByDefault = true
    )
    static void creationAndClone(DynamicTest test) {
        test.onGameTest(helper -> {
            ItemStack source = new ItemStack(Items.IRON_SWORD);
            ItemRpgInstanceFactory.Result firstResult =
                    ItemRpgInstanceFactory.prepareNewInstance(helper.getLevel(), source, TEST_DEFINITION);
            helper.assertTrue(firstResult instanceof ItemRpgInstanceFactory.Created,
                    "An eligible one-item weapon stack should produce an individualized instance");
            if (!(firstResult instanceof ItemRpgInstanceFactory.Created first)) {
                throw new AssertionError("Expected first item instance creation to succeed");
            }

            var instanceIdComponent = ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get();
            var definitionIdComponent = ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get();
            helper.assertTrue(ItemRpgInstanceFactory.isValidIndividualizedStack(first.instance()),
                    "Created stack must satisfy the count-one RPG instance invariant");
            helper.assertValueEqual(first.instance().getCount(), 1,
                    "Created RPG instance must contain exactly one item");
            helper.assertValueEqual(first.instance().getMaxStackSize(), 1,
                    "Created RPG instance must be non-stackable");
            helper.assertValueEqual(first.instance().get(instanceIdComponent), first.instanceId(),
                    "Created stack must store the returned identity");
            helper.assertValueEqual(first.instanceId().value().version(), 7,
                    "Created identity must use UUID version 7");
            helper.assertValueEqual(first.instance().get(definitionIdComponent), TEST_DEFINITION_ID,
                    "Created stack must retain its RPG Definition ID");
            helper.assertTrue(first.remainder().isEmpty(),
                    "A non-stackable weapon should not produce a source remainder");
            helper.assertValueEqual(source.getCount(), 1,
                    "Preparing an instance must not mutate the supplied source stack");

            ItemStack secondSource = new ItemStack(Items.IRON_SWORD);
            ItemRpgInstanceFactory.Result secondResult =
                    ItemRpgInstanceFactory.prepareNewInstance(helper.getLevel(), secondSource, TEST_DEFINITION);
            helper.assertTrue(secondResult instanceof ItemRpgInstanceFactory.Created,
                    "A second eligible weapon should produce another individualized instance");
            if (!(secondResult instanceof ItemRpgInstanceFactory.Created second)) {
                throw new AssertionError("Expected second item instance creation to succeed");
            }
            helper.assertFalse(first.instanceId().equals(second.instanceId()),
                    "Two new instances must receive distinct UUIDs");
            helper.assertFalse(ItemStack.isSameItemSameComponents(first.instance(), second.instance()),
                    "Different RPG instances must not be item-and-component compatible");

            ItemStack defensiveCopy = first.instance().copy();
            helper.assertValueEqual(defensiveCopy.get(instanceIdComponent), first.instanceId(),
                    "A normal ItemStack.copy must preserve identity for defensive/transfer copies");

            ItemRpgInstanceFactory.Result cloneResult =
                    ItemRpgInstanceFactory.prepareIntentionalClone(helper.getLevel(), first.instance());
            helper.assertTrue(cloneResult instanceof ItemRpgInstanceFactory.Cloned,
                    "The explicit clone operation should accept a valid RPG instance");
            if (!(cloneResult instanceof ItemRpgInstanceFactory.Cloned cloned)) {
                throw new AssertionError("Expected intentional clone preparation to succeed");
            }
            helper.assertFalse(cloned.sourceId().equals(cloned.instanceId()),
                    "An intentional clone must receive a new identity");
            helper.assertValueEqual(cloned.instance().get(definitionIdComponent), TEST_DEFINITION_ID,
                    "An intentional clone must preserve its Definition ID");
            helper.assertFalse(ItemStack.isSameItemSameComponents(first.instance(), cloned.instance()),
                    "An intentional clone must not merge with its source");
            helper.assertValueEqual(first.instance().get(instanceIdComponent), first.instanceId(),
                    "Preparing an intentional clone must not mutate its source");

            var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            Tag encoded = ItemStack.CODEC.encodeStart(ops, cloned.instance()).result().orElseThrow(
                    () -> new AssertionError("ItemStack codec failed to encode the individualized clone")
            );
            ItemStack decoded = ItemStack.CODEC.parse(ops, encoded).result().orElseThrow(
                    () -> new AssertionError("ItemStack codec failed to decode the individualized clone")
            );
            helper.assertTrue(ItemRpgInstanceFactory.isValidIndividualizedStack(decoded),
                    "Decoded stack must remain a valid individualized RPG instance");
            helper.assertValueEqual(decoded.get(instanceIdComponent), cloned.instanceId(),
                    "ItemStack codec round-trip must preserve UUIDv7 identity");
            helper.assertValueEqual(decoded.get(definitionIdComponent), TEST_DEFINITION_ID,
                    "ItemStack codec round-trip must preserve Definition ID");

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_item_instance_identity_rejects_invalid_sources",
            title = "M1 item instance identity rejects invalid sources",
            description = "Rejects mismatched definitions, legacy unbound state, repeat assignment and ammunition.",
            enabledByDefault = true
    )
    static void rejectsInvalidSources(DynamicTest test) {
        test.onGameTest(helper -> {
            ItemStack wrongItem = new ItemStack(Items.APPLE);
            ItemRpgInstanceFactory.Result mismatch =
                    ItemRpgInstanceFactory.prepareNewInstance(helper.getLevel(), wrongItem, TEST_DEFINITION);
            helper.assertTrue(mismatch instanceof ItemRpgInstanceFactory.Rejected rejected
                            && rejected.reason() == ItemRpgInstanceFactory.Reason.DEFINITION_ITEM_MISMATCH,
                    "A Definition must not be assigned to a different Minecraft item");

            ItemStack legacyState = new ItemStack(Items.IRON_SWORD);
            legacyState.set(
                    ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                    ItemRpgInstanceState.atLevel(4)
            );
            ItemRpgInstanceFactory.Result orphan =
                    ItemRpgInstanceFactory.prepareNewInstance(helper.getLevel(), legacyState, TEST_DEFINITION);
            helper.assertTrue(orphan instanceof ItemRpgInstanceFactory.Rejected rejected
                            && rejected.reason() == ItemRpgInstanceFactory.Reason.LEGACY_STATE_WITHOUT_IDENTITY,
                    "Legacy prototype state must not be silently promoted into an RPG instance");

            ItemStack source = new ItemStack(Items.IRON_SWORD);
            ItemRpgInstanceFactory.Result createdResult =
                    ItemRpgInstanceFactory.prepareNewInstance(helper.getLevel(), source, TEST_DEFINITION);
            if (!(createdResult instanceof ItemRpgInstanceFactory.Created created)) {
                throw new AssertionError("Expected test setup item instance creation to succeed");
            }
            ItemRpgInstanceFactory.Result repeated =
                    ItemRpgInstanceFactory.prepareNewInstance(helper.getLevel(), created.instance(), TEST_DEFINITION);
            helper.assertTrue(repeated instanceof ItemRpgInstanceFactory.Rejected rejected
                            && rejected.reason() == ItemRpgInstanceFactory.Reason.ALREADY_INDIVIDUALIZED,
                    "An individualized stack must not be assigned a second identity");

            ItemRpgDefinition arrowDefinition = new ItemRpgDefinition(
                    new RpgDefinitionId(Identifier.fromNamespaceAndPath("modulerpg", "test/arrow")),
                    new RegistryObjectId(Identifier.fromNamespaceAndPath("minecraft", "arrow")),
                    new ItemRpgProfile(1.0, 1.0)
            );
            ItemRpgInstanceFactory.Result arrowResult =
                    ItemRpgInstanceFactory.prepareNewInstance(
                            helper.getLevel(),
                            new ItemStack(Items.ARROW),
                            arrowDefinition
                    );
            helper.assertTrue(arrowResult instanceof ItemRpgInstanceFactory.Rejected rejected
                            && rejected.reason() == ItemRpgInstanceFactory.Reason.ITEM_NOT_RPG_EQUIPMENT,
                    "Ammunition must remain stackable consumables and cannot become RPG Item Instances");

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_item_instance_identity_gear_allowlist",
            title = "M1 RPG gear eligibility allowlist",
            description = "Allows weapons, tools, shields and wearable armor while excluding ammunition, throwables and ordinary utility items.",
            enabledByDefault = true
    )
    static void gearAllowlist(DynamicTest test) {
        test.onGameTest(helper -> {
            helper.assertTrue(ItemRpgItemEligibility.isEligible(new ItemStack(Items.IRON_SWORD)),
                    "Melee weapons must be eligible for RPG identity");
            helper.assertTrue(ItemRpgItemEligibility.isEligible(new ItemStack(Items.BOW)),
                    "Ranged weapons must be eligible for RPG identity");
            helper.assertTrue(ItemRpgItemEligibility.isEligible(new ItemStack(Items.DIAMOND_PICKAXE)),
                    "Tools must be eligible for RPG identity");
            helper.assertTrue(ItemRpgItemEligibility.isEligible(new ItemStack(Items.DIAMOND_HELMET)),
                    "Wearable head armor must be eligible for RPG identity");
            helper.assertTrue(ItemRpgItemEligibility.isEligible(new ItemStack(Items.SHIELD)),
                    "Defensive equipment must be eligible for RPG identity");

            helper.assertFalse(ItemRpgItemEligibility.isEligible(new ItemStack(Items.ARROW)),
                    "Arrows must remain ordinary stackable ammunition");
            helper.assertFalse(ItemRpgItemEligibility.isEligible(new ItemStack(Items.SNOWBALL)),
                    "Thrown consumables must remain ordinary stackable items");
            helper.assertFalse(ItemRpgItemEligibility.isEligible(new ItemStack(Items.APPLE)),
                    "Ordinary consumables must not become RPG items");

            test.pass();
            helper.succeed();
        });
    }
}
