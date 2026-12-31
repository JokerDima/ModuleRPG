package dev.modulerpg.data.instance;

import dev.modulerpg.data.archetype.ItemRpgItemEligibility;
import dev.modulerpg.data.definition.ItemDefinitionCatalog;
import dev.modulerpg.data.definition.ItemRpgDefinitionResolver;
import dev.modulerpg.data.definition.RpgDefinitionId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * Server-authoritative preparation for source-aware RPG item generation.
 *
 * <p>This first slice implements the confirmed crafting baseline. Other
 * acquisition sources remain unchanged until an explicit source policy is
 * configured; they must never fall through to the crafting defaults.</p>
 */
public final class ItemRpgItemGenerationService {
    private ItemRpgItemGenerationService() {}

    /**
     * Prepares one count-one RPG instance for every unit in a crafted output.
     * The input stack is not mutated. The caller commits the returned instances.
     */
    public static Result prepareCrafted(
            ServerLevel level,
            ItemStack craftedOutput,
            ItemDefinitionCatalog definitionCatalog
    ) {
        if (level == null) {
            return new Rejected(Reason.INVALID_SERVER_LEVEL);
        }
        if (!level.getServer().isSameThread()) {
            return new Rejected(Reason.NOT_SERVER_THREAD);
        }
        if (craftedOutput == null || craftedOutput.isEmpty()) {
            return new Rejected(Reason.EMPTY_OUTPUT);
        }
        if (!ItemRpgItemEligibility.isEligible(craftedOutput)) {
            return new Skipped(SkipReason.NOT_ELIGIBLE_GEAR);
        }
        if (craftedOutput.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
                || craftedOutput.has(ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get())
                || craftedOutput.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())) {
            return new Skipped(SkipReason.ALREADY_HAS_INSTANCE_DATA);
        }
        if (definitionCatalog == null) {
            return new Rejected(Reason.DEFINITION_CATALOG_UNAVAILABLE);
        }

        ItemRpgDefinitionResolver.Result resolution =
                ItemRpgDefinitionResolver.resolve(craftedOutput, definitionCatalog);
        if (resolution instanceof ItemRpgDefinitionResolver.Rejected rejected) {
            return new Rejected(mapResolutionReason(rejected.reason()));
        }
        RpgDefinitionId definitionId =
                ((ItemRpgDefinitionResolver.Resolved) resolution).definitionId();

        int outputCount = craftedOutput.getCount();
        List<ItemStack> prepared = new ArrayList<>(outputCount);
        for (int index = 0; index < outputCount; index++) {
            ItemStack unit = craftedOutput.copyWithCount(1);
            ItemRpgInstanceFactory.Result factoryResult = ItemRpgInstanceFactory.prepareNewInstance(
                    level,
                    unit,
                    definitionId,
                    ItemRpgInstanceState.craftedBaseline()
            );
            if (factoryResult instanceof ItemRpgInstanceFactory.Rejected rejected) {
                return new Rejected(Reason.INSTANCE_FACTORY_REJECTED, rejected.reason());
            }
            prepared.add(((ItemRpgInstanceFactory.Created) factoryResult).instance());
        }

        return new Prepared(prepared, definitionId);
    }

    private static Reason mapResolutionReason(ItemRpgDefinitionResolver.Reason reason) {
        return switch (reason) {
            case EMPTY_STACK -> Reason.EMPTY_OUTPUT;
            case ITEM_NOT_ELIGIBLE -> Reason.NOT_ELIGIBLE_GEAR;
            case UNREGISTERED_ITEM -> Reason.UNREGISTERED_ITEM;
            case UNRESOLVED_DEFINITION -> Reason.UNRESOLVED_DEFINITION;
            case AMBIGUOUS_ITEM_DEFINITION -> Reason.AMBIGUOUS_ITEM_DEFINITION;
            case CONFLICTING_DEFINITION_DECLARATIONS -> Reason.CONFLICTING_DEFINITION_DECLARATIONS;
            case DEFINITION_ITEM_MISMATCH -> Reason.DEFINITION_ITEM_MISMATCH;
        };
    }

    public sealed interface Result permits Prepared, Skipped, Rejected {}

    public record Prepared(List<ItemStack> instances, RpgDefinitionId definitionId) implements Result {
        public Prepared {
            instances = List.copyOf(Objects.requireNonNull(instances, "instances"));
            if (instances.isEmpty()) {
                throw new IllegalArgumentException("instances must not be empty");
            }
            Objects.requireNonNull(definitionId, "definitionId");
            if (instances.stream().anyMatch(stack -> !ItemRpgInstanceFactory.isValidIndividualizedStack(stack))) {
                throw new IllegalArgumentException("Every generated stack must be a valid count-one RPG instance");
            }
        }
    }

    public record Skipped(SkipReason reason) implements Result {
        public Skipped {
            Objects.requireNonNull(reason, "reason");
        }
    }

    public record Rejected(Reason reason, ItemRpgInstanceFactory.Reason factoryReason) implements Result {
        public Rejected(Reason reason) {
            this(reason, null);
        }

        public Rejected {
            Objects.requireNonNull(reason, "reason");
        }
    }

    public enum SkipReason {
        NOT_ELIGIBLE_GEAR,
        ALREADY_HAS_INSTANCE_DATA
    }

    public enum Reason {
        INVALID_SERVER_LEVEL,
        NOT_SERVER_THREAD,
        EMPTY_OUTPUT,
        DEFINITION_CATALOG_UNAVAILABLE,
        NOT_ELIGIBLE_GEAR,
        UNREGISTERED_ITEM,
        UNRESOLVED_DEFINITION,
        AMBIGUOUS_ITEM_DEFINITION,
        CONFLICTING_DEFINITION_DECLARATIONS,
        DEFINITION_ITEM_MISMATCH,
        INSTANCE_FACTORY_REJECTED
    }
}
