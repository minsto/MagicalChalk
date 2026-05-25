package com.mickdev.magicalchalk.item;



import com.mickdev.magicalchalk.builder.ServerPlacementHelper;

import com.mickdev.magicalchalk.chalk.*;

import net.minecraft.core.BlockPos;

import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.InteractionHand;

import net.minecraft.world.InteractionResult;

import net.minecraft.world.InteractionResultHolder;

import net.minecraft.world.entity.player.Player;

import net.minecraft.world.item.Item;

import net.minecraft.world.item.ItemStack;

import net.minecraft.world.item.TooltipFlag;

import net.minecraft.world.item.context.UseOnContext;

import net.minecraft.world.level.Level;

import net.minecraft.world.level.block.Rotation;



import java.util.List;



public class MagicalChalkItem extends Item {



    public MagicalChalkItem(Properties properties) {

        super(properties);

    }



    @Override

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {

        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {

            return InteractionResultHolder.success(player.getItemInHand(hand));

        }



        ItemStack stack = player.getItemInHand(hand);

        ChalkStructure structure = resolveStructure(serverPlayer, stack);

        if (structure == null) {

            return InteractionResultHolder.fail(stack);

        }



        BlockPos origin = ServerPlacementHelper.getPlacementOrigin(serverPlayer);

        Rotation rotation = ChalkPlacementService.getPlacementRotation(serverPlayer);

        ChalkPlacementService.placeStructure(serverPlayer, origin, structure, rotation);

        ChalkSelectionService.clearPreview(serverPlayer);



        serverPlayer.sendSystemMessage(Component.literal(

                "Structure '" + StructureInfoFormatter.displayTitle(structure) + "' placee ("
                        + StructureInfoFormatter.formatCount(structure.getBlocks().size()) + " blocs, obstacles remplaces)."

        ).withStyle(ChatFormatting.AQUA));

        return InteractionResultHolder.success(stack);

    }



    @Override

    public InteractionResult useOn(UseOnContext context) {

        if (!(context.getPlayer() instanceof ServerPlayer player)) {

            return InteractionResult.SUCCESS;

        }



        ItemStack stack = context.getItemInHand();

        ChalkStructure structure = resolveStructure(player, stack);

        if (structure == null) {

            return InteractionResult.FAIL;

        }



        BlockPos clickedPos = context.getClickedPos().relative(context.getClickedFace());

        Rotation rotation = ChalkPlacementService.getPlacementRotation(player);



        ChalkPlacementService.placeStructure(player, clickedPos, structure, rotation);

        ChalkSelectionService.clearPreview(player);



        player.sendSystemMessage(Component.literal(

                "Structure '" + StructureInfoFormatter.displayTitle(structure) + "' placee avec rotation " + rotation.name()

        ).withStyle(ChatFormatting.AQUA));



        return InteractionResult.SUCCESS;

    }



    private static ChalkStructure resolveStructure(ServerPlayer player, ItemStack stack) {

        String selectedName = MagicalChalkItemData.getStructureName(stack);



        if (selectedName == null || selectedName.isBlank()) {

            ChalkSelectionData data = player.getData(ChalkAttachments.CHALK_SELECTION.get());

            selectedName = data.getSelectedStructure();

        }



        if (selectedName == null || selectedName.isBlank()) {

            player.sendSystemMessage(Component.translatable("magicalchalk.item.magical_chalk.no_structure"));

            return null;

        }



        ChalkStructureSavedData saved = ChalkStructureSavedData.get(

                player.serverLevel().getServer().overworld().getDataStorage()

        );



        ChalkStructure structure = saved.getStructure(selectedName);

        if (structure == null) {

            player.sendSystemMessage(Component.translatable("magicalchalk.item.magical_chalk.not_found", selectedName));

            return null;

        }

        return structure;

    }



    @Override

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {

        String name = MagicalChalkItemData.getStructureName(stack);

        String display = MagicalChalkItemData.getDisplayName(stack);

        if (display != null && !display.isBlank()) {

            tooltip.add(Component.literal(display).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));

            if (name != null && !name.isBlank()) {

                tooltip.add(Component.literal(name).withStyle(ChatFormatting.GRAY));

            }

        } else if (name != null && !name.isBlank()) {

            tooltip.add(Component.translatable("magicalchalk.item.magical_chalk.structure", name));

        } else {

            tooltip.add(Component.translatable("magicalchalk.item.magical_chalk.no_structure_tooltip"));

        }



        int sx = MagicalChalkItemData.getSizeX(stack);

        int sy = MagicalChalkItemData.getSizeY(stack);

        int sz = MagicalChalkItemData.getSizeZ(stack);

        int placed = MagicalChalkItemData.getPlacedBlocks(stack);

        if (sx > 0 && sy > 0 && sz > 0) {

            tooltip.add(Component.translatable("magicalchalk.item.magical_chalk.model", sx, sy, sz).withStyle(ChatFormatting.AQUA));

        }

        if (placed > 0) {

            tooltip.add(Component.translatable("magicalchalk.item.magical_chalk.blocks",
                    StructureInfoFormatter.formatCount(placed)).withStyle(ChatFormatting.AQUA));

        }

        long mega = MagicalChalkItemData.getMegabuildBlocks(stack);

        if (mega > 0) {

            tooltip.add(Component.translatable("magicalchalk.item.magical_chalk.megabuild",
                    StructureInfoFormatter.formatCount(mega)).withStyle(ChatFormatting.GOLD));

        }

        if (MagicalChalkItemData.isShowcase(stack)) {

            tooltip.add(Component.translatable("magicalchalk.item.magical_chalk.showcase")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));

        }

        tooltip.add(Component.translatable("magicalchalk.item.magical_chalk.place_hint"));

    }

}


