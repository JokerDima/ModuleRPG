package dev.modulerpg.data.instance;

import com.mojang.serialization.JsonOps;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/** GameTests for the world-scoped RPG Item Instance identity ledger. */
final class ItemRpgInstanceIdentityRegistryGameTests {
    private ItemRpgInstanceIdentityRegistryGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_item_identity_registry_lifecycle",
            title = "M1 item identity registry lifecycle",
            description = "Checks new claims, duplicate claims, retirement and permanent non-reactivation.",
            enabledByDefault = true
    )
    static void lifecycle(DynamicTest test) {
        test.onGameTest(helper -> {
            ItemRpgInstanceIdentityRegistry registry =
                    ItemRpgInstanceIdentityRegistry.get(helper.getLevel().getServer());
            ItemRpgInstanceId id = ItemRpgInstanceId.create();

            helper.assertValueEqual(
                    registry.registerNew(id),
                    ItemRpgInstanceIdentityRegistry.RegistrationResult.REGISTERED,
                    "A new UUIDv7 must be registered"
            );
            helper.assertValueEqual(
                    registry.stateOf(id),
                    ItemRpgInstanceIdentityRegistry.LifecycleState.ACTIVE,
                    "A new identity must enter ACTIVE"
            );
            helper.assertValueEqual(
                    registry.registerNew(id),
                    ItemRpgInstanceIdentityRegistry.RegistrationResult.ALREADY_ACTIVE,
                    "A second live claim must be reported as a duplicate"
            );
            helper.assertValueEqual(
                    registry.retire(id),
                    ItemRpgInstanceIdentityRegistry.RetirementResult.RETIRED,
                    "An active identity must be retireable"
            );
            helper.assertValueEqual(
                    registry.stateOf(id),
                    ItemRpgInstanceIdentityRegistry.LifecycleState.RETIRED,
                    "Retirement must be retained in the registry"
            );
            helper.assertValueEqual(
                    registry.registerNew(id),
                    ItemRpgInstanceIdentityRegistry.RegistrationResult.RETIRED_ID,
                    "A retired UUID must never be reactivated"
            );
            helper.assertValueEqual(
                    registry.retire(id),
                    ItemRpgInstanceIdentityRegistry.RetirementResult.ALREADY_RETIRED,
                    "Repeated retirement must be idempotently reported"
            );

            ItemRpgInstanceId unknown = ItemRpgInstanceId.create();
            helper.assertValueEqual(
                    registry.retire(unknown),
                    ItemRpgInstanceIdentityRegistry.RetirementResult.UNKNOWN_ID,
                    "An unknown identity must not be silently retired"
            );

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_item_identity_registry_codec_round_trip",
            title = "M1 item identity registry codec round trip",
            description = "Checks schema-versioned serialization of ACTIVE and RETIRED UUIDv7 records.",
            enabledByDefault = true
    )
    static void codecRoundTrip(DynamicTest test) {
        test.onGameTest(helper -> {
            ItemRpgInstanceIdentityRegistry original = ItemRpgInstanceIdentityRegistry.createForTesting();
            ItemRpgInstanceId active = ItemRpgInstanceId.create();
            ItemRpgInstanceId retired = ItemRpgInstanceId.create();

            helper.assertValueEqual(
                    original.registerNew(active),
                    ItemRpgInstanceIdentityRegistry.RegistrationResult.REGISTERED,
                    "Could not register ACTIVE codec fixture"
            );
            original.registerNew(retired);
            original.retire(retired);

            var encoded = ItemRpgInstanceIdentityRegistry.TYPE.codec().encodeStart(JsonOps.INSTANCE, original)
                    .getOrThrow();
            ItemRpgInstanceIdentityRegistry restored =
                    ItemRpgInstanceIdentityRegistry.TYPE.codec().parse(JsonOps.INSTANCE, encoded).getOrThrow();

            helper.assertValueEqual(restored.stateOf(active),
                    ItemRpgInstanceIdentityRegistry.LifecycleState.ACTIVE,
                    "Codec round trip changed ACTIVE state");
            helper.assertValueEqual(restored.stateOf(retired),
                    ItemRpgInstanceIdentityRegistry.LifecycleState.RETIRED,
                    "Codec round trip changed RETIRED state");
            helper.assertValueEqual(restored.size(), 2, "Codec round trip changed registry entry count");

            test.pass();
            helper.succeed();
        });
    }
}
