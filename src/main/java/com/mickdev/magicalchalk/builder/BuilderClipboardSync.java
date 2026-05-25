package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.chalk.ClientPreviewBlock;
import com.mickdev.magicalchalk.chalk.StructurePreviewSampler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public final class BuilderClipboardSync {

    private BuilderClipboardSync() {
    }

    public static void syncTo(ServerPlayer player) {
        List<BuilderClipboard.ClipboardBlock> clip = BuilderClipboard.getBlocks(player);
        if (clip.isEmpty()) {
            PacketDistributor.sendToPlayer(player, new ClearBuilderClipboardPreviewPayload());
            return;
        }

        int maxX = 0;
        int maxY = 0;
        int maxZ = 0;
        for (BuilderClipboard.ClipboardBlock entry : clip) {
            maxX = Math.max(maxX, entry.relative().getX());
            maxY = Math.max(maxY, entry.relative().getY());
            maxZ = Math.max(maxZ, entry.relative().getZ());
        }

        List<StructurePreviewSampler.BuilderClipboardBlockView> views = new ArrayList<>(clip.size());
        for (BuilderClipboard.ClipboardBlock entry : clip) {
            views.add(new StructurePreviewSampler.BuilderClipboardBlockView() {
                @Override
                public BlockPos relative() {
                    return entry.relative();
                }

                @Override
                public net.minecraft.resources.ResourceLocation blockId() {
                    return entry.blockId();
                }

                @Override
                public String blockStateString() {
                    return entry.blockStateString();
                }
            });
        }

        List<ClientPreviewBlock> preview = StructurePreviewSampler.sampleClipboard(views);

        PacketDistributor.sendToPlayer(player, new BuilderClipboardPreviewPayload(
                maxX + 1,
                maxY + 1,
                maxZ + 1,
                preview
        ));
    }

    public static void clear(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new ClearBuilderClipboardPreviewPayload());
    }
}
