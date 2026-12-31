package dev.modulerpg.formula;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;

/** Pure formula resource decoding, ID validation and typed compilation. */
public final class FormulaCatalogLoader {
    private static final String RESOURCE_PREFIX = "formulas/";
    private static final String JSON_SUFFIX = ".json";
    private static final Set<String> ROOT_FIELDS = Set.of("id", "output_type", "root", "nodes");
    private static final Map<String, Set<String>> NODE_FIELDS = Map.of(
            "constant", Set.of("id", "type", "value"),
            "input", Set.of("id", "type", "input", "input_type"),
            "operation", Set.of("id", "type", "operation", "operands"),
            "stage", Set.of("id", "type", "stage", "operands")
    );

    private FormulaCatalogLoader() {}

    public static FormulaCatalogLoadResult load(
            Map<Identifier, JsonElement> resources,
            List<FormulaResourceDiagnostic> initialDiagnostics,
            Map<Identifier, FormulaValueType> inputTypes
    ) {
        Objects.requireNonNull(resources, "resources");
        Objects.requireNonNull(initialDiagnostics, "initialDiagnostics");
        Objects.requireNonNull(inputTypes, "inputTypes");

        List<FormulaResourceDiagnostic> diagnostics = new ArrayList<>(initialDiagnostics);
        Map<Identifier, FormulaDefinition> decodedByResource = new TreeMap<>(
                Comparator.comparing(Identifier::toString)
        );
        resources.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Identifier::toString)))
                .forEach(entry -> decodeResource(
                        entry.getKey(),
                        entry.getValue(),
                        decodedByResource,
                        diagnostics
                ));

        Map<Identifier, List<Identifier>> resourceIdsByFormula = new HashMap<>();
        decodedByResource.forEach((resourceId, definition) ->
                resourceIdsByFormula.computeIfAbsent(definition.id(), ignored -> new ArrayList<>())
                        .add(resourceId));

        Set<Identifier> duplicateIds = new HashSet<>();
        resourceIdsByFormula.forEach((formulaId, resourceIds) -> {
            if (resourceIds.size() > 1) {
                duplicateIds.add(formulaId);
                resourceIds.stream().sorted(Comparator.comparing(Identifier::toString)).forEach(resourceId ->
                        diagnostics.add(diagnostic(
                                FormulaResourceDiagnostic.Code.DUPLICATE_FORMULA_ID,
                                resourceId,
                                formulaId,
                                "id",
                                "Formula ID is declared by more than one resource"
                        )));
            }
        });

        Map<Identifier, CompiledFormula> compiled = new LinkedHashMap<>();
        decodedByResource.forEach((resourceId, definition) -> {
            if (duplicateIds.contains(definition.id())) {
                return;
            }

            FormulaCompilationResult result = FormulaEngine.compile(definition, inputTypes);
            if (!result.successful()) {
                result.diagnostics().forEach(problem -> diagnostics.add(diagnostic(
                        FormulaResourceDiagnostic.Code.COMPILATION_FAILED,
                        resourceId,
                        definition.id(),
                        problem.path(),
                        problem.code().name() + ": " + problem.detail()
                )));
                return;
            }

            compiled.put(definition.id(), result.compiled().orElseThrow());
        });

        return new FormulaCatalogLoadResult(compiled, diagnostics);
    }

    private static void decodeResource(
            Identifier resourceId,
            JsonElement json,
            Map<Identifier, FormulaDefinition> decoded,
            List<FormulaResourceDiagnostic> diagnostics
    ) {
        if (json == null || !json.isJsonObject()) {
            diagnostics.add(diagnostic(
                    FormulaResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId,
                    null,
                    "",
                    "Formula resource root must be a JSON object"
            ));
            return;
        }

        JsonObject object = json.getAsJsonObject();
        if (!hasExactFields(object, ROOT_FIELDS)) {
            diagnostics.add(diagnostic(
                    containsUnknownFields(object, ROOT_FIELDS)
                            ? FormulaResourceDiagnostic.Code.UNKNOWN_FIELD
                            : FormulaResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId,
                    null,
                    "",
                    "Formula resource must contain exactly " + ROOT_FIELDS
            ));
            return;
        }

        JsonElement nodesElement = object.get("nodes");
        if (nodesElement == null || !nodesElement.isJsonArray()) {
            diagnostics.add(diagnostic(
                    FormulaResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId,
                    null,
                    "nodes",
                    "Formula nodes must be a JSON array"
            ));
            return;
        }

        for (int index = 0; index < nodesElement.getAsJsonArray().size(); index++) {
            JsonElement nodeElement = nodesElement.getAsJsonArray().get(index);
            if (!nodeElement.isJsonObject()) {
                diagnostics.add(diagnostic(
                        FormulaResourceDiagnostic.Code.INVALID_SHAPE,
                        resourceId,
                        null,
                        "nodes[" + index + "]",
                        "Formula node must be a JSON object"
                ));
                return;
            }

            JsonObject node = nodeElement.getAsJsonObject();
            JsonElement kindElement = node.get("type");
            if (kindElement == null || !kindElement.isJsonPrimitive()
                    || !kindElement.getAsJsonPrimitive().isString()) {
                diagnostics.add(diagnostic(
                        FormulaResourceDiagnostic.Code.INVALID_SHAPE,
                        resourceId,
                        null,
                        "nodes[" + index + "].type",
                        "Formula node type must be a string"
                ));
                return;
            }

            Set<String> expectedFields = NODE_FIELDS.get(kindElement.getAsString());
            if (expectedFields == null) {
                diagnostics.add(diagnostic(
                        FormulaResourceDiagnostic.Code.INVALID_SHAPE,
                        resourceId,
                        null,
                        "nodes[" + index + "].type",
                        "Unknown formula node type '" + kindElement.getAsString() + "'"
                ));
                return;
            }

            if (!hasExactFields(node, expectedFields)) {
                diagnostics.add(diagnostic(
                        containsUnknownFields(node, expectedFields)
                                ? FormulaResourceDiagnostic.Code.UNKNOWN_FIELD
                                : FormulaResourceDiagnostic.Code.INVALID_SHAPE,
                        resourceId,
                        null,
                        "nodes[" + index + "]",
                        "Node of type '" + kindElement.getAsString()
                                + "' must contain exactly " + expectedFields
                ));
                return;
            }

            if ("constant".equals(kindElement.getAsString())) {
                JsonElement valueElement = node.get("value");
                Set<String> valueFields = Set.of("value_type", "value");
                if (valueElement == null || !valueElement.isJsonObject()
                        || !hasExactFields(valueElement.getAsJsonObject(), valueFields)) {
                    diagnostics.add(diagnostic(
                            valueElement != null && valueElement.isJsonObject()
                                    && containsUnknownFields(valueElement.getAsJsonObject(), valueFields)
                                    ? FormulaResourceDiagnostic.Code.UNKNOWN_FIELD
                                    : FormulaResourceDiagnostic.Code.INVALID_SHAPE,
                            resourceId,
                            null,
                            "nodes[" + index + "].value",
                            "Constant value must contain exactly " + valueFields
                    ));
                    return;
                }
            }
        }

        final FormulaDefinition definition;
        try {
            definition = FormulaDefinition.CODEC.parse(JsonOps.INSTANCE, json)
                    .result()
                    .orElse(null);
        } catch (RuntimeException exception) {
            diagnostics.add(diagnostic(
                    FormulaResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId,
                    null,
                    "",
                    "Formula definition could not be decoded"
            ));
            return;
        }

        if (definition == null) {
            diagnostics.add(diagnostic(
                    FormulaResourceDiagnostic.Code.INVALID_SHAPE,
                    resourceId,
                    null,
                    "",
                    "Formula definition could not be decoded"
            ));
            return;
        }

        Identifier expectedId = formulaIdForResource(resourceId);
        if (expectedId == null || !expectedId.equals(definition.id())) {
            diagnostics.add(diagnostic(
                    FormulaResourceDiagnostic.Code.RESOURCE_ID_MISMATCH,
                    resourceId,
                    definition.id(),
                    "id",
                    "Formula ID must match its data/<namespace>/formulas/<path>.json resource path"
            ));
            return;
        }

        decoded.put(resourceId, definition);
    }

    private static Identifier formulaIdForResource(Identifier resourceId) {
        String path = resourceId.getPath();
        if (!path.startsWith(RESOURCE_PREFIX) || !path.endsWith(JSON_SUFFIX)) {
            return null;
        }
        String formulaPath = path.substring(
                RESOURCE_PREFIX.length(),
                path.length() - JSON_SUFFIX.length()
        );
        if (formulaPath.isBlank()) {
            return null;
        }
        try {
            return Identifier.fromNamespaceAndPath(resourceId.getNamespace(), formulaPath);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static boolean hasExactFields(JsonObject object, Set<String> expected) {
        return object.keySet().equals(expected);
    }

    private static boolean containsUnknownFields(JsonObject object, Set<String> expected) {
        return object.keySet().stream().anyMatch(field -> !expected.contains(field));
    }

    private static FormulaResourceDiagnostic diagnostic(
            FormulaResourceDiagnostic.Code code,
            Identifier resourceId,
            Identifier formulaId,
            String path,
            String detail
    ) {
        return new FormulaResourceDiagnostic(
                code,
                resourceId,
                Optional.ofNullable(formulaId),
                path,
                detail
        );
    }
}
