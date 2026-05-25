package com.mickdev.magicalchalk.client.builder;

import com.mickdev.magicalchalk.builder.BuilderTool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class BuilderToolPickerOverlay {

    private static final int PAD = 10;
    private static final int ROW_H = 28;
    private static final int W = 212;
    private static final int SCROLLBAR_W = 14;
    private static final int MIN_VISIBLE_ROWS = 4;

    private static int scroll;
    private static int lastListY;
    private static int lastListH;

    private BuilderToolPickerOverlay() {
    }

    public static void onOpen() {
        scroll = 0;
    }

    public static int panelX(int screenW) {
        return BuilderStudioOverlay.isVisible()
                ? BuilderStudioOverlay.sidebarWidth(screenW) + 8
                : PAD;
    }

    public static int panelY() {
        return 40;
    }

    public static int panelH(int screenH) {
        int maxListH = screenH - panelY() - PAD - 36;
        int contentH = BuilderTool.values().length * ROW_H;
        int listH = Math.min(contentH, Math.max(MIN_VISIBLE_ROWS * ROW_H, maxListH));
        return PAD + 18 + listH + PAD;
    }

    public static boolean isOver(double mouseX, double mouseY, int screenW, int screenH) {
        if (!BuilderClientState.isToolPickerVisible()) {
            return false;
        }
        int x = panelX(screenW);
        int y = panelY();
        int h = panelH(screenH);
        return mouseX >= x && mouseX < x + W && mouseY >= y && mouseY < y + h;
    }

    public static void render(GuiGraphics g, int screenW, int screenH) {
        if (!BuilderClientState.isToolPickerVisible()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int x = panelX(screenW);
        int y = panelY();
        int h = panelH(screenH);

        BuilderStudioTheme.fillRounded(g, x, y, W, h, BuilderStudioTheme.PANEL2);
        BuilderStudioTheme.outline(g, x, y, W, h, BuilderStudioTheme.GRID);
        g.drawString(font, Component.translatable("magicalchalk.builder.tools.title"), x + PAD, y + PAD, BuilderStudioTheme.TEXT);

        int listY = y + PAD + 18;
        int listH = h - PAD - 18 - PAD;
        lastListY = listY;
        lastListH = listH;

        BuilderTool[] tools = BuilderTool.values();
        int visible = Math.max(1, listH / ROW_H);
        int maxScroll = Math.max(0, tools.length - visible);
        scroll = Math.min(scroll, maxScroll);

        int listX = x + PAD;
        int listW = W - PAD * 2 - SCROLLBAR_W;

        BuilderStudioTheme.fillRounded(g, listX, listY, listW + SCROLLBAR_W, listH, BuilderStudioTheme.PANEL);

        g.enableScissor(listX, listY, listX + listW, listY + listH);

        BuilderTool current = BuilderClientState.getTool();
        for (int i = 0; i < visible; i++) {
            int idx = scroll + i;
            if (idx >= tools.length) {
                break;
            }
            BuilderTool tool = tools[idx];
            int rowY = listY + i * ROW_H;
            boolean selected = tool == current;
            int color = selected ? BuilderStudioTheme.ACCENT : BuilderStudioTheme.PANEL2;
            BuilderStudioTheme.fillRounded(g, listX + 2, rowY + 1, listW - 4, ROW_H - 4, color);
            g.drawString(font, tool.labelComponent(), listX + 10, rowY + 8, BuilderStudioTheme.TEXT);
        }
        g.disableScissor();

        BuilderStudioTheme.drawScrollBar(g, listX + listW, listY, listH, tools.length, visible, scroll);
    }

    public static boolean handleClick(double mouseX, double mouseY, int screenW, int screenH) {
        if (!BuilderClientState.isToolPickerVisible()) {
            return false;
        }
        int x = panelX(screenW);
        int listX = x + PAD;
        int listW = W - PAD * 2 - SCROLLBAR_W;

        if (mouseX < listX || mouseX > listX + listW) {
            return isOver(mouseX, mouseY, screenW, screenH);
        }
        if (mouseY < lastListY || mouseY >= lastListY + lastListH) {
            return isOver(mouseX, mouseY, screenW, screenH);
        }

        int row = (int) ((mouseY - lastListY) / ROW_H) + scroll;
        BuilderTool[] tools = BuilderTool.values();
        if (row >= 0 && row < tools.length) {
            BuilderInputHandler.selectTool(tools[row]);
            return true;
        }
        return isOver(mouseX, mouseY, screenW, screenH);
    }

    public static boolean handleScroll(double mouseX, double mouseY, double delta, int screenW, int screenH) {
        if (!BuilderClientState.isToolPickerVisible() || !isOver(mouseX, mouseY, screenW, screenH)) {
            return false;
        }
        int visible = Math.max(1, lastListH / ROW_H);
        int maxScroll = Math.max(0, BuilderTool.values().length - visible);
        scroll = (int) Math.max(0, Math.min(maxScroll, scroll - delta));
        return true;
    }
}
