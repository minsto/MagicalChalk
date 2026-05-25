package com.mickdev.magicalchalk.chalk;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mickdev.magicalchalk.api.StructureIds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Native MagicalChalk structure format (.chalk).
 * Palette-compressed blocks with optional gzip — no practical size limits (u64 block count).
 */
public final class ChalkBinaryCodec {

    /** Little-endian "CHL1". */
    public static final int MAGIC = 0x314C4843;
    public static final byte VERSION = 1;
    public static final byte FLAG_METADATA = 1;
    public static final byte FLAG_GZIP_BLOCKS = 2;

    private static final char PALETTE_SEP = '\u001E';
    private static final Gson GSON = new Gson();

    private ChalkBinaryCodec() {
    }

    public static boolean isChalkFile(Path file) throws IOException {
        if (!Files.exists(file)) {
            return false;
        }
        if (file.toString().endsWith(".chalk")) {
            return true;
        }
        try (InputStream in = Files.newInputStream(file)) {
            byte[] magic = in.readNBytes(4);
            if (magic.length < 4) {
                return false;
            }
            int value = (magic[0] & 0xFF)
                    | ((magic[1] & 0xFF) << 8)
                    | ((magic[2] & 0xFF) << 16)
                    | ((magic[3] & 0xFF) << 24);
            return value == MAGIC;
        }
    }

    public static void write(Path path, ChalkStructure structure) throws IOException {
        if (structure == null || structure.getName() == null || structure.getName().isBlank()) {
            throw new IOException("Invalid structure.");
        }

        Files.createDirectories(path.getParent());
        try (OutputStream raw = Files.newOutputStream(path);
             DataOutputStream out = new DataOutputStream(raw)) {
            write(out, structure);
        }
    }

    public static void write(DataOutputStream out, ChalkStructure structure) throws IOException {
        ResourceLocation id = StructureIds.parse(structure.getName());
        byte[] metadataBytes = metadataToBytes(structure.getMetadata());
        byte flags = FLAG_GZIP_BLOCKS;
        if (metadataBytes.length > 0) {
            flags |= FLAG_METADATA;
        }

        out.writeInt(MAGIC);
        out.writeByte(VERSION);
        out.writeByte(flags);
        out.writeShort(0);

        writeUtf8(out, id.toString());
        out.writeInt(structure.getSizeX());
        out.writeInt(structure.getSizeY());
        out.writeInt(structure.getSizeZ());

        out.writeInt(metadataBytes.length);
        if (metadataBytes.length > 0) {
            out.write(metadataBytes);
        }

        List<String> palette = new ArrayList<>();
        Map<String, Integer> paletteIndex = new LinkedHashMap<>();
        List<ChalkStructureBlock> blocks = structure.getBlocks() == null ? List.of() : structure.getBlocks();

        ByteArrayOutputStream blockRaw = new ByteArrayOutputStream(Math.max(256, blocks.size() * 16));
        try (DataOutputStream blockOut = new DataOutputStream(blockRaw)) {
            blockOut.writeLong(blocks.size());
            for (ChalkStructureBlock block : blocks) {
                if (block == null || block.relativePos() == null || block.blockId() == null) {
                    continue;
                }
                String key = paletteKey(block.blockId(), block.blockStateString());
                int index = paletteIndex.computeIfAbsent(key, k -> {
                    palette.add(k);
                    return palette.size() - 1;
                });
                BlockPos pos = block.relativePos();
                blockOut.writeInt(pos.getX());
                blockOut.writeInt(pos.getY());
                blockOut.writeInt(pos.getZ());
                writeVarInt(blockOut, index);
            }
        }

        out.writeInt(palette.size());
        for (String entry : palette) {
            writeUtf8(out, entry);
        }

        byte[] compressed = gzip(blockRaw.toByteArray());
        out.writeInt(compressed.length);
        out.write(compressed);
    }

    public static ChalkStructure read(Path path) throws IOException {
        try (InputStream raw = Files.newInputStream(path);
             DataInputStream in = new DataInputStream(raw)) {
            return read(in);
        }
    }

    public record FileSummary(
            String structureId,
            int sizeX,
            int sizeY,
            int sizeZ,
            long blockCount,
            ChalkStructureMetadata metadata
    ) {
    }

