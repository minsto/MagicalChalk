package com.mickdev.magicalchalk.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class PlacementPreviewHelper {

    private static final double REACH = 96.0D;

    private PlacementPreviewHelper() {
    }

    public static BlockPos getPlacementOrigin(LocalPlayer player) {
        if (player == null) {
            return BlockPos.ZERO;
        }

        Minecraft mc = Minecraft.getInstance();
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            return blockHit.getBlockPos().relative(blockHit.getDirection());
        }

        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getViewVector(1.0F).scale(REACH);
        Vec3 end = eye.add(look);

        ClipContext ctx = new ClipContext(
                eye,
                end,
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE,
                player
        );

        BlockHitResult ray = player.level().clip(ctx);
        if (ray.getType() == HitResult.Type.BLOCK) {
            return ray.getBlockPos().relative(ray.getDirection());
        }

        return player.blockPosition().relative(player.getDirection(), 2);
    }
}
