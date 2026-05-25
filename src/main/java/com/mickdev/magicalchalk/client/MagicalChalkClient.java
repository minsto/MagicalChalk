package com.mickdev.magicalchalk.client;

import com.mickdev.magicalchalk.MagicalChalk;
import com.mickdev.magicalchalk.builder.BuilderHubActionPayload;
import com.mickdev.magicalchalk.builder.BuilderHubHandler;
import com.mickdev.magicalchalk.builder.BuilderHubOpenPayload;
import com.mickdev.magicalchalk.builder.BuilderModeSyncPayload;
import com.mickdev.magicalchalk.builder.BuilderTogglePayload;
import com.mickdev.magicalchalk.chalk.ChalkImportOpenPayload;
import com.mickdev.magicalchalk.chalk.ChalkImportUiBridge;
import com.mickdev.magicalchalk.client.builder.*;
import com.mickdev.magicalchalk.client.importing.ChalkImportScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.lwjgl.glfw.GLFW;

@Mod(value = MagicalChalk.MODID, dist = Dist.CLIENT)
public class MagicalChalkClient {

    public static final KeyMapping BUILDER_KEY = new KeyMapping(
            "key.magicalchalk.builder",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.magicalchalk"
    );

    public static final KeyMapping TOOL_PICKER_KEY = new KeyMapping(
            "key.magicalchalk.tool_picker",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.magicalchalk"
    );

    public static final KeyMapping ACTIVATE_TOOL_KEY = new KeyMapping(
            "key.magicalchalk.activate_tool",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.magicalchalk"
    );

    public static final KeyMapping BLOCK_PICKER_KEY = new KeyMapping(
            "key.magicalchalk.block_picker",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            "key.categories.magicalchalk"
    );

    public static final KeyMapping MENU_TOGGLE_KEY = new KeyMapping(
            "key.magicalchalk.menu_toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.magicalchalk"
    );

    public static final KeyMapping LAYER_UP_KEY = new KeyMapping(
            "key.magicalchalk.layer_up",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.magicalchalk"
    );

    public static final KeyMapping LAYER_DOWN_KEY = new KeyMapping(
            "key.magicalchalk.layer_down",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_U,
            "key.categories.magicalchalk"
    );

    public static final KeyMapping UNDO_KEY = new KeyMapping(
            "key.magicalchalk.undo",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            "key.categories.magicalchalk"
    );

    public static final KeyMapping REDO_KEY = new KeyMapping(
            "key.magicalchalk.redo",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            "key.categories.magicalchalk"
    );

    public MagicalChalkClient(net.neoforged.bus.api.IEventBus modEventBus) {
        ChalkImportUiBridge.bind(ChalkImportScreen::open);
        modEventBus.addListener(MagicalChalkClient::registerKeys);
        modEventBus.addListener(MagicalChalkClient::registerClientPayloads);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(BUILDER_KEY);
        event.register(TOOL_PICKER_KEY);
        event.register(ACTIVATE_TOOL_KEY);
        event.register(BLOCK_PICKER_KEY);
        event.register(MENU_TOGGLE_KEY);
        event.register(LAYER_UP_KEY);
        event.register(LAYER_DOWN_KEY);
        event.register(UNDO_KEY);
        event.register(REDO_KEY);
    }

    private static void registerClientPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(MagicalChalk.MODID).versioned("8");

