package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BuilderSelectBlockPayload(String blockId) implements CustomPacketPayload {

    public static final Type<BuilderSelectBlockPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "builder_select_block"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuilderSelectBlockPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.blockId() == null ? "" : p.blockId()),
                    buf -> new BuilderSelectBlockPayload(buf.readUtf())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
