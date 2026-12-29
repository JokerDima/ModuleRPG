package dev.modulerpg.data.profile;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.Reader;
import java.io.PushbackReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;

/**
 * Reads the manually-authored, world-scoped item-profile patch document.
 *
 * <p>Document structure errors reject the whole candidate. Invalid individual
 * records are isolated and reported, while valid records remain applicable.</p>
 */
public final class ItemProfileOverrideLoader {
    public static final int SCHEMA_VERSION = 1;
    public static final Path RELATIVE_PATH = Path.of("modulerpg", "item_profile_overrides.json");

    private ItemProfileOverrideLoader() {}

    public static ItemProfileOverrideLoadResult load(
            Path documentPath,
            Map<Identifier, ItemRpgProfile> baseProfiles
    ) throws IOException {
        if (Files.notExists(documentPath)) {
            return new ItemProfileOverrideLoadResult(baseProfiles, java.util.List.of());
        }

        final JsonElement parsed;
        try (Reader fileReader = Files.newBufferedReader(documentPath, StandardCharsets.UTF_8);
             PushbackReader source = new PushbackReader(fileReader, 1);
             JsonReader reader = new JsonReader(source)) {
            // UTF-8 BOMs are common in files authored by Windows tools; tolerate one
            // at the start while keeping the JSON parser strict everywhere else.
            int firstCharacter = source.read();
            if (firstCharacter != '\uFEFF' && firstCharacter != -1) {
                source.unread(firstCharacter);
            }
            reader.setLenient(false);
            parsed = readStrictValue(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new ItemProfileOverrideDocumentException("Unexpected content after JSON document");
            }
        } catch (ItemProfileOverrideDocumentException exception) {
            throw exception;
        } catch (IOException | IllegalStateException | NumberFormatException exception) {
            throw new ItemProfileOverrideDocumentException(
                    "Could not parse item-profile override document " + documentPath,
                    exception
            );
        }

        if (!parsed.isJsonObject()) {
            throw new ItemProfileOverrideDocumentException("Root value must be a JSON object");
        }

        JsonObject root = parsed.getAsJsonObject();
        rejectUnknownDocumentFields(root);
        JsonElement versionElement = root.get("schema_version");
        JsonElement overridesElement = root.get("overrides");
        if (versionElement == null || !versionElement.isJsonPrimitive()
                || !versionElement.getAsJsonPrimitive().isNumber()) {
            throw new ItemProfileOverrideDocumentException("schema_version must be an integer");
        }
        final int schemaVersion;
        try {
            BigDecimal version = versionElement.getAsBigDecimal();
            schemaVersion = version.intValueExact();
        } catch (ArithmeticException | NumberFormatException exception) {
            throw new ItemProfileOverrideDocumentException("schema_version must be an integer", exception);
        }
        if (schemaVersion != SCHEMA_VERSION) {
            throw new ItemProfileOverrideDocumentException(
                    "Unsupported item-profile override schema version " + schemaVersion
                            + "; supported version is " + SCHEMA_VERSION
            );
        }
        if (overridesElement == null || !overridesElement.isJsonObject()) {
            throw new ItemProfileOverrideDocumentException("overrides must be a JSON object");
        }

        return applyOverrides(overridesElement.getAsJsonObject(), baseProfiles);
    }

    private static void rejectUnknownDocumentFields(JsonObject root)
            throws ItemProfileOverrideDocumentException {
        for (String field : root.keySet()) {
            if (!field.equals("schema_version") && !field.equals("overrides")) {
                throw new ItemProfileOverrideDocumentException("Unknown document field '" + field + "'");
            }
        }
    }

