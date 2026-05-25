package com.mickdev.magicalchalk.library;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

final class NbtFileReader {

    private NbtFileReader() {
    }

    static CompoundTag readRoot(Path path) throws IOException {
        byte[] header = Files.readAllBytes(path);
        if (header.length < 2) {
            throw new IOException("File too small: " + path.getFileName());
        }

        IOException last = null;

        if (header[0] == (byte) 0x1F && header[1] == (byte) 0x8B) {
            try (InputStream in = Files.newInputStream(path)) {
                return NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            } catch (IOException e) {
                last = e;
            }
        }

        try (InputStream in = Files.newInputStream(path);
             DataInputStream dataIn = new DataInputStream(new BufferedInputStream(in))) {
            return NbtIo.read(dataIn, NbtAccounter.unlimitedHeap());
        } catch (IOException e) {
            if (last != null) {
                throw new IOException("Could not read NBT (gzip or raw): " + last.getMessage(), e);
            }
            throw e;
        }
    }
}
