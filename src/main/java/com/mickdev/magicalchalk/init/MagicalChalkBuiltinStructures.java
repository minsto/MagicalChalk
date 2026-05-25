package com.mickdev.magicalchalk.init;

import com.mickdev.magicalchalk.api.event.RegisterMagicalChalkStructuresEvent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = com.mickdev.magicalchalk.MagicalChalk.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class MagicalChalkBuiltinStructures {

    private static final ResourceLocation ETERNAL_END_FORTRESS =
            ResourceLocation.fromNamespaceAndPath("magicalchalk", "eternal_end_fortress");
    private static final ResourceLocation FANTASY_EPIC_HUB =
            ResourceLocation.fromNamespaceAndPath("magicalchalk", "fantasy_epic_hub");

    private MagicalChalkBuiltinStructures() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterMagicalChalkStructuresEvent event) {
        event.bindBiome(ETERNAL_END_FORTRESS, ResourceLocation.parse("minecraft:the_end"));
        event.bindBiome(ETERNAL_END_FORTRESS, ResourceLocation.parse("minecraft:end_highlands"));
        event.bindBiome(ETERNAL_END_FORTRESS, ResourceLocation.parse("minecraft:end_midlands"));
        event.bindBiome(ETERNAL_END_FORTRESS, ResourceLocation.parse("minecraft:small_end_islands"));

        event.bindBiome(FANTASY_EPIC_HUB, ResourceLocation.parse("minecraft:plains"));
        event.bindBiome(FANTASY_EPIC_HUB, ResourceLocation.parse("minecraft:meadow"));
        event.bindBiome(FANTASY_EPIC_HUB, ResourceLocation.parse("minecraft:sunflower_plains"));
        event.bindBiome(FANTASY_EPIC_HUB, ResourceLocation.parse("minecraft:flower_forest"));
        event.bindBiome(FANTASY_EPIC_HUB, ResourceLocation.parse("minecraft:cherry_grove"));
    }
}
