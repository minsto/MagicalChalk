package com.mickdev.magicalchalk.client;

import com.mickdev.magicalchalk.chalk.ChalkPreviewCache;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = com.mickdev.magicalchalk.MagicalChalk.MODID, value = Dist.CLIENT)
public final class ChalkGhostRenderer {

    private static final float MARKER_ALPHA = 0.95F;
    private static final float BOX_ALPHA = 0.85F;

    private ChalkGhostRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }

        if (!ChalkPreviewCache.isVisible()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        BlockPos min = ChalkPreviewCache.getMin();
        BlockPos max = ChalkPreviewCache.getMax();
        if (min == null || max == null) {
            return;
        }

        Vec3 cam = event.getCamera().getPosition();
        float r = ChalkPreviewCache.red();
        float g = ChalkPreviewCache.green();
        float b = ChalkPreviewCache.blue();

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer lines = bufferSource.getBuffer(RenderType.lines());

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.lineWidth(2.0F);

        for (BlockPos marker : ChalkPreviewCache.getMarkers()) {
            renderBlockGhost(poseStack, lines, marker, cam, r, g, b, MARKER_ALPHA);
        }

        if (!min.equals(max)) {
            AABB box = new AABB(
                    min.getX(), min.getY(), min.getZ(),
                    max.getX() + 1.0D, max.getY() + 1.0D, max.getZ() + 1.0D
            ).move(-cam.x, -cam.y, -cam.z);
            LevelRenderer.renderLineBox(poseStack, lines, box, r, g, b, BOX_ALPHA);
        }

        bufferSource.endBatch(RenderType.lines());
        RenderSystem.lineWidth(1.0F);
        RenderSystem.disableBlend();
    }

    private static void renderBlockGhost(
            PoseStack poseStack,
            VertexConsumer consumer,
            BlockPos pos,
            Vec3 cam,
            float r,
            float g,
            float b,
            float alpha
    ) {
        AABB box = new AABB(pos).move(-cam.x, -cam.y, -cam.z);
        LevelRenderer.renderLineBox(poseStack, consumer, box, r, g, b, alpha);
    }
}
