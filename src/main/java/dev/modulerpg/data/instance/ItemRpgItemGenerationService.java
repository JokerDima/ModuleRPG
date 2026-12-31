package dev.modulerpg.data.instance;

import dev.modulerpg.data.archetype.ItemRpgItemEligibility;
import dev.modulerpg.data.definition.ItemDefinitionCatalog;
import dev.modulerpg.data.definition.ItemRpgDefinitionResolver;
import dev.modulerpg.data.definition.RpgDefinitionId;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import java.util.function.ToDoubleFunction;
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

    /**
     * Prepares one RPG item using an exact configured non-craft source rule.
     * The caller supplies the source level (for example mob level or target-player
     * level); the rule supplies the item pool, chance, level offset and rarity weights.
     */
    public static Result prepareFromSource(
            ServerLevel level,
            ItemRpgGenerationSourceContext context,
            ItemRpgGenerationRuleCatalog ruleCatalog,
            ItemDefinitionCatalog definitionCatalog,
            RandomSource random
    ) {
        if (level == null) {
            return new Rejected(Reason.INVALID_SERVER_LEVEL);
        }
        if (!level.getServer().isSameThread()) {
            return new Rejected(Reason.NOT_SERVER_THREAD);
        }
        if (context == null || ruleCatalog == null || definitionCatalog == null || random == null) {
            return new Rejected(Reason.INVALID_SOURCE_CONTEXT);
        }

        ItemRpgGenerationRule rule = ruleCatalog.find(context.sourceKind(), context.sourceId()).orElse(null);
        if (rule == null) {
            return new Skipped(SkipReason.NO_SOURCE_RULE);
        }
        int sourceLevel = rule.itemLevel().fixedSourceLevel().orElse(context.sourceLevel());
        if (sourceLevel < 1) {
            return new Skipped(SkipReason.SOURCE_LEVEL_UNAVAILABLE);
        }
        if (random.nextDouble() >= rule.chance()) {
            return new Skipped(SkipReason.CHANCE_NOT_MET);
        }

        ItemRpgGenerationRule.Candidate candidate = chooseWeighted(
                rule.candidates(),
                ItemRpgGenerationRule.Candidate::weight,
                random
        );
        var item = BuiltInRegistries.ITEM.getOptional(candidate.item().value()).orElse(null);
        if (item == null) {
            return new Rejected(Reason.UNREGISTERED_CANDIDATE);
        }

        ItemStack baseStack = new ItemStack(item);
        if (!ItemRpgItemEligibility.isEligible(baseStack)) {
            return new Rejected(Reason.INELIGIBLE_CANDIDATE);
        }

        ItemRpgDefinitionResolver.Result resolution =
                ItemRpgDefinitionResolver.resolve(baseStack, definitionCatalog);
        if (resolution instanceof ItemRpgDefinitionResolver.Rejected rejected) {
            return new Rejected(mapResolutionReason(rejected.reason()));
        }
        RpgDefinitionId definitionId =
                ((ItemRpgDefinitionResolver.Resolved) resolution).definitionId();

        ItemRpgGenerationRule.ItemLevelPolicy levelPolicy = rule.itemLevel();
        int offsetWidth = (int) ((long) levelPolicy.sourceLevelOffsetMax()
                - levelPolicy.sourceLevelOffsetMin() + 1L);
        int offset = levelPolicy.sourceLevelOffsetMin() + random.nextInt(offsetWidth);
        long sourceAdjustedLevel = (long) sourceLevel + offset;
        int itemLevel = (int) Math.max(
                levelPolicy.minimumItemLevel(),
                Math.min(levelPolicy.maximumItemLevel(), sourceAdjustedLevel)
        );

        ItemRpgOrdinaryRarity rarity = chooseWeighted(
                rule.rarityWeights(),
                ItemRpgGenerationRule.RarityWeight::weight,
                random
        ).rarity();

        ItemRpgInstanceFactory.Result factoryResult = ItemRpgInstanceFactory.prepareNewInstance(
                level,
                baseStack,
                definitionId,
                ItemRpgInstanceState.atLevel(itemLevel, rarity)
        );
        if (factoryResult instanceof ItemRpgInstanceFactory.Rejected rejected) {
            return new Rejected(Reason.INSTANCE_FACTORY_REJECTED, rejected.reason());
        }
        ItemStack generated = ((ItemRpgInstanceFactory.Created) factoryResult).instance();
        return new Prepared(List.of(generated), definitionId);
    }

    private static <T> T chooseWeighted(
            List<T> values,
            ToDoubleFunction<T> weightFunction,
            RandomSource random
    ) {
        double total = values.stream().mapToDouble(weightFunction).sum();
        double selected = random.nextDouble() * total;
        for (T value : values) {
            selected -= weightFunction.applyAsDouble(value);
            if (selected < 0.0) {
                return value;
            }
        }
        return values.getLast();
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
        ALREADY_HAS_INSTANCE_DATA,
        NO_SOURCE_RULE,
        CHANCE_NOT_MET,
        SOURCE_LEVEL_UNAVAILABLE
    }

    public enum Reason {
        INVALID_SERVER_LEVEL,
        NOT_SERVER_THREAD,
        INVALID_SOURCE_CONTEXT,
        EMPTY_OUTPUT,
        DEFINITION_CATALOG_UNAVAILABLE,
        UNREGISTERED_CANDIDATE,
        INELIGIBLE_CANDIDATE,
        NOT_ELIGIBLE_GEAR,
        UNREGISTERED_ITEM,
        UNRESOLVED_DEFINITION,
        AMBIGUOUS_ITEM_DEFINITION,
        CONFLICTING_DEFINITION_DECLARATIONS,
        DEFINITION_ITEM_MISMATCH,
        INSTANCE_FACTORY_REJECTED
    }
}
