package com.mickdev.magicalchalk.builder;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Shared block placement geometry for server + client preview. */
public final class BuilderGeometry {

    private BuilderGeometry() {
    }

    public static List<BlockPos> preview(BuilderTool tool, BlockPos target, BlockPos pendingA,
            BlockPos widthPoint, int buildStage, BuilderPlacementMode mode) {
        if (tool.usesWidthHeightClicks()) {
            return previewWidthHeight(tool, target, pendingA, widthPoint, buildStage, mode);
        }
        return preview(tool, target, pendingA, mode);
    }

    public static List<BlockPos> preview(BuilderTool tool, BlockPos target, BlockPos pendingA, BuilderPlacementMode mode) {
        if (tool.needsSecondClick()) {
            if (pendingA != null) {
                return between(tool, pendingA, target, mode);
            }
            return List.of(target);
        }
        return instant(tool, target);
    }

    public static List<BlockPos> instant(BuilderTool tool, BlockPos target) {
        return switch (tool) {
            case SINGLE, ERASE -> List.of(target);
            case BRUSH -> brushPositions(target);
            default -> List.of(target);
        };
    }

    public static List<BlockPos> between(BuilderTool tool, BlockPos a, BlockPos b, BuilderPlacementMode mode) {
        return switch (tool) {
            case LINE -> linePositions(a, b);
            case FILL -> volumeFill(a, b, false, mode);
            case WALL -> volumeFill(a, b, true, mode);
            case CIRCLE_FILL -> volumeCircle(a, b, false, mode);
            case CIRCLE_WALL -> volumeCircle(a, b, true, mode);
            case ELLIPSE_FILL -> volumeEllipse(a, b, false, mode);
            case ELLIPSE_WALL -> volumeEllipse(a, b, true, mode);
            case ERASE -> volumeFill(a, b, false, mode);
            case SELECTION -> rectPositions(a, b, false);
            default -> List.of(b);
        };
    }

    private static List<BlockPos> volumeFill(BlockPos a, BlockPos b, boolean wallOnly, BuilderPlacementMode mode) {
        return switch (mode) {
            case EXTEND -> extendColumnPositions(a, b, wallOnly);
            case BOTTOM_UP -> bottomUpFill(a, b, wallOnly);
            case NORMAL -> rectPositions(a, b, wallOnly);
        };
    }

