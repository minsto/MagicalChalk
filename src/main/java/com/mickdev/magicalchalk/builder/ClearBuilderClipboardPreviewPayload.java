package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ClearBuilderClipboardPreviewPayload() implements CustomPacketPayload {

    public static final Type<ClearBuilderClipboardPreviewPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "clear_builder_clipboard_preview"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClearBuilderClipboardPreviewPayload> STREAM_CODEC =
            StreamCodec.unit(new ClearBuilderClipboardPreviewPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
