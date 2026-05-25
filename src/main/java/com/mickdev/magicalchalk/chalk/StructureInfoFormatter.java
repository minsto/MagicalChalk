package com.mickdev.magicalchalk.chalk;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class StructureInfoFormatter {

    private StructureInfoFormatter() {
    }

    public static String displayTitle(ChalkStructure structure) {
        ChalkStructureMetadata meta = structure.getMetadata();
        if (meta != null && meta.getDisplayName() != null && !meta.getDisplayName().isBlank()) {
            return meta.getDisplayName();
        }
        return structure.getName();
    }

    public static List<Component> buildInfoLines(ChalkStructure structure) {
        List<Component> lines = new ArrayList<>();
        ChalkStructureMetadata meta = structure.getMetadata();
        String title = displayTitle(structure);
        int placed = structure.getBlocks() == null ? 0 : structure.getBlocks().size();

        lines.add(Component.literal("=== " + title + " ===").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        lines.add(Component.literal("ID: " + structure.getName()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal(
                "Maquette JSON: " + formatCount(placed) + " blocs | "
                        + structure.getSizeX() + " x " + structure.getSizeY() + " x " + structure.getSizeZ()
        ).withStyle(ChatFormatting.AQUA));

        if (meta == null || !meta.hasRichData()) {
            return lines;
        }

        if (meta.getDescription() != null && !meta.getDescription().isBlank()) {
            lines.add(Component.literal(meta.getDescription()).withStyle(ChatFormatting.WHITE));
        }
        if (meta.getTier() != null && !meta.getTier().isBlank()) {
            lines.add(Component.literal("Tier: " + meta.getTier().toUpperCase(Locale.ROOT))
                    .withStyle(ChatFormatting.GOLD));
        }
        if (meta.isShowcase()) {
            lines.add(Component.literal("SHOWCASE OFFICIEL MAGICALCHALK").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        }
        if (meta.isMegabuild()) {
            lines.add(Component.literal("MEGABUILD").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD));
            lines.add(Component.literal(
                    "Empreinte: " + formatCount(meta.getMegabuildFootprintX())
                            + " x " + formatCount(meta.getMegabuildFootprintZ())
                            + " | Hauteur: " + formatCount(meta.getMegabuildMaxHeight())
            ).withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(Component.literal(
                    "Volume cible: " + formatCount(meta.getMegabuildTotalBlocks()) + " blocs"
            ).withStyle(ChatFormatting.GOLD));
            lines.add(Component.literal(
                    "Tours: " + meta.getMegabuildTowers()
                            + " | Iles: " + meta.getMegabuildFloatingIslands()
                            + " | Ponts: " + meta.getMegabuildBridgesKm() + " km"
            ).withStyle(ChatFormatting.GRAY));
        }
        if (meta.getDimension() != null && !meta.getDimension().isBlank()) {
            lines.add(Component.literal("Dimension: " + meta.getDimension()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (!meta.getSections().isEmpty()) {
            lines.add(Component.literal("Sections (" + meta.getSections().size() + "):").withStyle(ChatFormatting.YELLOW));
            for (ChalkStructureMetadata.Section section : meta.getSections()) {
                lines.add(Component.literal(" - " + section.name).withStyle(ChatFormatting.WHITE));
            }
        }
        if (meta.getMegabuildScaleNote() != null && !meta.getMegabuildScaleNote().isBlank()) {
            lines.add(Component.literal(meta.getMegabuildScaleNote()).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        return lines;
    }

    public static MutableComponent listEntry(ChalkStructure structure) {
        int placed = structure.getBlocks() == null ? 0 : structure.getBlocks().size();
        ChalkStructureMetadata meta = structure.getMetadata();
        String title = displayTitle(structure);
        MutableComponent line = Component.literal("- " + title + " (" + structure.getName() + ")")
                .withStyle(ChatFormatting.WHITE);
        line.append(Component.literal(" — " + formatCount(placed) + " blocs").withStyle(ChatFormatting.AQUA));
        if (meta != null && meta.isMegabuild()) {
            line.append(Component.literal(" / " + formatCount(meta.getMegabuildTotalBlocks()) + " megabuild")
                    .withStyle(ChatFormatting.GOLD));
        }
        if (meta != null && meta.isShowcase()) {
            line.append(Component.literal(" [SHOWCASE]").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        }
        return line;
    }

    public static String formatCount(long value) {
        if (value >= 1_000_000L) {
            double millions = value / 1_000_000.0;
            if (millions >= 10) {
                return String.format(Locale.ROOT, "%,d", value).replace(',', ' ');
            }
            return String.format(Locale.ROOT, "%.1f M", millions).replace('.', ',');
        }
        if (value >= 1_000L) {
            return String.format(Locale.ROOT, "%,d", value).replace(',', ' ');
        }
        return Long.toString(value);
    }
}
