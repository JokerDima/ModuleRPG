package dev.modulerpg.formula;

import java.util.List;
import java.util.Objects;

/** Evaluation success or a bounded, structured failure with the partial trace. */
public sealed interface FormulaEvaluationResult
        permits FormulaEvaluationResult.Success, FormulaEvaluationResult.Failure {

    List<FormulaTraceEntry> trace();

    record Success(
            FormulaValue value,
            List<FormulaTraceEntry> trace
    ) implements FormulaEvaluationResult {
        public Success {
            Objects.requireNonNull(value, "value");
            trace = List.copyOf(Objects.requireNonNull(trace, "trace"));
        }
    }

    record Failure(
            FormulaDiagnostic diagnostic,
            List<FormulaTraceEntry> trace
    ) implements FormulaEvaluationResult {
        public Failure {
            Objects.requireNonNull(diagnostic, "diagnostic");
            trace = List.copyOf(Objects.requireNonNull(trace, "trace"));
        }
    }
}
