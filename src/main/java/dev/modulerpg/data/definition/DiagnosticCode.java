package dev.modulerpg.data.definition;

/**
 * Stable machine-readable diagnostic identifiers. Do not localize these codes.
 */
public enum DiagnosticCode {
    DUPLICATE_DEFINITION_ID("definition.duplicate_id"),
    UNRESOLVED_ITEM_REFERENCE("definition.unresolved_item_reference");

    private final String code;

    DiagnosticCode(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
