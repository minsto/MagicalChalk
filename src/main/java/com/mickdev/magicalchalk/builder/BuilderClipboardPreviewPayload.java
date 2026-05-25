package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.MagicalChalk;
import com.mickdev.magicalchalk.chalk.ClientPreviewBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record BuilderClipboardPreviewPayload(
        int sizeX,
        int sizeY,
        int sizeZ,
        List<ClientPreviewBlock> blocks
) implements CustomPacketPayload {

    public static final Type<BuilderClipboardPreviewPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "builder_clipboard_preview"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuilderClipboardPreviewPayload> STREAM_CODEC =
            StreamCodec.of(BuilderClipboardPreviewPayload::write, BuilderClipboardPreviewPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, BuilderClipboardPreviewPayload payload) {
        buf.writeInt(payload.sizeX);
        buf.writeInt(payload.sizeY);
        buf.writeInt(payload.sizeZ);
        List<ClientPreviewBlock> blocks = payload.blocks == null ? List.of() : payload.blocks;
        buf.writeVarInt(blocks.size());
        for (ClientPreviewBlock block : blocks) {
            buf.writeBlockPos(block.relativePos());
            buf.writeUtf(block.blockId() == null ? "minecraft:air" : block.blockId());
            buf.writeUtf(block.blockStateString() == null ? "" : block.blockStateString());
        }
    }

    private static BuilderClipboardPreviewPayload read(RegistryFriendlyByteBuf buf) {
        int sx = buf.readInt();
        int sy = buf.readInt();
        int sz = buf.readInt();
        int count = buf.readVarInt();
        List<ClientPreviewBlock> blocks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            blocks.add(new ClientPreviewBlock(buf.readBlockPos(), buf.readUtf(), buf.readUtf()));
        }
        return new BuilderClipboardPreviewPayload(sx, sy, sz, blocks);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
