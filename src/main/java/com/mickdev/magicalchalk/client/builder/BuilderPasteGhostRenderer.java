package com.mickdev.magicalchalk.client.builder;

import com.mickdev.magicalchalk.client.PreviewVolumeShell;
import com.mickdev.magicalchalk.builder.BuilderTool;
import com.mickdev.magicalchalk.chalk.ChalkPreviewCache;
import com.mickdev.magicalchalk.chalk.ChalkStructureBlock;
import com.mickdev.magicalchalk.chalk.ChalkPlacementService;
import com.mickdev.magicalchalk.chalk.ClientPreviewBlock;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.List;

@EventBusSubscriber(modid = com.mickdev.magicalchalk.MagicalChalk.MODID, value = Dist.CLIENT)
public final class BuilderPasteGhostRenderer {

    private static final float GHOST_ALPHA = 0.55F;
    private static final float SHELL_ALPHA = 0.12F;

    private BuilderPasteGhostRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        if (!BuilderClientState.isActive()
                || BuilderClientState.getTool() != BuilderTool.PASTE
                || BuilderClientState.isMovementFrozen()
                || !BuilderClipboardClientCache.isVisible()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        List<ClientPreviewBlock> blocks = BuilderClipboardClientCache.getBlocks();
        BlockPos origin = BuilderClientState.placementOrigin(player);
        Vec3 cam = event.getCamera().getPosition();

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        RenderType renderType = RenderType.translucent();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(0.15F, 0.25F, 1.0F, GHOST_ALPHA);

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        renderVolumeShell(poseStack, buffer, origin, cam);

        for (ClientPreviewBlock entry : blocks) {
            BlockPos worldPos = origin.offset(entry.relativePos());

            BlockState state = ChalkPlacementService.restoreState(new ChalkStructureBlock(
                    entry.relativePos(),
                    ResourceLocation.parse(entry.blockId()),
                    entry.blockStateString()
            ));

            if (state == null || state.isAir()) {
                continue;
            }

            poseStack.pushPose();
            poseStack.translate(worldPos.getX(), worldPos.getY(), worldPos.getZ());

            int light = LevelRenderer.getLightColor(mc.level, worldPos);
            mc.getBlockRenderer().renderSingleBlock(
                    state,
                    poseStack,
                    buffer,
                    light,
                    OverlayTexture.NO_OVERLAY
            );
            poseStack.popPose();
        }

        renderBounds(poseStack, buffer, origin, cam);

        poseStack.popPose();
        buffer.endBatch(renderType);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void renderVolumeShell(PoseStack poseStack, MultiBufferSource buffer, BlockPos origin, Vec3 cam) {
        int sx = BuilderClipboardClientCache.getSizeX();
        int sy = BuilderClipboardClientCache.getSizeY();
        int sz = BuilderClipboardClientCache.getSizeZ();
        if (sx <= 0 || sy <= 0 || sz <= 0) {
            return;
        }

        int x1 = origin.getX();
        int y1 = origin.getY();
        int z1 = origin.getZ();
        int x2 = x1 + sx;
        int y2 = y1 + sy;
        int z2 = z1 + sz;

        AABB box = new AABB(x1, y1, z1, x2, y2, z2).move(-cam.x, -cam.y, -cam.z);
        PreviewVolumeShell.render(poseStack, buffer, box, 0.15F, 0.25F, 1.0F, SHELL_ALPHA);
    }

    private static void renderBounds(PoseStack poseStack, MultiBufferSource buffer, BlockPos origin, Vec3 cam) {
        int sx = BuilderClipboardClientCache.getSizeX();
        int sy = BuilderClipboardClientCache.getSizeY();
        int sz = BuilderClipboardClientCache.getSizeZ();
        if (sx <= 0 || sy <= 0 || sz <= 0) {
            return;
        }

        int x1 = origin.getX();
        int y1 = origin.getY();
        int z1 = origin.getZ();
        int x2 = x1 + sx;
        int y2 = y1 + sy;
        int z2 = z1 + sz;

        AABB box = new AABB(x1, y1, z1, x2, y2, z2).move(-cam.x, -cam.y, -cam.z);
        LevelRenderer.renderLineBox(
                poseStack,
                buffer.getBuffer(RenderType.lines()),
                box,
                ChalkPreviewCache.red(),
                ChalkPreviewCache.green(),
                ChalkPreviewCache.blue(),
                1.0F
        );
    }
}
