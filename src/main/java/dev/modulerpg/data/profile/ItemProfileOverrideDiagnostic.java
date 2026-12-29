package dev.modulerpg.data.profile;

import java.util.Objects;
import net.minecraft.resources.Identifier;

/** Stable, machine-readable diagnostic emitted while loading world item-profile overrides. */
public record ItemProfileOverrideDiagnostic(
        Code code,
        Severity severity,
        Identifier itemId,
        String fieldPath
) {
    public ItemProfileOverrideDiagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(fieldPath, "fieldPath");
    }

    public enum Severity {
        WARNING,
        ERROR
    }

    public enum Code {
        INVALID_ITEM_ID,
        MISSING_BASE_PROFILE,
        UNKNOWN_FIELD,
        NULL_VALUE,
        INVALID_VALUE,
        EMPTY_PATCH
    }
}
