package dev.modulerpg.data.profile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/** Exercises world-file loading through the actual server resource-reload lifecycle. */
final class ItemProfileOverrideGameTests {
    private ItemProfileOverrideGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_profile_world_override_reload_lkg",
            title = "M0 world item-profile override reload and LKG",
            description = "Checks world-scoped field patches, reload publication, malformed-document LKG retention, and override removal.",
            enabledByDefault = true
    )
    static void worldOverrideReloadAndLastKnownGood(DynamicTest test) {
        test.onGameTest(helper -> {
            MinecraftServer server = helper.getLevel().getServer();
            Path overrideFile = server.getWorldPath(LevelResource.DATA)
                    .resolve(ItemProfileOverrideLoader.RELATIVE_PATH);
            ItemProfileSnapshot initial = ProfileSnapshotStore.get(server).orElseThrow();
            Identifier diamondSwordId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                    Items.DIAMOND_SWORD);
            ItemRpgProfile initialProfile = initial.itemProfiles().get(diamondSwordId);
            helper.assertNotNull(initialProfile, "Diamond sword base profile is missing");

            try {
                Files.createDirectories(overrideFile.getParent());
                Files.writeString(overrideFile, """
                        {
                          "schema_version": 1,
                          "overrides": {
                            "minecraft:diamond_sword": { "base_damage": 12.0 }
                          }
                        }
                        """);
                server.reloadResources(server.getPackRepository().getSelectedIds()).join();

                ItemProfileSnapshot overridden = ProfileSnapshotStore.get(server).orElseThrow();
                helper.assertValueEqual(overridden.revision(), initial.revision() + 1,
                        "World override reload did not publish exactly one new revision");
                helper.assertValueEqual(overridden.itemProfiles().get(diamondSwordId).baseDamage(), 12.0,
                        "World override base_damage was not applied");
                helper.assertValueEqual(overridden.itemProfiles().get(diamondSwordId).attackSpeed(),
                        initialProfile.attackSpeed(),
                        "Absent attack_speed did not inherit the base profile");

                Files.writeString(overrideFile, "{ malformed");
                server.reloadResources(server.getPackRepository().getSelectedIds()).join();
                ItemProfileSnapshot afterMalformed = ProfileSnapshotStore.get(server).orElseThrow();
                helper.assertTrue(afterMalformed == overridden,
                        "Malformed world override document replaced the last-known-good snapshot");

                Files.delete(overrideFile);
                server.reloadResources(server.getPackRepository().getSelectedIds()).join();
                ItemProfileSnapshot afterRemoval = ProfileSnapshotStore.get(server).orElseThrow();
                helper.assertValueEqual(afterRemoval.revision(), overridden.revision() + 1,
                        "Removing the override document did not publish a new revision");
                helper.assertValueEqual(afterRemoval.itemProfiles().get(diamondSwordId).baseDamage(),
                        initialProfile.baseDamage(),
                        "Removing the override did not restore the effective base profile");

                test.pass();
                helper.succeed();
            } catch (IOException exception) {
                throw new UncheckedIOException("Could not prepare the world item-profile override fixture", exception);
            } finally {
                try {
                    Files.deleteIfExists(overrideFile);
                    server.reloadResources(server.getPackRepository().getSelectedIds()).join();
                } catch (IOException | RuntimeException exception) {
                    throw new RuntimeException("Could not restore the world override fixture", exception);
                }
            }
        });
    }
}
