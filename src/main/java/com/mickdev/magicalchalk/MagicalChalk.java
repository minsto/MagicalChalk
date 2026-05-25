package com.mickdev.magicalchalk;

import com.mickdev.magicalchalk.chalk.ChalkAttachments;
import com.mickdev.magicalchalk.chalk.ChalkPlacementQueue;
import com.mickdev.magicalchalk.chalk.MagicalChalkPreviewSync;
import com.mickdev.magicalchalk.compat.HybridBukkitPermissions;
import com.mickdev.magicalchalk.init.ModItems;
import com.mickdev.magicalchalk.init.ModPayloads;
import com.mickdev.magicalchalk.init.StructureBootstrap;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

@Mod(MagicalChalk.MODID)
public class MagicalChalk {

    public static final String MODID = "magicalchalk";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MagicalChalk(IEventBus modEventBus) {
        ModItems.ITEMS.register(modEventBus);
        ChalkAttachments.register(modEventBus);
        modEventBus.addListener(ModPayloads::register);
        NeoForge.EVENT_BUS.addListener(this::onServerStarting);
        NeoForge.EVENT_BUS.register(ChalkPlacementQueue.class);
        NeoForge.EVENT_BUS.register(MagicalChalkPreviewSync.class);
    }

    private void onServerStarting(ServerStartingEvent event) {
        HybridBukkitPermissions.registerDefaultsForOperators();
        StructureBootstrap.loadAll(event.getServer());
        LOGGER.info("MagicalChalk ready - /chalk magic create, flat JSON, public API");
    }
}
