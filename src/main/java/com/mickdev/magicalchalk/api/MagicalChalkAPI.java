package com.mickdev.magicalchalk.api;

import com.mickdev.magicalchalk.MagicalChalk;
import com.mickdev.magicalchalk.api.event.RegisterMagicalChalkStructuresEvent;
import com.mickdev.magicalchalk.chalk.ChalkStructure;
import com.mickdev.magicalchalk.chalk.ChalkStructureSavedData;
import com.mickdev.magicalchalk.init.StructureBootstrap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Public API for other mods. Optional dependency: {@code magicalchalk}.
 * Does not touch foreign biome registries — only links structure IDs to existing biome IDs.
 */
public final class MagicalChalkAPI {

    private MagicalChalkAPI() {
    }

    public static void registerStructure(MinecraftServer server, ResourceLocation id, ChalkStructure structure) {
        StructureRegistry.register(server, id, structure);
    }

  /** Register biome links (Terralith, Biomes O' Plenty, etc.) without creating biomes. */
    public static void bindBiome(ResourceLocation structureId, ResourceLocation biomeId) {
        BiomeBindingRegistry.bind(structureId, biomeId);
    }

    public static void bindBiomes(ResourceLocation structureId, ResourceLocation... biomeIds) {
        for (ResourceLocation biomeId : biomeIds) {
            BiomeBindingRegistry.bind(structureId, biomeId);
        }
    }

    public static ChalkStructure getStructure(MinecraftServer server, ResourceLocation id) {
        ChalkStructure cached = StructureRegistry.get(id);
        if (cached != null) {
            return cached;
        }
        return ChalkStructureSavedData.get(server.overworld().getDataStorage())
                .getStructure(id.toString());
    }

    public static void reload(MinecraftServer server) {
        StructureBootstrap.loadAll(server);
    }

    public static void fireRegisterEvent(MinecraftServer server) {
        RegisterMagicalChalkStructuresEvent event = new RegisterMagicalChalkStructuresEvent(server);
        NeoForge.EVENT_BUS.post(event);
        MagicalChalk.LOGGER.info("[MagicalChalk] API register event: {} structures, {} biome bindings",
                StructureRegistry.keys().size(),
                event.getBiomeBindingCount());
    }
}
