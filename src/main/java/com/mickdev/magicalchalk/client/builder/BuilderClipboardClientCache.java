package com.mickdev.magicalchalk.client.builder;

import com.mickdev.magicalchalk.chalk.ClientPreviewBlock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class BuilderClipboardClientCache {

    private static int sizeX;
    private static int sizeY;
    private static int sizeZ;
    private static List<ClientPreviewBlock> blocks = List.of();
    private static boolean visible;

    private BuilderClipboardClientCache() {
    }

    public static void set(int sx, int sy, int sz, List<ClientPreviewBlock> newBlocks) {
        sizeX = Math.max(0, sx);
        sizeY = Math.max(0, sy);
        sizeZ = Math.max(0, sz);
        blocks = newBlocks == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(newBlocks));
        visible = !blocks.isEmpty();
    }

    public static void clear() {
        sizeX = 0;
        sizeY = 0;
        sizeZ = 0;
        blocks = List.of();
        visible = false;
    }

    public static boolean isVisible() {
        return visible && !blocks.isEmpty();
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
