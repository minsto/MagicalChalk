package com.mickdev.magicalchalk.chalk;


import java.util.ArrayList;
import java.util.List;

public final class ChalkStructure {

    private String name = "";
    private int sizeX;
    private int sizeY;
    private int sizeZ;
    private List<ChalkStructureBlock> blocks = new ArrayList<>();
    private ChalkStructureMetadata metadata = new ChalkStructureMetadata();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getSizeX() {
        return sizeX;
    }

    public void setSizeX(int sizeX) {
        this.sizeX = sizeX;
    }

    public int getSizeY() {
        return sizeY;
    }

    public void setSizeY(int sizeY) {
        this.sizeY = sizeY;
    }

    public int getSizeZ() {
        return sizeZ;
    }

    public void setSizeZ(int sizeZ) {
        this.sizeZ = sizeZ;
    }

    public List<ChalkStructureBlock> getBlocks() {
        return blocks;
    }

    public void setBlocks(List<ChalkStructureBlock> blocks) {
        this.blocks = blocks;
    }

    public ChalkStructureMetadata getMetadata() {
        return metadata;
    }

    public void setMetadata(ChalkStructureMetadata metadata) {
        this.metadata = metadata == null ? new ChalkStructureMetadata() : metadata;
    }
}