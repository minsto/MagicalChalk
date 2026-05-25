package com.mickdev.magicalchalk.client.builder;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

/** Blocks vanilla hotbar / item use while block or tool pickers are open. */
@EventBusSubscriber(modid = com.mickdev.magicalchalk.MagicalChalk.MODID, value = Dist.CLIENT)
public final class BuilderHotbarLock {

    private BuilderHotbarLock() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!BuilderClientState.isMovementFrozen()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            return;
        }

        Options options = mc.options;
        consumeAll(options.keyHotbarSlots);
        consume(options.keySwapOffhand);
        consume(options.keyAttack);
        consume(options.keyUse);
        consume(options.keyPickItem);
        consume(options.keyDrop);
    }

    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!BuilderClientState.isMovementFrozen()) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    private static void consumeAll(KeyMapping[] mappings) {
        for (KeyMapping mapping : mappings) {
            consume(mapping);
        }
    }

    private static void consume(KeyMapping mapping) {
        while (mapping.consumeClick()) {
            // discard
        }
    }
}
