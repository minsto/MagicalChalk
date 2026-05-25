package com.mickdev.magicalchalk.chalk;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record MagicalChalkStructurePreviewPayload(
        String structureName,
        int sizeX,
        int sizeY,
        int sizeZ,
        int previewMode,
        List<ClientPreviewBlock> blocks
) implements CustomPacketPayload {

    public static final Type<MagicalChalkStructurePreviewPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "magical_chalk_structure_preview"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MagicalChalkStructurePreviewPayload> STREAM_CODEC =
            StreamCodec.of(MagicalChalkStructurePreviewPayload::write, MagicalChalkStructurePreviewPayload::read);

    public MagicalChalkStructurePreviewPayload(
            String structureName,
            int sizeX,
            int sizeY,
            int sizeZ,
            List<ClientPreviewBlock> blocks
    ) {
        this(structureName, sizeX, sizeY, sizeZ, StructurePreviewSampler.MagicalChalkPreviewMode.SURFACE.ordinal(), blocks);
    }

    public StructurePreviewSampler.MagicalChalkPreviewMode mode() {
        StructurePreviewSampler.MagicalChalkPreviewMode[] values = StructurePreviewSampler.MagicalChalkPreviewMode.values();
        if (previewMode < 0 || previewMode >= values.length) {
            return StructurePreviewSampler.MagicalChalkPreviewMode.SURFACE;
        }
        return values[previewMode];
    }

    private static void write(RegistryFriendlyByteBuf buf, MagicalChalkStructurePreviewPayload payload) {
        buf.writeUtf(payload.structureName == null ? "" : payload.structureName);
        buf.writeInt(payload.sizeX);
        buf.writeInt(payload.sizeY);
        buf.writeInt(payload.sizeZ);
        buf.writeVarInt(payload.previewMode);

        List<ClientPreviewBlock> blocks = payload.blocks == null ? List.of() : payload.blocks;
        buf.writeVarInt(blocks.size());
        for (ClientPreviewBlock block : blocks) {
            buf.writeBlockPos(block.relativePos());
            buf.writeUtf(block.blockId() == null ? "minecraft:air" : block.blockId());
            buf.writeUtf(block.blockStateString() == null ? "" : block.blockStateString());
        }
    }

    private static MagicalChalkStructurePreviewPayload read(RegistryFriendlyByteBuf buf) {
        String name = buf.readUtf();
        int sx = buf.readInt();
        int sy = buf.readInt();
        int sz = buf.readInt();
        int mode = buf.readVarInt();

        int count = buf.readVarInt();
        List<ClientPreviewBlock> blocks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            blocks.add(new ClientPreviewBlock(buf.readBlockPos(), buf.readUtf(), buf.readUtf()));
        }

        return new MagicalChalkStructurePreviewPayload(name, sx, sy, sz, mode, blocks);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
