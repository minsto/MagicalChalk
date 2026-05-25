package com.mickdev.magicalchalk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/** Semi-transparent faces for large structure preview volumes. */
public final class PreviewVolumeShell {

    private PreviewVolumeShell() {
    }

    public static void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            AABB box,
            float r,
            float g,
            float b,
            float alpha
    ) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.translucent());
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;
        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;

        quad(consumer, pose, matrix, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, 0, -1, 0, r, g, b, alpha);
        quad(consumer, pose, matrix, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, 0, 1, 0, r, g, b, alpha);
        quad(consumer, pose, matrix, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, 0, 0, -1, r, g, b, alpha);
        quad(consumer, pose, matrix, x2, y1, z2, x2, y2, z2, x1, y2, z2, x1, y1, z2, 0, 0, 1, r, g, b, alpha);
        quad(consumer, pose, matrix, x1, y1, z2, x1, y2, z2, x1, y2, z1, x1, y1, z1, -1, 0, 0, r, g, b, alpha);
        quad(consumer, pose, matrix, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, 1, 0, 0, r, g, b, alpha);
    }

    private static void quad(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            Matrix4f matrix,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            float nx, float ny, float nz,
            float r, float g, float b, float alpha
    ) {
        vertex(consumer, pose, matrix, x1, y1, z1, nx, ny, nz, r, g, b, alpha);
        vertex(consumer, pose, matrix, x2, y2, z2, nx, ny, nz, r, g, b, alpha);
        vertex(consumer, pose, matrix, x3, y3, z3, nx, ny, nz, r, g, b, alpha);
        vertex(consumer, pose, matrix, x4, y4, z4, nx, ny, nz, r, g, b, alpha);
    }

    private static void vertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            Matrix4f matrix,
            float x,
            float y,
            float z,
            float nx,
            float ny,
            float nz,
            float r,
            float g,
            float b,
            float alpha
    ) {
        consumer.addVertex(matrix, x, y, z)
                .setColor(r, g, b, alpha)
                .setUv(0.0F, 0.0F)
                .setUv2(240, 240)
                .setNormal(pose, nx, ny, nz);
    }
}
