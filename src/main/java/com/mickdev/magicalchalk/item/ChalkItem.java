package com.mickdev.magicalchalk.item;

import com.mickdev.magicalchalk.chalk.ChalkAttachments;
import com.mickdev.magicalchalk.chalk.ChalkSelectionData;
import com.mickdev.magicalchalk.chalk.ChalkSelectionService;
import com.mickdev.magicalchalk.chalk.ChalkSelectionStage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class ChalkItem extends Item {

    public ChalkItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }

        ChalkSelectionData data = player.getData(ChalkAttachments.CHALK_SELECTION.get());
        ensureSelecting(data, player);

        BlockPos clickedPos = context.getClickedPos();

        switch (data.getStage()) {
            case WAITING_CORNER_1 -> {
                data.setCornerA(clickedPos);
                data.setStage(ChalkSelectionStage.WAITING_CORNER_2);
                player.setData(ChalkAttachments.CHALK_SELECTION.get(), data);
                ChalkSelectionService.syncPreview(player, data);
                player.sendSystemMessage(Component.translatable("magicalchalk.chalk.corner1", format(clickedPos)));
            }
            case WAITING_CORNER_2 -> {
                data.setCornerB(clickedPos);
                data.setStage(ChalkSelectionStage.COMPLETE);
                player.setData(ChalkAttachments.CHALK_SELECTION.get(), data);
                ChalkSelectionService.syncPreview(player, data);
                player.sendSystemMessage(Component.translatable("magicalchalk.chalk.corner2", format(clickedPos)));
                player.sendSystemMessage(Component.translatable("magicalchalk.chalk.selection_done"));
            }
            case COMPLETE -> player.sendSystemMessage(Component.translatable("magicalchalk.chalk.selection_complete"));
            default -> {
                data.setSelecting(true);
                data.setCornerA(clickedPos);
                data.setStage(ChalkSelectionStage.WAITING_CORNER_2);
                player.setData(ChalkAttachments.CHALK_SELECTION.get(), data);
                ChalkSelectionService.syncPreview(player, data);
                player.sendSystemMessage(Component.translatable("magicalchalk.chalk.corner1", format(clickedPos)));
            }
        }

        return InteractionResult.SUCCESS;
    }

    private static void ensureSelecting(ChalkSelectionData data, ServerPlayer player) {
        if (!data.isSelecting()) {
            data.setSelecting(true);
            data.setStage(ChalkSelectionStage.WAITING_CORNER_1);
            player.setData(ChalkAttachments.CHALK_SELECTION.get(), data);
        }
    }

    private static String format(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }
}
