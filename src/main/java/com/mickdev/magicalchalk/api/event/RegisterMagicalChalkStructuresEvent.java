package com.mickdev.magicalchalk.api.event;

import com.mickdev.magicalchalk.api.MagicalChalkAPI;
import com.mickdev.magicalchalk.chalk.ChalkStructure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.Event;

/**
 * Fired on server start. Other mods register structures and biome links here.
 */
public class RegisterMagicalChalkStructuresEvent extends Event {

    private final MinecraftServer server;
    private int biomeBindingCount;

    public RegisterMagicalChalkStructuresEvent(MinecraftServer server) {
        this.server = server;
    }

    public MinecraftServer getServer() {
        return server;
    }

    public void registerStructure(ResourceLocation id, ChalkStructure structure) {
        MagicalChalkAPI.registerStructure(server, id, structure);
    }

    public void bindBiome(ResourceLocation structureId, ResourceLocation biomeId) {
        MagicalChalkAPI.bindBiome(structureId, biomeId);
        biomeBindingCount++;
    }

    public int getBiomeBindingCount() {
        return biomeBindingCount;
    }
}
