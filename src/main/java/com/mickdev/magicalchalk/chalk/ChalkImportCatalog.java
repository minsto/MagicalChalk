package com.mickdev.magicalchalk.chalk;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mickdev.magicalchalk.api.StructureIds;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public final class ChalkImportCatalog {

    private ChalkImportCatalog() {
    }

    public static List<ImportStructureEntry> listImportableFiles() throws IOException {
        Path folder = ChalkShareManager.getStructuresFolder();
        List<ImportStructureEntry> entries = new ArrayList<>();

        try (Stream<Path> stream = Files.list(folder)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> {
                        String lower = p.getFileName().toString().toLowerCase(Locale.ROOT);
                        return lower.endsWith(".chalk") || lower.endsWith(".json");
                    })
                    .forEach(path -> {
                        try {
                            ImportStructureEntry entry = summarize(path);
                            if (entry != null) {
                                entries.add(entry);
                            }
                        } catch (IOException ignored) {
                        }
                    });
        }

        entries.sort(Comparator.comparing(ImportStructureEntry::fileName, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    public static ImportStructureEntry summarize(Path file) throws IOException {
        if (!Files.exists(file)) {
            return null;
        }

        String fileName = file.getFileName().toString();
        String lower = fileName.toLowerCase(Locale.ROOT);
        long fileSize = Files.size(file);
        long modified = Files.getLastModifiedTime(file).toMillis();

        if (lower.endsWith(".chalk") || ChalkBinaryCodec.isChalkFile(file)) {
            ChalkBinaryCodec.FileSummary summary = ChalkBinaryCodec.readSummary(file);
            ResourceLocation id = StructureIds.parse(summary.structureId());
            String importName = StructureIds.displayName(id);
            String display = summary.metadata().getDisplayName();
            if (display == null || display.isBlank()) {
                display = importName;
            }
            return new ImportStructureEntry(
                    fileName,
                    importName,
                    "chalk",
                    summary.structureId(),
                    display,
                    summary.sizeX(),
                    summary.sizeY(),
                    summary.sizeZ(),
                    summary.blockCount(),
                    fileSize,
                    modified
            );
        }

        if (lower.endsWith(".json")) {
            JsonObject root = JsonParser.parseReader(Files.newBufferedReader(file)).getAsJsonObject();
            String idString = root.has("id")
                    ? root.get("id").getAsString()
                    : root.has("name") ? root.get("name").getAsString() : stem(fileName);
            ResourceLocation id = StructureIds.parse(idString);
            String importName = StructureIds.displayName(id);
            int sizeX = root.has("sizeX") ? root.get("sizeX").getAsInt() : 0;
            int sizeY = root.has("sizeY") ? root.get("sizeY").getAsInt() : 0;
            int sizeZ = root.has("sizeZ") ? root.get("sizeZ").getAsInt() : 0;
            ChalkStructureMetadata meta = ChalkStructureMetadata.fromJson(root);
            long blockCount = meta.getMegabuildTotalBlocks();
            if (blockCount <= 0 && root.has("blocks") && root.get("blocks").isJsonArray()) {
                blockCount = root.getAsJsonArray("blocks").size();
            }
            String display = meta.getDisplayName();
            if (display == null || display.isBlank()) {
                display = importName;
            }
            return new ImportStructureEntry(
                    fileName,
                    importName,
                    "json",
                    id.toString(),
                    display,
                    sizeX,
                    sizeY,
                    sizeZ,
                    blockCount,
                    fileSize,
                    modified
            );
        }

        return null;
    }

    private static String stem(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }
}
