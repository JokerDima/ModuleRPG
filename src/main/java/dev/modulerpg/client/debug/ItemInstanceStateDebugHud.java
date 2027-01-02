package dev.modulerpg.client.debug;

import com.mojang.blaze3d.platform.InputConstants;
import dev.modulerpg.ModuleRPG;
import dev.modulerpg.data.instance.ItemRpgInstanceComponents;
import dev.modulerpg.data.instance.ItemRpgInstanceState;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHudEvent;

/**
 * Temporary, client-only diagnostic overlay for observing synchronized item components.
 *
 * <p>This class is intentionally isolated so the HUD can be removed without changing
 * item-state, networking, or server-side code.</p>
 */
@EventBusSubscriber(modid = ModuleRPG.MODID, value = Dist.CLIENT)
public final class ItemInstanceStateDebugHud {
    private static final String ENABLE_PROPERTY = "modulerpg.enableNetworkSmokeTests";
    private static final int TOGGLE_KEY = InputConstants.KEY_F6;

    private static boolean visible;

    private ItemInstanceStateDebugHud() {}

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (!Boolean.getBoolean(ENABLE_PROPERTY)
                || event.getAction() != InputConstants.PRESS
                || event.getKeyEvent().key() != TOGGLE_KEY) {
            return;
        }

        visible = !visible;
    }

    @SubscribeEvent
    public static void onRenderHud(RenderHudEvent.Post event) {
        if (!Boolean.getBoolean(ENABLE_PROPERTY) || !visible) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        ItemStack stack = minecraft.player.getMainHandItem();
        GuiGraphicsExtractor gui = event.getGuiGraphics();

        int left = 6;
        int top = 6;
        int width = 320;
        int lineHeight = 11;
        int height = stack.isEmpty() ? 58 : 82;
        gui.fill(GuiPipeline.DEFAULT, left, top, left + width, top + height, 0xB010141A);

        draw(gui, Component.translatable("debug.modulerpg.item_state.title").getString(), left + 6, top + 5, 0xFF80D8FF);

        if (stack.isEmpty()) {
            draw(gui, Component.translatable("debug.modulerpg.item_state.main_hand_empty").getString(), left + 6, top + 19, 0xFFFFFFFF);
            draw(gui, Component.translatable("debug.modulerpg.item_state.component_unavailable").getString(), left + 6, top + 19 + lineHeight, 0xFFFFC36B);
            draw(gui, Component.translatable("debug.modulerpg.item_state.hide").getString(), left + 6, top + 19 + lineHeight * 2, 0xFFAAAAAA);
            return;
        }

        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        draw(gui, Component.translatable("debug.modulerpg.item_state.item_id", itemId).getString(), left + 6, top + 19, 0xFFFFFFFF);

        var componentType = ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get();
        if (!stack.has(componentType)) {
            draw(gui, Component.translatable("debug.modulerpg.item_state.component_absent").getString(), left + 6, top + 19 + lineHeight, 0xFFFFC36B);
        } else {
            ItemRpgInstanceState state = stack.get(componentType);
            draw(gui, Component.translatable("debug.modulerpg.item_state.component_present").getString(), left + 6, top + 19 + lineHeight, 0xFF80E090);
            draw(gui, Component.translatable(
                            "debug.modulerpg.item_state.schema_level",
                            state.schemaVersion(),
                            state.itemLevel()
                    ).getString(), left + 6, top + 19 + lineHeight * 2, 0xFFFFFFFF);
        }

        var instanceIdComponent = ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get();
        if (stack.has(instanceIdComponent)) {
            draw(gui, Component.translatable(
                            "debug.modulerpg.item_state.instance_uuid",
                            stack.get(instanceIdComponent).toString()
                    ).getString(), left + 6, top + 19 + lineHeight * 3, 0xFFFFFFFF);
        } else {
            draw(gui, Component.translatable(
                            "debug.modulerpg.item_state.instance_uuid_absent"
                    ).getString(), left + 6, top + 19 + lineHeight * 3, 0xFFFFC36B);
        }

        draw(gui, Component.translatable(
                        "debug.modulerpg.item_state.count_hide",
                        stack.getCount()
                ).getString(), left + 6, top + 19 + lineHeight * 4, 0xFFAAAAAA);
    }

    private static void draw(GuiGraphicsExtractor gui, String text, int x, int y, int color) {
        gui.text(Minecraft.getInstance().font, text, x, y, color);
    }
}
