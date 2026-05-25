package com.mickdev.magicalchalk.chalk;

import net.minecraft.core.BlockPos;

public record ClientPreviewBlock(BlockPos relativePos, String blockId, String blockStateString) {
}
