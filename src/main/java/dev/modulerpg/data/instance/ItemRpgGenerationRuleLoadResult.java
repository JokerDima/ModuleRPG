package dev.modulerpg.data.instance;

import java.util.List;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/** Immutable result of decoding and validating the active generation-rule resources. */
public record ItemRpgGenerationRuleLoadResult(
        ItemRpgGenerationRuleCatalog catalog,
        List<Diagnostic> diagnostics
) {
    public ItemRpgGenerationRuleLoadResult {
        Objects.requireNonNull(catalog, "catalog");
        diagnostics = List.copyOf(Objects.requireNonNull(diagnostics, "diagnostics"));
    }

    public static ItemRpgGenerationRuleLoadResult empty() {
        return new ItemRpgGenerationRuleLoadResult(ItemRpgGenerationRuleCatalog.empty(), List.of());
    }

    public record Diagnostic(Code code, Identifier resourceId, String detail) {
        public Diagnostic {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(resourceId, "resourceId");
            detail = detail == null ? "" : detail;
        }
    }

    public enum Code {
        INVALID_JSON,
        INVALID_SHAPE,
        UNKNOWN_FIELD,
        RESOURCE_ID_MISMATCH,
        UNRESOLVED_ITEM,
        DUPLICATE_SOURCE_RULE
    }
}
