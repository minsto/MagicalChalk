package com.mickdev.magicalchalk.chalk;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record ShowChalkPreviewPayload(
        BlockPos min,
        BlockPos max,
        List<BlockPos> markers
) implements CustomPacketPayload {

    public static final Type<ShowChalkPreviewPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "show_chalk_preview"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShowChalkPreviewPayload> STREAM_CODEC =
            StreamCodec.of(ShowChalkPreviewPayload::write, ShowChalkPreviewPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, ShowChalkPreviewPayload payload) {
        buf.writeBlockPos(payload.min());
        buf.writeBlockPos(payload.max());
        List<BlockPos> markers = payload.markers() == null ? List.of() : payload.markers();
        buf.writeVarInt(markers.size());
        for (BlockPos pos : markers) {
            buf.writeBlockPos(pos);
        }
    }

    private static ShowChalkPreviewPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos min = buf.readBlockPos();
        BlockPos max = buf.readBlockPos();
        int count = buf.readVarInt();
        List<BlockPos> markers = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            markers.add(buf.readBlockPos());
        }
        return new ShowChalkPreviewPayload(min, max, markers);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
