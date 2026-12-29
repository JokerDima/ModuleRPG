package dev.modulerpg.data.definition;

import java.util.Objects;
import net.minecraft.resources.Identifier;

/** Stable, source-aware diagnostic emitted while loading one datapack definition resource. */
public record ItemDefinitionResourceDiagnostic(
        Code code,
        Identifier resourceId,
        RpgDefinitionId definitionId,
        String fieldPath
) {
    public enum Code {
        INVALID_JSON("definition_resource.invalid_json"),
        INVALID_SHAPE("definition_resource.invalid_shape"),
        UNKNOWN_FIELD("definition_resource.unknown_field"),
        RESOURCE_ID_MISMATCH("definition_resource.id_mismatch"),
        DUPLICATE_DEFINITION_ID("definition_resource.duplicate_id"),
        UNRESOLVED_ITEM_REFERENCE("definition_resource.unresolved_item_reference");

        private final String id;

        Code(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }
    }

    public ItemDefinitionResourceDiagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(resourceId, "resourceId");
        Objects.requireNonNull(fieldPath, "fieldPath");
    }
}