        registrar.playToClient(
                BuilderModeSyncPayload.TYPE,
                BuilderModeSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    BuilderClientState.applySync(payload.active(), payload.toolOrdinal(), payload.blockId());
                    if (!payload.active()) {
                        BuilderStudioOverlay.close();
                        BuilderClientState.closeAllPickers();
                    }
                })
        );

        registrar.playToClient(
                BuilderHubOpenPayload.TYPE,
                BuilderHubOpenPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(BuilderStudioOverlay::open)
        );
    }

    @EventBusSubscriber(modid = MagicalChalk.MODID, value = Dist.CLIENT)
    public static class ClientEvents {

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }

            if (mc.screen != null) {
                return;
            }

            BuilderInputHandler.tick();

            if (BuilderClientState.isActive() && BuilderBlockPickerOverlay.isSearchFocused()) {
                consumeBuilderKeysWhileSearching();
                return;
            }

            while (BUILDER_KEY.consumeClick()) {
                PacketDistributor.sendToServer(new BuilderTogglePayload());
            }

            if (BuilderClientState.isActive()) {
                while (LAYER_UP_KEY.consumeClick()) {
                    BuilderClientState.adjustLayer(1);
                }
                while (LAYER_DOWN_KEY.consumeClick()) {
                    BuilderClientState.adjustLayer(-1);
                }
                while (MENU_TOGGLE_KEY.consumeClick()) {
                    BuilderStudioOverlay.toggle();
                }
                while (TOOL_PICKER_KEY.consumeClick()) {
                    BuilderClientState.toggleToolPicker();
                }
                while (BLOCK_PICKER_KEY.consumeClick()) {
                    BuilderClientState.toggleBlockPicker();
                }
                while (UNDO_KEY.consumeClick()) {
                    PacketDistributor.sendToServer(new BuilderHubActionPayload(BuilderHubHandler.ACTION_UNDO, ""));
                }
                while (REDO_KEY.consumeClick()) {
                    PacketDistributor.sendToServer(new BuilderHubActionPayload(BuilderHubHandler.ACTION_REDO, ""));
                }
                if (ACTIVATE_TOOL_KEY.isDown()) {
                    BuilderInputHandler.activateToolRepeat(false);
                }
            }
        }

        @SubscribeEvent
        public static void onHud(RenderGuiEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            if (!BuilderClientState.isActive()) {
                return;
            }

            int sw = mc.getWindow().getGuiScaledWidth();
            int sh = mc.getWindow().getGuiScaledHeight();
            var g = event.getGuiGraphics();

            if (!BuilderStudioOverlay.isVisible()) {
                g.drawString(mc.font, Component.translatable("magicalchalk.builder.hud.shortcuts"), 4, 4, 0xFF66AAFF);
            }
            BuilderStudioOverlay.render(g, sw, sh);
            BuilderToolPickerOverlay.render(g, sw, sh);
            BuilderBlockPickerOverlay.render(g, sw, sh);

            if (!BuilderStudioOverlay.isVisible()
                    && !BuilderClientState.isToolPickerVisible()
                    && !BuilderClientState.isBlockPickerVisible()) {
                int layer = BuilderClientState.getLayerOffset();
                Component status = layer != 0
                        ? Component.translatable("magicalchalk.builder.hud.status_layer",
                        BuilderClientState.getTool().labelComponent(),
                        BuilderClientState.getBlockId().replace("minecraft:", ""),
                        layer > 0 ? "+" + layer : Integer.toString(layer))
                        : Component.translatable("magicalchalk.builder.hud.status",
                        BuilderClientState.getTool().labelComponent(),
                        BuilderClientState.getBlockId().replace("minecraft:", ""));
                g.drawString(mc.font, status, 4, sh - 12, 0xFFCCCCCC);
            }
        }

        @SubscribeEvent
        public static void onKey(InputEvent.Key event) {
            if (event.getAction() != GLFW.GLFW_PRESS && event.getAction() != GLFW.GLFW_REPEAT) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null || !BuilderClientState.isActive()) {
                return;
            }
            if (BuilderBlockPickerOverlay.handleKey(event.getKey(), event.getAction())) {
                return;
            }
        }

        @SubscribeEvent
        public static void onMouseButton(InputEvent.MouseButton.Pre event) {
            if (event.getAction() != GLFW.GLFW_PRESS) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null || !BuilderClientState.isActive()) {
                return;
            }

            int sw = mc.getWindow().getGuiScaledWidth();
            int sh = mc.getWindow().getGuiScaledHeight();
            double mx = mc.mouseHandler.xpos() * sw / mc.getWindow().getScreenWidth();
            double my = mc.mouseHandler.ypos() * sh / mc.getWindow().getScreenHeight();

            if (BuilderBlockPickerOverlay.handleClick(mx, my, sw, sh)) {
                event.setCanceled(true);
                return;
            }
            if (BuilderToolPickerOverlay.handleClick(mx, my, sw, sh)) {
                event.setCanceled(true);
                return;
            }
            if (BuilderStudioOverlay.isVisible() && BuilderStudioOverlay.handleMouseClick(mx, my, event.getButton())) {
                event.setCanceled(true);
                return;
            }

            if (BuilderInputHandler.isUiBlocking(mx, my, sw, sh)) {
                event.setCanceled(true);
                return;
            }

            if (BuilderClientState.isMovementFrozen()) {
                event.setCanceled(true);
                return;
            }

            if (event.getButton() == 0) {
                BuilderInputHandler.activateTool(false);
                event.setCanceled(true);
            } else if (event.getButton() == 1) {
                BuilderInputHandler.activateTool(true);
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null || !BuilderClientState.isActive()) {
                return;
            }
            int sw = mc.getWindow().getGuiScaledWidth();
            int sh = mc.getWindow().getGuiScaledHeight();
            double mx = mc.mouseHandler.xpos() * sw / mc.getWindow().getScreenWidth();
            double my = mc.mouseHandler.ypos() * sh / mc.getWindow().getScreenHeight();

            if (BuilderToolPickerOverlay.handleScroll(mx, my, event.getScrollDeltaY(), sw, sh)) {
                event.setCanceled(true);
                return;
            }
            if (BuilderBlockPickerOverlay.handleScroll(mx, my, event.getScrollDeltaY(), sw, sh)) {
                event.setCanceled(true);
                return;
            }
            if (BuilderStudioOverlay.isVisible() && BuilderStudioOverlay.handleMouseScroll(mx, my, event.getScrollDeltaY())) {
                event.setCanceled(true);
                return;
            }
            if (BuilderClientState.isMovementFrozen()) {
                event.setCanceled(true);
            }
        }

        private static void consumeBuilderKeysWhileSearching() {
            while (BUILDER_KEY.consumeClick()) {
            }
            while (TOOL_PICKER_KEY.consumeClick()) {
            }
            while (BLOCK_PICKER_KEY.consumeClick()) {
            }
            while (MENU_TOGGLE_KEY.consumeClick()) {
            }
            while (LAYER_UP_KEY.consumeClick()) {
            }
            while (LAYER_DOWN_KEY.consumeClick()) {
            }
            while (UNDO_KEY.consumeClick()) {
            }
            while (REDO_KEY.consumeClick()) {
            }
        }
    }
}
