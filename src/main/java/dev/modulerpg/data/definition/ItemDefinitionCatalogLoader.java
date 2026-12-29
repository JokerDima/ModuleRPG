package dev.modulerpg.data.definition;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.Identifier;

/** Pure catalog assembly and semantic validation, independent of ResourceManager and server state. */
public final class ItemDefinitionCatalogLoader {
    private static final String RESOURCE_PREFIX = "modulerpg/item_definitions/";
    private static final String JSON_SUFFIX = ".json";
    private static final Set<String> ROOT_FIELDS = Set.of("id", "item", "profile");
    private static final Set<String> PROFILE_FIELDS = Set.of("base_damage", "attack_speed");

    private ItemDefinitionCatalogLoader() {}

    public static ItemDefinitionLoadResult load(
            Map<Identifier, JsonElement> resources,
            List<ItemDefinitionResourceDiagnostic> initialDiagnostics,
            Set<Identifier> registeredItemIds
    ) {
        List<ItemDefinitionResourceDiagnostic> diagnostics = new ArrayList<>(initialDiagnostics);
        Map<Identifier, ItemRpgDefinition> decodedByResource = new java.util.TreeMap<>(
                java.util.Comparator.comparing(Identifier::toString)
        );

        resources.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(java.util.Comparator.comparing(Identifier::toString)))
                .forEach(entry -> decodeResource(entry.getKey(), entry.getValue(), decodedByResource, diagnostics));

        ValidationResult validation = ItemRpgDefinitionValidator.validate(
                decodedByResource.values(),
                definition -> registeredItemIds.contains(definition.value())
        );
        Set<RpgDefinitionId> duplicateIds = validation.diagnostics().stream()
                .filter(diagnostic -> diagnostic.code() == DiagnosticCode.DUPLICATE_DEFINITION_ID)
                .map(RpgDiagnostic::definitionId)
                .collect(Collectors.toSet());

        duplicateIds.forEach(id -> decodedByResource.forEach((resourceId, definition) -> {
            if (definition.id().equals(id)) {
                diagnostics.add(new ItemDefinitionResourceDiagnostic(
                        ItemDefinitionResourceDiagnostic.Code.DUPLICATE_DEFINITION_ID,
                        resourceId,
                        id,
                        "id"
                ));
            }
        }));

        Map<RpgDefinitionId, ItemRpgDefinition> accepted = new LinkedHashMap<>();
        decodedByResource.forEach((resourceId, definition) -> {
            if (duplicateIds.contains(definition.id())) {
                return;
            }
            if (!registeredItemIds.contains(definition.item().value())) {
                diagnostics.add(new ItemDefinitionResourceDiagnostic(
                        ItemDefinitionResourceDiagnostic.Code.UNRESOLVED_ITEM_REFERENCE,
                        resourceId,
                        definition.id(),
                        "item"
                ));
                return;
            }
            accepted.put(definition.id(), definition);
        });

        return new ItemDefinitionLoadResult(new ItemDefinitionCatalog(accepted), diagnostics);
    }

    private static void decodeResource(
            Identifier resourceId,
            JsonElement json,
            Map<Identifier, ItemRpgDefinition> decoded,
            List<ItemDefinitionResourceDiagnostic> diagnostics
    ) {
        if (json == null || !json.isJsonObject()) {
            diagnostics.add(diagnostic(ItemDefinitionResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId, null, ""));
            return;
        }

        JsonObject object = json.getAsJsonObject();
        if (!object.keySet().equals(ROOT_FIELDS)) {
            boolean unknown = object.keySet().stream().anyMatch(key -> !ROOT_FIELDS.contains(key));
            diagnostics.add(diagnostic(
                    unknown ? ItemDefinitionResourceDiagnostic.Code.UNKNOWN_FIELD
                            : ItemDefinitionResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId, null, ""
            ));
            return;
        }

        JsonElement profileElement = object.get("profile");
        if (profileElement == null || !profileElement.isJsonObject()) {
            diagnostics.add(diagnostic(ItemDefinitionResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId, null, "profile"));
            return;
        }
        JsonObject profile = profileElement.getAsJsonObject();
        if (!profile.keySet().equals(PROFILE_FIELDS)) {
            boolean unknown = profile.keySet().stream().anyMatch(key -> !PROFILE_FIELDS.contains(key));
            diagnostics.add(diagnostic(
                    unknown ? ItemDefinitionResourceDiagnostic.Code.UNKNOWN_FIELD
                            : ItemDefinitionResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId, null, "profile"
            ));
            return;
        }

        final ItemRpgDefinition definition;
        try {
            definition = ItemRpgDefinition.CODEC.parse(JsonOps.INSTANCE, json)
                    .result()
                    .orElse(null);
        } catch (RuntimeException exception) {
            diagnostics.add(diagnostic(ItemDefinitionResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId, null, ""));
            return;
        }
        if (definition == null) {
            diagnostics.add(diagnostic(ItemDefinitionResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId, null, ""));
            return;
        }

        Identifier expectedResourceId = definitionResourceId(resourceId);
        if (expectedResourceId == null || !expectedResourceId.equals(definition.id().value())) {
            diagnostics.add(diagnostic(ItemDefinitionResourceDiagnostic.Code.RESOURCE_ID_MISMATCH,
                    resourceId, definition.id(), "id"));
            return;
        }
        decoded.put(resourceId, definition);
    }

    private static Identifier definitionResourceId(Identifier resourceId) {
        String path = resourceId.getPath();
        if (!path.startsWith(RESOURCE_PREFIX) || !path.endsWith(JSON_SUFFIX)) {
            return null;
        }
        String definitionPath = path.substring(RESOURCE_PREFIX.length(),
                path.length() - JSON_SUFFIX.length());
        if (definitionPath.isBlank()) {
            return null;
        }
        try {
            return Identifier.fromNamespaceAndPath(resourceId.getNamespace(), definitionPath);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static ItemDefinitionResourceDiagnostic diagnostic(
            ItemDefinitionResourceDiagnostic.Code code,
            Identifier resourceId,
            RpgDefinitionId definitionId,
            String fieldPath
    ) {
        return new ItemDefinitionResourceDiagnostic(code, resourceId, definitionId, fieldPath);
    }
}
