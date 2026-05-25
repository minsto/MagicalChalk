package com.mickdev.magicalchalk.chalk;


import net.minecraft.core.BlockPos;

public final class ChalkGhostPreview {
    public static BlockPos min;
    public static BlockPos max;
    public static boolean visible;

    public static void set(BlockPos newMin, BlockPos newMax) {
        min = newMin;
        max = newMax;
        visible = true;
    }

    public static void clear() {
        min = null;
        max = null;
        visible = false;
    }
}