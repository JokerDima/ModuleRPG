package dev.modulerpg.data.tooltip;

/** The three presentation modes for an individualized ModuleRPG item tooltip. */
public enum ItemRpgTooltipMode {
    SUMMARY,
    DETAILED,
    VANILLA;

    /**
     * Resolves the active keyboard modifiers. Control takes precedence if both
     * Control and Alt are held, making the detailed view deterministic.
     */
    public static ItemRpgTooltipMode resolve(boolean controlDown, boolean altDown) {
        if (controlDown) {
            return DETAILED;
        }
        if (altDown) {
            return VANILLA;
        }
        return SUMMARY;
    }
}
