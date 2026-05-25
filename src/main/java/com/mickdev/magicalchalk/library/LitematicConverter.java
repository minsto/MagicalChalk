package com.mickdev.magicalchalk.library;

import com.mickdev.magicalchalk.MagicalChalk;
import com.mickdev.magicalchalk.chalk.ChalkShareManager;
import com.mickdev.magicalchalk.chalk.ChalkStructure;
import com.mickdev.magicalchalk.chalk.ChalkStructureBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Imports {@code .litematic} files from Litematica (Fabric) and Forgematica / Litematica-Forge (NeoForge).
 *
 * @see <a href="https://github.com/maruohon/litematica">Litematica</a>
 * @see <a href="https://github.com/ThinkingStudios/Litematica-Forge">Litematica-Forge / Forgematica</a>
 */
public final class LitematicConverter {

    private LitematicConverter() {
    }

    public static ChalkStructure convertFile(Path input, String outputName) throws IOException {
        CompoundTag root = NbtFileReader.readRoot(input);
        LitematicFormat.validateRoot(root);

        String structureName = (outputName == null || outputName.isBlank())
                ? LitematicFormat.suggestStructureName(root, input)
                : outputName;

        MagicalChalk.LOGGER.info("[MagicalChalk] Converting litematic ({}, v{}) -> {}",
                LitematicFormat.describeSource(root), root.getInt("Version"), structureName);

        CompoundTag regions = root.getCompound("Regions");
        List<RegionData> regionDataList = new ArrayList<>();
        BlockPos globalMin = null;
        BlockPos globalMax = null;

        for (String regionName : regions.getAllKeys()) {
            CompoundTag regionTag = regions.getCompound(regionName);
            if (regionTag.isEmpty()) {
                continue;
            }
            RegionData data = readRegion(regionTag);
            if (data == null) {
                continue;
            }
            regionDataList.add(data);
            globalMin = minCorner(globalMin, data.min());
            globalMax = maxCorner(globalMax, data.max());
        }

        if (regionDataList.isEmpty() || globalMin == null || globalMax == null) {
            throw new IOException("No valid regions with block data (Litematica/Forgematica format).");
        }

        int sizeX = globalMax.getX() - globalMin.getX() + 1;
        int sizeY = globalMax.getY() - globalMin.getY() + 1;
        int sizeZ = globalMax.getZ() - globalMin.getZ() + 1;

        List<ChalkStructureBlock> blocks = new ArrayList<>();
        for (RegionData region : regionDataList) {
            collectBlocks(region, globalMin, blocks);
        }

        ChalkStructure structure = new ChalkStructure();
        structure.setSizeX(sizeX);
        structure.setSizeY(sizeY);
        structure.setSizeZ(sizeZ);
        structure.setBlocks(blocks);
        structure.setName(com.mickdev.magicalchalk.api.StructureIds.parse(structureName).toString());
        ChalkShareManager.exportStructure(structure);
        return structure;
    }

    private static RegionData readRegion(CompoundTag regionTag) throws IOException {
        BlockPos regionPos = readRegionVec(regionTag, "Position");
        BlockPos regionSize = readRegionVec(regionTag, "Size");
        if (regionPos == null || regionSize == null) {
            return null;
        }

        BlockPos posEndRel = relativeEndFromAreaSize(regionSize).offset(regionPos);
        BlockPos posMin = minCorner(regionPos, posEndRel);
        BlockPos posMax = maxCorner(regionPos, posEndRel);
        BlockPos size = posMax.subtract(posMin).offset(1, 1, 1);

        if (size.getX() <= 0 || size.getY() <= 0 || size.getZ() <= 0) {
            return null;
        }

        List<BlockState> palette = readPalette(regionTag);
        if (palette.isEmpty()) {
            throw new IOException("Empty BlockStatePalette in litematic region.");
        }

        long volume = (long) size.getX() * size.getY() * size.getZ();
        int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(palette.size() - 1));
        LitematicaBitArray bitArray = readBlockStates(regionTag, bits, volume);
        if (bitArray == null) {
            return null;
        }

