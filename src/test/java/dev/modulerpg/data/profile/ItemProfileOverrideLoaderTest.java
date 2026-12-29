package dev.modulerpg.data.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ItemProfileOverrideLoaderTest {
    @TempDir
    Path tempDir;

    private static final Identifier DIAMOND_SWORD = Identifier.parse("minecraft:diamond_sword");
    private static final Identifier IRON_SWORD = Identifier.parse("minecraft:iron_sword");
    private static final Identifier GOLDEN_SWORD = Identifier.parse("minecraft:golden_sword");
    private static final Map<Identifier, ItemRpgProfile> BASE = Map.of(
            DIAMOND_SWORD, new ItemRpgProfile(7.0, 1.6),
            IRON_SWORD, new ItemRpgProfile(6.0, 1.6),
            GOLDEN_SWORD, new ItemRpgProfile(5.0, 1.6)
    );

    @Test
    void absentDocumentLeavesBaseProfilesUnchanged() throws IOException {
        ItemProfileOverrideLoadResult result = ItemProfileOverrideLoader.load(
                tempDir.resolve("missing.json"), BASE);

        assertEquals(BASE, result.itemProfiles());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void appliesSingleFieldAndTwoFieldPatches() throws IOException {
        Path file = write("""
                {
                  "schema_version": 1,
                  "overrides": {
                    "minecraft:diamond_sword": { "base_damage": 9.0 },
                    "minecraft:iron_sword": {
                      "base_damage": 8.0,
                      "attack_speed": 1.8
                    }
                  }
                }
                """);

        ItemProfileOverrideLoadResult result = ItemProfileOverrideLoader.load(file, BASE);

        assertEquals(new ItemRpgProfile(9.0, 1.6), result.itemProfiles().get(DIAMOND_SWORD));
        assertEquals(new ItemRpgProfile(8.0, 1.8), result.itemProfiles().get(IRON_SWORD));
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void invalidRecordsAreSkippedWithoutDiscardingValidRecords() throws IOException {
        Path file = write("""
                {
                  "schema_version": 1,
                  "overrides": {
                    "minecraft:diamond_sword": { "base_damage": 10.0 },
                    "minecraft:iron_sword": { "base_damage": null },
                    "minecraft:apple": { "base_damage": 3.0 },
                    "minecraft:golden_sword": { "base_damage": 2.0, "unknown": 1 },
                    "not a valid item id": { "base_damage": 1.0 }
                  }
                }
                """);

        ItemProfileOverrideLoadResult result = ItemProfileOverrideLoader.load(file, BASE);

        assertEquals(new ItemRpgProfile(10.0, 1.6), result.itemProfiles().get(DIAMOND_SWORD));
        assertEquals(BASE.get(IRON_SWORD), result.itemProfiles().get(IRON_SWORD));
        assertEquals(4, result.diagnostics().size());
        assertTrue(result.diagnostics().stream().anyMatch(d ->
                d.code() == ItemProfileOverrideDiagnostic.Code.NULL_VALUE
                        && IRON_SWORD.equals(d.itemId())));
        assertTrue(result.diagnostics().stream().anyMatch(d ->
                d.code() == ItemProfileOverrideDiagnostic.Code.MISSING_BASE_PROFILE));
        assertTrue(result.diagnostics().stream().anyMatch(d ->
                d.code() == ItemProfileOverrideDiagnostic.Code.UNKNOWN_FIELD));
        assertTrue(result.diagnostics().stream().anyMatch(d ->
                d.code() == ItemProfileOverrideDiagnostic.Code.INVALID_ITEM_ID));
    }

    @Test
    void rejectsInvalidNumbersAndEmptyPatchesAsWholeRecords() throws IOException {
        Path file = write("""
                {
                  "schema_version": 1,
                  "overrides": {
                    "minecraft:diamond_sword": { "base_damage": -1.0 },
                    "minecraft:iron_sword": {}
                  }
                }
                """);

        ItemProfileOverrideLoadResult result = ItemProfileOverrideLoader.load(file, BASE);

        assertEquals(BASE, result.itemProfiles());
        assertEquals(2, result.diagnostics().size());
        assertTrue(result.diagnostics().stream().anyMatch(d ->
                d.code() == ItemProfileOverrideDiagnostic.Code.INVALID_VALUE));
        assertTrue(result.diagnostics().stream().anyMatch(d ->
                d.code() == ItemProfileOverrideDiagnostic.Code.EMPTY_PATCH));
    }

    @Test
    void attackSpeedMustBeFiniteAndPositiveInAnOverride() throws IOException {
        Path file = write("""
                {
                  "schema_version": 1,
                  "overrides": {
                    "minecraft:diamond_sword": { "attack_speed": 0.0 }
                  }
                }
                """);

        ItemProfileOverrideLoadResult result = ItemProfileOverrideLoader.load(file, BASE);

        assertEquals(BASE, result.itemProfiles());
        assertEquals(ItemProfileOverrideDiagnostic.Code.INVALID_VALUE, result.diagnostics().getFirst().code());
        assertEquals("attack_speed", result.diagnostics().getFirst().fieldPath());
    }

    @Test
    void malformedJsonRejectsTheWholeDocument() throws IOException {
        Path file = write("{ \"schema_version\": 1, \"overrides\": {");

        assertThrows(ItemProfileOverrideDocumentException.class,
                () -> ItemProfileOverrideLoader.load(file, BASE));
    }

    @Test
    void acceptsUtf8BomAtTheStartOfTheDocument() throws IOException {
        Path file = tempDir.resolve("item_profile_overrides.json");
        Files.writeString(file, "\uFEFF" + """
                { "schema_version": 1, "overrides": {
                  "minecraft:diamond_sword": { "base_damage": 11.0 }
                } }
                """, StandardCharsets.UTF_8);

        ItemProfileOverrideLoadResult result = ItemProfileOverrideLoader.load(file, BASE);

        assertEquals(11.0, result.itemProfiles().get(DIAMOND_SWORD).baseDamage());
    }

    @Test
    void unknownSchemaVersionRejectsTheWholeDocument() throws IOException {
        Path file = write("""
                { "schema_version": 2, "overrides": {} }
                """);

        assertThrows(ItemProfileOverrideDocumentException.class,
                () -> ItemProfileOverrideLoader.load(file, BASE));
    }

    @Test
    void unknownRootFieldRejectsTheWholeDocument() throws IOException {
        Path file = write("""
                { "schema_version": 1, "overrides": {}, "future": true }
                """);

        assertThrows(ItemProfileOverrideDocumentException.class,
                () -> ItemProfileOverrideLoader.load(file, BASE));
    }

    @Test
    void duplicateJsonKeysRejectTheWholeDocument() throws IOException {
        Path file = write("""
                {
                  "schema_version": 1,
                  "overrides": {
                    "minecraft:diamond_sword": { "base_damage": 9.0 },
                    "minecraft:diamond_sword": { "base_damage": 10.0 }
                  }
                }
                """);

        assertThrows(ItemProfileOverrideDocumentException.class,
                () -> ItemProfileOverrideLoader.load(file, BASE));
    }

    @Test
    void removingOverrideDocumentRestoresBaseAndWorldPathsAreIndependent() throws IOException {
        Path worldA = tempDir.resolve("world-a").resolve(ItemProfileOverrideLoader.RELATIVE_PATH);
        Path worldB = tempDir.resolve("world-b").resolve(ItemProfileOverrideLoader.RELATIVE_PATH);
        Files.createDirectories(worldA.getParent());
        Files.createDirectories(worldB.getParent());
        Files.writeString(worldA, """
                { "schema_version": 1, "overrides": {
                  "minecraft:diamond_sword": { "base_damage": 12.0 }
                } }
                """);

        ItemProfileOverrideLoadResult a = ItemProfileOverrideLoader.load(worldA, BASE);
        ItemProfileOverrideLoadResult b = ItemProfileOverrideLoader.load(worldB, BASE);

        assertEquals(12.0, a.itemProfiles().get(DIAMOND_SWORD).baseDamage());
        assertEquals(BASE, b.itemProfiles());
        Files.delete(worldA);
        assertEquals(BASE, ItemProfileOverrideLoader.load(worldA, BASE).itemProfiles());
        assertFalse(Files.exists(worldA));
    }

    @Test
    void validEmptyOverridesDocumentPreservesTheBaseCatalog() throws IOException {
        Path file = write("""
                { "schema_version": 1, "overrides": {} }
                """);

        ItemProfileOverrideLoadResult result = ItemProfileOverrideLoader.load(file, BASE);

        assertEquals(BASE, result.itemProfiles());
        assertTrue(result.diagnostics().isEmpty());
    }

    private Path write(String content) throws IOException {
        Path file = tempDir.resolve("item_profile_overrides.json");
        Files.writeString(file, content);
        return file;
    }
}
