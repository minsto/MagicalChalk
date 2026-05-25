package com.mickdev.magicalchalk;


import com.mickdev.magicalchalk.client.ChalkGhostRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = MagicalChalk.MODID, dist = Dist.CLIENT)
public class MagicalChalkClient {

    public MagicalChalkClient() {
        // Renderers self-register via @EventBusSubscriber
    }
}
