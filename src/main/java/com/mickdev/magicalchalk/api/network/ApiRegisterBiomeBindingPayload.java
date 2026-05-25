package com.mickdev.magicalchalk.api.network;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ApiRegisterBiomeBindingPayload(String structureId, String biomeId) implements CustomPacketPayload {

    public static final Type<ApiRegisterBiomeBindingPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "api_bind_biome"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ApiRegisterBiomeBindingPayload> STREAM_CODEC =
            StreamCodec.of(ApiRegisterBiomeBindingPayload::write, ApiRegisterBiomeBindingPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, ApiRegisterBiomeBindingPayload payload) {
        buf.writeUtf(payload.structureId());
        buf.writeUtf(payload.biomeId());
    }

    private static ApiRegisterBiomeBindingPayload read(RegistryFriendlyByteBuf buf) {
        return new ApiRegisterBiomeBindingPayload(buf.readUtf(), buf.readUtf());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
