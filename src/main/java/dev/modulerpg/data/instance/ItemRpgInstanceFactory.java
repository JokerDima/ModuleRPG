package dev.modulerpg.data.instance;

import dev.modulerpg.data.definition.ItemRpgDefinition;
import dev.modulerpg.data.archetype.ItemRpgItemEligibility;
import java.util.Objects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * Server-authoritative preparation of individualized ItemStacks.
 *
 * <p>The methods prepare detached stacks only. The caller must commit the new
 * instance and its source remainder through the appropriate inventory/world
 * transaction before exposing the result.</p>
 *
 * <p>This first runtime slice establishes per-stack identity, definition
 * linkage and the count-one/no-merge invariant. Persistent world registry
 * claims, duplicate claimant detection and retirement are deliberately not
 * represented as complete by this factory.</p>
 */
public final class ItemRpgInstanceFactory {
    private ItemRpgInstanceFactory() {}

    /**
     * Prepares one new individualized instance from a non-individualized source
     * stack using an already validated active Item Definition.
     *
     * <p>The source is never mutated. If it contains more than one item, the
     * returned remainder contains the untouched units. The created instance
     * receives a new UUIDv7, the definition ID and a per-stack max size of 1.</p>
     */
    public static Result prepareNewInstance(
            ServerLevel level,
            ItemStack source,
            ItemRpgDefinition definition
    ) {
        if (definition == null) {
            return new Rejected(Reason.INVALID_DEFINITION);
        }
        if (source == null || source.isEmpty()) {
            return new Rejected(Reason.EMPTY_SOURCE);
        }
        var sourceItemId = BuiltInRegistries.ITEM.getKey(source.getItem());
        if (sourceItemId == null || !definition.item().value().equals(sourceItemId)) {
            return new Rejected(Reason.DEFINITION_ITEM_MISMATCH);
        }
        return prepareNewInstance(
                level,
                source,
                definition.id(),
                ItemRpgInstanceState.craftedBaseline()
        );
    }

    /**
     * Prepares one count-one instance from an explicitly resolved RPG Definition ID.
     * The caller supplies the initial state so source-specific generation policies
     * can share this factory without duplicating identity creation.
     */
    public static Result prepareNewInstance(
            ServerLevel level,
            ItemStack source,
            dev.modulerpg.data.definition.RpgDefinitionId definitionId,
            ItemRpgInstanceState initialState
    ) {
        Reason contextFailure = validateServerContext(level);
        if (contextFailure != null) {
            return new Rejected(contextFailure);
        }
        if (source == null || source.isEmpty()) {
            return new Rejected(Reason.EMPTY_SOURCE);
        }
        if (definitionId == null || initialState == null) {
            return new Rejected(Reason.INVALID_DEFINITION);
        }

        var instanceIdComponent = ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get();
        var definitionIdComponent = ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get();
        boolean hasInstanceId = source.has(instanceIdComponent);
        boolean hasDefinitionId = source.has(definitionIdComponent);
        if (hasInstanceId && hasDefinitionId) {
            return new Rejected(Reason.ALREADY_INDIVIDUALIZED);
        }
        if (hasInstanceId || hasDefinitionId) {
            return new Rejected(Reason.INCOMPLETE_IDENTITY);
        }
        if (source.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())) {
            return new Rejected(Reason.LEGACY_STATE_WITHOUT_IDENTITY);
        }
        if (source.getCount() > source.getMaxStackSize()) {
            return new Rejected(Reason.SOURCE_COUNT_EXCEEDS_MAXIMUM);
        }
        if (!ItemRpgItemEligibility.isEligible(source)) {
            return new Rejected(Reason.ITEM_NOT_RPG_EQUIPMENT);
        }

        ItemStack instance = source.copyWithCount(1);
        ItemRpgInstanceId instanceId = ItemRpgInstanceId.create();
        instance.set(instanceIdComponent, instanceId);
        instance.set(definitionIdComponent, definitionId);
        instance.set(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(), initialState);
        instance.set(DataComponents.MAX_STACK_SIZE, 1);

        ItemStack remainder = ItemStack.EMPTY;
        if (source.getCount() > 1) {
            remainder = source.copy();
            remainder.shrink(1);
        }

