package com.mickdev.magicalchalk.api.network;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Serverbound: reload a structure JSON from {@code config/magicalchalk/structures/} into memory.
 * Requires admin (OP 2). Safe for Mohist/Bukkit bridges.
 */
public record ApiRegisterStructurePayload(String structureId) implements CustomPacketPayload {

    public static final Type<ApiRegisterStructurePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "api_register_structure"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ApiRegisterStructurePayload> STREAM_CODEC =
            StreamCodec.of(ApiRegisterStructurePayload::write, ApiRegisterStructurePayload::read);

    private static void write(RegistryFriendlyByteBuf buf, ApiRegisterStructurePayload payload) {
        buf.writeUtf(payload.structureId());
    }

    private static ApiRegisterStructurePayload read(RegistryFriendlyByteBuf buf) {
        return new ApiRegisterStructurePayload(buf.readUtf());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
