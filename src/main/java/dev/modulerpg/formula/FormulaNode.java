package dev.modulerpg.formula;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * Flat graph node used by a formula definition.
 *
 * <p>Using node IDs instead of recursively nested JSON makes cycles explicit
 * and lets the compiler enforce graph depth/node limits after decoding.</p>
 */
public record FormulaNode(
        Identifier id,
        FormulaNodeKind kind,
        Optional<FormulaValue> value,
        Optional<Identifier> input,
        Optional<FormulaValueType> inputType,
        Optional<FormulaOperation> operation,
        List<Identifier> operands,
        Optional<Identifier> stage
) {
    public static final Codec<FormulaNode> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("id").forGetter(FormulaNode::id),
            FormulaNodeKind.CODEC.fieldOf("type").forGetter(FormulaNode::kind),
            FormulaValue.CODEC.optionalFieldOf("value").forGetter(FormulaNode::value),
            Identifier.CODEC.optionalFieldOf("input").forGetter(FormulaNode::input),
            FormulaValueType.CODEC.optionalFieldOf("input_type").forGetter(FormulaNode::inputType),
            FormulaOperation.CODEC.optionalFieldOf("operation").forGetter(FormulaNode::operation),
            Identifier.CODEC.listOf().optionalFieldOf("operands", List.of()).forGetter(FormulaNode::operands),
            Identifier.CODEC.optionalFieldOf("stage").forGetter(FormulaNode::stage)
    ).apply(instance, FormulaNode::new));

    public FormulaNode {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        value = Objects.requireNonNull(value, "value");
        input = Objects.requireNonNull(input, "input");
        inputType = Objects.requireNonNull(inputType, "inputType");
        operation = Objects.requireNonNull(operation, "operation");
        operands = List.copyOf(Objects.requireNonNull(operands, "operands"));
        stage = Objects.requireNonNull(stage, "stage");
    }

    public static FormulaNode constant(Identifier id, FormulaValue value) {
        return new FormulaNode(id, FormulaNodeKind.CONSTANT, Optional.of(value),
                Optional.empty(), Optional.empty(), Optional.empty(), List.of(), Optional.empty());
    }

    public static FormulaNode input(
            Identifier id,
            Identifier inputId,
            FormulaValueType inputType
    ) {
        return new FormulaNode(id, FormulaNodeKind.INPUT, Optional.empty(),
                Optional.of(inputId), Optional.of(inputType), Optional.empty(), List.of(), Optional.empty());
    }

    public static FormulaNode operation(
            Identifier id,
            FormulaOperation operation,
            List<Identifier> operands
    ) {
        return new FormulaNode(id, FormulaNodeKind.OPERATION, Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.of(operation), operands, Optional.empty());
    }

    public static FormulaNode stage(
            Identifier id,
            Identifier stageId,
            Identifier inputNode
    ) {
        return new FormulaNode(id, FormulaNodeKind.STAGE, Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), List.of(inputNode), Optional.of(stageId));
    }
}
