package com.mickdev.magicalchalk.chalk;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ChalkStructureMetadata {

    private String displayName = "";
    private String description = "";
    private String dimension = "";
    private String tier = "";
    private boolean showcase;
    private List<String> tags = new ArrayList<>();
    private List<String> suggestedBiomes = new ArrayList<>();
    private long megabuildTotalBlocks;
    private int megabuildFootprintX;
    private int megabuildFootprintZ;
    private int megabuildMaxHeight;
    private int megabuildCentralRadius;
    private int megabuildTowers;
    private int megabuildFloatingIslands;
    private int megabuildBridgesKm;
    private String megabuildScaleNote = "";
    private List<Section> sections = new ArrayList<>();
    private Map<String, Long> materials = new LinkedHashMap<>();

    public static ChalkStructureMetadata fromJson(JsonObject root) {
        ChalkStructureMetadata meta = new ChalkStructureMetadata();
        if (root == null) {
            return meta;
        }
        if (root.has("displayName")) {
            meta.displayName = root.get("displayName").getAsString();
        }
        if (root.has("description")) {
            meta.description = root.get("description").getAsString();
        }
        if (root.has("dimension")) {
            meta.dimension = root.get("dimension").getAsString();
        }
        if (root.has("tier")) {
            meta.tier = root.get("tier").getAsString();
        }
        if (root.has("showcase")) {
            meta.showcase = root.get("showcase").getAsBoolean();
        }
        meta.tags = readStringList(root.get("tags"));
        meta.suggestedBiomes = readStringList(root.get("suggestedBiomes"));
        if (root.has("megabuild") && root.get("megabuild").isJsonObject()) {
            JsonObject mega = root.getAsJsonObject("megabuild");
            meta.megabuildFootprintX = optInt(mega, "footprintX");
            meta.megabuildFootprintZ = optInt(mega, "footprintZ");
            meta.megabuildMaxHeight = optInt(mega, "maxHeight");
            meta.megabuildCentralRadius = optInt(mega, "centralRadius");
            meta.megabuildTotalBlocks = optLong(mega, "totalBlocks");
            meta.megabuildTowers = optInt(mega, "towers");
            meta.megabuildFloatingIslands = optInt(mega, "floatingIslands");
            meta.megabuildBridgesKm = optInt(mega, "bridgesKm");
            if (mega.has("scaleNote")) {
                meta.megabuildScaleNote = mega.get("scaleNote").getAsString();
            }
        }
        if (root.has("sections") && root.get("sections").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("sections")) {
                if (!el.isJsonObject()) {
                    continue;
                }
                JsonObject sec = el.getAsJsonObject();
                Section section = new Section();
                section.id = optString(sec, "id");
                section.name = optString(sec, "name");
                section.radius = optInt(sec, "radius");
                section.height = optInt(sec, "height");
                section.count = optInt(sec, "count");
                section.diameter = optInt(sec, "diameter");
                meta.sections.add(section);
            }
        }
        if (root.has("materials") && root.get("materials").isJsonObject()) {
            JsonObject mats = root.getAsJsonObject("materials");
            for (String key : mats.keySet()) {
                meta.materials.put(key, mats.get(key).getAsLong());
            }
        }
        return meta;
    }

    public static ChalkStructureMetadata fromTag(CompoundTag tag) {
        ChalkStructureMetadata meta = new ChalkStructureMetadata();
        if (tag == null || tag.isEmpty()) {
            return meta;
        }
        meta.displayName = tag.getString("displayName");
        meta.description = tag.getString("description");
        meta.dimension = tag.getString("dimension");
        meta.tier = tag.getString("tier");
        meta.showcase = tag.getBoolean("showcase");
        meta.megabuildTotalBlocks = tag.getLong("megabuildTotalBlocks");
        meta.megabuildFootprintX = tag.getInt("megabuildFootprintX");
        meta.megabuildFootprintZ = tag.getInt("megabuildFootprintZ");
        meta.megabuildMaxHeight = tag.getInt("megabuildMaxHeight");
        meta.megabuildCentralRadius = tag.getInt("megabuildCentralRadius");
        meta.megabuildTowers = tag.getInt("megabuildTowers");
        meta.megabuildFloatingIslands = tag.getInt("megabuildFloatingIslands");
        meta.megabuildBridgesKm = tag.getInt("megabuildBridgesKm");
        meta.megabuildScaleNote = tag.getString("megabuildScaleNote");
        if (tag.contains("tags", Tag.TAG_LIST)) {
            ListTag list = tag.getList("tags", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                meta.tags.add(list.getString(i));
            }
        }
        if (tag.contains("suggestedBiomes", Tag.TAG_LIST)) {
            ListTag list = tag.getList("suggestedBiomes", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                meta.suggestedBiomes.add(list.getString(i));
            }
        }
        if (tag.contains("sections", Tag.TAG_LIST)) {
            ListTag list = tag.getList("sections", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag sec = list.getCompound(i);
                Section section = new Section();
                section.id = sec.getString("id");
                section.name = sec.getString("name");
                section.radius = sec.getInt("radius");
                section.height = sec.getInt("height");
                section.count = sec.getInt("count");
                section.diameter = sec.getInt("diameter");
                meta.sections.add(section);
            }
        }
        return meta;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        if (displayName != null && !displayName.isBlank()) {
            tag.putString("displayName", displayName);
        }
        if (description != null && !description.isBlank()) {
            tag.putString("description", description);
        }
        if (dimension != null && !dimension.isBlank()) {
            tag.putString("dimension", dimension);
        }
        if (tier != null && !tier.isBlank()) {
            tag.putString("tier", tier);
        }
        tag.putBoolean("showcase", showcase);
        if (megabuildTotalBlocks > 0) {
            tag.putLong("megabuildTotalBlocks", megabuildTotalBlocks);
            tag.putInt("megabuildFootprintX", megabuildFootprintX);
            tag.putInt("megabuildFootprintZ", megabuildFootprintZ);
            tag.putInt("megabuildMaxHeight", megabuildMaxHeight);
            tag.putInt("megabuildCentralRadius", megabuildCentralRadius);
            tag.putInt("megabuildTowers", megabuildTowers);
            tag.putInt("megabuildFloatingIslands", megabuildFloatingIslands);
            tag.putInt("megabuildBridgesKm", megabuildBridgesKm);
            if (megabuildScaleNote != null && !megabuildScaleNote.isBlank()) {
                tag.putString("megabuildScaleNote", megabuildScaleNote);
            }
        }
        if (!tags.isEmpty()) {
            ListTag list = new ListTag();
            tags.forEach(t -> list.add(StringTag.valueOf(t)));
            tag.put("tags", list);
        }
        if (!suggestedBiomes.isEmpty()) {
            ListTag list = new ListTag();
            suggestedBiomes.forEach(t -> list.add(StringTag.valueOf(t)));
            tag.put("suggestedBiomes", list);
        }
        if (!sections.isEmpty()) {
            ListTag list = new ListTag();
            for (Section section : sections) {
                CompoundTag sec = new CompoundTag();
                sec.putString("id", section.id == null ? "" : section.id);
                sec.putString("name", section.name == null ? "" : section.name);
                sec.putInt("radius", section.radius);
                sec.putInt("height", section.height);
                sec.putInt("count", section.count);
                sec.putInt("diameter", section.diameter);
                list.add(sec);
            }
            tag.put("sections", list);
        }
        return tag;
    }

    public boolean hasRichData() {
        return (displayName != null && !displayName.isBlank())
                || megabuildTotalBlocks > 0
                || showcase
                || !sections.isEmpty();
    }

    public boolean isMegabuild() {
        return megabuildTotalBlocks > 0 || megabuildFootprintX > 0;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public String getDimension() {
        return dimension;
    }

    public String getTier() {
        return tier;
    }

    public boolean isShowcase() {
        return showcase;
    }

    public List<String> getTags() {
        return tags;
    }

    public List<String> getSuggestedBiomes() {
        return suggestedBiomes;
    }

    public long getMegabuildTotalBlocks() {
        return megabuildTotalBlocks;
    }

    public int getMegabuildFootprintX() {
        return megabuildFootprintX;
    }

    public int getMegabuildFootprintZ() {
        return megabuildFootprintZ;
    }

    public int getMegabuildMaxHeight() {
        return megabuildMaxHeight;
    }

    public int getMegabuildCentralRadius() {
        return megabuildCentralRadius;
    }

    public int getMegabuildTowers() {
        return megabuildTowers;
    }

    public int getMegabuildFloatingIslands() {
        return megabuildFloatingIslands;
    }

    public int getMegabuildBridgesKm() {
        return megabuildBridgesKm;
    }

    public String getMegabuildScaleNote() {
        return megabuildScaleNote;
    }

    public List<Section> getSections() {
        return sections;
    }

    public Map<String, Long> getMaterials() {
        return materials;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName == null ? "" : displayName;
    }

    public static final class Section {
        public String id = "";
        public String name = "";
        public int radius;
        public int height;
        public int count;
        public int diameter;
    }

    private static List<String> readStringList(JsonElement el) {
        List<String> out = new ArrayList<>();
        if (el == null || !el.isJsonArray()) {
            return out;
        }
        for (JsonElement item : el.getAsJsonArray()) {
            out.add(item.getAsString());
        }
        return out;
    }

    private static int optInt(JsonObject obj, String key) {
        return obj.has(key) ? obj.get(key).getAsInt() : 0;
    }

    private static long optLong(JsonObject obj, String key) {
        return obj.has(key) ? obj.get(key).getAsLong() : 0L;
    }

    private static String optString(JsonObject obj, String key) {
        return obj.has(key) ? obj.get(key).getAsString() : "";
    }
}
