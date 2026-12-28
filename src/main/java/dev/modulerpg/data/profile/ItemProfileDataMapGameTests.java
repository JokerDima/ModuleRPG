package dev.modulerpg.data.profile;

import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.testframework.gametest.GameTest;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;

/**
 * Verifies the effective item Data Map view after the server's initial data load.
 *
 * <p>Reload mutation/removal scenarios are intentionally covered by a separate
 * follow-up fixture; this test does not simulate a reload or publish snapshots.</p>
 */
final class ItemProfileDataMapGameTests {
    private ItemProfileDataMapGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_profile_initial_effective_catalog",
            title = "M0 item profile initial effective catalog",
            description = "Checks that the initial server snapshot reflects the effective item Data Maps.",
            enabledByDefault = true
    )
    static void initialEffectiveCatalog(DynamicTest test) {
        test.onGameTest(helper -> {
            ItemProfileSnapshot snapshot = ProfileSnapshotStore.get(helper.getLevel().getServer()).orElse(null);
            helper.assertNotNull(snapshot, "Initial item profile snapshot was not published");

            Identifier diamondSwordId = BuiltInRegistries.ITEM.getKey(Items.DIAMOND_SWORD);
            Identifier ironSwordId = BuiltInRegistries.ITEM.getKey(Items.IRON_SWORD);
            Identifier appleId = BuiltInRegistries.ITEM.getKey(Items.APPLE);

            ItemRpgProfile diamondSword = snapshot.itemProfiles().get(diamondSwordId);
            ItemRpgProfile ironSword = snapshot.itemProfiles().get(ironSwordId);

            helper.assertNotNull(diamondSword, "Diamond sword profile is missing from the initial snapshot");
            helper.assertNotNull(ironSword, "Iron sword profile is missing from the initial snapshot");
            helper.assertValueEqual(diamondSword.baseDamage(), 7.0, "Unexpected diamond sword base damage");
            helper.assertValueEqual(diamondSword.attackSpeed(), 1.6, "Unexpected diamond sword attack speed");
            helper.assertValueEqual(ironSword.baseDamage(), 6.0, "Unexpected iron sword base damage");
            helper.assertValueEqual(ironSword.attackSpeed(), 1.6, "Unexpected iron sword attack speed");
            helper.assertTrue(!snapshot.itemProfiles().containsKey(appleId),
                    "Apple unexpectedly has an item profile");

            test.pass();
            helper.succeed();
        });
    }
}
