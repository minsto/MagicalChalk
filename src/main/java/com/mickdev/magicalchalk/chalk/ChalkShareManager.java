package com.mickdev.magicalchalk.chalk;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.mickdev.magicalchalk.api.StructureIds;
import com.mickdev.magicalchalk.library.McStructureExporter;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ChalkShareManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ChalkShareManager() {
    }

    /** Flat folder: config/magicalchalk/structures/*.json and *.chalk */
    public static Path getStructuresFolder() throws IOException {
        Path folder = FMLPaths.CONFIGDIR.get().resolve("magicalchalk").resolve("structures");
        Files.createDirectories(folder);
        return folder;
    }

    public static Path getStructureFile(String nameOrId) throws IOException {
        ResourceLocation id = StructureIds.parse(nameOrId);
        return getStructuresFolder().resolve(StructureIds.toFileName(id));
    }

    public static Path getStructureFile(ResourceLocation id) throws IOException {
        return getStructuresFolder().resolve(StructureIds.toFileName(id));
    }

    public static Path getChalkFile(String nameOrId) throws IOException {
        ResourceLocation id = StructureIds.parse(nameOrId);
        return getChalkFile(id);
    }

    public static Path getChalkFile(ResourceLocation id) throws IOException {
        return getStructuresFolder().resolve(StructureIds.toChalkFileName(id));
    }

    /** Folder for vanilla Minecraft structure templates (.nbt) for datapacks / worldgen. */
    public static Path getMcStructuresFolder() throws IOException {
        Path folder = FMLPaths.CONFIGDIR.get().resolve("magicalchalk").resolve("mcstructures");
        Files.createDirectories(folder);
        return folder;
    }

    public static Path getMcStructureFile(ResourceLocation id) throws IOException {
        return getMcStructuresFolder().resolve(StructureIds.toMcStructureFileName(id));
    }

    /** Export native .chalk format (recommended). */
    public static void exportChalk(ChalkStructure structure) throws IOException {
        if (structure == null || structure.getName() == null || structure.getName().isBlank()) {
            throw new IOException("Invalid structure.");
        }
        ResourceLocation id = StructureIds.parse(structure.getName());
        ChalkBinaryCodec.write(getChalkFile(id), structure);
    }

    /** Export vanilla Minecraft structure template (.nbt) for datapacks and biome structures. */
    public static void exportMcStructure(ChalkStructure structure) throws IOException {
        if (structure == null || structure.getName() == null || structure.getName().isBlank()) {
            throw new IOException("Invalid structure.");
        }
        ResourceLocation id = StructureIds.parse(structure.getName());
        McStructureExporter.export(structure, getMcStructureFile(id));
    }

    /** Legacy JSON export (compatible with older tools). */
    public static void exportLegacyJson(ChalkStructure structure) throws IOException {
        exportStructureJson(structure);
    }

    /** @deprecated Use {@link #exportChalk} or {@link #exportLegacyJson}. */
    @Deprecated
    public static void exportStructure(ChalkStructure structure) throws IOException {
        exportChalk(structure);
    }

    private static void exportStructureJson(ChalkStructure structure) throws IOException {
        if (structure == null || structure.getName() == null || structure.getName().isBlank()) {
            throw new IOException("Invalid structure.");
        }

        ResourceLocation id = StructureIds.parse(structure.getName());
        Path file = getStructureFile(id);

        try (Writer rawWriter = Files.newBufferedWriter(file);
             JsonWriter writer = new JsonWriter(rawWriter)) {

            writer.setIndent("  ");
            writer.beginObject();
            writer.name("id").value(id.toString());
            writer.name("name").value(id.toString());
            writer.name("sizeX").value(structure.getSizeX());
            writer.name("sizeY").value(structure.getSizeY());
            writer.name("sizeZ").value(structure.getSizeZ());
            writeMetadata(writer, structure.getMetadata());
            writer.name("blocks");
            writer.beginArray();

            List<ChalkStructureBlock> structureBlocks = structure.getBlocks();
            if (structureBlocks != null) {
                for (ChalkStructureBlock block : structureBlocks) {
                    if (block == null || block.relativePos() == null || block.blockId() == null) {
                        continue;
                    }
                    writer.beginObject();
                    writer.name("x").value(block.relativePos().getX());
                    writer.name("y").value(block.relativePos().getY());
                    writer.name("z").value(block.relativePos().getZ());
                    writer.name("blockId").value(block.blockId().toString());
                    writer.name("blockStateString").value(block.blockStateString() == null ? "" : block.blockStateString());
                    writer.endObject();
                }
            }

            writer.endArray();
            writer.endObject();
        }
    }

    public static ChalkStructure importStructure(String nameOrId) throws IOException {
        ResourceLocation id = StructureIds.parse(nameOrId);
        Path folder = getStructuresFolder();

        ChalkStructure structure = importFromFile(getChalkFile(id));
        if (structure != null) {
            return structure;
        }
        structure = importFromFile(folder.resolve(StructureIds.toLegacyChalkFileName(id)));
        if (structure != null) {
            return structure;
        }
        structure = importFromFile(getStructureFile(id));
        if (structure != null) {
            return structure;
        }
        structure = importFromFile(folder.resolve(StructureIds.toLegacyFileName(id)));
        if (structure != null) {
            return structure;
        }
        structure = importFromFile(folder.resolve(nameOrId.toLowerCase() + ".chalk"));
        if (structure != null) {
            return structure;
        }
        return importFromFile(folder.resolve(nameOrId.toLowerCase() + ".json"));
    }

    public static ChalkStructure importFromFile(Path file) throws IOException {
        if (!Files.exists(file)) {
            return null;
        }

        if (ChalkBinaryCodec.isChalkFile(file)) {
            return ChalkBinaryCodec.read(file);
        }

        if (file.toString().endsWith(".json")) {
            try (Reader reader = Files.newBufferedReader(file)) {
                return importFromReader(reader);
            }
        }

        return null;
    }

    public static ChalkStructure importFromReader(Reader reader) {
        JsonObject root = GSON.fromJson(reader, JsonObject.class);
        if (root == null) {
            return null;
        }

        String idString = root.has("id")
                ? root.get("id").getAsString()
                : root.get("name").getAsString();

        ChalkStructure structure = new ChalkStructure();
        structure.setName(StructureIds.parse(idString).toString());
        structure.setSizeX(root.get("sizeX").getAsInt());
        structure.setSizeY(root.get("sizeY").getAsInt());
        structure.setSizeZ(root.get("sizeZ").getAsInt());

        JsonArray blocksArray = root.getAsJsonArray("blocks");
        List<ChalkStructureBlock> blocks = new ArrayList<>();

        if (blocksArray != null) {
            for (int i = 0; i < blocksArray.size(); i++) {
                JsonObject obj = blocksArray.get(i).getAsJsonObject();
                BlockPos pos = new BlockPos(
                        obj.get("x").getAsInt(),
                        obj.get("y").getAsInt(),
                        obj.get("z").getAsInt()
                );
                ResourceLocation blockId = ResourceLocation.parse(obj.get("blockId").getAsString());
                String state = obj.has("blockStateString") ? obj.get("blockStateString").getAsString() : "";
                blocks.add(new ChalkStructureBlock(pos, blockId, state));
            }
        }

        structure.setBlocks(blocks);
        structure.setMetadata(ChalkStructureMetadata.fromJson(root));
        return structure;
    }

    private static void writeMetadata(JsonWriter writer, ChalkStructureMetadata meta) throws IOException {
        if (meta == null || !meta.hasRichData()) {
            return;
        }
        if (meta.getDisplayName() != null && !meta.getDisplayName().isBlank()) {
            writer.name("displayName").value(meta.getDisplayName());
        }
        if (meta.getDescription() != null && !meta.getDescription().isBlank()) {
            writer.name("description").value(meta.getDescription());
        }
        if (meta.getDimension() != null && !meta.getDimension().isBlank()) {
            writer.name("dimension").value(meta.getDimension());
        }
        if (meta.getTier() != null && !meta.getTier().isBlank()) {
            writer.name("tier").value(meta.getTier());
        }
        if (meta.isShowcase()) {
            writer.name("showcase").value(true);
        }
        if (!meta.getTags().isEmpty()) {
            writer.name("tags");
            writer.beginArray();
            for (String tag : meta.getTags()) {
                writer.value(tag);
            }
            writer.endArray();
        }
        if (!meta.getSuggestedBiomes().isEmpty()) {
            writer.name("suggestedBiomes");
            writer.beginArray();
            for (String biome : meta.getSuggestedBiomes()) {
                writer.value(biome);
            }
            writer.endArray();
        }
        if (meta.isMegabuild()) {
            writer.name("megabuild");
            writer.beginObject();
            if (meta.getMegabuildFootprintX() > 0) {
                writer.name("footprintX").value(meta.getMegabuildFootprintX());
            }
            if (meta.getMegabuildFootprintZ() > 0) {
                writer.name("footprintZ").value(meta.getMegabuildFootprintZ());
            }
            if (meta.getMegabuildMaxHeight() > 0) {
                writer.name("maxHeight").value(meta.getMegabuildMaxHeight());
            }
            if (meta.getMegabuildCentralRadius() > 0) {
                writer.name("centralRadius").value(meta.getMegabuildCentralRadius());
            }
            if (meta.getMegabuildTotalBlocks() > 0) {
                writer.name("totalBlocks").value(meta.getMegabuildTotalBlocks());
            }
            if (meta.getMegabuildTowers() > 0) {
                writer.name("towers").value(meta.getMegabuildTowers());
            }
            if (meta.getMegabuildFloatingIslands() > 0) {
                writer.name("floatingIslands").value(meta.getMegabuildFloatingIslands());
            }
            if (meta.getMegabuildBridgesKm() > 0) {
                writer.name("bridgesKm").value(meta.getMegabuildBridgesKm());
            }
            if (meta.getMegabuildScaleNote() != null && !meta.getMegabuildScaleNote().isBlank()) {
                writer.name("scaleNote").value(meta.getMegabuildScaleNote());
            }
            writer.endObject();
        }
        if (!meta.getMaterials().isEmpty()) {
            writer.name("materials");
            writer.beginObject();
            for (var entry : meta.getMaterials().entrySet()) {
                writer.name(entry.getKey()).value(entry.getValue());
            }
            writer.endObject();
        }
        if (!meta.getSections().isEmpty()) {
            writer.name("sections");
            writer.beginArray();
            for (ChalkStructureMetadata.Section section : meta.getSections()) {
                writer.beginObject();
                if (section.id != null && !section.id.isBlank()) {
                    writer.name("id").value(section.id);
                }
                if (section.name != null && !section.name.isBlank()) {
                    writer.name("name").value(section.name);
                }
                if (section.radius > 0) {
                    writer.name("radius").value(section.radius);
                }
                if (section.height > 0) {
                    writer.name("height").value(section.height);
                }
                if (section.count > 0) {
                    writer.name("count").value(section.count);
                }
                if (section.diameter > 0) {
                    writer.name("diameter").value(section.diameter);
                }
                writer.endObject();
            }
            writer.endArray();
        }
    }

    public static boolean deleteExportedStructure(String nameOrId) throws IOException {
        ResourceLocation id = StructureIds.parse(nameOrId);
        Path folder = getStructuresFolder();
        boolean deleted = Files.deleteIfExists(getChalkFile(id));
        deleted |= Files.deleteIfExists(getStructureFile(id));
        deleted |= Files.deleteIfExists(folder.resolve(StructureIds.toLegacyChalkFileName(id)));
        deleted |= Files.deleteIfExists(folder.resolve(StructureIds.toLegacyFileName(id)));
        deleted |= Files.deleteIfExists(folder.resolve(nameOrId.toLowerCase() + ".chalk"));
        deleted |= Files.deleteIfExists(folder.resolve(nameOrId.toLowerCase() + ".json"));
        return deleted;
    }
}
