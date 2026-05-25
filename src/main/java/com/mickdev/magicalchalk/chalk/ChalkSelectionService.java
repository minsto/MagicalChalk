package com.mickdev.magicalchalk.chalk;

import com.mickdev.magicalchalk.builder.BuilderPlayerState;
import com.mickdev.magicalchalk.builder.BuilderSelectionBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public final class ChalkSelectionService {

    private ChalkSelectionService() {
    }

    public static boolean isComplete(ChalkSelectionData data) {
        return data != null
                && data.getStage() == ChalkSelectionStage.COMPLETE
                && data.getCornerA() != null
                && data.getCornerB() != null;
    }

    public static BlockPos getMin(ChalkSelectionData data) {
        if (data == null || data.getCornerA() == null || data.getCornerB() == null) {
            return null;
        }
        BlockPos a = data.getCornerA();
        BlockPos b = data.getCornerB();
        return new BlockPos(
                Math.min(a.getX(), b.getX()),
                Math.min(a.getY(), b.getY()),
                Math.min(a.getZ(), b.getZ())
        );
    }

    public static BlockPos getMax(ChalkSelectionData data) {
        if (data == null || data.getCornerA() == null || data.getCornerB() == null) {
            return null;
        }
        BlockPos a = data.getCornerA();
        BlockPos b = data.getCornerB();
        return new BlockPos(
                Math.max(a.getX(), b.getX()),
                Math.max(a.getY(), b.getY()),
                Math.max(a.getZ(), b.getZ())
        );
    }

    public static void syncPreview(ServerPlayer player, ChalkSelectionData data) {
        if (data == null) {
            clearPreview(player);
            return;
        }

        List<BlockPos> markers = new ArrayList<>(2);
        if (data.getCornerA() != null) {
            markers.add(data.getCornerA());
        }
        if (data.getCornerB() != null) {
            markers.add(data.getCornerB());
        }

        if (data.getCornerA() != null && data.getCornerB() == null) {
            BlockPos corner = data.getCornerA();
            send(player, corner, corner, markers);
            return;
        }

        BlockPos min = getMin(data);
        BlockPos max = getMax(data);
        if (min != null && max != null) {
            send(player, min, max, markers);
        }
    }

    private static void send(ServerPlayer player, BlockPos min, BlockPos max, List<BlockPos> markers) {
        PacketDistributor.sendToPlayer(player, new ShowChalkPreviewPayload(min, max, markers));
    }

    public static void clearPreview(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new ClearChalkPreviewPayload());
    }

    public static int createStructure(ServerPlayer player, String name) {
        ChalkSelectionData data = player.getData(ChalkAttachments.CHALK_SELECTION.get());

        if (!isComplete(data)) {
            if (!BuilderSelectionBridge.tryImportBuilderSelection(player, data)) {
                player.sendSystemMessage(Component.literal(
                        "Selection incomplete: utilise l'outil Selection du Studio (2 clics) ou la Craie."));
                return 0;
            }
        }

        BlockPos min = getMin(data);
        BlockPos max = getMax(data);
        if (min == null || max == null) {
            player.sendSystemMessage(Component.literal("Could not compute selection bounds."));
            return 0;
        }

        ChalkStructure structure = new ChalkStructure();
        String structureId = com.mickdev.magicalchalk.api.StructureIds.parse(name).toString();
        structure.setName(structureId);
        structure.setSizeX(max.getX() - min.getX() + 1);
        structure.setSizeY(max.getY() - min.getY() + 1);
        structure.setSizeZ(max.getZ() - min.getZ() + 1);

        List<ChalkStructureBlock> blocks = new ArrayList<>();

        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int y = min.getY(); y <= max.getY(); y++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    var state = player.serverLevel().getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    blocks.add(new ChalkStructureBlock(pos.subtract(min), id, state.toString()));
                }
            }
        }

        structure.setBlocks(blocks);

        ChalkStructureSavedData saved = ChalkStructureSavedData.get(
                player.serverLevel().getServer().overworld().getDataStorage()
        );
        saved.put(structure);
        com.mickdev.magicalchalk.api.StructureRegistry.indexLoaded(structure);

        clearPreview(player);
        data.resetSelection();
        player.setData(ChalkAttachments.CHALK_SELECTION.get(), data);
        BuilderPlayerState.clearSelection(player);

        player.sendSystemMessage(Component.literal(
                "Structure '" + structureId + "' saved (" + blocks.size() + " blocks)."
        ));
        return 1;
    }
}
