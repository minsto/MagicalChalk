package com.mickdev.magicalchalk.chalk;

import com.mickdev.magicalchalk.builder.BuilderEditHistory;
import com.mickdev.magicalchalk.builder.BuilderPlayerState;
import com.mickdev.magicalchalk.builder.BuilderSelectionBridge;
import com.mickdev.magicalchalk.builder.ServerPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.HashMap;
import java.util.Map;

public final class ChalkPlacementService {

    /** Above this block count, placement is spread across ticks (no hard cap). */
    public static final int ASYNC_THRESHOLD = 512;

    private ChalkPlacementService() {
    }

    public static BlockPos rotate(BlockPos pos, Rotation rotation) {
        return switch (rotation) {
            case NONE -> pos;
            case CLOCKWISE_90 -> new BlockPos(-pos.getZ(), pos.getY(), pos.getX());
            case CLOCKWISE_180 -> new BlockPos(-pos.getX(), pos.getY(), -pos.getZ());
            case COUNTERCLOCKWISE_90 -> new BlockPos(pos.getZ(), pos.getY(), -pos.getX());
        };
    }

    public static Rotation getPlacementRotation(Player player) {
        Direction facingTowardPlayer = player.getDirection().getOpposite();
        return switch (facingTowardPlayer) {
            case NORTH -> Rotation.NONE;
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    public static void placeStructure(ServerPlayer player, BlockPos origin, ChalkStructure structure, Rotation rotation) {
        if (structure == null || structure.getBlocks() == null || structure.getBlocks().isEmpty()) {
            return;
        }

        if (structureVolume(structure) > ASYNC_THRESHOLD || structure.getBlocks().size() > ASYNC_THRESHOLD) {
            ChalkPlacementQueue.enqueue(player, origin, structure, rotation);
            return;
        }

        Level level = player.serverLevel();
        clearStructureVolume(level, origin, structure, rotation);
        placeImmediate(player, origin, structure, rotation);
    }

    public static int structureVolume(ChalkStructure structure) {
        return Math.max(1, structure.getSizeX())
                * Math.max(1, structure.getSizeY())
                * Math.max(1, structure.getSizeZ());
    }

    /** Removes block entities and solid blocks inside the structure footprint before paste. */
    public static void clearStructureVolume(Level level, BlockPos origin, ChalkStructure structure, Rotation rotation) {
        int sx = Math.max(1, structure.getSizeX());
        int sy = Math.max(1, structure.getSizeY());
        int sz = Math.max(1, structure.getSizeZ());

        for (int x = 0; x < sx; x++) {
            for (int y = 0; y < sy; y++) {
                for (int z = 0; z < sz; z++) {
                    BlockPos rotatedRelative = rotate(new BlockPos(x, y, z), rotation);
                    BlockPos finalPos = origin.offset(rotatedRelative);
                    if (finalPos.getY() < level.getMinBuildHeight() || finalPos.getY() >= level.getMaxBuildHeight()) {
                        continue;
                    }
                    if (!level.isLoaded(finalPos)) {
                        continue;
                    }
                    destroyObstacleAt(level, finalPos);
                }
            }
        }
    }

    static void destroyObstacleAt(Level level, BlockPos pos) {
        BlockState current = level.getBlockState(pos);
        if (current.isAir()) {
            return;
        }
        level.removeBlock(pos, false);
        if (!level.getBlockState(pos).isAir()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    static void placeBlockReplacing(Level level, BlockPos finalPos, BlockState state) {
        destroyObstacleAt(level, finalPos);
        level.setBlock(finalPos, state, 3);
    }

    static void placeImmediate(ServerPlayer player, BlockPos origin, ChalkStructure structure, Rotation rotation) {
        var level = player.serverLevel();
        BuilderEditHistory.begin(player);

        for (ChalkStructureBlock entry : structure.getBlocks()) {
            BlockPos rotatedRelative = rotate(entry.relativePos(), rotation);
            BlockPos finalPos = origin.offset(rotatedRelative);

            BlockState state = restoreState(entry);
            if (state == null || state.isAir()) {
                continue;
            }

            try {
                state = state.rotate(level, finalPos, rotation);
            } catch (Exception ignored) {
            }

            if (finalPos.getY() < level.getMinBuildHeight() || finalPos.getY() >= level.getMaxBuildHeight()) {
                continue;
            }

            BlockState before = level.getBlockState(finalPos);
            placeBlockReplacing(level, finalPos, state);
            BuilderEditHistory.record(player, finalPos, before, state);
        }
        BuilderEditHistory.commit(player);
    }

    public static BlockState restoreState(ChalkStructureBlock entry) {
        Block block = BuiltInRegistries.BLOCK.get(entry.blockId());
        if (block == null) {
            return null;
        }

        BlockState state = block.defaultBlockState();
        String raw = entry.blockStateString();
        if (raw == null || raw.isBlank()) {
            return state;
        }

        Map<String, String> props = parseProperties(raw);
        StateDefinition<Block, BlockState> definition = block.getStateDefinition();

        for (Map.Entry<String, String> e : props.entrySet()) {
            Property<?> property = definition.getProperty(e.getKey());
            if (property == null) {
                continue;
            }
            state = applyProperty(state, property, e.getValue());
        }

        return state;
    }

    private static Map<String, String> parseProperties(String raw) {
        Map<String, String> map = new HashMap<>();
        int start = raw.indexOf('[');
        int end = raw.lastIndexOf(']');
        if (start < 0 || end <= start) {
            return map;
        }

        String inside = raw.substring(start + 1, end).trim();
        if (inside.isEmpty()) {
            return map;
        }

        for (String entry : inside.split(",")) {
            String[] kv = entry.split("=", 2);
            if (kv.length == 2) {
                map.put(kv[0].trim(), kv[1].trim());
            }
        }
        return map;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState applyProperty(BlockState state, Property<?> property, String value) {
        return applyPropertyTyped(state, (Property) property, value);
    }

    private static <T extends Comparable<T>> BlockState applyPropertyTyped(BlockState state, Property<T> property, String value) {
        return property.getValue(value).map(v -> state.setValue(property, v)).orElse(state);
    }
}
