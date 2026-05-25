package com.mickdev.magicalchalk.client.builder;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Visual theme matching Magic Chalk Studio (Love2D editor).
 */
public final class BuilderStudioTheme {

    public static final int BG = 0xFF141416;
    public static final int PANEL = 0xFF1E1E23;
    public static final int PANEL2 = 0xFF29292E;
    public static final int TEXT = 0xFFF2F2F7;
    public static final int SUBTEXT = 0xFFB8C6D9;
    public static final int ACCENT = 0xFF2D73BF;
    public static final int GRID = 0xFF3D3D47;
    public static final int SCROLLBAR = 0xFF59596B;

    public static final int BTN_BLUE = 0xFF2B4573;
    public static final int BTN_GREEN = 0xFF295C38;
    public static final int BTN_RED = 0xFF73332E;
    public static final int BTN_BROWN = 0xFF564833;
    public static final int BTN_PURPLE = 0xFF4D3366;
    public static final int BTN_GRAY = 0xFF2B303D;

    private BuilderStudioTheme() {
    }

    public static void fillRounded(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static int brighten(int color, float factor) {
        int a = (color >> 24) & 0xFF;
        int r = Math.min(255, (int) (((color >> 16) & 0xFF) * factor));
        int g = Math.min(255, (int) (((color >> 8) & 0xFF) * factor));
        int b = Math.min(255, (int) ((color & 0xFF) * factor));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static void drawScrollBar(GuiGraphics g, int x, int y, int h, int contentLines, int visibleLines, int scroll) {
        if (contentLines <= visibleLines) {
            return;
        }
        int trackX = x + 4;
        int trackY = y + 4;
        int trackH = h - 8;
        fillRounded(g, trackX, trackY, 6, trackH, 0xFF2E2E33);

        float ratio = visibleLines / (float) contentLines;
        int handleH = Math.max(16, (int) (trackH * ratio));
        int maxScroll = contentLines - visibleLines;
        int handleY = trackY;
        if (maxScroll > 0) {
            handleY = trackY + (int) ((scroll / (float) maxScroll) * (trackH - handleH));
        }
        fillRounded(g, trackX, handleY, 6, handleH, SCROLLBAR);
    }
}
