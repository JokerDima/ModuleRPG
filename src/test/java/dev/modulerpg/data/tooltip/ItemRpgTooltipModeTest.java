package dev.modulerpg.data.tooltip;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ItemRpgTooltipModeTest {
    @Test
    void defaultsToConciseRpgSummary() {
        assertEquals(ItemRpgTooltipMode.SUMMARY, ItemRpgTooltipMode.resolve(false, false));
    }

    @Test
    void controlSelectsDetailedBreakdown() {
        assertEquals(ItemRpgTooltipMode.DETAILED, ItemRpgTooltipMode.resolve(true, false));
    }

    @Test
    void altSelectsVanillaTooltip() {
        assertEquals(ItemRpgTooltipMode.VANILLA, ItemRpgTooltipMode.resolve(false, true));
    }

    @Test
    void controlTakesPrecedenceWhenBothModifiersAreHeld() {
        assertEquals(ItemRpgTooltipMode.DETAILED, ItemRpgTooltipMode.resolve(true, true));
    }
}
