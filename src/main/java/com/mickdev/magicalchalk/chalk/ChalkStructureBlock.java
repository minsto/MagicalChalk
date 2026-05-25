package com.mickdev.magicalchalk.chalk;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;

public record ChalkStructureBlock(
        BlockPos relativePos,
        ResourceLocation blockId,
        String blockStateString
) {}
