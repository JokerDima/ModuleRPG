package dev.modulerpg.data.definition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class DefinitionIdCodecTest {
    @Test
    void definitionAndRegistryIdsRoundTripIndependently() {
        Identifier value = Identifier.fromNamespaceAndPath("example", "long_sword");

        RpgDefinitionId definitionId = new RpgDefinitionId(value);
        RegistryObjectId registryObjectId = new RegistryObjectId(value);

        assertEquals(definitionId, RpgDefinitionId.CODEC.parse(JsonOps.INSTANCE,
                JsonOps.INSTANCE.createString("example:long_sword")).result().orElseThrow());
        assertEquals(registryObjectId, RegistryObjectId.CODEC.parse(JsonOps.INSTANCE,
                JsonOps.INSTANCE.createString("example:long_sword")).result().orElseThrow());

        assertNotEquals(definitionId.getClass(), registryObjectId.getClass());
        assertEquals("example:long_sword", definitionId.toString());
        assertEquals("example:long_sword", registryObjectId.toString());
    }
}
