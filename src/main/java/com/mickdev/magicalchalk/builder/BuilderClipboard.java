package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.chalk.ChalkPlacementService;
import com.mickdev.magicalchalk.chalk.ChalkStructureBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Server-side clipboard for builder copy / paste. */
public final class BuilderClipboard {

    public record ClipboardBlock(BlockPos relative, ResourceLocation blockId, String blockStateString) {}

    private static final Map<ServerPlayer, List<ClipboardBlock>> CLIPBOARDS = new HashMap<>();

    private BuilderClipboard() {
    }

    public static boolean hasClipboard(ServerPlayer player) {
        List<ClipboardBlock> clip = CLIPBOARDS.get(player);
        return clip != null && !clip.isEmpty();
    }

    public static void copyRegion(ServerPlayer player, BlockPos min, BlockPos max) {
        ServerLevel level = player.serverLevel();
        List<ClipboardBlock> blocks = new ArrayList<>();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int y = min.getY(); y <= max.getY(); y++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    blocks.add(new ClipboardBlock(
                            pos.subtract(min),
                            id,
                            state.toString()
                    ));
                }
            }
        }
        CLIPBOARDS.put(player, blocks);
        BuilderClipboardSync.syncTo(player);
    }

    public static List<ClipboardBlock> getBlocks(ServerPlayer player) {
        List<ClipboardBlock> clip = CLIPBOARDS.get(player);
        return clip == null ? List.of() : clip;
    }

    public static int paste(ServerPlayer player, BlockPos origin) {
        List<ClipboardBlock> clip = CLIPBOARDS.get(player);
        if (clip == null || clip.isEmpty()) {
            return 0;
        }
        ServerLevel level = player.serverLevel();
        BuilderEditHistory.begin(player);
        int placed = 0;

        for (ClipboardBlock entry : clip) {
            BlockPos worldPos = origin.offset(entry.relative());
            if (!level.isLoaded(worldPos)) {
                continue;
            }
            BlockState state = ChalkPlacementService.restoreState(new ChalkStructureBlock(
                    entry.relative(),
                    entry.blockId(),
                    entry.blockStateString()
            ));
            if (state == null || state.isAir()) {
                continue;
            }
            BlockState before = level.getBlockState(worldPos);
            if (level.setBlock(worldPos, state, 3)) {
                BuilderEditHistory.record(player, worldPos, before, state);
                placed++;
            }
        }
        BuilderEditHistory.commit(player);
        return placed;
    }

    public static void clear(ServerPlayer player) {
        CLIPBOARDS.remove(player);
        BuilderClipboardSync.clear(player);
    }
}
