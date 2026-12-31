package dev.modulerpg.data.instance;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.modulerpg.data.definition.ItemRpgDefinition;
import dev.modulerpg.data.definition.RegistryObjectId;
import dev.modulerpg.data.definition.RpgDefinitionId;
import dev.modulerpg.data.profile.ItemRpgProfile;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Development-only command for exercising real ItemStack component sync and
 * the ModuleRPG gear tooltip modes.
 *
 * <p>Commands are registered only by Gradle client/server development runs.
 * They are not available in a normal production launch unless the opt-in
 * system property is explicitly set.</p>
 */
public final class ItemRpgInstanceStateNetworkSmokeCommand {
    private static final String ENABLE_PROPERTY = "modulerpg.enableNetworkSmokeTests";
    private static final int SOURCE_SLOT = 35;
    private static final int INITIAL_LEVEL = 41;
    private static final int EXPECTED_LEVEL = 42;

    private static final ItemRpgDefinition TOOLTIP_SWORD_DEFINITION = new ItemRpgDefinition(
            new RpgDefinitionId(Identifier.fromNamespaceAndPath("modulerpg", "development/tooltip_iron_sword")),
            new RegistryObjectId(Identifier.fromNamespaceAndPath("minecraft", "iron_sword")),
            new ItemRpgProfile(6.0, 1.6)
    );
    private static final ItemRpgDefinition TOOLTIP_HELMET_DEFINITION = new ItemRpgDefinition(
            new RpgDefinitionId(Identifier.fromNamespaceAndPath("modulerpg", "development/tooltip_diamond_helmet")),
            new RegistryObjectId(Identifier.fromNamespaceAndPath("minecraft", "diamond_helmet")),
            new ItemRpgProfile(0.0, 1.0)
    );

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
                                                        + "This is a non-gear control item and should keep the vanilla tooltip."
                                        ),
                                        true
                                );
                                return 1;
                            }

                            context.getSource().sendFailure(Component.literal(
                                    "ModuleRPG sync probe failed: " + result
                            ));
                            return 0;
                        }))
                .then(Commands.literal("gearprobe")
                        .requires(Commands.hasPermission(
                                new PermissionCheck.Require(
                                        new Permission.HasCommandLevel(PermissionLevel.byId(2))
                                )
                        ))
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            if (!(player.level() instanceof ServerLevel level)) {
                                context.getSource().sendFailure(Component.literal(
                                        "ModuleRPG gear probe requires a server-side player."
                                ));
                                return 0;
                            }

                            var inventory = player.getInventory();
                            int swordSlot = -1;
                            int helmetSlot = -1;
                            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                                if (!inventory.getItem(slot).isEmpty()) {
                                    continue;
                                }
                                if (swordSlot < 0) {
                                    swordSlot = slot;
                                } else {
                                    helmetSlot = slot;
                                    break;
                                }
                            }
                            if (swordSlot < 0 || helmetSlot < 0) {
                                context.getSource().sendFailure(Component.literal(
                                        "ModuleRPG gear probe needs two empty inventory slots."
                                ));
                                return 0;
                            }

                            ItemRpgInstanceFactory.Result swordResult =
                                    ItemRpgInstanceFactory.prepareNewInstance(
                                            level,
                                            new ItemStack(Items.IRON_SWORD),
                                            TOOLTIP_SWORD_DEFINITION
                                    );
                            ItemRpgInstanceFactory.Result helmetResult =
                                    ItemRpgInstanceFactory.prepareNewInstance(
                                            level,
                                            new ItemStack(Items.DIAMOND_HELMET),
                                            TOOLTIP_HELMET_DEFINITION
                                    );

                            if (!(swordResult instanceof ItemRpgInstanceFactory.Created sword)
                                    || !(helmetResult instanceof ItemRpgInstanceFactory.Created helmet)) {
                                context.getSource().sendFailure(Component.literal(
                                        "ModuleRPG gear probe could not prepare both RPG items: sword="
                                                + swordResult + ", helmet=" + helmetResult
                                ));
                                return 0;
                            }

                            sword.instance().set(
                                    ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                                    ItemRpgInstanceState.atLevel(43)
                            );
                            helmet.instance().set(
                                    ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                                    ItemRpgInstanceState.atLevel(43)
                            );
                            inventory.setItem(swordSlot, sword.instance());
                            inventory.setItem(helmetSlot, helmet.instance());
                            inventory.setChanged();
                            player.containerMenu.broadcastChanges();

                            int finalSwordSlot = swordSlot;
                            int finalHelmetSlot = helmetSlot;
                            context.getSource().sendSuccess(
                                    () -> Component.literal(
                                            "ModuleRPG tooltip gear created: Iron Sword (level 43) in slot "
                                                    + finalSwordSlot + " and Diamond Helmet (level 43) in slot "
                                                    + finalHelmetSlot + ". No modifier = ModuleRPG, Ctrl = details, Alt = vanilla."
                                    ),
                                    true
                            );
                            return 1;
                        }));

        event.getDispatcher().register(root);
    }
}
