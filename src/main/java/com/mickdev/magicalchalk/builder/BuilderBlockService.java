package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.MagicalChalk;
import com.mickdev.magicalchalk.compat.ChalkPermissions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class BuilderBlockService {

    private static final int MAX_BLOCKS_PER_USE = 4096;
    private static final int MAX_GEOMETRY_SIZE = 65536;

    private BuilderBlockService() {
    }

    public static void selectTool(ServerPlayer player, BuilderTool tool) {
        if (!BuilderModeService.isActive(player)) {
            return;
        }
        BuilderPlayerState.setTool(player, tool);
        BuilderModeService.sync(player);
        if (tool == BuilderTool.PASTE) {
            BuilderClipboardSync.syncTo(player);
        }
        player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.tool_selected", tool.labelComponent()));
    }

    public static void selectBlock(ServerPlayer player, String blockId) {
        if (!BuilderModeService.isActive(player) || blockId == null || blockId.isBlank()) {
            return;
        }
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(blockId));
        if (block == null || block == Blocks.AIR) {
            return;
        }
        BuilderPlayerState.setBlock(player, block);
        BuilderModeService.sync(player);
    }

    public static void useTool(ServerPlayer player, BlockPos target, boolean erase, BuilderPlacementMode mode) {
        try {
            useToolInternal(player, target, erase, mode);
        } catch (Exception e) {
            MagicalChalk.LOGGER.error("Builder tool error for {}", player.getGameProfile().getName(), e);
            BuilderPlayerState.clearPending(player);
            player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.error"));
        }
    }

    private static void useToolInternal(ServerPlayer player, BlockPos target, boolean erase, BuilderPlacementMode mode) {
        if (!BuilderModeService.isActive(player) || !ChalkPermissions.canBuilder(player)) {
            return;
        }
        if (target == null) {
            return;
        }

        BuilderTool tool = erase ? BuilderTool.ERASE : BuilderPlayerState.getTool(player);
        Block block = BuilderPlayerState.getBlock(player);
        ServerLevel level = player.serverLevel();

        if (tool == BuilderTool.PASTE) {
            if (!BuilderClipboard.hasClipboard(player)) {
                player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.clipboard_empty"));
                return;
            }
            int pasted = BuilderClipboard.paste(player, target);
            player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.pasted", pasted));
            return;
        }

        if (tool.usesWidthHeightClicks()) {
            int stage = BuilderPlayerState.getBuildStage(player);
            if (stage == 0) {
                BuilderPlayerState.setPending(player, target);
                BuilderPlayerState.setBuildStage(player, 1);
                player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.sphere_center"));
                return;
            }
            if (stage == 1) {
                BlockPos anchor = BuilderPlayerState.getPending(player);
                if (anchor == null) {
                    BuilderPlayerState.setPending(player, target);
                    BuilderPlayerState.setBuildStage(player, 1);
                    player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.sphere_center"));
                    return;
                }
                BlockPos widthPt = new BlockPos(target.getX(), anchor.getY(), target.getZ());
                BuilderPlayerState.setWidthPoint(player, widthPt);
                BuilderPlayerState.setBuildStage(player, 2);
                player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.sphere_width"));
                return;
            }
            BlockPos anchor = BuilderPlayerState.getPending(player);
            BlockPos widthPt = BuilderPlayerState.getWidthPoint(player);
            BlockPos heightPt = new BlockPos(anchor.getX(), target.getY(), anchor.getZ());
            boolean hollow = tool == BuilderTool.SPHERE_WALL;
            List<BlockPos> positions = BuilderGeometry.fromWidthHeight(tool, anchor, widthPt, heightPt, hollow, mode);
            if (!validateGeometry(player, positions)) {
                return;
            }
            BuilderPlayerState.clearPending(player);
            int changed = applyPositions(level, player, positions, block, erase);
            player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.blocks_changed",
                    tool.labelComponent(), changed, mode.labelComponent()));
            return;
        }

        if (tool.needsSecondClick()) {
            if (!BuilderPlayerState.hasPending(player)) {
                BuilderPlayerState.setPending(player, target);
                player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.point_a",
                        target.toShortString(), mode.labelComponent()));
                return;
            }
            BlockPos a = BuilderPlayerState.getPending(player);
            BlockPos b = target;

            if (tool.isSelectionOnly()) {
                BuilderPlayerState.clearPending(player);
                BuilderSelectionBridge.applySelection(player, a, b);
                return;
            }

            List<BlockPos> positions = BuilderGeometry.between(tool, a, b, mode);
            if (!validateGeometry(player, positions)) {
                return;
            }
            BuilderPlayerState.clearPending(player);
            int changed = applyPositions(level, player, positions, block, erase || tool == BuilderTool.ERASE);
            player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.blocks_changed",
                    tool.labelComponent(), changed, mode.labelComponent()));
            return;
        }

        List<BlockPos> positions = BuilderGeometry.instant(tool, target);
        if (!validateGeometry(player, positions)) {
            return;
        }
        applyPositions(level, player, positions, block, erase);
    }

    private static boolean validateGeometry(ServerPlayer player, List<BlockPos> positions) {
        if (positions.size() > MAX_GEOMETRY_SIZE) {
            BuilderPlayerState.clearPending(player);
            player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.zone_too_large",
                    positions.size(), MAX_GEOMETRY_SIZE));
            return false;
        }
        return true;
    }

    public static void undo(ServerPlayer player) {
        if (BuilderEditHistory.undo(player)) {
            player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.undo_done"));
        } else {
            player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.nothing_undo"));
        }
    }

    public static void redo(ServerPlayer player) {
        if (BuilderEditHistory.redo(player)) {
            player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.redo_done"));
        } else {
            player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.nothing_redo"));
        }
    }

    public static void pasteAtLook(ServerPlayer player) {
        BlockPos target = ServerPlacementHelper.getPlacementOrigin(player);
        if (!BuilderClipboard.hasClipboard(player)) {
            player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.clipboard_empty"));
            return;
        }
        int pasted = BuilderClipboard.paste(player, target);
        player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.pasted", pasted));
    }

    private static int applyPositions(ServerLevel level, ServerPlayer player, List<BlockPos> positions, Block block, boolean erase) {
        if (positions.isEmpty()) {
            return 0;
        }
        BuilderEditHistory.begin(player);
        int changed = 0;
        for (BlockPos pos : positions) {
            if (changed >= MAX_BLOCKS_PER_USE) {
                break;
            }
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState before = level.getBlockState(pos);
            if (erase) {
                if (!before.isAir()) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    BuilderEditHistory.record(player, pos, before, Blocks.AIR.defaultBlockState());
                    changed++;
                }
                continue;
            }

            BlockState state = BuilderPlacementState.forPlayer(player, pos, block);
            if (level.setBlock(pos, state, 3)) {
                BuilderEditHistory.record(player, pos, before, state);
                changed++;
            }
        }
        BuilderEditHistory.commit(player);
        return changed;
    }
}
