package com.mickdev.magicalchalk.library;

import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

/**
 * Shared {@code .litematic} format used by:
 * <ul>
 *   <li>Litematica (Fabric) — <a href="https://github.com/maruohon/litematica">maruohon/litematica</a></li>
 *   <li>Forgematica / Litematica-Forge (NeoForge) — <a href="https://github.com/ThinkingStudios/Litematica-Forge">ThinkingStudios/Litematica-Forge</a></li>
 * </ul>
 */
public final class LitematicFormat {

    public static final String FILE_EXTENSION = ".litematic";

    private static final Set<String> GENERIC_NAMES = Set.of(
            "", "unnamed", "converted structure", "converted structure "
    );

    private LitematicFormat() {
    }

    private static boolean isGenericName(String name) {
        if (name == null) {
            return true;
        }
        String lower = name.trim().toLowerCase(Locale.ROOT);
        return GENERIC_NAMES.contains(lower) || lower.startsWith("unnamed");
    }

    public static boolean isLitematicFile(Path path) {
        return path != null && path.getFileName().toString().toLowerCase().endsWith(FILE_EXTENSION);
    }

    public static void validateRoot(CompoundTag root) throws IOException {
        if (root == null || root.isEmpty()) {
            throw new IOException("Empty litematic file.");
        }
        if (!root.contains("Regions")) {
            throw new IOException("Not a litematic file (missing Regions). Use .litematic from Litematica or Forgematica.");
        }
        if (root.getCompound("Regions").isEmpty()) {
            throw new IOException("Litematic file has no regions.");
        }
        if (!root.contains("Version")) {
            throw new IOException("Not a litematic file (missing Version tag).");
        }
        int version = root.getInt("Version");
        if (version < 1) {
            throw new IOException("Unsupported litematic version: " + version);
        }
    }

    public static String describeSource(CompoundTag root) {
        CompoundTag metadata = root.getCompound("Metadata");
        if (metadata.contains("Software")) {
            return metadata.getString("Software");
        }
        return "Litematica/Forgematica";
    }

    public static String suggestStructureName(CompoundTag root, Path input) {
        CompoundTag metadata = root.getCompound("Metadata");
        String metaName = metadata.getString("Name");
        if (!isGenericName(metaName)) {
            return metaName.trim();
        }
        return nameFromPath(input);
    }

    public static String suggestStructureName(Path input) throws IOException {
        return suggestStructureName(NbtFileReader.readRoot(input), input);
    }

    public static String nameFromPath(Path path) {
        String fileName = path.getFileName().toString();
        if (fileName.toLowerCase().endsWith(FILE_EXTENSION)) {
            return fileName.substring(0, fileName.length() - FILE_EXTENSION.length());
        }
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }
}
