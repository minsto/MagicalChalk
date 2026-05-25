package com.mickdev.magicalchalk.chalk;


import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class MagicalChalkItemData {

    private static final String KEY_NAME = "MagicalChalkStructure";
    private static final String KEY_SIZE_X = "MagicalChalkSizeX";
    private static final String KEY_SIZE_Y = "MagicalChalkSizeY";
    private static final String KEY_SIZE_Z = "MagicalChalkSizeZ";
    private static final String KEY_DISPLAY = "MagicalChalkDisplayName";
    private static final String KEY_PLACED = "MagicalChalkPlacedBlocks";
    private static final String KEY_MEGA = "MagicalChalkMegabuildBlocks";
    private static final String KEY_SHOWCASE = "MagicalChalkShowcase";

    private MagicalChalkItemData() {
    }

    public static void setStructureName(ItemStack stack, String structureName) {
        if (stack == null || structureName == null || structureName.isBlank()) {
            return;
        }

        CompoundTag tag = getOrCreateTag(stack);
        tag.putString(KEY_NAME, structureName);

        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Magical Chalk - " + structureName));
    }

    public static void setStructureData(ItemStack stack, ChalkStructure structure) {
        if (stack == null || structure == null || structure.getName() == null || structure.getName().isBlank()) {
            return;
        }

        CompoundTag tag = getOrCreateTag(stack);
        tag.putString(KEY_NAME, structure.getName());
        tag.putInt(KEY_SIZE_X, Math.max(1, structure.getSizeX()));
        tag.putInt(KEY_SIZE_Y, Math.max(1, structure.getSizeY()));
        tag.putInt(KEY_SIZE_Z, Math.max(1, structure.getSizeZ()));
        tag.putInt(KEY_PLACED, structure.getBlocks() == null ? 0 : structure.getBlocks().size());

        ChalkStructureMetadata meta = structure.getMetadata();
        String display = meta != null ? meta.getDisplayName() : "";
        if (display != null && !display.isBlank()) {
            tag.putString(KEY_DISPLAY, display);
        }
        if (meta != null && meta.getMegabuildTotalBlocks() > 0) {
            tag.putLong(KEY_MEGA, meta.getMegabuildTotalBlocks());
        }
        if (meta != null && meta.isShowcase()) {
            tag.putBoolean(KEY_SHOWCASE, true);
        }

        String itemLabel = (display != null && !display.isBlank()) ? display : structure.getName();
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Magical Chalk - " + itemLabel));
    }

    public static String getStructureName(ItemStack stack) {
        if (stack == null) {
            return "";
        }

        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return "";
        }

        return data.copyTag().getString(KEY_NAME);
    }

    public static int getSizeX(ItemStack stack) {
        return getPositiveInt(stack, KEY_SIZE_X);
    }

    public static int getSizeY(ItemStack stack) {
        return getPositiveInt(stack, KEY_SIZE_Y);
    }

    public static int getSizeZ(ItemStack stack) {
        return getPositiveInt(stack, KEY_SIZE_Z);
    }

    public static String getDisplayName(ItemStack stack) {
        if (stack == null) {
            return "";
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return "";
        }
        return data.copyTag().getString(KEY_DISPLAY);
    }

    public static int getPlacedBlocks(ItemStack stack) {
        return getPositiveInt(stack, KEY_PLACED);
    }

    public static long getMegabuildBlocks(ItemStack stack) {
        if (stack == null) {
            return 0L;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return 0L;
        }
        return Math.max(0L, data.copyTag().getLong(KEY_MEGA));
    }

    public static boolean isShowcase(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(KEY_SHOWCASE);
    }

    private static int getPositiveInt(ItemStack stack, String key) {
        if (stack == null) {
            return 0;
        }

        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return 0;
        }

        return Math.max(0, data.copyTag().getInt(key));
    }

    private static CompoundTag getOrCreateTag(ItemStack stack) {
        CustomData oldData = stack.get(DataComponents.CUSTOM_DATA);
        return oldData != null ? oldData.copyTag() : new CompoundTag();
    }
}