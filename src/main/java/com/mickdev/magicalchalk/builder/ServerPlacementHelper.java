package com.mickdev.magicalchalk.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ServerPlacementHelper {

    private static final double REACH = 96.0D;

    private ServerPlacementHelper() {
    }

    /** Same logic as client {@code PlacementPreviewHelper} for structure placement in air. */
    public static BlockPos getPlacementOrigin(ServerPlayer player) {
        HitResult hit = player.pick(REACH, 0.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            return blockHit.getBlockPos().relative(blockHit.getDirection());
        }

        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(REACH));
        BlockHitResult ray = player.level().clip(new ClipContext(
                eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (ray.getType() == HitResult.Type.BLOCK) {
            return ray.getBlockPos().relative(ray.getDirection());
        }

        return player.blockPosition().relative(player.getDirection(), 2);
    }
}
