package com.mickdev.magicalchalk.chalk;

import com.mickdev.magicalchalk.MagicalChalk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ChalkAttachments {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MagicalChalk.MODID);

    public static final Supplier<AttachmentType<ChalkSelectionData>> CHALK_SELECTION =
            ATTACHMENTS.register("chalk_selection",
                    () -> AttachmentType.builder(ChalkSelectionData::new)
                            .serialize(ChalkSelectionData.CODEC)
                            .copyOnDeath()
                            .build()
            );

    private ChalkAttachments() {
    }

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
    }
}
