package com.mickdev.magicalchalk.client.builder;

import com.mickdev.magicalchalk.builder.BuilderPlacementMode;
import com.mickdev.magicalchalk.builder.BuilderSelectBlockPayload;
import com.mickdev.magicalchalk.builder.BuilderSelectToolPayload;
import com.mickdev.magicalchalk.builder.BuilderTool;
import com.mickdev.magicalchalk.builder.BuilderUseToolPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class BuilderInputHandler {

    private static final double REACH = 128.0D;
    private static int repeatCooldown;

    private BuilderInputHandler() {
    }

    public static void tick() {
        if (!BuilderClientState.isActive()) {
            repeatCooldown = 0;
            return;
        }
        if (repeatCooldown > 0) {
            repeatCooldown--;
        }
    }

    public static void activateTool(boolean erase) {
        if (!BuilderClientState.isActive() || BuilderClientState.isMovementFrozen()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        BlockPos pos = erase ? getLookedBlock(player) : BuilderClientState.placementOrigin(player);
        BuilderTool tool = erase ? BuilderTool.ERASE : BuilderClientState.getTool();
        if (tool.usesWidthHeightClicks()) {
            int stage = BuilderClientState.getBuildStage();
            if (stage == 0) {
                BuilderClientState.setPendingA(pos);
                BuilderClientState.setBuildStage(1);
            } else if (stage == 1) {
                BlockPos anchor = BuilderClientState.getPendingA();
                if (anchor == null) {
                    BuilderClientState.setPendingA(pos);
                    BuilderClientState.setBuildStage(1);
                } else {
                    BuilderClientState.setPendingWidth(new BlockPos(pos.getX(), anchor.getY(), pos.getZ()));
                    BuilderClientState.setBuildStage(2);
                }
            } else {
                BuilderClientState.clearBuildFlow();
            }
        } else if (tool.needsSecondClick()) {
            if (BuilderClientState.getPendingA() == null) {
                BuilderClientState.setPendingA(pos);
            } else {
                BuilderClientState.clearPendingA();
            }
        } else {
            BuilderClientState.clearPendingA();
        }
        PacketDistributor.sendToServer(new BuilderUseToolPayload(
                pos.getX(), pos.getY(), pos.getZ(), erase, BuilderPlacementMode.NORMAL.ordinal()));
        repeatCooldown = 1;
    }

    public static void activateToolRepeat(boolean erase) {
        activateTool(erase);
    }

    public static void selectTool(BuilderTool tool) {
        BuilderClientState.setTool(tool);
        BuilderClientState.closeToolPicker();
        PacketDistributor.sendToServer(new BuilderSelectToolPayload(tool.ordinal()));
    }

    public static void selectBlock(ResourceLocation blockId) {
        if (blockId == null) {
            return;
        }
        BuilderClientState.setBlockId(blockId.toString());
        PacketDistributor.sendToServer(new BuilderSelectBlockPayload(blockId.toString()));
    }

    public static BlockPos getLookedBlock(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            return blockHit.getBlockPos();
        }

        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(REACH));
        BlockHitResult ray = player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (ray.getType() == HitResult.Type.BLOCK) {
            return ray.getBlockPos();
        }
        return player.blockPosition();
    }

    public static boolean isUiBlocking(double mouseX, double mouseY, int screenW, int screenH) {
        if (BuilderStudioOverlay.isMouseOverSidebar(mouseX, screenW)) {
            return true;
        }
        if (BuilderClientState.isToolPickerVisible() && BuilderToolPickerOverlay.isOver(mouseX, mouseY, screenW, screenH)) {
            return true;
        }
        return BuilderClientState.isBlockPickerVisible() && BuilderBlockPickerOverlay.isOver(mouseX, mouseY, screenW, screenH);
    }
}
