package dev.modulerpg.data.instance;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Development-only command for exercising the real server-to-client ItemStack component sync path.
 *
 * <p>The command is registered only by the Gradle client/server development runs. It is not
 * available in a normal production launch unless the opt-in system property is explicitly set.</p>
 */
public final class ItemRpgInstanceStateNetworkSmokeCommand {
    private static final String ENABLE_PROPERTY = "modulerpg.enableNetworkSmokeTests";
    private static final int SOURCE_SLOT = 35;
    private static final int INITIAL_LEVEL = 41;
    private static final int EXPECTED_LEVEL = 42;

    private ItemRpgInstanceStateNetworkSmokeCommand() {}

    public static void register(RegisterCommandsEvent event) {
        if (!Boolean.getBoolean(ENABLE_PROPERTY)) {
            return;
        }

        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("modulerpg")
                .then(Commands.literal("syncprobe")
                        .requires(Commands.hasPermission(
                                new PermissionCheck.Require(
                                        new Permission.HasCommandLevel(PermissionLevel.byId(2))
                                )
                        ))
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();

                            ItemStack probe = new ItemStack(Items.NETHER_STAR);
                            probe.set(
                                    ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                                    ItemRpgInstanceState.atLevel(INITIAL_LEVEL)
                            );
                            player.getInventory().setItem(SOURCE_SLOT, probe);

                            ItemRpgInstanceStateInventoryTransactionResult result =
                                    ItemRpgInstanceStateServerService.adjustPlayerInventoryItemLevel(
                                            player,
                                            SOURCE_SLOT,
                                            1
                                    );

                            if (result instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied applied
                                    && applied.newState().itemLevel() == EXPECTED_LEVEL) {
                                context.getSource().sendSuccess(
                                        () -> Component.literal(
                                                "ModuleRPG sync probe created: Nether Star level 42 in inventory slot 35. "
                                                        + "Check the client test status, then move it to slot 34."
                                        ),
                                        true
                                );
                                return 1;
                            }

                            context.getSource().sendFailure(Component.literal(
                                    "ModuleRPG sync probe failed: " + result
                            ));
                            return 0;
                        }));

        event.getDispatcher().register(root);
    }
}
