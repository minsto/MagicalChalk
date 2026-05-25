package com.mickdev.magicalchalk.chalk;





import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ClearChalkPreviewPayload() implements CustomPacketPayload {

    public static final Type<ClearChalkPreviewPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "clear_chalk_preview"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClearChalkPreviewPayload> STREAM_CODEC =
            StreamCodec.unit(new ClearChalkPreviewPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}