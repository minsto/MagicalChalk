package com.mickdev.magicalchalk.chalk;



import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ClearMagicalChalkStructurePreviewPayload() implements CustomPacketPayload {

    public static final Type<ClearMagicalChalkStructurePreviewPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    MagicalChalk.MODID,
                    "clear_magical_chalk_structure_preview"
            ));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClearMagicalChalkStructurePreviewPayload> STREAM_CODEC =
            StreamCodec.unit(new ClearMagicalChalkStructurePreviewPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
