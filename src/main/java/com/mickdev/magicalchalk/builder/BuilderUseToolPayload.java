package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BuilderUseToolPayload(int x, int y, int z, boolean erase, int placementMode) implements CustomPacketPayload {

    public static final Type<BuilderUseToolPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "builder_use_tool"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuilderUseToolPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeVarInt(p.x());
                        buf.writeVarInt(p.y());
                        buf.writeVarInt(p.z());
                        buf.writeBoolean(p.erase());
                        buf.writeVarInt(p.placementMode());
                    },
                    buf -> new BuilderUseToolPayload(
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readBoolean(),
                            buf.readVarInt()
                    )
            );

    public BlockPos pos() {
        return new BlockPos(x, y, z);
    }

    public BuilderPlacementMode mode() {
        return BuilderPlacementMode.fromOrdinal(placementMode);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