    /** Bas→haut : empreinte X/Z entre A et B, hauteur de min(Y) à max(Y). */
    private static List<BlockPos> bottomUpFill(BlockPos a, BlockPos b, boolean wallOnly) {
        int loX = Math.min(a.getX(), b.getX());
        int hiX = Math.max(a.getX(), b.getX());
        int loZ = Math.min(a.getZ(), b.getZ());
        int hiZ = Math.max(a.getZ(), b.getZ());
        int yLo = Math.min(a.getY(), b.getY());
        int yHi = Math.max(a.getY(), b.getY());

        List<BlockPos> out = new ArrayList<>();
        for (int y = yLo; y <= yHi; y++) {
            for (int x = loX; x <= hiX; x++) {
                for (int z = loZ; z <= hiZ; z++) {
                    if (!wallOnly || x == loX || x == hiX || y == yLo || y == yHi || z == loZ || z == hiZ) {
                        out.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return out;
    }

    private static List<BlockPos> volumeCircle(BlockPos a, BlockPos b, boolean outline, BuilderPlacementMode mode) {
        List<BlockPos> layer = circlePositions(flattenY(a, a.getY()), flattenY(b, a.getY()), outline);
        if (mode == BuilderPlacementMode.NORMAL) {
            return layer;
        }
        int minY = Math.min(a.getY(), b.getY());
        int maxY = Math.max(a.getY(), b.getY());
        if (mode == BuilderPlacementMode.EXTEND) {
            minY = a.getY();
            maxY = Math.max(a.getY(), b.getY());
            if (b.getY() < a.getY()) {
                minY = b.getY();
            }
        }
        return extrudeLayer(layer, minY, maxY);
    }

    private static List<BlockPos> volumeEllipse(BlockPos a, BlockPos b, boolean outline, BuilderPlacementMode mode) {
        List<BlockPos> layer = ellipsePositions(flattenY(a, a.getY()), flattenY(b, a.getY()), outline);
        if (mode == BuilderPlacementMode.NORMAL) {
            return layer;
        }
        int minY = Math.min(a.getY(), b.getY());
        int maxY = Math.max(a.getY(), b.getY());
        if (mode == BuilderPlacementMode.EXTEND) {
            minY = Math.min(a.getY(), b.getY());
            maxY = Math.max(a.getY(), b.getY());
            if (b.getY() >= a.getY()) {
                minY = a.getY();
                maxY = b.getY();
            } else {
                minY = b.getY();
                maxY = a.getY();
            }
        }
        return extrudeLayer(layer, minY, maxY);
    }

    private static BlockPos flattenY(BlockPos pos, int y) {
        return new BlockPos(pos.getX(), y, pos.getZ());
    }

    private static List<BlockPos> extrudeLayer(List<BlockPos> layer, int minY, int maxY) {
        if (minY > maxY) {
            int t = minY;
            minY = maxY;
            maxY = t;
        }
        Set<Long> xz = new HashSet<>();
        for (BlockPos pos : layer) {
            xz.add(BlockPos.asLong(pos.getX(), 0, pos.getZ()));
        }
        List<BlockPos> out = new ArrayList<>(xz.size() * (maxY - minY + 1));
        for (long packed : xz) {
            int x = BlockPos.getX(packed);
            int z = BlockPos.getZ(packed);
            for (int y = minY; y <= maxY; y++) {
                out.add(new BlockPos(x, y, z));
            }
        }
        return out;
    }

    /** WorldEdit-style extend: horizontal footprint follows crosshair, stacks on Y from anchor A. */
    public static List<BlockPos> extendColumnPositions(BlockPos a, BlockPos b, boolean wallOnly) {
        int minX = Math.min(a.getX(), b.getX());
        int maxX = Math.max(a.getX(), b.getX());
        int minZ = Math.min(a.getZ(), b.getZ());
        int maxZ = Math.max(a.getZ(), b.getZ());
        int yLo = Math.min(a.getY(), b.getY());
        int yHi = Math.max(a.getY(), b.getY());

        List<BlockPos> out = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) {
            for (int y = yLo; y <= yHi; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (!wallOnly || x == minX || x == maxX || y == yLo || y == yHi || z == minZ || z == maxZ) {
                        out.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return out;
    }

    public static List<BlockPos> brushPositions(BlockPos center) {
        List<BlockPos> out = new ArrayList<>(9);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                out.add(center.offset(dx, 0, dz));
            }
        }
        return out;
    }

    public static List<BlockPos> linePositions(BlockPos a, BlockPos b) {
        List<BlockPos> out = new ArrayList<>();
        int steps = Math.max(Math.max(Math.abs(b.getX() - a.getX()), Math.abs(b.getY() - a.getY())), Math.abs(b.getZ() - a.getZ()));
        if (steps == 0) {
            out.add(a);
            return out;
        }
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            int x = (int) Math.round(a.getX() + (b.getX() - a.getX()) * t);
            int y = (int) Math.round(a.getY() + (b.getY() - a.getY()) * t);
            int z = (int) Math.round(a.getZ() + (b.getZ() - a.getZ()) * t);
            out.add(new BlockPos(x, y, z));
        }
        return out;
    }

    public static List<BlockPos> rectPositions(BlockPos a, BlockPos b, boolean wallOnly) {
        List<BlockPos> out = new ArrayList<>();
        int minX = Math.min(a.getX(), b.getX());
        int maxX = Math.max(a.getX(), b.getX());
        int minY = Math.min(a.getY(), b.getY());
        int maxY = Math.max(a.getY(), b.getY());
        int minZ = Math.min(a.getZ(), b.getZ());
        int maxZ = Math.max(a.getZ(), b.getZ());

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (!wallOnly || x == minX || x == maxX || y == minY || y == maxY || z == minZ || z == maxZ) {
                        out.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return out;
    }

    public static List<BlockPos> circlePositions(BlockPos a, BlockPos b, boolean outline) {
        List<BlockPos> out = new ArrayList<>();
        int dx = b.getX() - a.getX();
        int dz = b.getZ() - a.getZ();
        int r = Math.max(1, (int) Math.round(Math.sqrt(dx * dx + dz * dz)));
        int r2 = r * r;
        int r1 = Math.max(0, r - 1);
        int r12 = r1 * r1;
        int y = a.getY();

        for (int x = a.getX() - r; x <= a.getX() + r; x++) {
            for (int z = a.getZ() - r; z <= a.getZ() + r; z++) {
                int ddx = x - a.getX();
                int ddz = z - a.getZ();
                int dist2 = ddx * ddx + ddz * ddz;
                if (outline) {
                    if (dist2 <= r2 && dist2 >= r12) {
                        out.add(new BlockPos(x, y, z));
                    }
                } else if (dist2 <= r2) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return out;
    }

    public static List<BlockPos> ellipsePositions(BlockPos a, BlockPos b, boolean outline) {
        List<BlockPos> out = new ArrayList<>();
        int minX = Math.min(a.getX(), b.getX());
        int maxX = Math.max(a.getX(), b.getX());
        int minZ = Math.min(a.getZ(), b.getZ());
        int maxZ = Math.max(a.getZ(), b.getZ());
        int y = a.getY();

        int width = maxX - minX + 1;
        int height = maxZ - minZ + 1;
        double cx = minX + (width - 1) / 2.0;
        double cz = minZ + (height - 1) / 2.0;
        double rx = Math.max(0.5, width / 2.0);
        double rz = Math.max(0.5, height / 2.0);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                double nx = (x - cx) / rx;
                double nz = (z - cz) / rz;
                double d = nx * nx + nz * nz;
                if (outline) {
                    double innerRx = Math.max(0.5, rx - 1);
                    double innerRz = Math.max(0.5, rz - 1);
                    double innerD = ((x - cx) / innerRx) * ((x - cx) / innerRx) + ((z - cz) / innerRz) * ((z - cz) / innerRz);
                    if (d <= 1.0 && innerD >= 1.0) {
                        out.add(new BlockPos(x, y, z));
                    }
                } else if (d <= 1.0) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return out;
    }

    public static List<BlockPos> spherePositions(BlockPos a, BlockPos b, boolean hollow, BuilderPlacementMode mode) {
        List<BlockPos> out = new ArrayList<>();
        double cx;
        double cy;
        double cz;
        double rx;
        double ry;
        double rz;

        switch (mode) {
            case EXTEND -> {
                double r = Math.max(1.0, Math.max(Math.abs(b.getX() - a.getX()), Math.abs(b.getZ() - a.getZ())) + 0.5);
                rx = rz = r;
                ry = Math.max(0.5, Math.abs(b.getY() - a.getY()) + 0.5);
                cx = a.getX() + 0.5;
                cy = Math.min(a.getY(), b.getY()) + ry;
                cz = a.getZ() + 0.5;
            }
            case BOTTOM_UP -> {
                rx = Math.max(0.5, Math.abs(b.getX() - a.getX()) + 0.5);
                rz = Math.max(0.5, Math.abs(b.getZ() - a.getZ()) + 0.5);
                ry = Math.max(0.5, Math.abs(b.getY() - a.getY()) + 0.5);
                cx = a.getX() + 0.5;
                cy = a.getY() + ry;
                cz = a.getZ() + 0.5;
            }
            default -> {
                cx = a.getX() + 0.5;
                cy = a.getY() + 0.5;
                cz = a.getZ() + 0.5;
                rx = Math.max(0.5, Math.abs(b.getX() - a.getX()) + 0.5);
                ry = Math.max(0.5, Math.abs(b.getY() - a.getY()) + 0.5);
                rz = Math.max(0.5, Math.abs(b.getZ() - a.getZ()) + 0.5);
            }
        }

        int minX = (int) Math.floor(cx - rx);
        int maxX = (int) Math.ceil(cx + rx);
        int minY = (int) Math.floor(cy - ry);
        int maxY = (int) Math.ceil(cy + ry);
        int minZ = (int) Math.floor(cz - rz);
        int maxZ = (int) Math.ceil(cz + rz);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    double nx = (x + 0.5 - cx) / rx;
                    double ny = (y + 0.5 - cy) / ry;
                    double nz = (z + 0.5 - cz) / rz;
                    double d = nx * nx + ny * ny + nz * nz;
                    if (hollow) {
                        double innerRx = Math.max(0.5, rx - 1);
                        double innerRy = Math.max(0.5, ry - 1);
                        double innerRz = Math.max(0.5, rz - 1);
                        double innerD = ((x + 0.5 - cx) / innerRx) * ((x + 0.5 - cx) / innerRx)
                                + ((y + 0.5 - cy) / innerRy) * ((y + 0.5 - cy) / innerRy)
                                + ((z + 0.5 - cz) / innerRz) * ((z + 0.5 - cz) / innerRz);
                        if (d <= 1.0 && innerD >= 1.0) {
                            out.add(new BlockPos(x, y, z));
                        }
                    } else if (d <= 1.0) {
                        out.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return out;
    }

    public static List<BlockPos> fromWidthHeight(BuilderTool tool, BlockPos anchor, BlockPos widthPt,
            BlockPos heightPt, boolean hollow, BuilderPlacementMode mode) {
        BlockPos w = new BlockPos(widthPt.getX(), anchor.getY(), widthPt.getZ());
        BlockPos combined = new BlockPos(w.getX(), heightPt.getY(), w.getZ());
        return switch (tool) {
            case SPHERE_FILL -> spherePositions(anchor, combined, false, BuilderPlacementMode.BOTTOM_UP);
            case SPHERE_WALL -> spherePositions(anchor, combined, true, BuilderPlacementMode.BOTTOM_UP);
            case PYRAMID -> pyramidPositions(anchor, combined, BuilderPlacementMode.BOTTOM_UP);
            default -> List.of(anchor);
        };
    }

    private static List<BlockPos> previewWidthHeight(BuilderTool tool, BlockPos target, BlockPos anchor,
            BlockPos widthPt, int buildStage, BuilderPlacementMode mode) {
        if (anchor == null) {
            return List.of(target);
        }
        BlockPos widthCursor = new BlockPos(target.getX(), anchor.getY(), target.getZ());
        if (buildStage <= 1) {
            return switch (tool) {
                case SPHERE_FILL -> circlePositions(anchor, widthCursor, false);
                case SPHERE_WALL -> circlePositions(anchor, widthCursor, true);
                case PYRAMID -> rectPositions(anchor, widthCursor, false);
                default -> List.of(anchor);
            };
        }
        BlockPos heightCursor = new BlockPos(anchor.getX(), target.getY(), anchor.getZ());
        BlockPos w = widthPt != null ? widthPt : widthCursor;
        boolean hollow = tool == BuilderTool.SPHERE_WALL;
        return fromWidthHeight(tool, anchor, w, heightCursor, hollow, mode);
    }

    public static List<BlockPos> pyramidPositions(BlockPos a, BlockPos b, BuilderPlacementMode mode) {
        List<BlockPos> out = new ArrayList<>();
        int loX = Math.min(a.getX(), b.getX());
        int hiX = Math.max(a.getX(), b.getX());
        int loZ = Math.min(a.getZ(), b.getZ());
        int hiZ = Math.max(a.getZ(), b.getZ());
        int baseY = Math.min(a.getY(), b.getY());
        int apexY = Math.max(a.getY(), b.getY());
        int height = apexY - baseY;
        if (height <= 0) {
            out.add(a);
            return out;
        }

        int centerX = mode == BuilderPlacementMode.NORMAL ? (loX + hiX) / 2 : a.getX();
        int centerZ = mode == BuilderPlacementMode.NORMAL ? (loZ + hiZ) / 2 : a.getZ();
        if (mode != BuilderPlacementMode.NORMAL) {
            loX = Math.min(a.getX(), b.getX());
            hiX = Math.max(a.getX(), b.getX());
            loZ = Math.min(a.getZ(), b.getZ());
            hiZ = Math.max(a.getZ(), b.getZ());
            baseY = a.getY();
            apexY = b.getY();
            height = apexY - baseY;
            if (height <= 0) {
                out.add(a);
                return out;
            }
            centerX = loX + (hiX - loX) / 2;
            centerZ = loZ + (hiZ - loZ) / 2;
        }

        for (int y = 0; y <= height; y++) {
            double t = y / (double) height;
            int insetX = (int) Math.round(((hiX - loX) / 2.0) * t);
            int insetZ = (int) Math.round(((hiZ - loZ) / 2.0) * t);
            int layerLoX = loX + insetX;
            int layerHiX = hiX - insetX;
            int layerLoZ = loZ + insetZ;
            int layerHiZ = hiZ - insetZ;
            if (layerLoX > layerHiX || layerLoZ > layerHiZ) {
                out.add(new BlockPos(centerX, baseY + y, centerZ));
                continue;
            }
            for (int x = layerLoX; x <= layerHiX; x++) {
                for (int z = layerLoZ; z <= layerHiZ; z++) {
                    out.add(new BlockPos(x, baseY + y, z));
                }
            }
        }
        return out;
    }
}
