package com.mickdev.magicalchalk.chalk;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ChalkPreviewCache {

  public static final int BLUE_R = 9;
  public static final int BLUE_G = 16;
  public static final int BLUE_B = 56;

  private static BlockPos min;
  private static BlockPos max;
  private static List<BlockPos> markers = List.of();
  private static boolean visible;

  private ChalkPreviewCache() {
  }

  public static void show(BlockPos newMin, BlockPos newMax, List<BlockPos> newMarkers) {
    min = newMin;
    max = newMax;
    markers = newMarkers == null ? List.of() : List.copyOf(newMarkers);
    visible = min != null && max != null;
  }

  public static void clear() {
    min = null;
    max = null;
    markers = List.of();
    visible = false;
  }

  public static boolean isVisible() {
    return visible && min != null && max != null;
  }

  public static BlockPos getMin() {
    return min;
  }

  public static BlockPos getMax() {
    return max;
  }

  public static List<BlockPos> getMarkers() {
    return markers;
  }

  public static float red() {
    return BLUE_R / 255.0F;
  }

  public static float green() {
    return BLUE_G / 255.0F;
  }

  public static float blue() {
    return BLUE_B / 255.0F;
  }
}
