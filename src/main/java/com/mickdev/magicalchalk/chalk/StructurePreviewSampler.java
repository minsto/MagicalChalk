package com.mickdev.magicalchalk.chalk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Uniform 3D grid sampling for structure / clipboard previews. */
public final class StructurePreviewSampler {

    public static final int DEFAULT_MAX_BLOCKS = 24_000;
    public static final int DEFAULT_MAX_POSITIONS = 12_000;

    private static final long MEGABUILD_VOLUME = 500_000L;
    private static final int MEGABUILD_BLOCKS = 25_000;
    private static final int MEGABUILD_MAX_DIM = 128;
    private static final int FULL_BLOCK_LIMIT = 8_000;
    private static final int SURFACE_BLOCK_LIMIT = 12_000;
    private static final int MEGABUILD_SURFACE_LIMIT = 18_000;

    private StructurePreviewSampler() {
    }

    public enum MagicalChalkPreviewMode {
        FULL,
        SURFACE,
        VOLUME
    }

    public record MagicalChalkPreviewSample(MagicalChalkPreviewMode mode, List<ClientPreviewBlock> blocks) {
    }

    /** Preview strategy tuned for Magical Chalk item ghost rendering. */
    public static MagicalChalkPreviewSample sampleForMagicalChalk(ChalkStructure structure) {
        if (structure == null || structure.getBlocks() == null || structure.getBlocks().isEmpty()) {
            return new MagicalChalkPreviewSample(MagicalChalkPreviewMode.VOLUME, List.of());
        }

        int sx = Math.max(1, structure.getSizeX());
        int sy = Math.max(1, structure.getSizeY());
        int sz = Math.max(1, structure.getSizeZ());
        long volume = (long) sx * sy * sz;
        int count = structure.getBlocks().size();

        if (count <= FULL_BLOCK_LIMIT) {
            return new MagicalChalkPreviewSample(MagicalChalkPreviewMode.FULL, sampleAll(structure));
        }
        if (isMegabuildVolume(sx, sy, sz, volume, count)) {
            return new MagicalChalkPreviewSample(
                    MagicalChalkPreviewMode.VOLUME,
                    sampleSurface(structure, MEGABUILD_SURFACE_LIMIT)
            );
        }
        return new MagicalChalkPreviewSample(
                MagicalChalkPreviewMode.SURFACE,
                sampleSurface(structure, SURFACE_BLOCK_LIMIT)
        );
    }

    public static boolean isMegabuildVolume(int sx, int sy, int sz, long volume, int blockCount) {
        if (blockCount >= MEGABUILD_BLOCKS) {
            return true;
        }
        if (sx >= MEGABUILD_MAX_DIM || sy >= MEGABUILD_MAX_DIM || sz >= MEGABUILD_MAX_DIM) {
            return blockCount >= FULL_BLOCK_LIMIT;
        }
        return volume >= MEGABUILD_VOLUME && blockCount >= FULL_BLOCK_LIMIT;
    }

    public static List<ClientPreviewBlock> sampleStructure(ChalkStructure structure) {
        return sampleStructure(structure, DEFAULT_MAX_BLOCKS);
    }

    public static List<ClientPreviewBlock> sampleStructure(ChalkStructure structure, int maxBlocks) {
        List<ChalkStructureBlock> source = structure == null ? List.of() : structure.getBlocks();
        if (source == null || source.isEmpty()) {
            return List.of();
        }

        int sx = Math.max(1, structure.getSizeX());
        int sy = Math.max(1, structure.getSizeY());
        int sz = Math.max(1, structure.getSizeZ());

        Grid grid = Grid.forVolume(sx, sy, sz, maxBlocks);
        Map<Long, CellPick> cells = new HashMap<>();

        for (ChalkStructureBlock block : source) {
            if (block == null || block.relativePos() == null || block.blockId() == null) {
                continue;
            }
            BlockPos pos = block.relativePos();
            if (pos.getX() < 0 || pos.getY() < 0 || pos.getZ() < 0
                    || pos.getX() >= sx || pos.getY() >= sy || pos.getZ() >= sz) {
                continue;
            }

            int cx = Math.min(grid.gx - 1, pos.getX() * grid.gx / sx);
            int cy = Math.min(grid.gy - 1, pos.getY() * grid.gy / sy);
            int cz = Math.min(grid.gz - 1, pos.getZ() * grid.gz / sz);
            BlockPos center = grid.cellCenter(cx, cy, cz, sx, sy, sz);
            long key = BlockPos.asLong(cx, cy, cz);
            double dist = pos.distSqr(center);

            CellPick existing = cells.get(key);
            if (existing == null || dist < existing.distSq) {
                cells.put(key, new CellPick(block, center, dist));
            }
        }

        List<ClientPreviewBlock> out = new ArrayList<>(cells.size());
        for (CellPick pick : cells.values()) {
            out.add(toPreviewBlock(pick.block, pick.renderPos));
        }
        return out;
    }

