package com.mickdev.magicalchalk.api;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.resources.ResourceLocation;

public final class StructureIds {

    private StructureIds() {
    }

    public static ResourceLocation parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "unnamed");
        }
        String trimmed = raw.trim().toLowerCase();
        if (trimmed.contains(":")) {
            return ResourceLocation.parse(trimmed);
        }
        return ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, trimmed);
    }

    public static String storageKey(ResourceLocation id) {
        return id.toString().toLowerCase();
    }

    public static String toFileName(ResourceLocation id) {
        if (MagicalChalk.MODID.equals(id.getNamespace())) {
            return id.getPath() + ".json";
        }
        return id.getNamespace() + "_" + id.getPath() + ".json";
    }

    public static String toChalkFileName(ResourceLocation id) {
        if (MagicalChalk.MODID.equals(id.getNamespace())) {
            return id.getPath() + ".chalk";
        }
        return id.getNamespace() + "_" + id.getPath() + ".chalk";
    }

    public static String toMcStructureFileName(ResourceLocation id) {
        if (MagicalChalk.MODID.equals(id.getNamespace())) {
            return id.getPath() + ".nbt";
        }
        return id.getNamespace() + "_" + id.getPath() + ".nbt";
    }

    /** Old flat export names, kept for import/delete compatibility. */
    public static String toLegacyFileName(ResourceLocation id) {
        return id.getNamespace() + "_" + id.getPath() + ".json";
    }

    public static String toLegacyChalkFileName(ResourceLocation id) {
        return id.getNamespace() + "_" + id.getPath() + ".chalk";
    }

    /** Short name for chat/commands: magicalchalk:foo -> foo, othermod:bar -> othermod:bar */
    public static String displayName(String fullId) {
        if (fullId == null || fullId.isBlank()) {
            return "unnamed";
        }
        ResourceLocation id = fullId.contains(":")
                ? ResourceLocation.parse(fullId)
                : ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, fullId);
        return displayName(id);
    }

    public static String displayName(ResourceLocation id) {
        if (MagicalChalk.MODID.equals(id.getNamespace())) {
            return id.getPath();
        }
        return id.toString();
    }
}
