package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.chalk.ChalkAttachments;
import com.mickdev.magicalchalk.chalk.ChalkSelectionData;
import com.mickdev.magicalchalk.chalk.ChalkSelectionService;
import com.mickdev.magicalchalk.chalk.ChalkSelectionStage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class BuilderSelectionBridge {

    private BuilderSelectionBridge() {
    }

    public static void applySelection(ServerPlayer player, BlockPos a, BlockPos b) {
        BlockPos min = new BlockPos(
                Math.min(a.getX(), b.getX()),
                Math.min(a.getY(), b.getY()),
                Math.min(a.getZ(), b.getZ())
        );
        BlockPos max = new BlockPos(
                Math.max(a.getX(), b.getX()),
                Math.max(a.getY(), b.getY()),
                Math.max(a.getZ(), b.getZ())
        );

        BuilderPlayerState.setSelection(player, a, b);
        BuilderClipboard.copyRegion(player, min, max);

        ChalkSelectionData data = player.getData(ChalkAttachments.CHALK_SELECTION.get());
        data.setSelecting(true);
        data.setStage(ChalkSelectionStage.COMPLETE);
        data.setCornerA(min);
        data.setCornerB(max);
        player.setData(ChalkAttachments.CHALK_SELECTION.get(), data);
        ChalkSelectionService.syncPreview(player, data);

        int vol = (max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
        player.sendSystemMessage(Component.literal(
                "Selection: " + min.toShortString() + " -> " + max.toShortString()
                        + " (" + vol + " blocs) — pret pour /chalk magic create <nom>"
        ));
    }

    public static boolean tryImportBuilderSelection(ServerPlayer player, ChalkSelectionData data) {
        if (ChalkSelectionService.isComplete(data)) {
            return true;
        }
        if (!BuilderPlayerState.hasSelection(player)) {
            return false;
        }
        BlockPos min = BuilderPlayerState.getSelectionMin(player);
        BlockPos max = BuilderPlayerState.getSelectionMax(player);
        data.setSelecting(true);
        data.setStage(ChalkSelectionStage.COMPLETE);
        data.setCornerA(min);
        data.setCornerB(max);
        player.setData(ChalkAttachments.CHALK_SELECTION.get(), data);
        return true;
    }
}
