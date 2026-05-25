package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BuilderModeSyncPayload(boolean active, int toolOrdinal, String blockId) implements CustomPacketPayload {

    public static final Type<BuilderModeSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "builder_mode_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuilderModeSyncPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeBoolean(payload.active());
                        buf.writeVarInt(payload.toolOrdinal());
                        buf.writeUtf(payload.blockId() == null ? "minecraft:stone" : payload.blockId());
                    },
                    buf -> new BuilderModeSyncPayload(buf.readBoolean(), buf.readVarInt(), buf.readUtf())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
