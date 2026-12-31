package dev.modulerpg.data.instance;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;

/** Pure parsing and semantic validation for source-specific generator policies. */
public final class ItemRpgGenerationRuleCatalogLoader {
    private static final String RESOURCE_PREFIX = "item_generation_rules/";
    private static final String JSON_SUFFIX = ".json";
    private static final Set<String> ROOT_FIELDS = Set.of(
            "id", "source_kind", "source_id", "chance", "candidates", "item_level", "rarity_weights"
    );
    private static final Set<String> CANDIDATE_FIELDS = Set.of("item", "weight");
    private static final Set<String> REQUIRED_LEVEL_FIELDS = Set.of(
            "minimum", "maximum", "source_level_offset_min", "source_level_offset_max"
    );
    private static final Set<String> OPTIONAL_LEVEL_FIELDS = Set.of("fixed_source_level");
    private static final Set<String> RARITY_FIELDS = Set.of("rarity", "weight");

    private ItemRpgGenerationRuleCatalogLoader() {}

    public static ItemRpgGenerationRuleLoadResult load(
            Map<Identifier, JsonElement> resources,
            Set<Identifier> registeredItemIds
    ) {
        List<ItemRpgGenerationRuleLoadResult.Diagnostic> diagnostics = new ArrayList<>();
        Map<Identifier, ItemRpgGenerationRule> decoded = new TreeMap<>(
                java.util.Comparator.comparing(Identifier::toString)
        );

        resources.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(java.util.Comparator.comparing(Identifier::toString)))
                .forEach(entry -> decode(entry.getKey(), entry.getValue(), registeredItemIds, decoded, diagnostics));

        Map<ItemRpgGenerationRuleCatalog.SourceKey, List<Map.Entry<Identifier, ItemRpgGenerationRule>>> bySource =
                new HashMap<>();
        decoded.entrySet().forEach(entry -> {
            ItemRpgGenerationRule rule = entry.getValue();
            ItemRpgGenerationRuleCatalog.SourceKey key =
                    new ItemRpgGenerationRuleCatalog.SourceKey(rule.sourceKind(), rule.sourceId());
            bySource.computeIfAbsent(key, ignored -> new ArrayList<>()).add(entry);
        });

