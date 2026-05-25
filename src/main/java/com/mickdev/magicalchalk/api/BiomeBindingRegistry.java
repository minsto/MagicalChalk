package com.mickdev.magicalchalk.api;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Links structures to existing biomes (vanilla or other mods) without replacing or registering biomes.
 * Additive only: never overwrites another mod's biome definitions.
 */
public final class BiomeBindingRegistry {

    private static final Map<String, List<ResourceLocation>> BINDINGS = new LinkedHashMap<>();

    private BiomeBindingRegistry() {
    }

    public static void bind(ResourceLocation structureId, ResourceLocation biomeId) {
        if (structureId == null || biomeId == null) {
            return;
        }
        String key = StructureIds.storageKey(structureId);
        BINDINGS.computeIfAbsent(key, k -> new ArrayList<>());
        List<ResourceLocation> list = BINDINGS.get(key);
        if (!list.contains(biomeId)) {
            list.add(biomeId);
        }
    }

    public static void bind(ResourceLocation structureId, Iterable<ResourceLocation> biomeIds) {
        if (biomeIds == null) {
            return;
        }
        for (ResourceLocation biomeId : biomeIds) {
            bind(structureId, biomeId);
        }
    }

    public static List<ResourceLocation> getBindings(ResourceLocation structureId) {
        if (structureId == null) {
            return List.of();
        }
        return Collections.unmodifiableList(
                BINDINGS.getOrDefault(StructureIds.storageKey(structureId), List.of())
        );
    }

    public static boolean matches(ResourceLocation structureId, Holder<Biome> biome, ResourceLocation biomeKey) {
        List<ResourceLocation> allowed = BINDINGS.get(StructureIds.storageKey(structureId));
        if (allowed == null || allowed.isEmpty()) {
            return true;
        }
        return allowed.contains(biomeKey);
    }

    public static void clear() {
        BINDINGS.clear();
    }
}
