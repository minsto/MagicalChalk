package com.mickdev.magicalchalk.client.builder;

import com.mickdev.magicalchalk.builder.BuilderTool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class BuilderClientState {

    private static boolean builderActive;
    private static BuilderTool tool = BuilderTool.SINGLE;
    private static String blockId = "minecraft:stone";
    private static boolean toolPickerVisible;
    private static boolean blockPickerVisible;
    private static BlockPos pendingA;
    private static BlockPos pendingWidth;
    private static int buildStage;
    private static int layerOffset;

    public static int getLayerOffset() {
        return layerOffset;
    }

    public static void adjustLayer(int delta) {
        layerOffset += delta;
    }

    public static void resetLayer() {
        layerOffset = 0;
    }

    public static BlockPos placementOrigin(net.minecraft.client.player.LocalPlayer player) {
        return com.mickdev.magicalchalk.client.PlacementPreviewHelper
                .getPlacementOrigin(player)
                .offset(0, layerOffset, 0);
    }

    private BuilderClientState() {
    }

    public static boolean isActive() {
        return builderActive;
    }

    public static void applySync(boolean active, int toolOrdinal, String syncedBlockId) {
        builderActive = active;
        tool = BuilderTool.fromOrdinal(toolOrdinal);
        if (syncedBlockId != null && !syncedBlockId.isBlank()) {
            blockId = syncedBlockId;
        }
        if (!active) {
            toolPickerVisible = false;
            blockPickerVisible = false;
            clearBuildFlow();
            resetLayer();
            BuilderClipboardClientCache.clear();
        }
    }

    public static boolean isMovementFrozen() {
        return builderActive && (toolPickerVisible || blockPickerVisible);
    }

    public static BlockPos getPendingA() {
        return pendingA;
    }

    public static void setPendingA(BlockPos pos) {
        pendingA = pos == null ? null : pos.immutable();
    }

    public static void clearPendingA() {
        clearBuildFlow();
    }

    public static int getBuildStage() {
        return buildStage;
    }

    public static void setBuildStage(int stage) {
        buildStage = Math.max(0, stage);
    }

    public static BlockPos getPendingWidth() {
        return pendingWidth;
    }

    public static void setPendingWidth(BlockPos pos) {
        pendingWidth = pos == null ? null : pos.immutable();
    }

    public static void clearBuildFlow() {
        pendingA = null;
        pendingWidth = null;
        buildStage = 0;
    }

    public static BuilderTool getTool() {
        return tool;
    }

    public static void setTool(BuilderTool value) {
        tool = value;
        clearBuildFlow();
    }

    public static String getBlockId() {
        return blockId;
    }

    public static Block getBlock() {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(blockId));
        return block == null || block == Blocks.AIR ? Blocks.STONE : block;
    }

    public static void setBlockId(String id) {
        if (id != null && !id.isBlank()) {
            blockId = id;
        }
    }

    public static boolean isToolPickerVisible() {
        return toolPickerVisible;
    }

    public static void toggleToolPicker() {
        toolPickerVisible = !toolPickerVisible;
        if (toolPickerVisible) {
            blockPickerVisible = false;
            BuilderToolPickerOverlay.onOpen();
        }
    }

    public static void closeToolPicker() {
        toolPickerVisible = false;
    }

    public static boolean isBlockPickerVisible() {
        return blockPickerVisible;
    }

    public static void toggleBlockPicker() {
        blockPickerVisible = !blockPickerVisible;
        if (blockPickerVisible) {
            toolPickerVisible = false;
            BuilderBlockPickerOverlay.onOpen();
        } else {
            BuilderBlockPickerOverlay.onClose();
        }
    }

    public static void closeBlockPicker() {
        blockPickerVisible = false;
        BuilderBlockPickerOverlay.onClose();
    }

    public static void closeAllPickers() {
        toolPickerVisible = false;
        blockPickerVisible = false;
        BuilderBlockPickerOverlay.onClose();
    }
}
