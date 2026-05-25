package com.mickdev.magicalchalk.client.importing;

import com.mickdev.magicalchalk.chalk.ChalkImportCatalog;
import com.mickdev.magicalchalk.chalk.ChalkImportConfirmPayload;
import com.mickdev.magicalchalk.chalk.ImportStructureEntry;
import com.mickdev.magicalchalk.chalk.StructureInfoFormatter;
import com.mickdev.magicalchalk.client.builder.BuilderStudioTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ChalkImportScreen extends Screen {

    private static final int PAD = 12;
    private static final int HEADER_H = 32;
    private static final int FOOTER_H = 36;
    private static final int ROW_H = 24;
    private static final int INFO_W = 240;
    private static final int PANEL_BG = 0xFF22222C;
    private static final int PANEL_BORDER = 0xFF4A4A58;
    private static final int HEADER_BG = 0xFF1A1A22;
    private static final int OVERLAY = 0xCC080810;

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final List<ImportStructureEntry> allEntries;
    private List<ImportStructureEntry> filteredEntries;
    private ImportStructureEntry selected;
    private EditBox searchBox;
    private int listScroll;

    public ChalkImportScreen(List<ImportStructureEntry> entries) {
        super(Component.translatable("magicalchalk.import.title"));
        this.allEntries = entries == null ? List.of() : List.copyOf(entries);
        this.filteredEntries = new ArrayList<>(allEntries);
        this.selected = filteredEntries.isEmpty() ? null : filteredEntries.getFirst();
    }

    public static void open(List<ImportStructureEntry> serverEntries) {
        List<ImportStructureEntry> entries = new ArrayList<>();
        if (serverEntries != null) {
            entries.addAll(serverEntries);
        }
        if (entries.isEmpty()) {
            try {
                entries.addAll(ChalkImportCatalog.listImportableFiles());
            } catch (IOException ignored) {
            }
        }
        Minecraft.getInstance().setScreen(new ChalkImportScreen(entries));
    }

    private int listX() {
        return PAD;
    }

    private int listY() {
        return HEADER_H + PAD;
    }

    private int listW() {
        return Math.max(160, width - INFO_W - PAD * 3);
    }

    private int listH() {
        return Math.max(80, height - HEADER_H - FOOTER_H - PAD * 2);
    }

    private int infoX() {
        return width - INFO_W - PAD;
    }

    @Override
    protected void init() {
        int searchW = Math.min(220, Math.max(140, width / 4));
        int searchX = Math.max(PAD, width - INFO_W - PAD - searchW);
        searchBox = new EditBox(font, searchX, 8, searchW, 18, Component.translatable("magicalchalk.import.search"));
        searchBox.setMaxLength(64);
        searchBox.setValue("");
        searchBox.setResponder(this::applyFilter);
        searchBox.setHint(Component.translatable("magicalchalk.import.search"));
        addRenderableWidget(searchBox);

        addRenderableWidget(Button.builder(Component.translatable("magicalchalk.import.button"), btn -> doImport())
                .bounds(PAD, height - FOOTER_H + 8, 120, 20)
                .build());

        if (selected == null && !filteredEntries.isEmpty()) {
            selected = filteredEntries.getFirst();
        }
    }

    @Override
    public void resize(Minecraft mc, int w, int h) {
        super.resize(mc, w, h);
        init();
    }

    private void applyFilter(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        filteredEntries = new ArrayList<>();
        if (q.isEmpty()) {
            filteredEntries.addAll(allEntries);
        } else {
            for (ImportStructureEntry entry : allEntries) {
                if (entry.fileName().toLowerCase(Locale.ROOT).contains(q)
                        || entry.importName().toLowerCase(Locale.ROOT).contains(q)
                        || entry.displayName().toLowerCase(Locale.ROOT).contains(q)
                        || entry.structureId().toLowerCase(Locale.ROOT).contains(q)) {
                    filteredEntries.add(entry);
                }
            }
        }
        listScroll = 0;
        if (selected == null || !filteredEntries.contains(selected)) {
            selected = filteredEntries.isEmpty() ? null : filteredEntries.getFirst();
        }
    }

    private void doImport() {
        if (selected == null) {
            return;
        }
        PacketDistributor.sendToServer(new ChalkImportConfirmPayload(selected.importName()));
        onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Intentionally empty: super.render() calls this again and would cover custom panels.
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);

        g.fill(0, 0, width, height, OVERLAY);

        g.fill(0, 0, width, HEADER_H, HEADER_BG);
        g.fill(0, HEADER_H - 1, width, HEADER_H, PANEL_BORDER);
        g.drawString(font, Component.translatable("magicalchalk.import.path"), PAD, 11, BuilderStudioTheme.TEXT);
        g.drawString(font, title, PAD, height - FOOTER_H + 14, 0xFF888888);

        int listX = listX();
        int listY = listY();
        int listW = listW();
        int listH = listH();
        int infoX = infoX();
        int infoY = listY;

        drawPanel(g, listX, listY, listW, listH);
        drawPanel(g, infoX, infoY, INFO_W, listH);

        renderFileList(g, listX, listY, listW, listH, mouseX, mouseY);
        renderInfoPanel(g, infoX + 10, infoY + 10, INFO_W - 20, listH - 20);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private static void drawPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL_BG);
        g.fill(x, y, x + w, y + 1, PANEL_BORDER);
        g.fill(x, y + h - 1, x + w, y + h, PANEL_BORDER);
        g.fill(x, y, x + 1, y + h, PANEL_BORDER);
        g.fill(x + w - 1, y, x + w, y + h, PANEL_BORDER);
    }

    private void renderFileList(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
        if (filteredEntries.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("magicalchalk.import.empty"),
                    x + w / 2, y + h / 2 - 4, 0xFFAAAAAA);
            return;
        }

        int visibleRows = Math.max(1, (h - 8) / ROW_H);
        int maxScroll = Math.max(0, filteredEntries.size() - visibleRows);
        listScroll = Math.min(listScroll, maxScroll);

        g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
        for (int row = 0; row < visibleRows; row++) {
            int idx = listScroll + row;
            if (idx >= filteredEntries.size()) {
                break;
            }
            ImportStructureEntry entry = filteredEntries.get(idx);
            int rowY = y + 4 + row * ROW_H;
            boolean hover = mouseX >= x + 4 && mouseX < x + w - 4 && mouseY >= rowY && mouseY < rowY + ROW_H - 2;
            boolean sel = entry == selected;
            int bg = sel ? BuilderStudioTheme.ACCENT : hover ? 0xFF3A4050 : 0xFF2C2C36;
            g.fill(x + 4, rowY, x + w - 4, rowY + ROW_H - 2, bg);

            int iconColor = "chalk".equals(entry.format()) ? 0xFF4488FF : 0xFFFFCC44;
            g.fill(x + 8, rowY + 4, x + 22, rowY + ROW_H - 6, iconColor);
            g.drawCenteredString(font,
                    Component.literal(entry.format().substring(0, 1).toUpperCase(Locale.ROOT)),
                    x + 15, rowY + 6, 0xFF111111);
            g.drawString(font, Component.literal(entry.fileName()), x + 28, rowY + 6, 0xFFFFFFFF);
        }
        g.disableScissor();

        BuilderStudioTheme.drawScrollBar(g, x + w - 12, y + 4, h - 8, filteredEntries.size(), visibleRows, listScroll);
    }

    private void renderInfoPanel(GuiGraphics g, int x, int y, int w, int h) {
        if (selected == null) {
            g.drawString(font, Component.translatable("magicalchalk.import.no_selection"), x, y, 0xFFAAAAAA);
            return;
        }

        int line = y;
        line = drawInfoLine(g, x, line, "magicalchalk.import.info.name", selected.displayName());
        line = drawInfoLine(g, x, line, "magicalchalk.import.info.id", selected.structureId());
        line = drawInfoLine(g, x, line, "magicalchalk.import.info.file", selected.fileName());
        line = drawInfoLine(g, x, line, "magicalchalk.import.info.format", selected.format().toUpperCase(Locale.ROOT));
        line = drawInfoLine(g, x, line, "magicalchalk.import.info.modified",
                DATE_FMT.format(Instant.ofEpochMilli(selected.modifiedEpochMs())));
        line = drawInfoLine(g, x, line, "magicalchalk.import.info.size",
                selected.sizeX() + " x " + selected.sizeY() + " x " + selected.sizeZ());
        long volume = (long) selected.sizeX() * selected.sizeY() * selected.sizeZ();
        line = drawInfoLine(g, x, line, "magicalchalk.import.info.volume", StructureInfoFormatter.formatCount(volume));
        if (selected.blockCount() > 0) {
            line = drawInfoLine(g, x, line, "magicalchalk.import.info.blocks",
                    StructureInfoFormatter.formatCount(selected.blockCount()));
        }
        drawInfoLine(g, x, line, "magicalchalk.import.info.filesize", formatFileSize(selected.fileSizeBytes()));
    }

    private int drawInfoLine(GuiGraphics g, int x, int y, String labelKey, String value) {
        g.drawString(font, Component.translatable(labelKey), x, y, 0xFFAAAAAA);
        g.drawString(font, Component.literal(value), x, y + 10, 0xFFFFFFFF);
        return y + 22;
    }

    private static String formatFileSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0);
        }
        return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && handleListClick(mouseX, mouseY)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleListClick(double mouseX, double mouseY) {
        int listX = listX();
        int listY = listY();
        int listW = listW();
        int listH = listH();

        if (mouseX < listX || mouseX >= listX + listW - 14 || mouseY < listY || mouseY >= listY + listH) {
            return false;
        }

        int visibleRows = Math.max(1, (listH - 8) / ROW_H);
        int row = (int) ((mouseY - listY - 4) / ROW_H) + listScroll;
        if (row >= 0 && row < filteredEntries.size()) {
            selected = filteredEntries.get(row);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int listX = listX();
        int listY = listY();
        int listW = listW();
        int listH = listH();

        if (mouseX >= listX && mouseX < listX + listW && mouseY >= listY && mouseY < listY + listH) {
            int visibleRows = Math.max(1, (listH - 8) / ROW_H);
            int maxScroll = Math.max(0, filteredEntries.size() - visibleRows);
            listScroll = (int) Math.max(0, Math.min(maxScroll, listScroll - scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
