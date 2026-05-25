package com.mickdev.magicalchalk.chalk;


import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ChalkStructureSavedData extends SavedData {

    public static final String NAME = "chalk_structures";

    private final Map<String, ChalkStructure> structures = new LinkedHashMap<>();

    public ChalkStructureSavedData() {
    }

    public static ChalkStructureSavedData create() {
        return new ChalkStructureSavedData();
    }

    public static ChalkStructureSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ChalkStructureSavedData data = new ChalkStructureSavedData();

        CompoundTag structuresTag = tag.getCompound("structures");
        for (String key : structuresTag.getAllKeys()) {
            CompoundTag structureTag = structuresTag.getCompound(key);

            ChalkStructure structure = new ChalkStructure();
            structure.setName(structureTag.getString("name"));
            structure.setSizeX(structureTag.getInt("sizeX"));
            structure.setSizeY(structureTag.getInt("sizeY"));
            structure.setSizeZ(structureTag.getInt("sizeZ"));

            ListTag blocksTag = structureTag.getList("blocks", 10);
            List<ChalkStructureBlock> blocks = new ArrayList<>();

            for (int i = 0; i < blocksTag.size(); i++) {
                CompoundTag blockTag = blocksTag.getCompound(i);

                BlockPos relative = new BlockPos(
                        blockTag.getInt("x"),
                        blockTag.getInt("y"),
                        blockTag.getInt("z")
                );

                ResourceLocation blockId = ResourceLocation.parse(blockTag.getString("blockId"));
                String blockStateString = blockTag.getString("blockStateString");

                blocks.add(new ChalkStructureBlock(relative, blockId, blockStateString));
            }

            structure.setBlocks(blocks);
            if (structureTag.contains("metadata", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                structure.setMetadata(ChalkStructureMetadata.fromTag(structureTag.getCompound("metadata")));
            }
            data.structures.put(key, structure);
        }

        return data;
    }

    public static ChalkStructureSavedData get(DimensionDataStorage storage) {
        return storage.computeIfAbsent(
                new SavedData.Factory<>(ChalkStructureSavedData::create, ChalkStructureSavedData::load),
                NAME
        );
    }

    public Map<String, ChalkStructure> getStructures() {
        return structures;
    }

    public ChalkStructure getStructure(String name) {
        if (name == null) {
            return null;
        }
        return structures.get(name.toLowerCase());
    }

    public void put(ChalkStructure structure) {
        if (structure == null || structure.getName() == null || structure.getName().isBlank()) {
            return;
        }

        structures.put(structure.getName().toLowerCase(), structure);
        setDirty();
    }

    public void remove(String name) {
        if (name == null || name.isBlank()) {
            return;
        }

        if (structures.remove(name.toLowerCase()) != null) {
            setDirty();
        }
    }

    public boolean rename(String oldName, String newFullId) {
        if (oldName == null || oldName.isBlank() || newFullId == null || newFullId.isBlank()) {
            return false;
        }
        ChalkStructure structure = structures.get(oldName.toLowerCase());
        if (structure == null) {
            return false;
        }
        String newKey = com.mickdev.magicalchalk.api.StructureIds.storageKey(
                com.mickdev.magicalchalk.api.StructureIds.parse(newFullId));
        if (structures.containsKey(newKey) && !newKey.equals(oldName.toLowerCase())) {
            return false;
        }
        structures.remove(oldName.toLowerCase());
        structure.setName(com.mickdev.magicalchalk.api.StructureIds.parse(newFullId).toString());
        structures.put(newKey, structure);
        setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag structuresTag = new CompoundTag();

        for (Map.Entry<String, ChalkStructure> entry : structures.entrySet()) {
            ChalkStructure structure = entry.getValue();

            CompoundTag structureTag = new CompoundTag();
            structureTag.putString("name", structure.getName());
            structureTag.putInt("sizeX", structure.getSizeX());
            structureTag.putInt("sizeY", structure.getSizeY());
            structureTag.putInt("sizeZ", structure.getSizeZ());

            ListTag blocksTag = new ListTag();
            for (ChalkStructureBlock block : structure.getBlocks()) {
                CompoundTag blockTag = new CompoundTag();
                blockTag.putInt("x", block.relativePos().getX());
                blockTag.putInt("y", block.relativePos().getY());
                blockTag.putInt("z", block.relativePos().getZ());
                blockTag.putString("blockId", block.blockId().toString());
                blockTag.putString("blockStateString", block.blockStateString() == null ? "" : block.blockStateString());
                blocksTag.add(blockTag);
            }

            structureTag.put("blocks", blocksTag);
            if (structure.getMetadata() != null && structure.getMetadata().hasRichData()) {
                structureTag.put("metadata", structure.getMetadata().toTag());
            }
            structuresTag.put(entry.getKey(), structureTag);
        }

        tag.put("structures", structuresTag);
        return tag;
    }
}