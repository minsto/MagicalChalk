package com.mickdev.magicalchalk.chalk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MagicalChalkClientPreviewCache {

    private static String structureName = "";
    private static int sizeX;
    private static int sizeY;
    private static int sizeZ;
    private static StructurePreviewSampler.MagicalChalkPreviewMode previewMode =
            StructurePreviewSampler.MagicalChalkPreviewMode.SURFACE;
    private static List<ClientPreviewBlock> blocks = List.of();
    private static boolean visible;

    private MagicalChalkClientPreviewCache() {
    }

    public static void set(
            String name,
            int sx,
            int sy,
            int sz,
            StructurePreviewSampler.MagicalChalkPreviewMode mode,
            List<ClientPreviewBlock> newBlocks
    ) {
        structureName = name == null ? "" : name;
        sizeX = Math.max(0, sx);
        sizeY = Math.max(0, sy);
        sizeZ = Math.max(0, sz);
        previewMode = mode == null ? StructurePreviewSampler.MagicalChalkPreviewMode.SURFACE : mode;
        blocks = newBlocks == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(newBlocks));
        visible = sizeX > 0 && sizeY > 0 && sizeZ > 0;
    }

    public static void set(String name, int sx, int sy, int sz, List<ClientPreviewBlock> newBlocks) {
        set(name, sx, sy, sz, StructurePreviewSampler.MagicalChalkPreviewMode.SURFACE, newBlocks);
    }

    public static void clear() {
        structureName = "";
        sizeX = 0;
        sizeY = 0;
        sizeZ = 0;
        previewMode = StructurePreviewSampler.MagicalChalkPreviewMode.SURFACE;
        blocks = List.of();
        visible = false;
    }

    public static boolean isVisible() {
        return visible;
    }

    public static StructurePreviewSampler.MagicalChalkPreviewMode getPreviewMode() {
        return previewMode;
    }

    public static boolean isVolumePreview() {
        return previewMode == StructurePreviewSampler.MagicalChalkPreviewMode.VOLUME;
    }

    public static String getStructureName() {
        return structureName;
    }

    public static int getSizeX() {
        return sizeX;
    }

    public static int getSizeY() {
        return sizeY;
    }

    public static int getSizeZ() {
        return sizeZ;
    }

    public static List<ClientPreviewBlock> getBlocks() {
        return blocks;
    }
}
