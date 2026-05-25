package com.mickdev.magicalchalk.client.builder;

import com.mickdev.magicalchalk.builder.BuilderGeometry;
import com.mickdev.magicalchalk.builder.BuilderPlacementMode;
import com.mickdev.magicalchalk.builder.BuilderTool;
import com.mickdev.magicalchalk.chalk.StructurePreviewSampler;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.List;

@EventBusSubscriber(modid = com.mickdev.magicalchalk.MagicalChalk.MODID, value = Dist.CLIENT)
public final class BuilderToolGhostRenderer {

    private static final float BUILD_ALPHA = 0.62F;
    private static final float ERASE_ALPHA = 0.5F;

    private BuilderToolGhostRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        if (!BuilderClientState.isActive() || BuilderClientState.isMovementFrozen()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        BlockPos target = BuilderClientState.placementOrigin(player);
        BuilderTool tool = BuilderClientState.getTool();
        BlockPos pending = BuilderClientState.getPendingA();
        List<BlockPos> positions = BuilderGeometry.preview(
                tool, target, pending,
                BuilderClientState.getPendingWidth(),
                BuilderClientState.getBuildStage(),
                BuilderPlacementMode.NORMAL);
        if (positions.isEmpty()) {
            return;
        }

        positions = StructurePreviewSampler.samplePositions(positions);

        boolean erase = tool == BuilderTool.ERASE;
        boolean selection = tool == BuilderTool.SELECTION;
        BlockState ghostState = erase
                ? Blocks.RED_STAINED_GLASS.defaultBlockState()
                : selection
                ? Blocks.YELLOW_STAINED_GLASS.defaultBlockState()
                : Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();

        Vec3 cam = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        RenderType renderType = RenderType.translucent();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (erase) {
            RenderSystem.setShaderColor(1.0F, 0.35F, 0.35F, ERASE_ALPHA);
        } else {
            RenderSystem.setShaderColor(0.2F, 0.55F, 1.0F, BUILD_ALPHA);
        }

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        for (BlockPos pos : positions) {
            if (!mc.level.isLoaded(pos)) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(pos.getX(), pos.getY(), pos.getZ());
            int light = LevelRenderer.getLightColor(mc.level, pos);
            mc.getBlockRenderer().renderSingleBlock(
                    ghostState,
                    poseStack,
                    buffer,
                    light,
                    OverlayTexture.NO_OVERLAY
            );
            poseStack.popPose();
        }

        renderBounds(poseStack, buffer, positions, cam);

        if (pending != null && tool.needsSecondClick()) {
            AABB marker = new AABB(pending).inflate(0.002D);
            var lines = buffer.getBuffer(RenderType.lines());
            RenderSystem.lineWidth(2.5F);
            LevelRenderer.renderLineBox(poseStack, lines, marker, 1.0F, 0.95F, 0.15F, 1.0F);
            buffer.endBatch(RenderType.lines());
            RenderSystem.lineWidth(1.0F);
        }

        poseStack.popPose();
        buffer.endBatch(renderType);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void renderBounds(PoseStack poseStack, MultiBufferSource buffer, List<BlockPos> positions, Vec3 cam) {
        if (positions.size() < 2) {
            return;
        }

        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : positions) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }

        AABB box = new AABB(minX, minY, minZ, maxX + 1.0D, maxY + 1.0D, maxZ + 1.0D)
                .move(-cam.x, -cam.y, -cam.z);
        LevelRenderer.renderLineBox(
                poseStack,
                buffer.getBuffer(RenderType.lines()),
                box,
                0.2F,
                0.55F,
                1.0F,
                0.95F
        );
    }
}
