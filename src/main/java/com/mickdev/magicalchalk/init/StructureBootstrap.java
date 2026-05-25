package com.mickdev.magicalchalk.init;

import com.mickdev.magicalchalk.MagicalChalk;
import com.mickdev.magicalchalk.api.BiomeBindingRegistry;
import com.mickdev.magicalchalk.api.MagicalChalkAPI;
import com.mickdev.magicalchalk.api.StructureIds;
import com.mickdev.magicalchalk.api.StructureRegistry;
import com.mickdev.magicalchalk.chalk.ChalkBinaryCodec;
import com.mickdev.magicalchalk.chalk.ChalkShareManager;
import com.mickdev.magicalchalk.chalk.ChalkStructure;
import com.mickdev.magicalchalk.chalk.ChalkStructureSavedData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public final class StructureBootstrap {

    private static final List<String> LEGACY_SUBFOLDERS = List.of("vanilla", "import", "biomes", "custom");

    private StructureBootstrap() {
    }

    public static void loadAll(MinecraftServer server) {
        StructureRegistry.clearRuntimeCache();
        BiomeBindingRegistry.clear();
        ChalkStructureSavedData saved = ChalkStructureSavedData.get(server.overworld().getDataStorage());

        migrateLegacySubfolders();
        int count = loadConfigFolder(saved);
        count += loadModDataResources(server, saved);

        MagicalChalkAPI.fireRegisterEvent(server);

        for (ChalkStructure structure : saved.getStructures().values()) {
            StructureRegistry.indexLoaded(structure);
        }

        MagicalChalk.LOGGER.info("[MagicalChalk] Loaded {} structures (flat config + mod data)", count);
    }

    public static boolean registerFromFile(MinecraftServer server, String structureId) {
        try {
            ChalkStructure structure = ChalkShareManager.importStructure(structureId);
            if (structure == null) {
                return false;
            }
            ChalkStructureSavedData.get(server.overworld().getDataStorage()).put(structure);
            StructureRegistry.indexLoaded(structure);
            return true;
        } catch (IOException e) {
            MagicalChalk.LOGGER.warn("[MagicalChalk] registerFromFile {}: {}", structureId, e.getMessage());
            return false;
        }
    }

    private static void migrateLegacySubfolders() {
        try {
            Path root = ChalkShareManager.getStructuresFolder();
            for (String sub : LEGACY_SUBFOLDERS) {
                Path subDir = root.resolve(sub);
                if (!Files.isDirectory(subDir)) {
                    continue;
                }
                try (Stream<Path> files = Files.list(subDir)) {
                    for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                        String base = file.getFileName().toString().replace(".json", "");
                        Path target = root.resolve(sub + "_" + base + ".json");
                        if (!Files.exists(target)) {
                            Files.move(file, target);
                        }
                    }
                }
                try (Stream<Path> remaining = Files.list(subDir)) {
                    if (remaining.findAny().isEmpty()) {
                        Files.delete(subDir);
                    }
                }
            }
        } catch (IOException e) {
            MagicalChalk.LOGGER.warn("[MagicalChalk] Legacy folder migration: {}", e.getMessage());
        }
    }

    private static int loadConfigFolder(ChalkStructureSavedData saved) {
        int count = 0;
        try {
            Path dir = ChalkShareManager.getStructuresFolder();
            if (!Files.isDirectory(dir)) {
                return 0;
            }
            try (Stream<Path> files = Files.list(dir)) {
                for (Path file : files.filter(p -> {
                    String name = p.getFileName().toString().toLowerCase();
                    return name.endsWith(".json") || name.endsWith(".chalk");
                }).sorted().toList()) {
                    ChalkStructure structure = ChalkShareManager.importFromFile(file);
                    if (structure != null) {
                        saved.put(structure);
                        count++;
                    }
                }
            }
        } catch (IOException e) {
            MagicalChalk.LOGGER.warn("[MagicalChalk] Config load failed: {}", e.getMessage());
        }
        return count;
    }

    private static int loadModDataResources(MinecraftServer server, ChalkStructureSavedData saved) {
        int count = 0;
        ResourceManager manager = server.getResourceManager();
        Map<ResourceLocation, List<Resource>> jsonStacks =
                manager.listResourceStacks("magicalchalk/structures", location -> location.getPath().endsWith(".json"));
        Map<ResourceLocation, List<Resource>> chalkStacks =
                manager.listResourceStacks("magicalchalk/structures", location -> location.getPath().endsWith(".chalk"));

        count += loadModDataStack(saved, jsonStacks);
        count += loadModDataStack(saved, chalkStacks);
        return count;
    }

    private static int loadModDataStack(ChalkStructureSavedData saved, Map<ResourceLocation, List<Resource>> stacks) {
        int count = 0;
        for (Map.Entry<ResourceLocation, List<Resource>> entry : stacks.entrySet()) {
            ResourceLocation location = entry.getKey();
            List<Resource> resources = entry.getValue();
            if (resources.isEmpty()) {
                continue;
            }
            try (InputStream stream = resources.getFirst().open()) {
                ChalkStructure structure;
                if (location.getPath().endsWith(".chalk")) {
                    structure = ChalkBinaryCodec.read(new java.io.DataInputStream(stream));
                } else {
                    try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                        structure = ChalkShareManager.importFromReader(reader);
                    }
                }
                if (structure == null) {
                    continue;
                }
                if (structure.getName() == null || !structure.getName().contains(":")) {
                    String path = location.getPath();
                    String fileName = path.substring(path.lastIndexOf('/') + 1).replace(".chalk", "").replace(".json", "");
                    ResourceLocation id = ResourceLocation.fromNamespaceAndPath(location.getNamespace(), fileName);
                    structure.setName(id.toString());
                }
                saved.put(structure);
                count++;
            } catch (IOException e) {
                MagicalChalk.LOGGER.warn("[MagicalChalk] Mod data load {}: {}", location, e.getMessage());
            }
        }
        return count;
    }
}
