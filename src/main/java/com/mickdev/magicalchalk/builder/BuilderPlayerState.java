package com.mickdev.magicalchalk.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class BuilderPlayerState {

    private static final String NBT_TOOL = "MagicalChalkBuilderTool";
    private static final String NBT_BLOCK = "MagicalChalkBuilderBlock";
    private static final String NBT_HAS_A = "MagicalChalkBuilderHasA";
    private static final String NBT_AX = "MagicalChalkBuilderAx";
    private static final String NBT_AY = "MagicalChalkBuilderAy";
    private static final String NBT_AZ = "MagicalChalkBuilderAz";
    private static final String NBT_HAS_SEL = "MagicalChalkBuilderHasSel";
    private static final String NBT_SEL_MIN_X = "MagicalChalkBuilderSelMinX";
    private static final String NBT_SEL_MIN_Y = "MagicalChalkBuilderSelMinY";
    private static final String NBT_SEL_MIN_Z = "MagicalChalkBuilderSelMinZ";
    private static final String NBT_SEL_MAX_X = "MagicalChalkBuilderSelMaxX";
    private static final String NBT_SEL_MAX_Y = "MagicalChalkBuilderSelMaxY";
    private static final String NBT_SEL_MAX_Z = "MagicalChalkBuilderSelMaxZ";
    private static final String NBT_BUILD_STAGE = "MagicalChalkBuildStage";
    private static final String NBT_HAS_WIDTH = "MagicalChalkBuilderHasWidth";
    private static final String NBT_BX = "MagicalChalkBuilderBx";
    private static final String NBT_BY = "MagicalChalkBuilderBy";
    private static final String NBT_BZ = "MagicalChalkBuilderBz";

    private BuilderPlayerState() {
    }

    public static BuilderTool getTool(ServerPlayer player) {
        return BuilderTool.fromOrdinal(player.getPersistentData().getInt(NBT_TOOL));
    }

    public static void setTool(ServerPlayer player, BuilderTool tool) {
        player.getPersistentData().putInt(NBT_TOOL, tool.ordinal());
        clearPending(player);
    }

    public static BlockState getBlockState(ServerPlayer player) {
        return getBlock(player).defaultBlockState();
    }

    public static Block getBlock(ServerPlayer player) {
        String id = player.getPersistentData().getString(NBT_BLOCK);
        if (id.isBlank()) {
            return Blocks.STONE;
        }
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        if (block == null || block == Blocks.AIR) {
            return Blocks.STONE;
        }
        return block;
    }

    public static void setBlock(ServerPlayer player, Block block) {
        if (block == null || block == Blocks.AIR) {
            return;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id != null) {
            player.getPersistentData().putString(NBT_BLOCK, id.toString());
        }
    }

    public static void initDefaults(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        if (!tag.contains(NBT_TOOL)) {
            tag.putInt(NBT_TOOL, BuilderTool.SINGLE.ordinal());
        }
        if (!tag.contains(NBT_BLOCK)) {
            tag.putString(NBT_BLOCK, "minecraft:stone");
        }
        clearPending(player);
    }

    public static boolean hasPending(ServerPlayer player) {
        return player.getPersistentData().getBoolean(NBT_HAS_A);
    }

    public static BlockPos getPending(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        return new BlockPos(tag.getInt(NBT_AX), tag.getInt(NBT_AY), tag.getInt(NBT_AZ));
    }

    public static void setPending(ServerPlayer player, BlockPos pos) {
        CompoundTag tag = player.getPersistentData();
        tag.putBoolean(NBT_HAS_A, true);
        tag.putInt(NBT_AX, pos.getX());
        tag.putInt(NBT_AY, pos.getY());
        tag.putInt(NBT_AZ, pos.getZ());
    }

    public static void clearPending(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        tag.remove(NBT_HAS_A);
        tag.remove(NBT_AX);
        tag.remove(NBT_AY);
        tag.remove(NBT_AZ);
        clearWidthHeightFlow(player);
    }

    public static int getBuildStage(ServerPlayer player) {
        return player.getPersistentData().getInt(NBT_BUILD_STAGE);
    }

    public static void setBuildStage(ServerPlayer player, int stage) {
        player.getPersistentData().putInt(NBT_BUILD_STAGE, stage);
    }

    public static boolean hasWidthPoint(ServerPlayer player) {
        return player.getPersistentData().getBoolean(NBT_HAS_WIDTH);
    }

    public static BlockPos getWidthPoint(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        return new BlockPos(tag.getInt(NBT_BX), tag.getInt(NBT_BY), tag.getInt(NBT_BZ));
    }

    public static void setWidthPoint(ServerPlayer player, BlockPos pos) {
        CompoundTag tag = player.getPersistentData();
        tag.putBoolean(NBT_HAS_WIDTH, true);
        tag.putInt(NBT_BX, pos.getX());
        tag.putInt(NBT_BY, pos.getY());
        tag.putInt(NBT_BZ, pos.getZ());
    }

    public static void clearWidthHeightFlow(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        tag.remove(NBT_BUILD_STAGE);
        tag.remove(NBT_HAS_WIDTH);
        tag.remove(NBT_BX);
        tag.remove(NBT_BY);
        tag.remove(NBT_BZ);
    }

    public static boolean hasSelection(ServerPlayer player) {
        return player.getPersistentData().getBoolean(NBT_HAS_SEL);
    }

    public static BlockPos getSelectionMin(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        return new BlockPos(tag.getInt(NBT_SEL_MIN_X), tag.getInt(NBT_SEL_MIN_Y), tag.getInt(NBT_SEL_MIN_Z));
    }

    public static BlockPos getSelectionMax(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        return new BlockPos(tag.getInt(NBT_SEL_MAX_X), tag.getInt(NBT_SEL_MAX_Y), tag.getInt(NBT_SEL_MAX_Z));
    }

    public static void setSelection(ServerPlayer player, BlockPos a, BlockPos b) {
        CompoundTag tag = player.getPersistentData();
        tag.putBoolean(NBT_HAS_SEL, true);
        tag.putInt(NBT_SEL_MIN_X, Math.min(a.getX(), b.getX()));
        tag.putInt(NBT_SEL_MIN_Y, Math.min(a.getY(), b.getY()));
        tag.putInt(NBT_SEL_MIN_Z, Math.min(a.getZ(), b.getZ()));
        tag.putInt(NBT_SEL_MAX_X, Math.max(a.getX(), b.getX()));
        tag.putInt(NBT_SEL_MAX_Y, Math.max(a.getY(), b.getY()));
        tag.putInt(NBT_SEL_MAX_Z, Math.max(a.getZ(), b.getZ()));
    }

    public static void clearSelection(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        tag.remove(NBT_HAS_SEL);
        tag.remove(NBT_SEL_MIN_X);
        tag.remove(NBT_SEL_MIN_Y);
        tag.remove(NBT_SEL_MIN_Z);
        tag.remove(NBT_SEL_MAX_X);
        tag.remove(NBT_SEL_MAX_Y);
        tag.remove(NBT_SEL_MAX_Z);
    }
}