    /** Reads header metadata without decoding all blocks (for import GUI). */
    public static FileSummary readSummary(Path path) throws IOException {
        try (InputStream raw = Files.newInputStream(path);
             DataInputStream in = new DataInputStream(raw)) {
            int magic = in.readInt();
            if (magic != MAGIC) {
                throw new IOException("Not a .chalk file (bad magic).");
            }

            byte version = in.readByte();
            if (version != VERSION) {
                throw new IOException("Unsupported .chalk version: " + version);
            }

            byte flags = in.readByte();
            in.readShort();

            String name = readUtf8(in);
            int sizeX = in.readInt();
            int sizeY = in.readInt();
            int sizeZ = in.readInt();

            int metadataLen = in.readInt();
            ChalkStructureMetadata metadata = new ChalkStructureMetadata();
            if (metadataLen > 0) {
                metadata = metadataFromBytes(in.readNBytes(metadataLen));
            }

            int paletteCount = in.readInt();
            for (int i = 0; i < paletteCount; i++) {
                readUtf8(in);
            }

            int compressedLen = in.readInt();
            byte[] compressed = in.readNBytes(compressedLen);
            long blockCount = 0;
            if (compressedLen > 0) {
                try (var gzip = (flags & FLAG_GZIP_BLOCKS) != 0
                        ? new GZIPInputStream(new ByteArrayInputStream(compressed))
                        : new ByteArrayInputStream(compressed);
                     DataInputStream blockIn = new DataInputStream(gzip)) {
                    blockCount = blockIn.readLong();
                }
            }

            if (blockCount <= 0 && metadata.getMegabuildTotalBlocks() > 0) {
                blockCount = metadata.getMegabuildTotalBlocks();
            }

            return new FileSummary(
                    StructureIds.parse(name).toString(),
                    sizeX,
                    sizeY,
                    sizeZ,
                    blockCount,
                    metadata
            );
        }
    }

    public static ChalkStructure read(DataInputStream in) throws IOException {
        int magic = in.readInt();
        if (magic != MAGIC) {
            throw new IOException("Not a .chalk file (bad magic).");
        }

        byte version = in.readByte();
        if (version != VERSION) {
            throw new IOException("Unsupported .chalk version: " + version);
        }

        byte flags = in.readByte();
        in.readShort(); // reserved

        String name = readUtf8(in);
        int sizeX = in.readInt();
        int sizeY = in.readInt();
        int sizeZ = in.readInt();

        int metadataLen = in.readInt();
        ChalkStructureMetadata metadata = new ChalkStructureMetadata();
        if (metadataLen > 0) {
            byte[] metadataBytes = in.readNBytes(metadataLen);
            metadata = metadataFromBytes(metadataBytes);
        } else if ((flags & FLAG_METADATA) != 0) {
            throw new IOException("Corrupt .chalk metadata section.");
        }

        int paletteCount = in.readInt();
        if (paletteCount < 0 || paletteCount > 1_000_000) {
            throw new IOException("Invalid palette size: " + paletteCount);
        }

        List<ChalkStructureBlock> paletteBlocks = new ArrayList<>(paletteCount);
        for (int i = 0; i < paletteCount; i++) {
            paletteBlocks.add(parsePaletteEntry(readUtf8(in)));
        }

        int compressedLen = in.readInt();
        if (compressedLen < 0) {
            throw new IOException("Invalid compressed block section.");
        }

        byte[] compressed = in.readNBytes(compressedLen);
        byte[] blockBytes = (flags & FLAG_GZIP_BLOCKS) != 0 ? gunzip(compressed) : compressed;

        List<ChalkStructureBlock> blocks = new ArrayList<>();
        try (DataInputStream blockIn = new DataInputStream(new ByteArrayInputStream(blockBytes))) {
            long blockCount = blockIn.readLong();
            if (blockCount < 0) {
                throw new IOException("Invalid block count.");
            }
            for (long i = 0; i < blockCount; i++) {
                int x = blockIn.readInt();
                int y = blockIn.readInt();
                int z = blockIn.readInt();
                int paletteIndex = readVarInt(blockIn);
                if (paletteIndex < 0 || paletteIndex >= paletteBlocks.size()) {
                    throw new IOException("Palette index out of range: " + paletteIndex);
                }
                ChalkStructureBlock template = paletteBlocks.get(paletteIndex);
                blocks.add(new ChalkStructureBlock(new BlockPos(x, y, z), template.blockId(), template.blockStateString()));
            }
        }

        ChalkStructure structure = new ChalkStructure();
        structure.setName(StructureIds.parse(name).toString());
        structure.setSizeX(sizeX);
        structure.setSizeY(sizeY);
        structure.setSizeZ(sizeZ);
        structure.setBlocks(blocks);
        structure.setMetadata(metadata);
        return structure;
    }

    private static String paletteKey(ResourceLocation blockId, String stateString) {
        return blockId.toString() + PALETTE_SEP + (stateString == null ? "" : stateString);
    }

