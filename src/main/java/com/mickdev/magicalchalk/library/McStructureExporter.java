package com.mickdev.magicalchalk.library;

import com.mickdev.magicalchalk.chalk.ChalkPlacementService;
import com.mickdev.magicalchalk.chalk.ChalkStructure;
import com.mickdev.magicalchalk.chalk.ChalkStructureBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Export MagicalChalk structures to vanilla Minecraft structure template NBT (.nbt). */
public final class McStructureExporter {

    private McStructureExporter() {
    }

    public static void export(ChalkStructure structure, Path output) throws IOException {
        if (structure == null || structure.getBlocks() == null) {
            throw new IOException("Invalid structure.");
        }

        ListTag palette = new ListTag();
        Map<String, Integer> paletteIndex = new LinkedHashMap<>();
        ListTag blocks = new ListTag();

        List<ChalkStructureBlock> source = structure.getBlocks();
        for (ChalkStructureBlock block : source) {
            if (block == null || block.relativePos() == null || block.blockId() == null) {
                continue;
            }
            BlockState state = ChalkPlacementService.restoreState(block);
            if (state == null || state.isAir()) {
                continue;
            }

            String paletteKey = state.toString();
            int index = paletteIndex.computeIfAbsent(paletteKey, key -> {
                int idx = palette.size();
                palette.add(NbtUtils.writeBlockState(state));
                return idx;
            });

            BlockPos pos = block.relativePos();
            ListTag posTag = new ListTag();
            posTag.add(IntTag.valueOf(pos.getX()));
            posTag.add(IntTag.valueOf(pos.getY()));
            posTag.add(IntTag.valueOf(pos.getZ()));

            CompoundTag blockTag = new CompoundTag();
            blockTag.put("pos", posTag);
            blockTag.putInt("state", index);
            blocks.add(blockTag);
        }

        ListTag sizeTag = new ListTag();
        sizeTag.add(IntTag.valueOf(structure.getSizeX()));
        sizeTag.add(IntTag.valueOf(structure.getSizeY()));
        sizeTag.add(IntTag.valueOf(structure.getSizeZ()));

        CompoundTag root = new CompoundTag();
        root.put("size", sizeTag);
        root.put("palette", palette);
        root.put("blocks", blocks);
        root.put("entities", new ListTag());

        if (output.getParent() != null) {
            Files.createDirectories(output.getParent());
        }
        try (var out = Files.newOutputStream(output)) {
            NbtIo.writeCompressed(root, out);
        }
    }
}
