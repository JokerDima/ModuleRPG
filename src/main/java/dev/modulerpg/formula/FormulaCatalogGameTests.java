package dev.modulerpg.formula;

import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/** Runtime verification of the per-server formula snapshot publisher. */
final class FormulaCatalogGameTests {
    private FormulaCatalogGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_formula_catalog_snapshot_lkg",
            title = "M1 formula catalog snapshot and last-known-good",
            description = "Checks revisioned per-server publication and atomic retention after candidate build failure.",
            enabledByDefault = true
    )
    static void formulaCatalogSnapshotLkg(DynamicTest test) {
        test.onGameTest(helper -> {
            MinecraftServer server = helper.getLevel().getServer();
            FormulaCatalogSnapshot initial = FormulaCatalogSnapshotStore.get(server).orElseThrow(
                    () -> new AssertionError("Initial formula snapshot was not published")
            );
            helper.assertTrue(initial.revision() >= 1L,
                    "Server startup must publish the initial formula catalog snapshot");

            helper.assertTrue(initial.formulas().isEmpty(),
                    "No default gameplay formulas are registered by the core bootstrap");
            helper.assertTrue(initial.diagnostics().isEmpty(),
                    "An empty default formula catalog must publish without diagnostics");

            Identifier formulaId = Identifier.fromNamespaceAndPath("modulerpg", "gametest/constant_damage");
            FormulaDefinition definition = new FormulaDefinition(
                    formulaId,
                    FormulaValueType.DAMAGE,
                    Identifier.fromNamespaceAndPath("modulerpg", "root"),
                    List.of(FormulaNode.constant(
                            Identifier.fromNamespaceAndPath("modulerpg", "root"),
                            new FormulaValue(FormulaValueType.DAMAGE, 12.0)
                    ))
            );
            CompiledFormula compiled = FormulaEngine.compile(definition, Map.of())
                    .compiled()
                    .orElseThrow(() -> new AssertionError("GameTest formula fixture did not compile"));
            FormulaCatalogLoadResult candidate = new FormulaCatalogLoadResult(
                    Map.of(formulaId, compiled),
                    List.of()
            );

            FormulaCatalogSnapshot published = FormulaCatalogSnapshotStore.publishNext(server, candidate);
            helper.assertTrue(published.revision() == initial.revision() + 1L,
                    "Successful publication must advance exactly one revision");
            helper.assertTrue(published.find(formulaId).isPresent(),
                    "Published snapshot must expose its compiled formula");

            boolean failed = false;
            try {
                FormulaCatalogSnapshotStore.publishNext(server, () -> {
                    throw new IllegalStateException("Expected formula catalog candidate failure");
                });
            } catch (IllegalStateException expected) {
                failed = true;
            }

            FormulaCatalogSnapshot retained = FormulaCatalogSnapshotStore.get(server).orElseThrow();
            helper.assertTrue(failed, "Injected candidate failure must be observed");
            helper.assertTrue(retained == published,
                    "Failed candidate construction must retain the exact last-known-good snapshot");
            helper.assertTrue(retained.revision() == published.revision(),
                    "Failed candidate construction must not increment the revision");

            test.pass();
            helper.succeed();
        });
    }
}
