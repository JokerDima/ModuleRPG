package dev.modulerpg.data.archetype;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/** Runtime verification of the datapack-backed vanilla item archetype catalog. */
final class ItemRpgItemArchetypeGameTests {
    private ItemRpgItemArchetypeGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_archetype_catalog_snapshot",
            title = "M0 item archetype catalog snapshot",
            description = "Checks the 26.4 vanilla weapon/tool taxonomy, multi-role items and special capabilities.",
            enabledByDefault = true
    )
    static void itemArchetypeCatalogSnapshot(DynamicTest test) {
        test.onGameTest(helper -> {
            MinecraftServer server = helper.getLevel().getServer();
            ItemRpgItemArchetypeSnapshot snapshot =
                    ItemRpgItemArchetypeSnapshotStore.get(server).orElseThrow(
                            () -> new AssertionError("Initial item archetype snapshot was not published")
                    );

            helper.assertTrue(snapshot.archetypes().size() >= 98,
                    "Expected the built-in catalog to classify at least 98 vanilla items");
            helper.assertTrue(snapshot.count(ItemRpgItemRole.MELEE_WEAPON) >= 23,
                    "Expected seven swords, seven spears, seven axes, a mace and a trident");
            helper.assertTrue(snapshot.count(ItemRpgItemRole.RANGED_WEAPON) >= 2,
                    "Expected a bow and a crossbow");
            helper.assertTrue(snapshot.count(ItemRpgItemRole.TOOL) >= 32,
                    "Expected the tiered tools, axes, shears, brush, fishing rod and flint-and-steel");

            ItemRpgItemArchetype woodenSword = require(snapshot, "minecraft:wooden_sword");
            helper.assertTrue(woodenSword.hasRole(ItemRpgItemRole.MELEE_WEAPON),
                    "Wooden sword must be classified as a melee weapon");

            ItemRpgItemArchetype woodenAxe = require(snapshot, "minecraft:wooden_axe");
            helper.assertTrue(woodenAxe.hasRole(ItemRpgItemRole.MELEE_WEAPON),
                    "Axe must retain its melee weapon role");
            helper.assertTrue(woodenAxe.hasRole(ItemRpgItemRole.TOOL),
                    "Axe must also retain its tool role");
            helper.assertTrue(woodenAxe.hasCapability(ItemRpgItemCapability.SHIELD_DISRUPTION),
                    "Axe must expose its shield-disruption capability");

            ItemRpgItemArchetype copperSpear = require(snapshot, "minecraft:copper_spear");
            helper.assertTrue(copperSpear.hasCapability(ItemRpgItemCapability.CHARGE_ATTACK),
                    "Spear must expose its charge attack capability");
            helper.assertTrue(copperSpear.hasCapability(ItemRpgItemCapability.EXTENDED_REACH),
                    "Spear must expose its extended-reach capability");

            helper.assertTrue(require(snapshot, "minecraft:mace")
                            .hasCapability(ItemRpgItemCapability.SMASH_ATTACK),
                    "Mace must expose its smash attack capability");
            ItemRpgItemArchetype trident = require(snapshot, "minecraft:trident");
            helper.assertTrue(trident.hasRole(ItemRpgItemRole.MELEE_WEAPON)
                            && trident.hasRole(ItemRpgItemRole.THROWABLE)
                            && trident.hasCapability(ItemRpgItemCapability.PROJECTILE),
                    "Trident must be classified as both melee and throwable");

            helper.assertTrue(require(snapshot, "minecraft:bow").hasRole(ItemRpgItemRole.RANGED_WEAPON),
                    "Bow must be a ranged weapon");
            helper.assertTrue(require(snapshot, "minecraft:crossbow").hasRole(ItemRpgItemRole.RANGED_WEAPON),
                    "Crossbow must be a ranged weapon");
            helper.assertTrue(require(snapshot, "minecraft:firework_rocket")
                            .hasCapability(ItemRpgItemCapability.CROSSBOW_AMMUNITION),
                    "Firework rocket must be identified as crossbow ammunition");

            for (String arrowId : new String[] {
                    "minecraft:arrow",
                    "minecraft:spectral_arrow",
                    "minecraft:tipped_arrow"
            }) {
                helper.assertTrue(require(snapshot, arrowId)
                                .hasCapability(ItemRpgItemCapability.CROSSBOW_AMMUNITION),
                        arrowId + " must be identified as crossbow ammunition");
            }

            helper.assertTrue(require(snapshot, "minecraft:copper_pickaxe")
                            .hasCapability(ItemRpgItemCapability.MINING),
                    "Pickaxe must expose mining capability");
            helper.assertTrue(require(snapshot, "minecraft:stone_shovel")
                            .hasCapability(ItemRpgItemCapability.DIGGING),
                    "Shovel must expose digging capability");
            helper.assertTrue(require(snapshot, "minecraft:copper_hoe")
                            .hasCapability(ItemRpgItemCapability.TILLING),
                    "Hoe must expose tilling capability");

            helper.assertTrue(require(snapshot, "minecraft:water_bucket")
                            .hasCapability(ItemRpgItemCapability.LIQUID_CONTAINER),
                    "Water bucket must expose liquid-container capability");
            helper.assertTrue(require(snapshot, "minecraft:axolotl_bucket")
                            .hasCapability(ItemRpgItemCapability.ENTITY_CONTAINER),
                    "Mob bucket must expose entity-container capability");
            helper.assertTrue(require(snapshot, "minecraft:white_bundle")
                            .hasCapability(ItemRpgItemCapability.PARTIAL_STACK_STORAGE),
                    "Colored bundles must expose partial-stack storage capability");

            test.pass();
            helper.succeed();
        });
    }

    private static ItemRpgItemArchetype require(
            ItemRpgItemArchetypeSnapshot snapshot,
            String itemId
    ) {
        return snapshot.find(Identifier.parse(itemId)).orElseThrow(
                () -> new AssertionError("Missing item archetype: " + itemId)
        );
    }
}