        Map<ItemRpgGenerationRuleCatalog.SourceKey, ItemRpgGenerationRule> accepted = new LinkedHashMap<>();
        bySource.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(
                        java.util.Comparator.comparing((ItemRpgGenerationRuleCatalog.SourceKey key) ->
                                        key.sourceKind().serializedName())
                                .thenComparing(key -> key.sourceId().toString())
                ))
                .forEach(entry -> {
                    if (entry.getValue().size() != 1) {
                        entry.getValue().forEach(duplicate -> diagnostics.add(new ItemRpgGenerationRuleLoadResult.Diagnostic(
                                ItemRpgGenerationRuleLoadResult.Code.DUPLICATE_SOURCE_RULE,
                                duplicate.getKey(),
                                entry.getKey().sourceKind().serializedName() + ":" + entry.getKey().sourceId()
                        )));
                        return;
                    }
                    accepted.put(entry.getKey(), entry.getValue().getFirst().getValue());
                });

        return new ItemRpgGenerationRuleLoadResult(
                new ItemRpgGenerationRuleCatalog(accepted),
                diagnostics
        );
    }

    private static void decode(
            Identifier resourceId,
            JsonElement json,
            Set<Identifier> registeredItemIds,
            Map<Identifier, ItemRpgGenerationRule> decoded,
            List<ItemRpgGenerationRuleLoadResult.Diagnostic> diagnostics
    ) {
        if (json == null || !json.isJsonObject()) {
            diagnostics.add(diagnostic(ItemRpgGenerationRuleLoadResult.Code.INVALID_SHAPE, resourceId, "root"));
            return;
        }
        JsonObject root = json.getAsJsonObject();
        if (!checkFields(root, ROOT_FIELDS, "root", resourceId, diagnostics)) {
            return;
        }

        JsonElement candidatesElement = root.get("candidates");
        if (candidatesElement == null || !candidatesElement.isJsonArray()
                || candidatesElement.getAsJsonArray().isEmpty()) {
            diagnostics.add(diagnostic(ItemRpgGenerationRuleLoadResult.Code.INVALID_SHAPE, resourceId, "candidates"));
            return;
        }
        for (JsonElement element : candidatesElement.getAsJsonArray()) {
            if (element == null || !element.isJsonObject()
                    || !checkFields(element.getAsJsonObject(), CANDIDATE_FIELDS, "candidates[]", resourceId, diagnostics)) {
                diagnostics.add(diagnostic(ItemRpgGenerationRuleLoadResult.Code.INVALID_SHAPE, resourceId, "candidates[]"));
                return;
            }
        }

        JsonElement levelElement = root.get("item_level");
        if (levelElement == null || !levelElement.isJsonObject()
                || !checkRequiredOptionalFields(levelElement.getAsJsonObject(), REQUIRED_LEVEL_FIELDS,
                        OPTIONAL_LEVEL_FIELDS, "item_level", resourceId, diagnostics)) {
            diagnostics.add(diagnostic(ItemRpgGenerationRuleLoadResult.Code.INVALID_SHAPE, resourceId, "item_level"));
            return;
        }

        JsonElement rarityElement = root.get("rarity_weights");
        if (rarityElement == null || !rarityElement.isJsonArray() || rarityElement.getAsJsonArray().isEmpty()) {
            diagnostics.add(diagnostic(ItemRpgGenerationRuleLoadResult.Code.INVALID_SHAPE, resourceId, "rarity_weights"));
            return;
        }
        for (JsonElement element : rarityElement.getAsJsonArray()) {
            if (element == null || !element.isJsonObject()
                    || !checkFields(element.getAsJsonObject(), RARITY_FIELDS, "rarity_weights[]", resourceId, diagnostics)) {
                diagnostics.add(diagnostic(ItemRpgGenerationRuleLoadResult.Code.INVALID_SHAPE, resourceId, "rarity_weights[]"));
                return;
            }
        }

        final ItemRpgGenerationRule rule;
        try {
            rule = ItemRpgGenerationRule.CODEC.parse(JsonOps.INSTANCE, json).result().orElse(null);
        } catch (RuntimeException exception) {
            diagnostics.add(diagnostic(ItemRpgGenerationRuleLoadResult.Code.INVALID_SHAPE, resourceId, "codec"));
            return;
        }
        if (rule == null) {
            diagnostics.add(diagnostic(ItemRpgGenerationRuleLoadResult.Code.INVALID_SHAPE, resourceId, "codec"));
            return;
        }

        Identifier expectedId = ruleResourceId(resourceId);
        if (expectedId == null || !expectedId.equals(rule.id())) {
            diagnostics.add(diagnostic(ItemRpgGenerationRuleLoadResult.Code.RESOURCE_ID_MISMATCH, resourceId, "id"));
            return;
        }

        for (ItemRpgGenerationRule.Candidate candidate : rule.candidates()) {
            Identifier itemId = candidate.item().value();
            if (!registeredItemIds.contains(itemId)) {
                diagnostics.add(diagnostic(ItemRpgGenerationRuleLoadResult.Code.UNRESOLVED_ITEM,
                        resourceId, "candidates.item=" + itemId));
                return;
            }
        }

        decoded.put(resourceId, rule);
    }

    private static boolean checkRequiredOptionalFields(
            JsonObject object,
            Set<String> required,
            Set<String> optional,
            String path,
            Identifier resourceId,
            List<ItemRpgGenerationRuleLoadResult.Diagnostic> diagnostics
    ) {
        boolean hasRequired = object.keySet().containsAll(required);
        boolean hasOnlyAllowed = required.containsAll(object.keySet())
                || java.util.Collections.disjoint(
                        object.keySet().stream().filter(key -> !required.contains(key)).toList(),
                        optional
                ) == false;
        boolean unknown = object.keySet().stream()
                .anyMatch(key -> !required.contains(key) && !optional.contains(key));
        boolean valid = hasRequired && !unknown;
        if (!valid) {
            diagnostics.add(diagnostic(
                    unknown ? ItemRpgGenerationRuleLoadResult.Code.UNKNOWN_FIELD
                            : ItemRpgGenerationRuleLoadResult.Code.INVALID_SHAPE,
                    resourceId,
                    path
            ));
        }
        return valid;
    }

    private static boolean checkFields(
            JsonObject object,
            Set<String> expected,
            String path,
            Identifier resourceId,
            List<ItemRpgGenerationRuleLoadResult.Diagnostic> diagnostics
    ) {
        if (object.keySet().equals(expected)) {
            return true;
        }
        boolean unknown = object.keySet().stream().anyMatch(field -> !expected.contains(field));
        diagnostics.add(diagnostic(
                unknown ? ItemRpgGenerationRuleLoadResult.Code.UNKNOWN_FIELD
                        : ItemRpgGenerationRuleLoadResult.Code.INVALID_SHAPE,
                resourceId,
                path
        ));
        return false;
    }

    private static Identifier ruleResourceId(Identifier resourceId) {
        String path = resourceId.getPath();
        if (!path.startsWith(RESOURCE_PREFIX) || !path.endsWith(JSON_SUFFIX)) {
            return null;
        }
        String rulePath = path.substring(RESOURCE_PREFIX.length(), path.length() - JSON_SUFFIX.length());
        if (rulePath.isBlank()) {
            return null;
        }
        try {
            return Identifier.fromNamespaceAndPath(resourceId.getNamespace(), rulePath);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static ItemRpgGenerationRuleLoadResult.Diagnostic diagnostic(
            ItemRpgGenerationRuleLoadResult.Code code,
            Identifier resourceId,
            String detail
    ) {
        return new ItemRpgGenerationRuleLoadResult.Diagnostic(code, resourceId, detail);
    }
}
