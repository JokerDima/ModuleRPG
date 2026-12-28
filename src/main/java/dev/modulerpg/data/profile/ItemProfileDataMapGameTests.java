package dev.modulerpg.data.profile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;
import net.minecraft.SharedConstants;

/**
 * Verifies the effective item Data Map view after initial load and a real
 * server resource reload backed by a temporary world datapack.
 */
final class ItemProfileDataMapGameTests {
    private static final String RELOAD_PACK_NAME = "modulerpg_gametest_item_profiles";
    private static final String RELOAD_PACK_ID = "file/" + RELOAD_PACK_NAME;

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

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_profile_datapack_reload_lifecycle",
            title = "M0 item profile datapack reload lifecycle",
            description = "Checks entry removal, successful empty publication, and last-known-good retention across server reloads.",
            enabledByDefault = true
    )
    static void datapackReloadLifecycle(DynamicTest test) {
        test.onGameTest(helper -> {
            MinecraftServer server = helper.getLevel().getServer();
            PackRepository packRepository = server.getPackRepository();
            Path packRoot = server.getWorldPath(LevelResource.ROOT)
                    .resolve("datapacks")
                    .resolve(RELOAD_PACK_NAME);

            ItemProfileSnapshot initial = ProfileSnapshotStore.get(server).orElse(null);
            helper.assertNotNull(initial, "Initial item profile snapshot was not published");

            Identifier diamondSwordId = BuiltInRegistries.ITEM.getKey(Items.DIAMOND_SWORD);
            Identifier ironSwordId = BuiltInRegistries.ITEM.getKey(Items.IRON_SWORD);

            try {
                writePack(packRoot, """
                        {
                          "values": {
                            "minecraft:diamond_sword": {
                              "base_damage": 9.0,
                              "attack_speed": 1.7
                            }
                          },
                          "remove": ["minecraft:iron_sword"]
                        }
                        """);
                reloadWorldDatapack(server, packRepository);

                ItemProfileSnapshot afterSingleRemoval = ProfileSnapshotStore.get(server).orElseThrow();
                helper.assertValueEqual(afterSingleRemoval.revision(), initial.revision() + 1,
                        "Revision did not advance after the first real datapack reload");
                helper.assertTrue(afterSingleRemoval.itemProfiles().size() == 1,
                        "Expected exactly one profile after removing the iron sword entry");
                helper.assertTrue(afterSingleRemoval.itemProfiles().containsKey(diamondSwordId),
                        "Diamond sword profile was unexpectedly removed");
                helper.assertTrue(!afterSingleRemoval.itemProfiles().containsKey(ironSwordId),
                        "Iron sword profile remained after its Data Map removal");
                helper.assertValueEqual(afterSingleRemoval.itemProfiles().get(diamondSwordId).baseDamage(), 9.0,
                        "Higher-priority datapack value did not replace the diamond sword profile");
                helper.assertValueEqual(afterSingleRemoval.itemProfiles().get(diamondSwordId).attackSpeed(), 1.7,
                        "Higher-priority datapack attack speed was not applied");

                // Inject a deterministic collection failure through the same production
                // publication boundary. No mutable global test switch is introduced.
                ProfileSnapshotLifecycle.publishSnapshot(server, () -> {
                    throw new IllegalStateException("Expected GameTest collection failure");
                });
                ItemProfileSnapshot afterFailedBuild = ProfileSnapshotStore.get(server).orElseThrow();
                helper.assertTrue(afterFailedBuild == afterSingleRemoval,
                        "Failed snapshot build replaced the last-known-good snapshot");
                helper.assertValueEqual(afterFailedBuild.revision(), afterSingleRemoval.revision(),
                        "Failed snapshot build changed the revision");

                writePack(packRoot, """
                        {
                          "values": {},
                          "remove": [
                            "minecraft:diamond_sword",
                            "minecraft:iron_sword"
                          ]
                        }
                        """);
                reloadWorldDatapack(server, packRepository);

                ItemProfileSnapshot afterEmptyCatalog = ProfileSnapshotStore.get(server).orElseThrow();
                helper.assertValueEqual(afterEmptyCatalog.revision(), afterSingleRemoval.revision() + 1,
                        "Successful empty catalog did not advance revision exactly once after the failed build");
                helper.assertTrue(afterEmptyCatalog.itemProfiles().isEmpty(),
                        "Successful removal of all entries did not publish an empty catalog");

                test.pass();
                helper.succeed();
            } catch (IOException exception) {
                throw new UncheckedIOException("Could not create the temporary GameTest datapack", exception);
            } finally {
                // Restore the original selected-pack set so this test cannot affect
                // another GameTest running in the same GameTestServer.
                try {
                    if (packRepository.getPack(RELOAD_PACK_ID) != null) {
                        packRepository.removePack(RELOAD_PACK_ID);
                        server.reloadResources(packRepository.getSelectedIds()).join();
                    }
                    deleteRecursively(packRoot);
                    packRepository.reload();
                } catch (IOException | RuntimeException cleanupException) {
                    throw new RuntimeException("Could not clean up the temporary GameTest datapack", cleanupException);
                }
            }
        });
    }

    private static void writePack(Path packRoot, String dataMapJson) throws IOException {
        Path dataMapPath = packRoot.resolve("data")
                .resolve("modulerpg")
                .resolve("data_maps")
                .resolve("item")
                .resolve("item_profile.json");
        Files.createDirectories(dataMapPath.getParent());
        Files.writeString(packRoot.resolve("pack.mcmeta"), """
                {
                  "pack": {
                    "description": "ModuleRPG temporary GameTest item-profile fixture"
                  }
                }
                """);
        Files.writeString(dataMapPath, dataMapJson);
    }

    private static void reloadWorldDatapack(MinecraftServer server, PackRepository packRepository) {
        packRepository.reload();
        if (packRepository.getPack(RELOAD_PACK_ID) == null) {
            throw new IllegalStateException("Temporary GameTest datapack was not discovered: " + RELOAD_PACK_ID);
        }

        List<String> selectedPacks = new ArrayList<>(packRepository.getSelectedIds());
        if (!selectedPacks.contains(RELOAD_PACK_ID)) {
            selectedPacks.add(RELOAD_PACK_ID);
        }
        packRepository.setSelected(selectedPacks);
        // This is the same server resource-reload pipeline used by /reload after
        // PackRepository has rediscovered the world's datapack directory.
        server.reloadResources(packRepository.getSelectedIds()).join();
    }

    private static void deleteRecursively(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }
}