        return new RegionData(posMin, size, bitArray, palette);
    }

    private static LitematicaBitArray readBlockStates(CompoundTag regionTag, int bits, long volume) throws IOException {
        if (regionTag.contains("BlockStates", Tag.TAG_LONG_ARRAY)) {
            return new LitematicaBitArray(bits, volume, regionTag.getLongArray("BlockStates"));
        }
        if (regionTag.contains("BlockStates", Tag.TAG_BYTE_ARRAY)) {
            return LitematicaBitArray.fromVarIntBytes(bits, volume, regionTag.getByteArray("BlockStates"));
        }
        return null;
    }

    private static List<BlockState> readPalette(CompoundTag regionTag) {
        List<BlockState> palette = new ArrayList<>();

        if (regionTag.contains("BlockStatePalette", Tag.TAG_LIST)) {
            ListTag list = regionTag.getList("BlockStatePalette", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                palette.add(blockStateFromTag(list.getCompound(i)));
            }
            return palette;
        }

        CompoundTag compoundPalette = regionTag.getCompound("BlockStatePalette");
        List<String> keys = new ArrayList<>(compoundPalette.getAllKeys());
        keys.sort((a, b) -> Integer.compare(Integer.parseInt(a), Integer.parseInt(b)));
        for (String key : keys) {
            palette.add(blockStateFromTag(compoundPalette.getCompound(key)));
        }
        return palette;
    }

    private static void collectBlocks(RegionData region, BlockPos globalMin, List<ChalkStructureBlock> blocks) {
        int sizeX = region.size().getX();
        int sizeY = region.size().getY();
        int sizeZ = region.size().getZ();
        int sizeLayer = sizeX * sizeZ;

        for (int y = 0; y < sizeY; y++) {
            for (int z = 0; z < sizeZ; z++) {
                for (int x = 0; x < sizeX; x++) {
                    int index = (y * sizeLayer) + z * sizeX + x;
                    int paletteId = region.bitArray().getAt(index);
                    if (paletteId < 0 || paletteId >= region.palette().size()) {
                        continue;
                    }

                    BlockState state = region.palette().get(paletteId);
                    if (state == null || state.isAir()) {
                        continue;
                    }

                    BlockPos worldPos = region.min().offset(x, y, z);
                    BlockPos relative = worldPos.subtract(globalMin);

                    ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    blocks.add(new ChalkStructureBlock(relative, id, state.toString()));
                }
            }
        }
    }

    private static BlockState blockStateFromTag(CompoundTag entry) {
        try {
            return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), entry);
        } catch (Exception ignored) {
            String name = entry.getString("Name");
            if (entry.contains("Properties", Tag.TAG_COMPOUND)) {
                StringBuilder props = new StringBuilder("[");
                CompoundTag properties = entry.getCompound("Properties");
                boolean first = true;
                for (String prop : properties.getAllKeys()) {
                    if (!first) {
                        props.append(',');
                    }
                    props.append(prop).append('=').append(properties.getString(prop));
                    first = false;
                }
                props.append(']');
                name = name + props;
            }
            BlockState fallback = SchematicConverter.stateFromString(name);
            return fallback == null ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : fallback;
        }
    }

    private static BlockPos readBlockPos(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return null;
        }
        if (tag.contains("x") || tag.contains("y") || tag.contains("z")) {
            return new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        }
        return null;
    }

    private static BlockPos readRegionVec(CompoundTag regionTag, String name) {
        BlockPos fromCompound = readBlockPos(regionTag.getCompound(name));
        if (fromCompound != null) {
            return fromCompound;
        }
        if (regionTag.contains(name, Tag.TAG_LIST)) {
            ListTag list = regionTag.getList(name, Tag.TAG_INT);
            if (list.size() >= 3) {
                return new BlockPos(list.getInt(0), list.getInt(1), list.getInt(2));
            }
        }
        return null;
    }

    private static BlockPos relativeEndFromAreaSize(BlockPos size) {
        int x = size.getX() >= 0 ? size.getX() - 1 : size.getX() + 1;
        int y = size.getY() >= 0 ? size.getY() - 1 : size.getY() + 1;
        int z = size.getZ() >= 0 ? size.getZ() - 1 : size.getZ() + 1;
        return new BlockPos(x, y, z);
    }

    private static BlockPos minCorner(BlockPos a, BlockPos b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
    }

    private static BlockPos maxCorner(BlockPos a, BlockPos b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
    }

    private record RegionData(BlockPos min, BlockPos size, LitematicaBitArray bitArray, List<BlockState> palette) {
        BlockPos max() {
            return min.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1);
        }
    }
}