    private static List<ClientPreviewBlock> sampleAll(ChalkStructure structure) {
        List<ClientPreviewBlock> out = new ArrayList<>(structure.getBlocks().size());
        for (ChalkStructureBlock block : structure.getBlocks()) {
            if (block == null || block.relativePos() == null || block.blockId() == null) {
                continue;
            }
            out.add(toPreviewBlock(block, block.relativePos()));
        }
        return out;
    }

    private static List<ClientPreviewBlock> sampleFootprint(ChalkStructure structure, int maxBlocks) {
        int sy = Math.max(1, structure.getSizeY());
        int footprintTop = Math.max(1, Math.min(sy - 1, sy / 12));

        List<ChalkStructureBlock> footprint = new ArrayList<>();
        for (ChalkStructureBlock block : structure.getBlocks()) {
            if (block == null || block.relativePos() == null || block.blockId() == null) {
                continue;
            }
            if (block.relativePos().getY() <= footprintTop) {
                footprint.add(block);
            }
        }
        if (footprint.isEmpty()) {
            return List.of();
        }

        int sx = Math.max(1, structure.getSizeX());
        int sz = Math.max(1, structure.getSizeZ());
        Grid grid = Grid.forVolume(sx, 1, sz, maxBlocks);
        Map<Long, CellPick> cells = new HashMap<>();

        for (ChalkStructureBlock block : footprint) {
            BlockPos pos = block.relativePos();
            int cx = Math.min(grid.gx - 1, pos.getX() * grid.gx / sx);
            int cz = Math.min(grid.gz - 1, pos.getZ() * grid.gz / sz);
            BlockPos center = new BlockPos(
                    Math.min(sx - 1, (int) Math.floor((cx + 0.5) * sx / (double) grid.gx)),
                    pos.getY(),
                    Math.min(sz - 1, (int) Math.floor((cz + 0.5) * sz / (double) grid.gz))
            );
            long key = BlockPos.asLong(cx, 0, cz);
            double dist = pos.distSqr(center);
            CellPick existing = cells.get(key);
            if (existing == null || dist < existing.distSq) {
                cells.put(key, new CellPick(block, center, dist));
            }
        }

        List<ClientPreviewBlock> out = new ArrayList<>(cells.size());
        for (CellPick pick : cells.values()) {
            out.add(toPreviewBlock(pick.block, pick.renderPos));
        }
        return out;
    }

    private static List<ClientPreviewBlock> sampleSurface(ChalkStructure structure, int maxBlocks) {
        int sx = Math.max(1, structure.getSizeX());
        int sy = Math.max(1, structure.getSizeY());
        int sz = Math.max(1, structure.getSizeZ());

        Set<Long> occupied = new HashSet<>();
        for (ChalkStructureBlock block : structure.getBlocks()) {
            if (block == null || block.relativePos() == null) {
                continue;
            }
            BlockPos pos = block.relativePos();
            occupied.add(BlockPos.asLong(pos.getX(), pos.getY(), pos.getZ()));
        }

        List<ChalkStructureBlock> surface = new ArrayList<>();
        for (ChalkStructureBlock block : structure.getBlocks()) {
            if (block == null || block.relativePos() == null || block.blockId() == null) {
                continue;
            }
            BlockPos pos = block.relativePos();
            if (isSurface(pos, occupied, sx, sy, sz)) {
                surface.add(block);
            }
        }
        if (surface.isEmpty()) {
            return sampleStructure(structure, maxBlocks);
        }

        Grid grid = Grid.forVolume(sx, sy, sz, maxBlocks);
        Map<Long, CellPick> cells = new HashMap<>();
        for (ChalkStructureBlock block : surface) {
            BlockPos pos = block.relativePos();
            int cx = Math.min(grid.gx - 1, pos.getX() * grid.gx / sx);
            int cy = Math.min(grid.gy - 1, pos.getY() * grid.gy / sy);
            int cz = Math.min(grid.gz - 1, pos.getZ() * grid.gz / sz);
            long key = BlockPos.asLong(cx, cy, cz);
            BlockPos center = grid.cellCenter(cx, cy, cz, sx, sy, sz);
            double dist = pos.distSqr(center);
            CellPick existing = cells.get(key);
            if (existing == null || dist < existing.distSq) {
                cells.put(key, new CellPick(block, pos, dist));
            }
        }

        List<ClientPreviewBlock> out = new ArrayList<>(cells.size());
        for (CellPick pick : cells.values()) {
            out.add(toPreviewBlock(pick.block, pick.renderPos));
        }
        return out;
    }