    private static ItemProfileOverrideLoadResult applyOverrides(
            JsonObject overrides,
            Map<Identifier, ItemRpgProfile> baseProfiles
    ) {
        Map<Identifier, ItemRpgProfile> result = new java.util.HashMap<>(baseProfiles);
        java.util.List<ItemProfileOverrideDiagnostic> diagnostics = new ArrayList<>();

        for (Map.Entry<String, JsonElement> entry : overrides.entrySet()) {
            final Identifier itemId;
            try {
                itemId = Identifier.parse(entry.getKey());
                if (!itemId.toString().equals(entry.getKey())) {
                    throw new IllegalArgumentException("Item ID must use its canonical namespaced form");
                }
            } catch (RuntimeException exception) {
                diagnostics.add(diagnostic(
                        ItemProfileOverrideDiagnostic.Code.INVALID_ITEM_ID,
                        null,
                        entry.getKey()
                ));
                continue;
            }

            ItemRpgProfile base = baseProfiles.get(itemId);
            if (base == null) {
                diagnostics.add(diagnostic(
                        ItemProfileOverrideDiagnostic.Code.MISSING_BASE_PROFILE,
                        itemId,
                        ""
                ));
                continue;
            }

            if (!entry.getValue().isJsonObject()) {
                diagnostics.add(diagnostic(
                        ItemProfileOverrideDiagnostic.Code.INVALID_VALUE,
                        itemId,
                        ""
                ));
                continue;
            }

            JsonObject patch = entry.getValue().getAsJsonObject();
            boolean invalid = false;
            boolean hasField = false;
            Double baseDamage = null;
            Double attackSpeed = null;

            for (Map.Entry<String, JsonElement> field : patch.entrySet()) {
                String fieldName = field.getKey();
                if (!fieldName.equals("base_damage") && !fieldName.equals("attack_speed")) {
                    diagnostics.add(diagnostic(
                            ItemProfileOverrideDiagnostic.Code.UNKNOWN_FIELD,
                            itemId,
                            fieldName
                    ));
                    invalid = true;
                    continue;
                }
                hasField = true;
                JsonElement value = field.getValue();
                if (value == null || value instanceof JsonNull || value.isJsonNull()) {
                    diagnostics.add(diagnostic(
                            ItemProfileOverrideDiagnostic.Code.NULL_VALUE,
                            itemId,
                            fieldName
                    ));
                    invalid = true;
                    continue;
                }
                if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
                    diagnostics.add(diagnostic(
                            ItemProfileOverrideDiagnostic.Code.INVALID_VALUE,
                            itemId,
                            fieldName
                    ));
                    invalid = true;
                    continue;
                }

                double number;
                try {
                    number = value.getAsDouble();
                } catch (NumberFormatException exception) {
                    number = Double.NaN;
                }
                boolean valid = Double.isFinite(number)
                        && (fieldName.equals("base_damage") ? number >= 0.0 : number > 0.0);
                if (!valid) {
                    diagnostics.add(diagnostic(
                            ItemProfileOverrideDiagnostic.Code.INVALID_VALUE,
                            itemId,
                            fieldName
                    ));
                    invalid = true;
                    continue;
                }
                if (fieldName.equals("base_damage")) {
                    baseDamage = number;
                } else {
                    attackSpeed = number;
                }
            }

            if (!hasField) {
                diagnostics.add(diagnostic(
                        ItemProfileOverrideDiagnostic.Code.EMPTY_PATCH,
                        itemId,
                        ""
                ));
                invalid = true;
            }
            if (invalid) {
                continue;
            }

            result.put(itemId, new ItemRpgProfile(
                    baseDamage == null ? base.baseDamage() : baseDamage,
                    attackSpeed == null ? base.attackSpeed() : attackSpeed
            ));
        }

        return new ItemProfileOverrideLoadResult(result, diagnostics);
    }

    private static ItemProfileOverrideDiagnostic diagnostic(
            ItemProfileOverrideDiagnostic.Code code,
            Identifier itemId,
            String fieldPath
    ) {
        return new ItemProfileOverrideDiagnostic(
                code,
                ItemProfileOverrideDiagnostic.Severity.WARNING,
                itemId,
                fieldPath
        );
    }

    /** Recursive reader rejects duplicate object keys instead of silently keeping the last value. */
    private static JsonElement readStrictValue(JsonReader reader) throws IOException {
        return switch (reader.peek()) {
            case BEGIN_OBJECT -> {
                JsonObject object = new JsonObject();
                Set<String> names = new HashSet<>();
                reader.beginObject();
                while (reader.hasNext()) {
                    String name = reader.nextName();
                    if (!names.add(name)) {
                        throw new ItemProfileOverrideDocumentException(
                                "Duplicate JSON object field '" + name + "'"
                        );
                    }
                    object.add(name, readStrictValue(reader));
                }
                reader.endObject();
                yield object;
            }
            case BEGIN_ARRAY -> {
                JsonArray array = new JsonArray();
                reader.beginArray();
                while (reader.hasNext()) {
                    array.add(readStrictValue(reader));
                }
                reader.endArray();
                yield array;
            }
            case STRING -> new JsonPrimitive(reader.nextString());
            case NUMBER -> new JsonPrimitive(new BigDecimal(reader.nextString()));
            case BOOLEAN -> new JsonPrimitive(reader.nextBoolean());
            case NULL -> {
                reader.nextNull();
                yield JsonNull.INSTANCE;
            }
            default -> throw new ItemProfileOverrideDocumentException(
                    "Unexpected JSON token " + reader.peek()
            );
        };
    }
}