        return new Created(instance, remainder, instanceId);
    }

    /**
     * Prepares an intentional clone of an existing individualized instance.
     *
     * <p>Unlike ItemStack.copy(), this operation creates a new logical item:
     * all current item data is copied, but a fresh UUIDv7 replaces the source
     * identity. The source stack is not modified.</p>
     */
    public static Result prepareIntentionalClone(ServerLevel level, ItemStack source) {
        Reason contextFailure = validateServerContext(level);
        if (contextFailure != null) {
            return new Rejected(contextFailure);
        }
        if (source == null || source.isEmpty()) {
            return new Rejected(Reason.EMPTY_SOURCE);
        }

        var instanceIdComponent = ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get();
        var definitionIdComponent = ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get();
        boolean hasInstanceId = source.has(instanceIdComponent);
        boolean hasDefinitionId = source.has(definitionIdComponent);
        if (!hasInstanceId && !hasDefinitionId) {
            return new Rejected(Reason.NOT_INDIVIDUALIZED);
        }
        if (!hasInstanceId || !hasDefinitionId) {
            return new Rejected(Reason.INCOMPLETE_IDENTITY);
        }
        if (source.getCount() != 1 || source.getMaxStackSize() != 1) {
            return new Rejected(Reason.INVALID_INSTANCE_STACK);
        }
        if (!ItemRpgItemEligibility.isEligible(source)) {
            return new Rejected(Reason.ITEM_NOT_RPG_EQUIPMENT);
        }

        ItemRpgInstanceId sourceId = source.get(instanceIdComponent);
        ItemRpgInstanceId cloneId = ItemRpgInstanceId.create();
        while (cloneId.equals(sourceId)) {
            cloneId = ItemRpgInstanceId.create();
        }

        ItemStack clone = source.copyWithCount(1);
        clone.set(instanceIdComponent, cloneId);
        clone.set(DataComponents.MAX_STACK_SIZE, 1);
        return new Cloned(clone, sourceId, cloneId);
    }

    /** True only when the stack has a complete identity and obeys the count-one invariant. */
    public static boolean isValidIndividualizedStack(ItemStack stack) {
        return stack != null
                && !stack.isEmpty()
                && stack.getCount() == 1
                && stack.getMaxStackSize() == 1
                && stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
                && stack.has(ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get())
                && ItemRpgItemEligibility.isEligible(stack);
    }

    private static Reason validateServerContext(ServerLevel level) {
        if (level == null) {
            return Reason.INVALID_SERVER_LEVEL;
        }
        return level.getServer().isSameThread() ? null : Reason.NOT_SERVER_THREAD;
    }

    public sealed interface Result permits Created, Cloned, Rejected {}

    /** Prepared new instance and the unmodified remainder of its source stack. */
    public record Created(
            ItemStack instance,
            ItemStack remainder,
            ItemRpgInstanceId instanceId
    ) implements Result {
        public Created {
            Objects.requireNonNull(instance, "instance");
            Objects.requireNonNull(remainder, "remainder");
            Objects.requireNonNull(instanceId, "instanceId");
        }
    }

    /** Prepared intentional clone; sourceId and instanceId are distinct identities. */
    public record Cloned(
            ItemStack instance,
            ItemRpgInstanceId sourceId,
            ItemRpgInstanceId instanceId
    ) implements Result {
        public Cloned {
            Objects.requireNonNull(instance, "instance");
            Objects.requireNonNull(sourceId, "sourceId");
            Objects.requireNonNull(instanceId, "instanceId");
        }
    }

    public record Rejected(Reason reason) implements Result {
        public Rejected {
            Objects.requireNonNull(reason, "reason");
        }
    }

    public enum Reason {
        INVALID_SERVER_LEVEL,
        NOT_SERVER_THREAD,
        EMPTY_SOURCE,
        INVALID_DEFINITION,
        DEFINITION_ITEM_MISMATCH,
        ALREADY_INDIVIDUALIZED,
        INCOMPLETE_IDENTITY,
        LEGACY_STATE_WITHOUT_IDENTITY,
        SOURCE_COUNT_EXCEEDS_MAXIMUM,
        NOT_INDIVIDUALIZED,
        INVALID_INSTANCE_STACK,
        ITEM_NOT_RPG_EQUIPMENT
    }
}
