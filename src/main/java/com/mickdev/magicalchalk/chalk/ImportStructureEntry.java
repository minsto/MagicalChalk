package com.mickdev.magicalchalk.chalk;

/** Lightweight summary of an importable structure file for the import GUI. */
public record ImportStructureEntry(
        String fileName,
        String importName,
        String format,
        String structureId,
        String displayName,
        int sizeX,
        int sizeY,
        int sizeZ,
        long blockCount,
        long fileSizeBytes,
        long modifiedEpochMs
) {
}
