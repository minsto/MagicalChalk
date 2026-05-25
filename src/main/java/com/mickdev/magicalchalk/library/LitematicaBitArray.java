package com.mickdev.magicalchalk.library;

/** Bit-packed block state array — ported from Litematica {@code LitematicaBitArray}. */
final class LitematicaBitArray {

    private final long[] longArray;
    private final int bitsPerEntry;
    private final long maxEntryValue;

    LitematicaBitArray(int bitsPerEntryIn, long arraySizeIn, long[] backing) {
        this.bitsPerEntry = bitsPerEntryIn;
        this.maxEntryValue = (1L << bitsPerEntryIn) - 1L;
        if (backing != null) {
            this.longArray = backing;
        } else {
            this.longArray = new long[(int) (roundUp(arraySizeIn * bitsPerEntryIn, 64L) / 64L)];
        }
    }

    int getAt(long index) {
        long startOffset = index * (long) this.bitsPerEntry;
        int startArrIndex = (int) (startOffset >> 6);
        int endArrIndex = (int) (((index + 1L) * (long) this.bitsPerEntry - 1L) >> 6);
        int startBitOffset = (int) (startOffset & 0x3F);

        if (startArrIndex == endArrIndex) {
            return (int) (this.longArray[startArrIndex] >>> startBitOffset & this.maxEntryValue);
        }

        int endOffset = 64 - startBitOffset;
        return (int) ((this.longArray[startArrIndex] >>> startBitOffset
                | this.longArray[endArrIndex] << endOffset) & this.maxEntryValue);
    }

    void setAt(long index, int value) {
        long startOffset = index * (long) this.bitsPerEntry;
        int startArrIndex = (int) (startOffset >> 6);
        int endArrIndex = (int) (((index + 1L) * (long) this.bitsPerEntry - 1L) >> 6);
        int startBitOffset = (int) (startOffset & 0x3F);
        this.longArray[startArrIndex] = this.longArray[startArrIndex]
                & ~(this.maxEntryValue << startBitOffset)
                | ((long) value & this.maxEntryValue) << startBitOffset;

        if (startArrIndex != endArrIndex) {
            int endOffset = 64 - startBitOffset;
            int remaining = this.bitsPerEntry - endOffset;
            this.longArray[endArrIndex] = this.longArray[endArrIndex] >>> remaining << remaining
                    | ((long) value & this.maxEntryValue) >> endOffset;
        }
    }

    /** Legacy sponge/varint {@code byte[]} block data (old litematic versions). */
    static LitematicaBitArray fromVarIntBytes(int bitsPerEntry, long volume, byte[] blockStates) {
        LitematicaBitArray array = new LitematicaBitArray(bitsPerEntry, volume, null);
        io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.wrappedBuffer(blockStates);
        net.minecraft.network.FriendlyByteBuf friendly = new net.minecraft.network.FriendlyByteBuf(buf);
        for (int i = 0; i < volume; i++) {
            array.setAt(i, friendly.readVarInt());
        }
        return array;
    }

    private static long roundUp(long value, long interval) {
        if (interval == 0L) {
            return 0L;
        }
        if (value == 0L) {
            return interval;
        }
        long remainder = value % interval;
        return remainder == 0L ? value : value + interval - remainder;
    }
}
