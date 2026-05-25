package com.mickdev.magicalchalk.client.builder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BuilderBlockPickerOverlay {

    private record BlockCategory(String labelKey, List<Block> blocks) {}

    private static final int PAD = 10;
    private static final int CELL = 22;
    private static final int COLS = 14;
    private static final int VISIBLE_ROWS = 6;
    private static final int TAB_H = 24;
    private static final int SEARCH_H = 14;
    private static final int MAX_SEARCH_LEN = 40;

    private static List<BlockCategory> categories;
    private static int selectedTab;
    private static int scrollRow;
    private static String searchQuery = "";
    private static boolean searchFocused;

    private BuilderBlockPickerOverlay() {
    }

    public static void onOpen() {
        scrollRow = 0;
        searchQuery = "";
        searchFocused = false;
    }

    public static void onClose() {
        searchQuery = "";
        searchFocused = false;
    }

    private static void ensureLoaded() {
        if (categories != null) {
            return;
        }
        List<Block> building = new ArrayList<>();
        List<Block> nature = new ArrayList<>();
        List<Block> wood = new ArrayList<>();
        List<Block> decor = new ArrayList<>();
        List<Block> redstone = new ArrayList<>();
        List<Block> all = new ArrayList<>();

        for (Block block : BuiltInRegistries.BLOCK) {
            if (block == Blocks.AIR || block == Blocks.CAVE_AIR || block == Blocks.VOID_AIR) {
                continue;
            }
            if (block.asItem() == Items.AIR) {
                continue;
            }
            String name = BuiltInRegistries.BLOCK.getKey(block).getPath().toLowerCase(Locale.ROOT);
            all.add(block);
            if (name.contains("redstone") || name.contains("piston") || name.contains("repeater")
                    || name.contains("comparator") || name.contains("observer") || name.contains("hopper")) {
                redstone.add(block);
            } else if (name.contains("log") || name.contains("plank") || name.contains("wood")
                    || name.contains("stem") || name.contains("hyphae") || name.contains("bamboo")) {
                wood.add(block);
            } else if (name.contains("grass") || name.contains("dirt") || name.contains("sand")
                    || name.contains("stone") || name.contains("deepslate") || name.contains("ore")
                    || name.contains("leaf") || name.contains("snow") || name.contains("ice")) {
                nature.add(block);
            } else if (name.contains("glass") || name.contains("wool") || name.contains("carpet")
                    || name.contains("terracotta") || name.contains("concrete") || name.contains("banner")
                    || name.contains("candle") || name.contains("flower")) {
                decor.add(block);
            } else {
                building.add(block);
            }
        }

        categories = List.of(
                new BlockCategory("magicalchalk.builder.blocks.tab.all", all),
                new BlockCategory("magicalchalk.builder.blocks.tab.building", building),
                new BlockCategory("magicalchalk.builder.blocks.tab.nature", nature),
                new BlockCategory("magicalchalk.builder.blocks.tab.wood", wood),
                new BlockCategory("magicalchalk.builder.blocks.tab.decor", decor),
                new BlockCategory("magicalchalk.builder.blocks.tab.redstone", redstone)
        );
    }

    private static List<Block> visibleBlocks() {
        ensureLoaded();
        String query = searchQuery.trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            return categories.get(selectedTab).blocks();
        }
        List<Block> matches = new ArrayList<>();
        for (Block block : categories.get(0).blocks()) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (id.getPath().contains(query) || id.toString().contains(query)) {
                matches.add(block);
            }
        }
        return matches;
    }

    private static int searchY(int panelY) {
        return panelY + PAD + 14;
    }

    private static int tabY(int panelY) {
        return searchY(panelY) + SEARCH_H + 4;
    }

    public static int panelHeight() {
        return PAD * 2 + 14 + SEARCH_H + 4 + TAB_H + 8 + VISIBLE_ROWS * CELL + 20;
    }

    public static boolean isOver(double mouseX, double mouseY, int screenW, int screenH) {
        if (!BuilderClientState.isBlockPickerVisible()) {
            return false;
        }
        int h = panelHeight();
        int y = screenH - h - PAD;
        return mouseY >= y && mouseY < screenH - PAD;
    }

    public static void render(GuiGraphics g, int screenW, int screenH) {
        if (!BuilderClientState.isBlockPickerVisible()) {
            return;
        }
        ensureLoaded();
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        int h = panelHeight();
        int x = PAD;
        int y = screenH - h - PAD;
        int w = screenW - PAD * 2;

        g.fill(x, y, x + w, y + h, 0xE0141418);
        BuilderStudioTheme.outline(g, x, y, w, h, BuilderStudioTheme.GRID);
        g.drawString(font, Component.translatable("magicalchalk.builder.blocks.title"), x + PAD, y + PAD, BuilderStudioTheme.TEXT);

        int searchTop = searchY(y);
        int searchW = w - PAD * 2;
        int searchBg = searchFocused ? 0xFF2A3040 : BuilderStudioTheme.PANEL2;
        BuilderStudioTheme.fillRounded(g, x + PAD, searchTop, searchW, SEARCH_H, searchBg);
        if (searchFocused) {
            BuilderStudioTheme.outline(g, x + PAD, searchTop, searchW, SEARCH_H, BuilderStudioTheme.ACCENT);
        }

        String placeholder = Component.translatable("magicalchalk.builder.blocks.search").getString();
        String display = searchQuery.isEmpty() ? placeholder : searchQuery;
        int textColor = searchQuery.isEmpty() ? 0xFF888888 : BuilderStudioTheme.TEXT;
        g.drawString(font, display, x + PAD + 4, searchTop + 3, textColor);
        if (searchFocused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
            int caretX = x + PAD + 4 + font.width(display);
            g.fill(caretX, searchTop + 2, caretX + 1, searchTop + SEARCH_H - 2, BuilderStudioTheme.TEXT);
        }

        int tabTop = tabY(y);
        int tabX = x + PAD;
        int tabW = 72;
        boolean filtering = !searchQuery.trim().isEmpty();
        for (int i = 0; i < categories.size(); i++) {
            int color = !filtering && i == selectedTab ? BuilderStudioTheme.ACCENT : BuilderStudioTheme.PANEL2;
            if (filtering) {
                color = 0xFF222228;
            }
            BuilderStudioTheme.fillRounded(g, tabX, tabTop, tabW, TAB_H, color);
            int labelColor = filtering ? 0xFF666666 : BuilderStudioTheme.TEXT;
            g.drawCenteredString(font, Component.translatable(categories.get(i).labelKey()), tabX + tabW / 2, tabTop + 7, labelColor);
            tabX += tabW + 4;
        }

        int gridY = tabTop + TAB_H + 8;
        int gridH = VISIBLE_ROWS * CELL;
        BuilderStudioTheme.fillRounded(g, x + PAD, gridY, w - PAD * 2, gridH, BuilderStudioTheme.PANEL2);

        List<Block> blocks = visibleBlocks();
        int totalRows = (blocks.size() + COLS - 1) / COLS;
        int maxScroll = Math.max(0, totalRows - VISIBLE_ROWS);
        scrollRow = Math.min(scrollRow, maxScroll);

        g.enableScissor(x + PAD, gridY, x + w - PAD, gridY + gridH);
        String currentId = BuilderClientState.getBlockId();
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int absRow = scrollRow + row;
            for (int col = 0; col < COLS; col++) {
                int idx = absRow * COLS + col;
                if (idx >= blocks.size()) {
                    continue;
                }
                Block block = blocks.get(idx);
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
                int cx = x + PAD + 4 + col * CELL;
                int cy = gridY + 4 + row * CELL;
                if (id.toString().equals(currentId)) {
                    BuilderStudioTheme.fillRounded(g, cx - 1, cy - 1, CELL, CELL, BuilderStudioTheme.ACCENT);
                }
                ItemStack stack = new ItemStack(block.asItem());
                g.renderItem(stack, cx, cy);
            }
        }
        g.disableScissor();

        if (filtering) {
            g.drawString(font,
                    Component.translatable("magicalchalk.builder.blocks.results", blocks.size()),
                    x + PAD,
                    gridY + gridH + 4,
                    0xFFAAAAAA);
        }

        BuilderStudioTheme.drawScrollBar(g, x + w - PAD - 12, gridY, gridH, totalRows, VISIBLE_ROWS, scrollRow);
    }

    public static boolean handleClick(double mouseX, double mouseY, int screenW, int screenH) {
        if (!BuilderClientState.isBlockPickerVisible()) {
            return false;
        }
        ensureLoaded();
        int h = panelHeight();
        int x = PAD;
        int y = screenH - h - PAD;
        int w = screenW - PAD * 2;

        int searchTop = searchY(y);
        if (mouseY >= searchTop && mouseY < searchTop + SEARCH_H
                && mouseX >= x + PAD && mouseX < x + PAD + w - PAD * 2) {
            searchFocused = true;
            return true;
        }

        int tabTop = tabY(y);
        int tabX = x + PAD;
        int tabW = 72;
        if (mouseY >= tabTop && mouseY < tabTop + TAB_H && searchQuery.trim().isEmpty()) {
            for (int i = 0; i < categories.size(); i++) {
                if (mouseX >= tabX && mouseX < tabX + tabW) {
                    selectedTab = i;
                    scrollRow = 0;
                    searchFocused = false;
                    return true;
                }
                tabX += tabW + 4;
            }
        }

        int gridY = tabTop + TAB_H + 8;
        int gridH = VISIBLE_ROWS * CELL;
        if (mouseY >= gridY && mouseY < gridY + gridH) {
            searchFocused = false;
            int col = (int) ((mouseX - x - PAD - 4) / CELL);
            int row = (int) ((mouseY - gridY - 4) / CELL) + scrollRow;
            if (col >= 0 && col < COLS) {
                int idx = row * COLS + col;
                List<Block> blocks = visibleBlocks();
                if (idx >= 0 && idx < blocks.size()) {
                    ResourceLocation id = BuiltInRegistries.BLOCK.getKey(blocks.get(idx));
                    BuilderInputHandler.selectBlock(id);
                    return true;
                }
            }
        }
        return isOver(mouseX, mouseY, screenW, screenH);
    }

    public static boolean handleScroll(double mouseX, double mouseY, double delta, int screenW, int screenH) {
        if (!BuilderClientState.isBlockPickerVisible() || !isOver(mouseX, mouseY, screenW, screenH)) {
            return false;
        }
        ensureLoaded();
        List<Block> blocks = visibleBlocks();
        int totalRows = (blocks.size() + COLS - 1) / COLS;
        int maxScroll = Math.max(0, totalRows - VISIBLE_ROWS);
        scrollRow = (int) Math.max(0, Math.min(maxScroll, scrollRow - delta));
        return true;
    }

    public static boolean isSearchFocused() {
        return searchFocused;
    }

    public static boolean handleKey(int key, int action) {
        if (!BuilderClientState.isBlockPickerVisible() || !searchFocused) {
            return false;
        }
        if (action != GLFW.GLFW_PRESS && action != GLFW.GLFW_REPEAT) {
            return false;
        }

        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (!searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                scrollRow = 0;
            }
            return true;
        }

        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (!searchQuery.isEmpty()) {
                searchQuery = "";
                scrollRow = 0;
            } else {
                searchFocused = false;
            }
            return true;
        }

        char typed = keyToChar(key);
        if (typed != 0 && searchQuery.length() < MAX_SEARCH_LEN) {
            searchQuery += typed;
            scrollRow = 0;
        }
        return true;
    }

    private static char keyToChar(int key) {
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
            return (char) ('a' + (key - GLFW.GLFW_KEY_A));
        }
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
            return (char) ('0' + (key - GLFW.GLFW_KEY_0));
        }
        if (key == GLFW.GLFW_KEY_MINUS || key == GLFW.GLFW_KEY_KP_SUBTRACT) {
            return '_';
        }
        if (key == GLFW.GLFW_KEY_PERIOD) {
            return '.';
        }
        return 0;
    }
}
