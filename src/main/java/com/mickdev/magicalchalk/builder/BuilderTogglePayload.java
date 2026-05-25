package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> server: toggle builder mode (spectator). */
public record BuilderTogglePayload() implements CustomPacketPayload {

    public static final Type<BuilderTogglePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "builder_toggle"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuilderTogglePayload> STREAM_CODEC =
            StreamCodec.unit(new BuilderTogglePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
