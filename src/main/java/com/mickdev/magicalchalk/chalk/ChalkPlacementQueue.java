package com.mickdev.magicalchalk.chalk;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = com.mickdev.magicalchalk.MagicalChalk.MODID)
public final class ChalkPlacementQueue {

    private static final int BLOCKS_PER_TICK = 2_500;
    private static final List<QueueEntry> QUEUE = new ArrayList<>();

    private ChalkPlacementQueue() {
    }

    public static void enqueue(ServerPlayer player, BlockPos origin, ChalkStructure structure, Rotation rotation) {
        if (structure == null || structure.getBlocks() == null || structure.getBlocks().isEmpty()) {
            return;
        }

        QUEUE.removeIf(q -> q.playerId.equals(player.getUUID()));
        int volume = ChalkPlacementService.structureVolume(structure);
        QUEUE.add(new QueueEntry(player.getUUID(), origin.immutable(), structure, rotation, volume));
        player.sendSystemMessage(Component.literal(
                "Placement progressif: " + StructureInfoFormatter.displayTitle(structure)
                        + " (" + StructureInfoFormatter.formatCount(structure.getBlocks().size()) + " blocs)"
                        + " — nettoyage du volume..."
        ));
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (QUEUE.isEmpty()) {
            return;
        }

        Iterator<QueueEntry> it = QUEUE.iterator();
        while (it.hasNext()) {
            QueueEntry entry = it.next();

            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.playerId);
            if (player == null) {
                it.remove();
                continue;
            }

            ServerLevel level = player.serverLevel();
            int budget = BLOCKS_PER_TICK;

            if (entry.phase == Phase.CLEAR) {
                while (entry.clearIndex < entry.clearVolume && budget > 0) {
                    BlockPos relative = entry.relativeFromClearIndex();
                    BlockPos rotatedRelative = ChalkPlacementService.rotate(relative, entry.rotation);
                    BlockPos finalPos = entry.origin.offset(rotatedRelative);
                    if (finalPos.getY() >= level.getMinBuildHeight()
                            && finalPos.getY() < level.getMaxBuildHeight()
                            && level.isLoaded(finalPos)) {
                        ChalkPlacementService.destroyObstacleAt(level, finalPos);
                    }
                    entry.clearIndex++;
                    budget--;
                }
                if (entry.clearIndex >= entry.clearVolume) {
                    entry.phase = Phase.PLACE;
                }
                continue;
            }

            while (entry.placeIndex < entry.structure.getBlocks().size() && budget > 0) {
                ChalkStructureBlock block = entry.structure.getBlocks().get(entry.placeIndex++);
                BlockPos rotatedRelative = ChalkPlacementService.rotate(block.relativePos(), entry.rotation);
                BlockPos finalPos = entry.origin.offset(rotatedRelative);

                if (finalPos.getY() < level.getMinBuildHeight() || finalPos.getY() >= level.getMaxBuildHeight()) {
                    budget--;
                    continue;
                }

                BlockState state = ChalkPlacementService.restoreState(block);
                if (state == null || state.isAir()) {
                    budget--;
                    continue;
                }

                try {
                    state = state.rotate(level, finalPos, entry.rotation);
                } catch (Exception ignored) {
                }

                ChalkPlacementService.placeBlockReplacing(level, finalPos, state);
                budget--;
            }

            if (entry.phase == Phase.PLACE && entry.placeIndex >= entry.structure.getBlocks().size()) {
                player.sendSystemMessage(Component.literal(
                        "Placement termine: " + StructureInfoFormatter.displayTitle(entry.structure)
                                + " (obstacles supprimes)"
                ));
                it.remove();
            }
        }
    }

    private enum Phase {
        CLEAR,
        PLACE
    }

    private static final class QueueEntry {
        private final UUID playerId;
        private final BlockPos origin;
        private final ChalkStructure structure;
        private final Rotation rotation;
        private final int clearVolume;
        private final int sizeX;
        private final int sizeY;
        private final int sizeZ;
        private Phase phase = Phase.CLEAR;
        private int clearIndex;
        private int placeIndex;

        private QueueEntry(UUID playerId, BlockPos origin, ChalkStructure structure, Rotation rotation, int clearVolume) {
            this.playerId = playerId;
            this.origin = origin;
            this.structure = structure;
            this.rotation = rotation;
            this.clearVolume = clearVolume;
            this.sizeX = Math.max(1, structure.getSizeX());
            this.sizeY = Math.max(1, structure.getSizeY());
            this.sizeZ = Math.max(1, structure.getSizeZ());
        }

        private BlockPos relativeFromClearIndex() {
            int perLayer = sizeY * sizeZ;
            int x = clearIndex / perLayer;
            int rem = clearIndex % perLayer;
            int y = rem / sizeZ;
            int z = rem % sizeZ;
            return new BlockPos(x, y, z);
        }
    }
}
