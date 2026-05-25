package com.mickdev.magicalchalk.builder;

import net.minecraft.network.chat.Component;

public enum BuilderPlacementMode {
    NORMAL("normal"),
    BOTTOM_UP("bottom_up"),
    EXTEND("extend");

    private final String key;

    BuilderPlacementMode(String key) {
        this.key = key;
    }

    public String translationKey() {
        return "magicalchalk.builder.mode." + key;
    }

    public Component labelComponent() {
        return Component.translatable(translationKey());
    }

    public String label() {
        return labelComponent().getString();
    }

    public static BuilderPlacementMode resolve(boolean bottomUpHeld, boolean extendHeld) {
        if (extendHeld) {
            return EXTEND;
        }
        if (bottomUpHeld) {
            return BOTTOM_UP;
        }
        return NORMAL;
    }

    public static BuilderPlacementMode fromOrdinal(int ordinal) {
        BuilderPlacementMode[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return NORMAL;
        }
        return values[ordinal];
    }
}
