package dev.modulerpg.data.definition;

import dev.modulerpg.data.archetype.ItemRpgItemEligibility;
import dev.modulerpg.data.profile.ItemRpgDataMaps;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * Resolves the RPG Definition identity explicitly declared for a base item.
 *
 * <p>Resolution never manufactures an ID from a Minecraft registry ID.
 * Definitions can be declared by an item_definition Data Map or by exactly
 * one matching entry in the server's Item Definition catalog. Conflicting or
 * ambiguous declarations are rejected.</p>
 */
public final class ItemRpgDefinitionResolver {
    private ItemRpgDefinitionResolver() {}

    public static Result resolve(ItemStack stack, ItemDefinitionCatalog catalog) {
        if (stack == null || stack.isEmpty()) {
            return new Rejected(Reason.EMPTY_STACK);
        }
        if (!ItemRpgItemEligibility.isEligible(stack)) {
            return new Rejected(Reason.ITEM_NOT_ELIGIBLE);
        }
        Objects.requireNonNull(catalog, "catalog");

        var itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (itemId == null) {
            return new Rejected(Reason.UNREGISTERED_ITEM);
        }

        List<ItemRpgDefinition> matchingDefinitions = catalog.definitions().values().stream()
                .filter(definition -> definition.item().value().equals(itemId))
                .toList();
        if (matchingDefinitions.size() > 1) {
            return new Rejected(Reason.AMBIGUOUS_ITEM_DEFINITION);
        }

        RpgDefinitionId mappedId = stack.getItem().builtInRegistryHolder()
                .getData(ItemRpgDataMaps.ITEM_DEFINITION);
        if (matchingDefinitions.size() == 1) {
            RpgDefinitionId catalogId = matchingDefinitions.getFirst().id();
            if (mappedId != null && !mappedId.equals(catalogId)) {
                return new Rejected(Reason.CONFLICTING_DEFINITION_DECLARATIONS);
            }
            return new Resolved(catalogId);
        }

        if (mappedId == null) {
            return new Rejected(Reason.UNRESOLVED_DEFINITION);
        }

        ItemRpgDefinition referencedDefinition = catalog.definitions().get(mappedId);
        if (referencedDefinition != null && !referencedDefinition.item().value().equals(itemId)) {
            return new Rejected(Reason.DEFINITION_ITEM_MISMATCH);
        }
        return new Resolved(mappedId);
    }

    public sealed interface Result permits Resolved, Rejected {}

    public record Resolved(RpgDefinitionId definitionId) implements Result {
        public Resolved {
            Objects.requireNonNull(definitionId, "definitionId");
        }
    }

    public record Rejected(Reason reason) implements Result {
        public Rejected {
            Objects.requireNonNull(reason, "reason");
        }
    }

    public enum Reason {
        EMPTY_STACK,
        ITEM_NOT_ELIGIBLE,
        UNREGISTERED_ITEM,
        UNRESOLVED_DEFINITION,
        AMBIGUOUS_ITEM_DEFINITION,
        CONFLICTING_DEFINITION_DECLARATIONS,
        DEFINITION_ITEM_MISMATCH
    }
}
