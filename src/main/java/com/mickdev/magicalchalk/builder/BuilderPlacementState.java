package com.mickdev.magicalchalk.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Resolves directional block states (stairs, slabs, logs, etc.) toward the placing player. */
public final class BuilderPlacementState {

    private static final double REACH = 96.0D;

    private BuilderPlacementState() {
    }

    public static BlockState forPlayer(ServerPlayer player, BlockPos target, Block block) {
        if (block == null || block == Blocks.AIR) {
            return Blocks.AIR.defaultBlockState();
        }

        ItemStack stack = block.asItem().getDefaultInstance();
        if (stack.isEmpty()) {
            return orientFallback(block.defaultBlockState(), player);
        }

        BlockHitResult hit = resolveHit(player, target);
        BlockPlaceContext ctx = new BlockPlaceContext(
                player.serverLevel(),
                player,
                InteractionHand.MAIN_HAND,
                stack,
                hit
        );

        BlockState placed = block.getStateForPlacement(ctx);
        if (placed != null) {
            return placed;
        }
        return orientFallback(block.defaultBlockState(), player);
    }

    private static BlockHitResult resolveHit(ServerPlayer player, BlockPos target) {
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(REACH));
        BlockHitResult ray = player.serverLevel().clip(new ClipContext(
                eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (ray.getType() == HitResult.Type.BLOCK) {
            BlockPos placement = ray.getBlockPos().relative(ray.getDirection());
            if (placement.equals(target)) {
                return ray;
            }
        }
        return synthesizeHit(player, target);
    }

    private static BlockHitResult synthesizeHit(ServerPlayer player, BlockPos target) {
        Direction face = directionTowardPlayer(player, target);
        BlockPos clicked = target.relative(face.getOpposite());
        return new BlockHitResult(Vec3.atCenterOf(target), face, clicked, false);
    }

    private static Direction directionTowardPlayer(ServerPlayer player, BlockPos target) {
        Vec3 delta = player.getEyePosition(1.0F).subtract(Vec3.atCenterOf(target));
        double absX = Math.abs(delta.x);
        double absY = Math.abs(delta.y);
        double absZ = Math.abs(delta.z);

        if (absY >= absX && absY >= absZ) {
            return delta.y > 0 ? Direction.UP : Direction.DOWN;
        }
        if (absX >= absZ) {
            return delta.x > 0 ? Direction.EAST : Direction.WEST;
        }
        return delta.z > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static BlockState orientFallback(BlockState state, ServerPlayer player) {
        try {
            Direction towardPlayer = player.getDirection().getOpposite();
            Rotation rotation = switch (towardPlayer) {
                case NORTH -> Rotation.NONE;
                case EAST -> Rotation.CLOCKWISE_90;
                case SOUTH -> Rotation.CLOCKWISE_180;
                case WEST -> Rotation.COUNTERCLOCKWISE_90;
                default -> Rotation.NONE;
            };
            return state.rotate(player.serverLevel(), BlockPos.ZERO, rotation);
        } catch (Exception ignored) {
            return state;
        }
    }
}
