package com.mickdev.magicalchalk.chalk;

import com.mickdev.magicalchalk.item.MagicalChalkItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = com.mickdev.magicalchalk.MagicalChalk.MODID)
public final class MagicalChalkPreviewSync {

    private static final String LAST_PREVIEW_KEY = "MagicalChalkLastPreview";

    private MagicalChalkPreviewSync() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        if (player.tickCount % 5 != 0) {
            return;
        }

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof MagicalChalkItem)) {
            clearIfNeeded(player);
            return;
        }

        String structureName = MagicalChalkItemData.getStructureName(stack);
        if (structureName == null || structureName.isBlank()) {
            clearIfNeeded(player);
            return;
        }

        ChalkStructureSavedData saved = ChalkStructureSavedData.get(
                player.serverLevel().getServer().overworld().getDataStorage()
        );

        ChalkStructure structure = saved.getStructure(structureName);
        if (structure == null) {
            clearIfNeeded(player);
            return;
        }

        if (structure.getSizeX() <= 0 || structure.getSizeY() <= 0 || structure.getSizeZ() <= 0) {
            clearIfNeeded(player);
            return;
        }

        String previewKey = previewKey(structure);
        String last = player.getPersistentData().getString(LAST_PREVIEW_KEY);
        if (previewKey.equals(last)) {
            return;
        }

        StructurePreviewSampler.MagicalChalkPreviewSample sample =
                StructurePreviewSampler.sampleForMagicalChalk(structure);

        PacketDistributor.sendToPlayer(
                player,
                new MagicalChalkStructurePreviewPayload(
                        structure.getName(),
                        structure.getSizeX(),
                        structure.getSizeY(),
                        structure.getSizeZ(),
                        sample.mode().ordinal(),
                        sample.blocks()
                )
        );

        player.getPersistentData().putString(LAST_PREVIEW_KEY, previewKey);
    }

    static String previewKey(ChalkStructure structure) {
        int blocks = structure.getBlocks() == null ? 0 : structure.getBlocks().size();
        return structure.getName().toLowerCase() + "|" + structure.getSizeX()
                + "x" + structure.getSizeY() + "x" + structure.getSizeZ() + "|" + blocks + "|v3";
    }

    private static void clearIfNeeded(ServerPlayer player) {
        String last = player.getPersistentData().getString(LAST_PREVIEW_KEY);
        if (last == null || last.isBlank()) {
            return;
        }

        PacketDistributor.sendToPlayer(player, new ClearMagicalChalkStructurePreviewPayload());
        player.getPersistentData().remove(LAST_PREVIEW_KEY);
    }
}
