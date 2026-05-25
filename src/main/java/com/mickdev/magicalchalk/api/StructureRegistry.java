package com.mickdev.magicalchalk.api;

import com.mickdev.magicalchalk.chalk.ChalkStructure;
import com.mickdev.magicalchalk.chalk.ChalkStructureSavedData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class StructureRegistry {

    private static final Map<String, ChalkStructure> REGISTERED = new LinkedHashMap<>();

    private StructureRegistry() {
    }

    public static void register(ResourceLocation id, ChalkStructure structure) {
        if (id == null || structure == null) {
            return;
        }
        structure.setName(id.toString());
        REGISTERED.put(StructureIds.storageKey(id), structure);
    }

    public static void register(MinecraftServer server, ResourceLocation id, ChalkStructure structure) {
        register(id, structure);
        if (server != null) {
            ChalkStructureSavedData.get(server.overworld().getDataStorage()).put(structure);
        }
    }

    public static ChalkStructure get(ResourceLocation id) {
        return REGISTERED.get(StructureIds.storageKey(id));
    }

    public static Set<String> keys() {
        return Collections.unmodifiableSet(REGISTERED.keySet());
    }

    public static void clearRuntimeCache() {
        REGISTERED.clear();
    }

    public static void indexLoaded(ChalkStructure structure) {
        if (structure == null || structure.getName() == null) {
            return;
        }
        REGISTERED.put(StructureIds.storageKey(StructureIds.parse(structure.getName())), structure);
    }
}
