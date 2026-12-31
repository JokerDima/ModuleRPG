package dev.modulerpg.data.instance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

/** Verifies the registered no-condition loot modifier JSON contract for NeoForge 26.4. */
final class ItemRpgSourceLootModifierCodecTest {
    @Test
    void modifierCodecAcceptsDefaultPriorityWithoutLootCondition() {
        JsonObject json = new JsonObject();
        json.addProperty("priority", 1000);

        ItemRpgSourceLootModifier modifier = ItemRpgSourceLootModifier.CODEC.codec()
                .parse(JsonOps.INSTANCE, json)
                .result()
                .orElseThrow();

        assertNotNull(modifier);
        assertEquals(1000, modifier.priority());
    }

    @Test
    void modifierCodecRejectsInvalidPriorityType() {
        JsonObject json = new JsonObject();
        json.addProperty("priority", "high");

        assertTrue(ItemRpgSourceLootModifier.CODEC.codec()
                .parse(JsonOps.INSTANCE, json).error().isPresent());
    }
}
