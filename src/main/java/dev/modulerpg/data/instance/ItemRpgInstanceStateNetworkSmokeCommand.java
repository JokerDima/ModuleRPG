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

                            int[] emptySlots = findEmptySlots(player, 1);
                            if (emptySlots == null) {
                                context.getSource().sendFailure(Component.translatable(
                                        "command.modulerpg.syncprobe.no_empty_slot"
                                ));
                                return 0;
                            }
                            int sourceSlot = emptySlots[0];
                            ItemStack probe = new ItemStack(Items.NETHER_STAR);
                            probe.set(
                                    ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                                    ItemRpgInstanceState.atLevel(INITIAL_LEVEL)
                            );
                            player.getInventory().setItem(sourceSlot, probe);

                            ItemRpgInstanceStateInventoryTransactionResult result =
                                    ItemRpgInstanceStateServerService.adjustPlayerInventoryItemLevel(
                                            player,
                                            sourceSlot,
                                            1
                                    );

                            if (result instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied applied
                                    && applied.newState().itemLevel() == EXPECTED_LEVEL) {
                                context.getSource().sendSuccess(
                                        () -> Component.translatable(
                                                "command.modulerpg.syncprobe.success",
                                                applied.newState().itemLevel(),
                                                sourceSlot
                                        ),
                                        true
                                );
                                return 1;
                            }

                            context.getSource().sendFailure(Component.translatable(
                                    "command.modulerpg.syncprobe.failed"
                            ));
                            return 0;
                        }))
                .then(Commands.literal("identityprobe")
                        .requires(Commands.hasPermission(
                                new PermissionCheck.Require(
                                        new Permission.HasCommandLevel(PermissionLevel.byId(2))
                                )
                        ))
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            if (!(player.level() instanceof ServerLevel level)) {
                                context.getSource().sendFailure(Component.translatable(
                                        "command.modulerpg.identityprobe.server_only"
                                ));
                                return 0;
                            }

                            int[] emptySlots = findEmptySlots(player, 2);
                            if (emptySlots == null) {
                                context.getSource().sendFailure(Component.translatable(
                                        "command.modulerpg.identityprobe.needs_two_slots"
                                ));
                                return 0;
                            }

                            ItemRpgInstanceFactory.Result firstResult =
                                    ItemRpgInstanceFactory.prepareNewInstance(
                                            level,
                                            new ItemStack(Items.IRON_SWORD),
                                            TOOLTIP_SWORD_DEFINITION
                                    );
                            ItemRpgInstanceFactory.Result secondResult =
                                    ItemRpgInstanceFactory.prepareNewInstance(
                                            level,
                                            new ItemStack(Items.IRON_SWORD),
                                            TOOLTIP_SWORD_DEFINITION
                                    );
                            if (!(firstResult instanceof ItemRpgInstanceFactory.Created first)
                                    || !(secondResult instanceof ItemRpgInstanceFactory.Created second)) {
                                context.getSource().sendFailure(Component.translatable(
                                        "command.modulerpg.identityprobe.creation_failed"
                                ));
                                return 0;
                            }

                            boolean validInstances = ItemRpgInstanceFactory.isValidIndividualizedStack(first.instance())
                                    && ItemRpgInstanceFactory.isValidIndividualizedStack(second.instance())
                                    && first.instanceId().value().version() == 7
                                    && second.instanceId().value().version() == 7
                                    && !first.instanceId().equals(second.instanceId());
                            if (!validInstances) {
                                context.getSource().sendFailure(Component.translatable(
                                        "command.modulerpg.identityprobe.validation_failed"
                                ));
                                return 0;
                            }

                            var inventory = player.getInventory();
                            inventory.setItem(emptySlots[0], first.instance());
                            inventory.setItem(emptySlots[1], second.instance());
                            inventory.setChanged();
                            player.containerMenu.broadcastChanges();

                            String firstId = first.instanceId().value().toString();
                            String secondId = second.instanceId().value().toString();
                            context.getSource().sendSuccess(
                                    () -> Component.translatable(
                                            "command.modulerpg.identityprobe.success",
                                            emptySlots[0],
                                            firstId,
                                            emptySlots[1],
                                            secondId
                                    ),
                                    true
                            );
                            return 1;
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
                                context.getSource().sendFailure(Component.translatable(
                                        "command.modulerpg.gearprobe.server_only"
                                ));
                                return 0;
                            }

                            int[] emptySlots = findEmptySlots(player, 2);
                            if (emptySlots == null) {
                                context.getSource().sendFailure(Component.translatable(
                                        "command.modulerpg.gearprobe.needs_two_slots"
                                ));
                                return 0;
                            }
                            var inventory = player.getInventory();
                            int swordSlot = emptySlots[0];
                            int helmetSlot = emptySlots[1];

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
                                context.getSource().sendFailure(Component.translatable(
                                        "command.modulerpg.gearprobe.creation_failed"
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
                                    () -> Component.translatable(
                                            "command.modulerpg.gearprobe.success",
                                            43,
                                            finalSwordSlot,
                                            43,
                                            finalHelmetSlot
                                    ),
                                    true
                            );
                            return 1;
                        }));

        event.getDispatcher().register(root);
    }

    private static int[] findEmptySlots(ServerPlayer player, int required) {
        int[] slots = new int[required];
        int found = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (!inventory.getItem(slot).isEmpty()) {
                continue;
            }
            slots[found++] = slot;
            if (found == required) {
                return slots;
            }
        }
        return null;
    }
}
