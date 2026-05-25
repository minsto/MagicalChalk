package com.mickdev.magicalchalk.chalk;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Server -> client: open structure import manager. */
public record ChalkImportOpenPayload(List<ImportStructureEntry> entries) implements CustomPacketPayload {

    public static final Type<ChalkImportOpenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "chalk_import_open"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChalkImportOpenPayload> STREAM_CODEC =
            StreamCodec.of(ChalkImportOpenPayload::write, ChalkImportOpenPayload::read);

    private static void writeEntry(RegistryFriendlyByteBuf buf, ImportStructureEntry entry) {
        buf.writeUtf(entry.fileName());
        buf.writeUtf(entry.importName());
        buf.writeUtf(entry.format());
        buf.writeUtf(entry.structureId());
        buf.writeUtf(entry.displayName());
        buf.writeVarInt(entry.sizeX());
        buf.writeVarInt(entry.sizeY());
        buf.writeVarInt(entry.sizeZ());
        buf.writeVarLong(entry.blockCount());
        buf.writeVarLong(entry.fileSizeBytes());
        buf.writeVarLong(entry.modifiedEpochMs());
    }

    private static ImportStructureEntry readEntry(RegistryFriendlyByteBuf buf) {
        return new ImportStructureEntry(
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarLong(),
                buf.readVarLong(),
                buf.readVarLong()
        );
    }

    private static void write(RegistryFriendlyByteBuf buf, ChalkImportOpenPayload payload) {
        List<ImportStructureEntry> entries = payload.entries() == null ? List.of() : payload.entries();
        buf.writeVarInt(entries.size());
        for (ImportStructureEntry entry : entries) {
            writeEntry(buf, entry);
        }
    }

    private static ChalkImportOpenPayload read(RegistryFriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<ImportStructureEntry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(readEntry(buf));
        }
        return new ChalkImportOpenPayload(entries);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
