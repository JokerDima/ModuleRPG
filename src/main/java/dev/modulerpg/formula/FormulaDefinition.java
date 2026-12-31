package dev.modulerpg.formula;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/** Declarative formula graph and its declared output type. */
public record FormulaDefinition(
        Identifier id,
        FormulaValueType outputType,
        Identifier rootNode,
        List<FormulaNode> nodes
) {
    public static final Codec<FormulaDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("id").forGetter(FormulaDefinition::id),
            FormulaValueType.CODEC.fieldOf("output_type").forGetter(FormulaDefinition::outputType),
            Identifier.CODEC.fieldOf("root").forGetter(FormulaDefinition::rootNode),
            FormulaNode.CODEC.listOf().fieldOf("nodes").forGetter(FormulaDefinition::nodes)
    ).apply(instance, FormulaDefinition::new));

    public FormulaDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(outputType, "outputType");
        Objects.requireNonNull(rootNode, "rootNode");
        nodes = List.copyOf(Objects.requireNonNull(nodes, "nodes"));
    }
}
