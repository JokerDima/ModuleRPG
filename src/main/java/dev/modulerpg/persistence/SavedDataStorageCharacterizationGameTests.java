package dev.modulerpg.persistence;

import com.mojang.serialization.Codec;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

import dev.modulerpg.ModuleRPG;

/**
 * Characterizes the target Minecraft SavedDataStorage implementation without
 * reflection or production hooks.
 */
final class SavedDataStorageCharacterizationGameTests {
    private static final SavedDataType<ProbeSavedData> PROBE_TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(ModuleRPG.MODID, "saved_data_storage_probe"),
            ProbeSavedData::new,
            ProbeSavedData.CODEC
    );

    private SavedDataStorageCharacterizationGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_saved_data_storage_round_trip",
            title = "SavedDataStorage file round trip",
            description = "Writes a custom SavedData value, reloads it through the real storage API, and checks its value.",
            enabledByDefault = true
    )
    static void fileRoundTrip(DynamicTest test) {
        test.onGameTest(helper -> {
            Path dataDirectory = createTempDirectory("modulerpg-saved-data-round-trip-");
            var level = helper.getLevel();

            SavedDataStorage writer = new SavedDataStorage(
                    dataDirectory,
                    level.getServer().getFixerUpper(),
                    level.registryAccess()
            );
            writer.set(PROBE_TYPE, new ProbeSavedData(73));
            writer.saveAndJoin();
            writer.close();

            Path savedFile = dataDirectory.resolve(ModuleRPG.MODID).resolve("saved_data_storage_probe.dat");
            helper.assertTrue(Files.isRegularFile(savedFile),
                    "SavedDataStorage did not create the expected namespaced data file");

            // Loading schedules NeoForge's temporary-file cleanup on the I/O
            // pool. Keep this isolated temp directory until the test process exits
            // rather than racing that cleanup with recursive deletion.
            SavedDataStorage reader = new SavedDataStorage(
                    dataDirectory,
                    level.getServer().getFixerUpper(),
                    level.registryAccess()
            );
            ProbeSavedData restored = reader.get(PROBE_TYPE);
            helper.assertNotNull(restored, "SavedDataStorage did not reload the saved probe data");
            helper.assertValueEqual(restored.value(), 73, "SavedDataStorage changed the persisted probe value");
            reader.close();

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_saved_data_storage_write_failure_contract",
            title = "SavedDataStorage write failure contract",
            description = "Forces an IOException using a regular file as the data-directory parent and records dirty-state and future behavior.",
            enabledByDefault = true
    )
    static void writeFailureContract(DynamicTest test) {
        test.onGameTest(helper -> {
            Path blockingFile = createTempFile("modulerpg-saved-data-not-a-directory-", ".tmp");
            try {
                var level = helper.getLevel();
                SavedDataStorage storage = new SavedDataStorage(
                        blockingFile,
                        level.getServer().getFixerUpper(),
                        level.registryAccess()
                );
                ProbeSavedData data = new ProbeSavedData(91);
                storage.set(PROBE_TYPE, data);

                var writeFuture = storage.scheduleSave();

                // collectDirtyTagsToSave() clears dirty synchronously, before the
                // asynchronous filesystem operation completes.
                helper.assertFalse(data.isDirty(),
                        "SavedData remained dirty after its snapshot was collected");

                // tryWrite() logs and swallows IOException. Therefore joining this
                // future currently does not report the failed write to the caller.
                writeFuture.join();

                Path impossibleTarget = blockingFile.resolve(ModuleRPG.MODID)
                        .resolve("saved_data_storage_probe.dat");
                helper.assertFalse(Files.exists(impossibleTarget),
                        "The deliberately invalid data path unexpectedly produced a saved file");

                storage.close();
            } finally {
                deleteIfExists(blockingFile);
            }

            test.pass();
            helper.succeed();
        });
    }

    private static Path createTempDirectory(String prefix) {
        try {
            return Files.createTempDirectory(prefix);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not create isolated SavedData test directory", exception);
        }
    }

    private static Path createTempFile(String prefix, String suffix) {
        try {
            return Files.createTempFile(prefix, suffix);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not create invalid SavedData test path", exception);
        }
    }

    private static void deleteIfExists(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not clean up isolated SavedData test path", exception);
        }
    }

    private static final class ProbeSavedData extends SavedData {
        private static final Codec<ProbeSavedData> CODEC =
                Codec.INT.xmap(ProbeSavedData::new, ProbeSavedData::value);

        private final int value;

        private ProbeSavedData() {
            this(0);
        }

        private ProbeSavedData(int value) {
            this.value = value;
        }

        private int value() {
            return this.value;
        }
    }
}