    private static boolean isSurface(BlockPos pos, Set<Long> occupied, int sx, int sy, int sz) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (x <= 0 || y <= 0 || z <= 0 || x >= sx - 1 || y >= sy - 1 || z >= sz - 1) {
            return true;
        }
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = pos.relative(dir);
            if (!occupied.contains(BlockPos.asLong(neighbor.getX(), neighbor.getY(), neighbor.getZ()))) {
                return true;
            }
        }
        return false;
    }

    private static ClientPreviewBlock toPreviewBlock(ChalkStructureBlock block, BlockPos renderPos) {
        return new ClientPreviewBlock(
                renderPos,
                block.blockId().toString(),
                block.blockStateString() == null ? "" : block.blockStateString()
        );
    }

    public static List<BlockPos> samplePositions(List<BlockPos> source) {
        return samplePositions(source, DEFAULT_MAX_POSITIONS);
    }

    public static List<BlockPos> samplePositions(List<BlockPos> source, int maxPositions) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        if (source.size() <= maxPositions) {
            return source;
        }

        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;

        for (BlockPos pos : source) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }

        int sx = Math.max(1, maxX - minX + 1);
        int sy = Math.max(1, maxY - minY + 1);
        int sz = Math.max(1, maxZ - minZ + 1);
        Grid grid = Grid.forVolume(sx, sy, sz, maxPositions);

        Map<Long, CellPosPick> cells = new HashMap<>();
        for (BlockPos pos : source) {
            int lx = pos.getX() - minX;
            int ly = pos.getY() - minY;
            int lz = pos.getZ() - minZ;

            int cx = Math.min(grid.gx - 1, lx * grid.gx / sx);
            int cy = Math.min(grid.gy - 1, ly * grid.gy / sy);
            int cz = Math.min(grid.gz - 1, lz * grid.gz / sz);
            BlockPos center = grid.cellCenter(cx, cy, cz, sx, sy, sz).offset(minX, minY, minZ);
            long key = BlockPos.asLong(cx, cy, cz);
            double dist = pos.distSqr(center);

            CellPosPick existing = cells.get(key);
            if (existing == null || dist < existing.distSq) {
                cells.put(key, new CellPosPick(center, dist));
            }
        }

        return new ArrayList<>(cells.values().stream().map(p -> p.pos).toList());
    }

    public static List<ClientPreviewBlock> sampleClipboard(List<BuilderClipboardBlockView> source) {
        return sampleClipboard(source, DEFAULT_MAX_BLOCKS);
    }

    public static List<ClientPreviewBlock> sampleClipboard(List<BuilderClipboardBlockView> source, int maxBlocks) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }

        int maxX = 0;
        int maxY = 0;
        int maxZ = 0;
        for (BuilderClipboardBlockView entry : source) {
            maxX = Math.max(maxX, entry.relative().getX());
            maxY = Math.max(maxY, entry.relative().getY());
            maxZ = Math.max(maxZ, entry.relative().getZ());
        }

        int sx = Math.max(1, maxX + 1);
        int sy = Math.max(1, maxY + 1);
        int sz = Math.max(1, maxZ + 1);
        Grid grid = Grid.forVolume(sx, sy, sz, maxBlocks);
        Map<Long, ClipboardPick> cells = new HashMap<>();

        for (BuilderClipboardBlockView entry : source) {
            BlockPos pos = entry.relative();
            int cx = Math.min(grid.gx - 1, pos.getX() * grid.gx / sx);
            int cy = Math.min(grid.gy - 1, pos.getY() * grid.gy / sy);
            int cz = Math.min(grid.gz - 1, pos.getZ() * grid.gz / sz);
            BlockPos center = grid.cellCenter(cx, cy, cz, sx, sy, sz);
            long key = BlockPos.asLong(cx, cy, cz);
            double dist = pos.distSqr(center);

            ClipboardPick existing = cells.get(key);
            if (existing == null || dist < existing.distSq) {
                cells.put(key, new ClipboardPick(entry, center, dist));
            }
        }

        List<ClientPreviewBlock> out = new ArrayList<>(cells.size());
        for (ClipboardPick pick : cells.values()) {
            out.add(new ClientPreviewBlock(
                    pick.renderPos,
                    pick.entry.blockId().toString(),
                    pick.entry.blockStateString()
            ));
        }
        return out;
    }

    public interface BuilderClipboardBlockView {
        BlockPos relative();

        net.minecraft.resources.ResourceLocation blockId();

        String blockStateString();
    }

    private record CellPick(ChalkStructureBlock block, BlockPos renderPos, double distSq) {
    }

    private record CellPosPick(BlockPos pos, double distSq) {
    }

    private record ClipboardPick(BuilderClipboardBlockView entry, BlockPos renderPos, double distSq) {
    }

    private record Grid(int gx, int gy, int gz) {
        static Grid forVolume(int sx, int sy, int sz, int maxCells) {
            int gx = Math.min(sx, 72);
            int gy = Math.min(sy, 72);
            int gz = Math.min(sz, 72);
            while ((long) gx * gy * gz > maxCells) {
                if (gx >= gy && gx >= gz && gx > 1) {
                    gx--;
                } else if (gy >= gx && gy >= gz && gy > 1) {
                    gy--;
                } else if (gz > 1) {
                    gz--;
                } else {
                    break;
                }
            }
            return new Grid(Math.max(1, gx), Math.max(1, gy), Math.max(1, gz));
        }

        BlockPos cellCenter(int cx, int cy, int cz, int sx, int sy, int sz) {
            int x = Math.min(sx - 1, (int) Math.floor((cx + 0.5) * sx / (double) gx));
            int y = Math.min(sy - 1, (int) Math.floor((cy + 0.5) * sy / (double) gy));
            int z = Math.min(sz - 1, (int) Math.floor((cz + 0.5) * sz / (double) gz));
            return new BlockPos(x, y, z);
        }
    }
}
