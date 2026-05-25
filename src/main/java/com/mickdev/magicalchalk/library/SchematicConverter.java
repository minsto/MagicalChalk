package com.mickdev.magicalchalk.library;

import com.mickdev.magicalchalk.chalk.ChalkPlacementService;
import com.mickdev.magicalchalk.chalk.ChalkShareManager;
import com.mickdev.magicalchalk.chalk.ChalkStructure;
import com.mickdev.magicalchalk.chalk.ChalkStructureBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts WorldEdit / Sponge {@code .schem} (gzip NBT) and vanilla structure {@code .nbt} into MagicalChalk JSON.
 */
public final class SchematicConverter {

    private SchematicConverter() {
    }

    public static ChalkStructure convertFile(Path input, String outputName) throws IOException {
        String lower = input.getFileName().toString().toLowerCase();
        if (lower.endsWith(LitematicFormat.FILE_EXTENSION)) {
            return LitematicConverter.convertFile(input, outputName);
        }

        CompoundTag probe = NbtFileReader.readRoot(input);
        if (probe.contains("Regions") && probe.contains("Version")) {
            return LitematicConverter.convertFile(input, outputName);
        }

        ChalkStructure structure = lower.endsWith(".schem")
                ? readSpongeSchematic(input)
                : lower.endsWith(".nbt")
                ? readVanillaStructureNbt(input)
                : null;

        if (structure == null) {
            throw new IOException("Unsupported format. Use .litematic (Litematica/Forgematica), .schem or .nbt");
        }

        structure.setName(com.mickdev.magicalchalk.api.StructureIds.parse(outputName).toString());
        ChalkShareManager.exportStructure(structure);
        return structure;
    }

    private static CompoundTag readRoot(Path path) throws IOException {
        return NbtFileReader.readRoot(path);
    }

    private static ChalkStructure readSpongeSchematic(Path path) throws IOException {
        CompoundTag root = readRoot(path);
        CompoundTag tag = root.contains("Schematic", Tag.TAG_COMPOUND)
                ? root.getCompound("Schematic")
                : root;

        int width = tag.getShort("Width");
        int height = tag.getShort("Height");
        int length = tag.getShort("Length");
        int volume = width * height * length;

        Map<Integer, String> palette = new HashMap<>();
        if (tag.contains("Palette", Tag.TAG_COMPOUND)) {
            CompoundTag paletteTag = tag.getCompound("Palette");
            for (String state : paletteTag.getAllKeys()) {
                palette.put(paletteTag.getInt(state), state);
            }
        }

        byte[] blockData = tag.getByteArray("BlockData");
        List<Integer> indices = decodeVarIntBlockData(blockData, volume);

        List<ChalkStructureBlock> blocks = new ArrayList<>();

        for (int i = 0; i < indices.size() && i < volume; i++) {
            String stateString = palette.get(indices.get(i));
            if (stateString == null || stateString.contains("air")) {
                continue;
            }

            int x = i % width;
            int z = (i / width) % length;
            int y = i / (width * length);

            BlockState state = stateFromString(stateString);
            if (state == null || state.isAir()) {
                continue;
            }

            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            blocks.add(new ChalkStructureBlock(new BlockPos(x, y, z), id, state.toString()));
        }

        ChalkStructure structure = new ChalkStructure();
        structure.setSizeX(width);
        structure.setSizeY(height);
        structure.setSizeZ(length);
        structure.setBlocks(blocks);
        return structure;
    }

    private static List<Integer> decodeVarIntBlockData(byte[] data, int maxEntries) {
        List<Integer> out = new ArrayList<>(maxEntries);
        if (data == null) {
            return out;
        }

        int i = 0;
        while (i < data.length && out.size() < maxEntries) {
            int value = 0;
            int shift = 0;
            while (i < data.length) {
                int b = data[i++] & 0xFF;
                value |= (b & 0x7F) << shift;
                if ((b & 0x80) == 0) {
                    break;
                }
                shift += 7;
            }
            out.add(value);
        }
        return out;
    }

    private static ChalkStructure readVanillaStructureNbt(Path path) throws IOException {
        CompoundTag root = readRoot(path);
        ListTag sizeList = root.getList("size", Tag.TAG_INT);
        int sizeX = sizeList.getInt(0);
        int sizeY = sizeList.getInt(1);
        int sizeZ = sizeList.getInt(2);

        ListTag palette = root.getList("palette", Tag.TAG_COMPOUND);
        Map<Integer, String> paletteMap = new HashMap<>();
        for (int i = 0; i < palette.size(); i++) {
            CompoundTag p = palette.getCompound(i);
            paletteMap.put(p.getInt("state"), p.getString("Name"));
        }

        ListTag blockList = root.getList("blocks", Tag.TAG_COMPOUND);
        List<ChalkStructureBlock> blocks = new ArrayList<>();

        for (int i = 0; i < blockList.size(); i++) {
            CompoundTag b = blockList.getCompound(i);
            ListTag posTag = b.getList("pos", Tag.TAG_INT);
            BlockPos pos = new BlockPos(posTag.getInt(0), posTag.getInt(1), posTag.getInt(2));
            String stateName = paletteMap.getOrDefault(b.getInt("state"), "minecraft:air");
            BlockState state = stateFromString(stateName);
            if (state == null || state.isAir()) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            blocks.add(new ChalkStructureBlock(pos, id, state.toString()));
        }

        ChalkStructure structure = new ChalkStructure();
        structure.setSizeX(sizeX);
        structure.setSizeY(sizeY);
        structure.setSizeZ(sizeZ);
        structure.setBlocks(blocks);
        return structure;
    }

    public static BlockState stateFromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String idPart = raw;
        String props = "";
        int bracket = raw.indexOf('[');
        if (bracket > 0) {
            idPart = raw.substring(0, bracket);
            props = raw.substring(bracket);
        }
        if (!idPart.contains(":")) {
            idPart = "minecraft:" + idPart;
        }
        ResourceLocation id = ResourceLocation.parse(idPart);
        return ChalkPlacementService.restoreState(new ChalkStructureBlock(BlockPos.ZERO, id, idPart + props));
    }
}
