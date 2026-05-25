package com.mickdev.magicalchalk.builder;

import net.minecraft.network.chat.Component;

public enum BuilderTool {
    SINGLE("single"),
    BRUSH("brush"),
    LINE("line"),
    FILL("fill"),
    WALL("wall"),
    CIRCLE_FILL("circle_fill"),
    CIRCLE_WALL("circle_wall"),
    ELLIPSE_FILL("ellipse_fill"),
    ELLIPSE_WALL("ellipse_wall"),
    SPHERE_FILL("sphere_fill"),
    SPHERE_WALL("sphere_wall"),
    PYRAMID("pyramid"),
    SELECTION("selection"),
    PASTE("paste"),
    ERASE("erase");

    private final String key;

    BuilderTool(String key) {
        this.key = key;
    }

    public String translationKey() {
        return "magicalchalk.builder.tool." + key;
    }

    public Component labelComponent() {
        return Component.translatable(translationKey());
    }

    public String label() {
        return labelComponent().getString();
    }

    public boolean usesWidthHeightClicks() {
        return this == SPHERE_FILL || this == SPHERE_WALL || this == PYRAMID;
    }

    public boolean needsSecondClick() {
        if (usesWidthHeightClicks()) {
            return true;
        }
        return this == LINE || this == FILL || this == WALL
                || this == CIRCLE_FILL || this == CIRCLE_WALL
                || this == ELLIPSE_FILL || this == ELLIPSE_WALL
                || this == SELECTION || this == ERASE;
    }

    public boolean isSelectionOnly() {
        return this == SELECTION;
    }

    public static BuilderTool fromOrdinal(int ordinal) {
        BuilderTool[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return SINGLE;
        }
        return values[ordinal];
    }
}
