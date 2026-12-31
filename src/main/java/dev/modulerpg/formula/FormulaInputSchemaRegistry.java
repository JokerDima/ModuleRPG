package dev.modulerpg.formula;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;

/**
 * Core registry of typed formula inputs contributed by ModuleRPG and compatible modules.
 *
 * <p>The initial core registers no gameplay inputs. Modules may declare stable input IDs during
 * mod initialization. Re-registering an ID with the same type is idempotent; assigning a
 * different type to an existing ID is rejected. A reload captures one immutable schema snapshot.</p>
 */
public final class FormulaInputSchemaRegistry {
    private static final Map<Identifier, FormulaValueType> INPUTS = new TreeMap<>(
            Comparator.comparing(Identifier::toString)
    );

    private FormulaInputSchemaRegistry() {}

    public static synchronized void register(Identifier inputId, FormulaValueType valueType) {
        registerAll(Map.of(
                Objects.requireNonNull(inputId, "inputId"),
                Objects.requireNonNull(valueType, "valueType")
        ));
    }

    /**
     * Registers declarations atomically. No entries are added when any declaration conflicts
     * with an existing input type.
     */
    public static synchronized void registerAll(Map<Identifier, FormulaValueType> declarations) {
        Objects.requireNonNull(declarations, "declarations");
        Map<Identifier, FormulaValueType> candidate = new TreeMap<>(
                Comparator.comparing(Identifier::toString)
        );
        candidate.putAll(INPUTS);

        declarations.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Identifier::toString)))
                .forEach(entry -> {
                    Identifier inputId = Objects.requireNonNull(entry.getKey(), "input ID");
                    FormulaValueType valueType = Objects.requireNonNull(entry.getValue(), "input type");
                    FormulaValueType previous = candidate.putIfAbsent(inputId, valueType);
                    if (previous != null && previous != valueType) {
                        throw new IllegalArgumentException(
                                "Formula input " + inputId + " is already registered as "
                                        + previous.serializedName() + " and cannot be re-registered as "
                                        + valueType.serializedName()
                        );
                    }
                });

        INPUTS.clear();
        INPUTS.putAll(candidate);
    }

    /** Returns a sorted immutable schema view for one compilation pass. */
    public static synchronized Map<Identifier, FormulaValueType> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(INPUTS));
    }
}
