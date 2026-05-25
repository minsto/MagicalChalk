package com.mickdev.magicalchalk.client;

import com.mickdev.magicalchalk.chalk.ChalkPlacementService;
import com.mickdev.magicalchalk.chalk.ChalkPreviewCache;
import com.mickdev.magicalchalk.chalk.ChalkStructureBlock;
import com.mickdev.magicalchalk.chalk.ClientPreviewBlock;
import com.mickdev.magicalchalk.chalk.MagicalChalkClientPreviewCache;
import com.mickdev.magicalchalk.chalk.StructurePreviewSampler;
import com.mickdev.magicalchalk.item.MagicalChalkItem;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.List;

@EventBusSubscriber(modid = com.mickdev.magicalchalk.MagicalChalk.MODID, value = Dist.CLIENT)
public final class StructureGhostRenderer {

    private static final float GHOST_ALPHA = 0.55F;
    private static final float SHELL_ALPHA = 0.12F;
    private static final float VOLUME_SHELL_ALPHA = 0.28F;

    private StructureGhostRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !MagicalChalkClientPreviewCache.isVisible()) {
            return;
        }

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof MagicalChalkItem)) {
            return;
        }

        StructurePreviewSampler.MagicalChalkPreviewMode mode = MagicalChalkClientPreviewCache.getPreviewMode();
        List<ClientPreviewBlock> blocks = MagicalChalkClientPreviewCache.getBlocks();
        BlockPos origin = PlacementPreviewHelper.getPlacementOrigin(player);
        Rotation rotation = ChalkPlacementService.getPlacementRotation(player);
        Vec3 cam = event.getCamera().getPosition();

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        RenderType renderType = RenderType.translucent();
        boolean volumePreview = mode == StructurePreviewSampler.MagicalChalkPreviewMode.VOLUME;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(0.15F, 0.25F, 1.0F, GHOST_ALPHA);

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        renderVolumeShell(poseStack, buffer, origin, rotation, cam, volumePreview);

        for (ClientPreviewBlock entry : blocks) {
            BlockPos rotated = ChalkPlacementService.rotate(entry.relativePos(), rotation);
                BlockPos worldPos = origin.offset(rotated);

                BlockState state = ChalkPlacementService.restoreState(new ChalkStructureBlock(
                        entry.relativePos(),
                        ResourceLocation.parse(entry.blockId()),
                        entry.blockStateString()
                ));

                if (state == null || state.isAir()) {
                    continue;
                }

                try {
                    state = state.rotate(mc.level, worldPos, rotation);
                } catch (Exception ignored) {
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

        renderBounds(poseStack, buffer, origin, rotation, cam);

        poseStack.popPose();
        buffer.endBatch(renderType);
        buffer.endBatch(RenderType.lines());
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void renderVolumeShell(
            PoseStack poseStack,
            MultiBufferSource buffer,
            BlockPos origin,
            Rotation rotation,
            Vec3 cam,
            boolean volumePreview
    ) {
        int sx = MagicalChalkClientPreviewCache.getSizeX();
        int sy = MagicalChalkClientPreviewCache.getSizeY();
        int sz = MagicalChalkClientPreviewCache.getSizeZ();
        if (sx <= 0 || sy <= 0 || sz <= 0) {
            return;
        }

        BlockPos[] corners = {
                new BlockPos(0, 0, 0),
                new BlockPos(sx, sy, sz)
        };
        BlockPos min = origin.offset(ChalkPlacementService.rotate(corners[0], rotation));
        BlockPos max = origin.offset(ChalkPlacementService.rotate(corners[1], rotation));

        int x1 = Math.min(min.getX(), max.getX());
        int y1 = Math.min(min.getY(), max.getY());
        int z1 = Math.min(min.getZ(), max.getZ());
        int x2 = Math.max(min.getX(), max.getX());
        int y2 = Math.max(min.getY(), max.getY());
        int z2 = Math.max(min.getZ(), max.getZ());

        AABB box = new AABB(x1, y1, z1, x2, y2, z2).move(-cam.x, -cam.y, -cam.z);
        float alpha = volumePreview ? VOLUME_SHELL_ALPHA : SHELL_ALPHA;
        PreviewVolumeShell.render(poseStack, buffer, box, 0.15F, 0.25F, 1.0F, alpha);
    }

    private static void renderBounds(
            PoseStack poseStack,
            MultiBufferSource buffer,
            BlockPos origin,
            Rotation rotation,
            Vec3 cam
    ) {
        int sx = MagicalChalkClientPreviewCache.getSizeX();
        int sy = MagicalChalkClientPreviewCache.getSizeY();
        int sz = MagicalChalkClientPreviewCache.getSizeZ();
        if (sx <= 0 || sy <= 0 || sz <= 0) {
            return;
        }

        BlockPos[] corners = {
                new BlockPos(0, 0, 0),
                new BlockPos(sx - 1, sy - 1, sz - 1)
        };

        BlockPos min = origin.offset(ChalkPlacementService.rotate(corners[0], rotation));
        BlockPos max = origin.offset(ChalkPlacementService.rotate(corners[1], rotation));

        int x1 = Math.min(min.getX(), max.getX());
        int y1 = Math.min(min.getY(), max.getY());
        int z1 = Math.min(min.getZ(), max.getZ());
        int x2 = Math.max(min.getX(), max.getX()) + 1;
        int y2 = Math.max(min.getY(), max.getY()) + 1;
        int z2 = Math.max(min.getZ(), max.getZ()) + 1;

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
