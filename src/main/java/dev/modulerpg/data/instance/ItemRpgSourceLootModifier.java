package dev.modulerpg.data.instance;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.Holder;
import dev.modulerpg.data.definition.ItemDefinitionReloadListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Connects exact loot-table and entity-drop source rules to the common generator.
 *
 * <p>Loot contexts do not currently expose ModuleRPG character/creature levels.
 * The modifier therefore passes sourceLevel=0 (unavailable). A rule must declare
 * fixed_source_level until a real RPG level resolver is available; vanilla XP
 * levels and mob attributes are intentionally not treated as RPG levels.</p>
 */
public final class ItemRpgSourceLootModifier extends LootModifier {
    @FunctionalInterface
    interface GameTestObserver {
        void afterApply(
                ItemRpgGenerationSourceContext sourceContext,
                java.util.List<ItemStack> originalLoot,
                java.util.List<ItemStack> modifiedLoot
        );
    }

    private static volatile GameTestObserver gameTestObserver;

    /** Package-private observer seam for verifying one actual modifier invocation in GameTests. */
    static GameTestObserver swapGameTestObserver(GameTestObserver replacement) {
        GameTestObserver previous = gameTestObserver;
        gameTestObserver = replacement;
        return previous;
    }

    public static final MapCodec<ItemRpgSourceLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance ->
            LootModifier.codecStart(instance).apply(instance, ItemRpgSourceLootModifier::new)
    );

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(
                    NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
                    dev.modulerpg.ModuleRPG.MODID
            );

    public static final java.util.function.Supplier<MapCodec<ItemRpgSourceLootModifier>> REGISTERED_CODEC =
            SERIALIZERS.register("item_generation", () -> CODEC);

    private ItemRpgSourceLootModifier(
            Optional<Holder<LootItemCondition>> condition,
            int priority
    ) {
        super(condition, priority);
    }

    public static void register(net.neoforged.bus.api.IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(
            ObjectArrayList<ItemStack> generatedLoot,
            LootContext lootContext
    ) {
        ServerLevel level = lootContext.getLevel();
        if (!level.getServer().isSameThread()) {
            return generatedLoot;
        }

        GameTestObserver observer = gameTestObserver;
        java.util.List<ItemStack> originalLoot = observer == null ? java.util.List.of()
                : generatedLoot.stream().map(ItemStack::copy).toList();

        ItemRpgGenerationRuleLoadResult ruleResult = ItemRpgGenerationRuleReloadListener.getResult(
                level.getServer().getServerResources().managers()
        );
        ItemRpgGenerationRuleCatalog rules = ruleResult.catalog();
        ItemRpgGenerationSourceContext sourceContext = resolveSource(lootContext, rules);
        if (sourceContext == null) {
            return generatedLoot;
        }

        ItemRpgItemGenerationService.Result result = ItemRpgItemGenerationService.prepareFromSource(
                level,
                sourceContext,
                rules,
                ItemDefinitionReloadListener.getResult(level.getServer().getServerResources().managers())
                        .catalog(),
                lootContext.getRandom()
        );

        if (result instanceof ItemRpgItemGenerationService.Prepared prepared) {
            generatedLoot.addAll(prepared.instances());
        } else if (result instanceof ItemRpgItemGenerationService.Rejected rejected) {
            dev.modulerpg.ModuleRPG.LOGGER.debug(
                    "[ModuleRPG] Loot source {}:{} did not create an RPG item: {}",
                    sourceContext.sourceKind().serializedName(),
                    sourceContext.sourceId(),
                    rejected.reason()
            );
        }
        if (observer != null) {
            observer.afterApply(
                    sourceContext,
                    originalLoot,
                    generatedLoot.stream().map(ItemStack::copy).toList()
            );
        }
        return generatedLoot;
    }

    private static ItemRpgGenerationSourceContext resolveSource(
            LootContext lootContext,
            ItemRpgGenerationRuleCatalog rules
    ) {
        Entity sourceEntity = lootContext.getOptional(LootContextParams.THIS_ENTITY);
        if (sourceEntity != null) {
            Identifier entityTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(sourceEntity.getType());
            if (entityTypeId != null && rules.find(ItemRpgGenerationSourceKind.ENTITY_DROP, entityTypeId)
                    .isPresent()) {
                return new ItemRpgGenerationSourceContext(
                        ItemRpgGenerationSourceKind.ENTITY_DROP,
                        entityTypeId,
                        0
                );
            }
        }

        Identifier lootTableId = lootContext.getQueriedLootTableId();
        if (lootTableId != null
                && rules.find(ItemRpgGenerationSourceKind.LOOT_TABLE, lootTableId).isPresent()) {
            return new ItemRpgGenerationSourceContext(
                    ItemRpgGenerationSourceKind.LOOT_TABLE,
                    lootTableId,
                    0
            );
        }
        return null;
    }
}
