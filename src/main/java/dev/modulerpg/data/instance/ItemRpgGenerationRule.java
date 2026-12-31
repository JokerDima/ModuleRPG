package dev.modulerpg.data.instance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.modulerpg.data.definition.RegistryObjectId;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.resources.Identifier;

/**
 * Data-driven rule for generating RPG gear from one exact non-craft source.
 *
 * <p>Every probability and weight is required in configuration. There are no
 * built-in random drop chances or rarity distributions.</p>
 */
public record ItemRpgGenerationRule(
        Identifier id,
        ItemRpgGenerationSourceKind sourceKind,
        Identifier sourceId,
        double chance,
        List<Candidate> candidates,
        ItemLevelPolicy itemLevel,
        List<RarityWeight> rarityWeights
) {
    private static final Codec<Double> PROBABILITY = Codec.DOUBLE.validate(value ->
            Double.isFinite(value) && value >= 0.0 && value <= 1.0
                    ? DataResult.success(value)
                    : DataResult.error(() -> "chance must be finite and between 0 and 1"));

    private static final Codec<Double> POSITIVE_WEIGHT = Codec.DOUBLE.validate(value ->
            Double.isFinite(value) && value > 0.0
                    ? DataResult.success(value)
                    : DataResult.error(() -> "weight must be finite and positive"));

    private static final Codec<List<Candidate>> CANDIDATES = Candidate.CODEC.listOf()
            .validate(values -> distinctBy(values, Candidate::item, "candidate items"));
    private static final Codec<List<RarityWeight>> RARITY_WEIGHTS = RarityWeight.CODEC.listOf()
            .validate(values -> distinctBy(values, RarityWeight::rarity, "rarity weights"));

    public static final Codec<ItemRpgGenerationRule> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Identifier.CODEC.fieldOf("id").forGetter(ItemRpgGenerationRule::id),
                    ItemRpgGenerationSourceKind.CODEC.fieldOf("source_kind")
                            .forGetter(ItemRpgGenerationRule::sourceKind),
                    Identifier.CODEC.fieldOf("source_id").forGetter(ItemRpgGenerationRule::sourceId),
                    PROBABILITY.fieldOf("chance").forGetter(ItemRpgGenerationRule::chance),
                    CANDIDATES.fieldOf("candidates").forGetter(ItemRpgGenerationRule::candidates),
                    ItemLevelPolicy.CODEC.fieldOf("item_level").forGetter(ItemRpgGenerationRule::itemLevel),
                    RARITY_WEIGHTS.fieldOf("rarity_weights").forGetter(ItemRpgGenerationRule::rarityWeights)
            ).apply(instance, ItemRpgGenerationRule::new)
    );

    public ItemRpgGenerationRule {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sourceKind, "sourceKind");
        Objects.requireNonNull(sourceId, "sourceId");
        if (!Double.isFinite(chance) || chance < 0.0 || chance > 1.0) {
            throw new IllegalArgumentException("chance must be finite and between 0 and 1");
        }
        candidates = List.copyOf(Objects.requireNonNull(candidates, "candidates"));
        if (candidates.isEmpty()) {
            throw new IllegalArgumentException("candidates must not be empty");
        }
        if (new HashSet<>(candidates.stream().map(Candidate::item).toList()).size() != candidates.size()) {
            throw new IllegalArgumentException("candidate items must not contain duplicates");
        }
        Objects.requireNonNull(itemLevel, "itemLevel");
        rarityWeights = List.copyOf(Objects.requireNonNull(rarityWeights, "rarityWeights"));
        if (rarityWeights.isEmpty()) {
            throw new IllegalArgumentException("rarityWeights must not be empty");
        }
        if (new HashSet<>(rarityWeights.stream().map(RarityWeight::rarity).toList()).size()
                != rarityWeights.size()) {
            throw new IllegalArgumentException("rarityWeights must not contain duplicate rarities");
        }
        validateTotalWeight(candidates.stream().mapToDouble(Candidate::weight).sum(), "candidate");
        validateTotalWeight(rarityWeights.stream().mapToDouble(RarityWeight::weight).sum(), "rarity");
    }

    public record Candidate(RegistryObjectId item, double weight) {
        public static final Codec<Candidate> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RegistryObjectId.CODEC.fieldOf("item").forGetter(Candidate::item),
                POSITIVE_WEIGHT.fieldOf("weight").forGetter(Candidate::weight)
        ).apply(instance, Candidate::new));

        public Candidate {
            Objects.requireNonNull(item, "item");
            if (!Double.isFinite(weight) || weight <= 0.0) {
                throw new IllegalArgumentException("candidate weight must be finite and positive");
            }
        }
    }

    public record RarityWeight(ItemRpgOrdinaryRarity rarity, double weight) {
        public static final Codec<RarityWeight> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemRpgOrdinaryRarity.CODEC.fieldOf("rarity").forGetter(RarityWeight::rarity),
                POSITIVE_WEIGHT.fieldOf("weight").forGetter(RarityWeight::weight)
        ).apply(instance, RarityWeight::new));

        public RarityWeight {
            Objects.requireNonNull(rarity, "rarity");
            if (!Double.isFinite(weight) || weight <= 0.0) {
                throw new IllegalArgumentException("rarity weight must be finite and positive");
            }
        }
    }

    public record ItemLevelPolicy(
            int minimumItemLevel,
            int maximumItemLevel,
            int sourceLevelOffsetMin,
            int sourceLevelOffsetMax,
            Optional<Integer> fixedSourceLevel
    ) {
        public static final Codec<ItemLevelPolicy> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Codec.intRange(1, Integer.MAX_VALUE).fieldOf("minimum")
                                .forGetter(ItemLevelPolicy::minimumItemLevel),
                        Codec.intRange(1, Integer.MAX_VALUE).fieldOf("maximum")
                                .forGetter(ItemLevelPolicy::maximumItemLevel),
                        Codec.INT.fieldOf("source_level_offset_min")
                                .forGetter(ItemLevelPolicy::sourceLevelOffsetMin),
                        Codec.INT.fieldOf("source_level_offset_max")
                                .forGetter(ItemLevelPolicy::sourceLevelOffsetMax),
                        Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("fixed_source_level")
                                .forGetter(ItemLevelPolicy::fixedSourceLevel)
                ).apply(instance, ItemLevelPolicy::new)
        );

        public ItemLevelPolicy(int minimumItemLevel, int maximumItemLevel,
                               int sourceLevelOffsetMin, int sourceLevelOffsetMax) {
            this(minimumItemLevel, maximumItemLevel, sourceLevelOffsetMin, sourceLevelOffsetMax, Optional.empty());
        }

        public ItemLevelPolicy {
            Objects.requireNonNull(fixedSourceLevel, "fixedSourceLevel");
            if (minimumItemLevel < 1 || maximumItemLevel < minimumItemLevel) {
                throw new IllegalArgumentException("item level bounds must satisfy 1 <= minimum <= maximum");
            }
            if (sourceLevelOffsetMax < sourceLevelOffsetMin) {
                throw new IllegalArgumentException("source level offsets must be ordered");
            }
            if (fixedSourceLevel.isPresent() && fixedSourceLevel.orElseThrow() < 1) {
                throw new IllegalArgumentException("fixed source level must be positive");
            }
            long offsetWidth = (long) sourceLevelOffsetMax - sourceLevelOffsetMin + 1L;
            if (offsetWidth > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("source level offset range is too wide");
            }
        }
    }

    private static <T, K> DataResult<List<T>> distinctBy(
            List<T> values,
            Function<T, K> keyFunction,
            String label
    ) {
        if (values.isEmpty()) {
            return DataResult.error(() -> label + " must not be empty");
        }
        if (new HashSet<>(values.stream().map(keyFunction).toList()).size() != values.size()) {
            return DataResult.error(() -> label + " must not contain duplicates");
        }
        return DataResult.success(List.copyOf(values));
    }

    private static void validateTotalWeight(double total, String label) {
        if (!Double.isFinite(total) || total <= 0.0) {
            throw new IllegalArgumentException(label + " weight total must be finite and positive");
        }
    }
}