    private static ChalkStructureBlock parsePaletteEntry(String entry) {
        int sep = entry.indexOf(PALETTE_SEP);
        if (sep < 0) {
            return new ChalkStructureBlock(BlockPos.ZERO, ResourceLocation.parse(entry), "");
        }
        String blockId = entry.substring(0, sep);
        String state = entry.substring(sep + 1);
        return new ChalkStructureBlock(BlockPos.ZERO, ResourceLocation.parse(blockId), state);
    }

    private static byte[] metadataToBytes(ChalkStructureMetadata meta) {
        if (meta == null || !meta.hasRichData()) {
            return new byte[0];
        }
        JsonObject root = new JsonObject();
        if (meta.getDisplayName() != null && !meta.getDisplayName().isBlank()) {
            root.addProperty("displayName", meta.getDisplayName());
        }
        if (meta.getDescription() != null && !meta.getDescription().isBlank()) {
            root.addProperty("description", meta.getDescription());
        }
        if (meta.getDimension() != null && !meta.getDimension().isBlank()) {
            root.addProperty("dimension", meta.getDimension());
        }
        if (meta.getTier() != null && !meta.getTier().isBlank()) {
            root.addProperty("tier", meta.getTier());
        }
        if (meta.isShowcase()) {
            root.addProperty("showcase", true);
        }
        if (meta.isMegabuild()) {
            JsonObject mega = new JsonObject();
            if (meta.getMegabuildFootprintX() > 0) {
                mega.addProperty("footprintX", meta.getMegabuildFootprintX());
            }
            if (meta.getMegabuildFootprintZ() > 0) {
                mega.addProperty("footprintZ", meta.getMegabuildFootprintZ());
            }
            if (meta.getMegabuildMaxHeight() > 0) {
                mega.addProperty("maxHeight", meta.getMegabuildMaxHeight());
            }
            if (meta.getMegabuildCentralRadius() > 0) {
                mega.addProperty("centralRadius", meta.getMegabuildCentralRadius());
            }
            if (meta.getMegabuildTotalBlocks() > 0) {
                mega.addProperty("totalBlocks", meta.getMegabuildTotalBlocks());
            }
            if (meta.getMegabuildTowers() > 0) {
                mega.addProperty("towers", meta.getMegabuildTowers());
            }
            if (meta.getMegabuildFloatingIslands() > 0) {
                mega.addProperty("floatingIslands", meta.getMegabuildFloatingIslands());
            }
            if (meta.getMegabuildBridgesKm() > 0) {
                mega.addProperty("bridgesKm", meta.getMegabuildBridgesKm());
            }
            if (meta.getMegabuildScaleNote() != null && !meta.getMegabuildScaleNote().isBlank()) {
                mega.addProperty("scaleNote", meta.getMegabuildScaleNote());
            }
            root.add("megabuild", mega);
        }
        return GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
    }

    private static ChalkStructureMetadata metadataFromBytes(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return new ChalkStructureMetadata();
        }
        String json = new String(bytes, StandardCharsets.UTF_8);
        JsonObject root = GSON.fromJson(json, JsonObject.class);
        return root == null ? new ChalkStructureMetadata() : ChalkStructureMetadata.fromJson(root);
    }

    private static void writeUtf8(DataOutputStream out, String value) throws IOException {
        byte[] bytes = (value == null ? "" : value).getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String readUtf8(DataInputStream in) throws IOException {
        int len = in.readInt();
        if (len < 0 || len > 16_000_000) {
            throw new IOException("Invalid UTF-8 length: " + len);
        }
        byte[] bytes = in.readNBytes(len);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static void writeVarInt(DataOutputStream out, int value) throws IOException {
        while ((value & ~0x7F) != 0) {
            out.writeByte((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        out.writeByte(value);
    }

    private static int readVarInt(DataInputStream in) throws IOException {
        int value = 0;
        int size = 0;
        int b;
        while (((b = in.read()) & 0x80) != 0) {
            value |= (b & 0x7F) << (size * 7);
            size++;
            if (size > 5) {
                throw new IOException("VarInt too big.");
            }
        }
        return value | (b << (size * 7));
    }

    private static byte[] gzip(byte[] input) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(256, input.length / 4));
        try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
            gzip.write(input);
        }
        return out.toByteArray();
    }

    private static byte[] gunzip(byte[] input) throws IOException {
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(input));
             ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(256, input.length * 2))) {
            gzip.transferTo(out);
            return out.toByteArray();
        } catch (EOFException e) {
            throw new IOException("Truncated .chalk block section.", e);
        }
    }
}
