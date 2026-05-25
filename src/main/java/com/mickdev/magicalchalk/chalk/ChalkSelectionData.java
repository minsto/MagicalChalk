package com.mickdev.magicalchalk.chalk;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;

public final class ChalkSelectionData {

    public static final Codec<ChalkSelectionData> CODEC = Codec.STRING.xmap(
            ChalkSelectionData::decode,
            ChalkSelectionData::encode
    );

    private boolean selecting;
    private ChalkSelectionStage stage = ChalkSelectionStage.NONE;
    private BlockPos cornerA;
    private BlockPos cornerB;
    private String selectedStructure = "";

    public boolean isSelecting() {
        return selecting;
    }

    public void setSelecting(boolean selecting) {
        this.selecting = selecting;
    }

    public ChalkSelectionStage getStage() {
        return stage;
    }

    public void setStage(ChalkSelectionStage stage) {
        this.stage = stage == null ? ChalkSelectionStage.NONE : stage;
    }

    public BlockPos getCornerA() {
        return cornerA;
    }

    public void setCornerA(BlockPos cornerA) {
        this.cornerA = cornerA;
    }

    public BlockPos getCornerB() {
        return cornerB;
    }

    public void setCornerB(BlockPos cornerB) {
        this.cornerB = cornerB;
    }

    public String getSelectedStructure() {
        return selectedStructure;
    }

    public void setSelectedStructure(String selectedStructure) {
        this.selectedStructure = selectedStructure == null ? "" : selectedStructure;
    }

    public void resetSelection() {
        selecting = false;
        stage = ChalkSelectionStage.NONE;
        cornerA = null;
        cornerB = null;
    }

    private static ChalkSelectionData decode(String s) {
        ChalkSelectionData data = new ChalkSelectionData();
        try {
            String[] p = s.split(";", -1);
            data.selecting = Boolean.parseBoolean(p[0]);
            data.stage = ChalkSelectionStage.valueOf(p[1]);
            data.cornerA = parsePos(p[2]);
            data.cornerB = parsePos(p[3]);
            data.selectedStructure = p.length > 4 ? p[4] : "";
        } catch (Exception ignored) {
        }
        return data;
    }

    private String encode() {
        return selecting + ";" + stage.name() + ";" + writePos(cornerA) + ";" + writePos(cornerB) + ";" + selectedStructure;
    }

    private static String writePos(BlockPos pos) {
        if (pos == null) {
            return "null";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static BlockPos parsePos(String s) {
        if (s == null || s.isBlank() || "null".equals(s)) {
            return null;
        }
        String[] split = s.split(",");
        if (split.length != 3) {
            return null;
        }
        return new BlockPos(Integer.parseInt(split[0]), Integer.parseInt(split[1]), Integer.parseInt(split[2]));
    }
}
