package com.mickdev.magicalchalk.client.builder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class BuilderStudioOverlay {

    private static final int PAD = 12;
    private static final int LINE = 20;

    private static boolean visible;
    private static int lastSidebarW;

    private BuilderStudioOverlay() {
    }

    public static boolean isVisible() {
        return visible && BuilderClientState.isActive();
    }

    public static void toggle() {
        if (!BuilderClientState.isActive()) {
            return;
        }
        visible = !visible;
    }

    public static void open() {
        visible = true;
    }

    public static void close() {
        visible = false;
    }

    public static int sidebarWidth(int screenWidth) {
        return Math.min(400, Math.max(280, screenWidth * 32 / 100));
    }

    public static boolean isMouseOverSidebar(double mouseX, int screenW) {
        return isVisible() && mouseX < sidebarWidth(screenW);
    }

    public static void render(GuiGraphics g, int screenW, int screenH) {
        if (!isVisible()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int sidebarW = sidebarWidth(screenW);
        lastSidebarW = sidebarW;

        g.fill(0, 0, sidebarW, screenH, BuilderStudioTheme.PANEL);
        g.fill(sidebarW, 0, sidebarW + 2, screenH, BuilderStudioTheme.GRID);

        int x = PAD;
        int y = PAD;

        g.drawString(font, Component.translatable("magicalchalk.builder.studio.title"), x, y, BuilderStudioTheme.TEXT);
        y += 12;
        g.drawString(font, Component.translatable("magicalchalk.builder.studio.shortcuts"), x, y, BuilderStudioTheme.SUBTEXT);
        y += 16;

        if (mc.player != null) {
            int px = (int) Math.floor(mc.player.getX());
            int py = (int) Math.floor(mc.player.getY());
            int pz = (int) Math.floor(mc.player.getZ());
            g.drawString(font, Component.translatable("magicalchalk.builder.studio.position", px, py, pz), x, y, BuilderStudioTheme.SUBTEXT);
            y += LINE;

            ItemStack preview = new ItemStack(BuilderClientState.getBlock().asItem());
            g.renderItem(preview, x, y);
            g.drawString(font, BuilderClientState.getBlockId().replace("minecraft:", ""), x + 20, y + 5, BuilderStudioTheme.TEXT);
            y += 28;
        }

        int msgY = Math.max(y + 8, screenH - PAD - 12);
        g.drawString(font, Component.translatable("magicalchalk.builder.studio.free_build"), x, msgY, BuilderStudioTheme.SUBTEXT);
    }

    public static boolean handleMouseClick(double mouseX, double mouseY, int button) {
        if (!isVisible() || button != 0) {
            return false;
        }
        return mouseX < lastSidebarW;
    }

    public static boolean handleMouseScroll(double mouseX, double mouseY, double delta) {
        if (!isVisible() || mouseX >= lastSidebarW) {
            return false;
        }
        return mouseX < lastSidebarW;
    }
}
