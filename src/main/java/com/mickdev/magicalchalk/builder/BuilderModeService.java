package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.MagicalChalk;
import com.mickdev.magicalchalk.compat.ChalkPermissions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.PacketDistributor;

public final class BuilderModeService {

    private static final String NBT_ACTIVE = "MagicalChalkBuilderActive";
    private static final String NBT_PREV_MODE = "MagicalChalkPrevGameType";
    private static final ResourceLocation SPEED_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "builder_speed");
    private static final ResourceLocation FLY_SPEED_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "builder_fly_speed");

    private BuilderModeService() {
    }

    public static boolean isActive(ServerPlayer player) {
        return player.getPersistentData().getBoolean(NBT_ACTIVE);
    }

    public static boolean toggle(ServerPlayer player) {
        if (!ChalkPermissions.canBuilder(player)) {
            return false;
        }
        if (isActive(player)) {
            disable(player);
            return false;
        }
        enable(player);
        return true;
    }

    public static void enable(ServerPlayer player) {
        if (!ChalkPermissions.canBuilder(player)) {
            return;
        }
        CompoundTag tag = player.getPersistentData();
        if (!tag.getBoolean(NBT_ACTIVE)) {
            GameType current = player.gameMode.getGameModeForPlayer();
            tag.putString(NBT_PREV_MODE, current.getName());
            tag.putBoolean(NBT_ACTIVE, true);
            player.setGameMode(GameType.CREATIVE);
            BuilderPlayerState.initDefaults(player);
            applyBuilderAbilities(player);
        }
        applySafety(player);
        sync(player);
    }

    public static void disable(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        if (!tag.getBoolean(NBT_ACTIVE)) {
            return;
        }
        clearBuilderAbilities(player);
        restoreGameMode(player);
        applySafety(player);
        player.setDeltaMovement(player.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D));
        tag.remove(NBT_ACTIVE);
        tag.remove(NBT_PREV_MODE);
        BuilderPlayerState.clearPending(player);
        sync(player);
    }

    public static void restoreOnLogout(ServerPlayer player) {
        if (!isActive(player)) {
            return;
        }
        clearBuilderAbilities(player);
        restoreGameMode(player);
        player.getPersistentData().remove(NBT_ACTIVE);
        player.getPersistentData().remove(NBT_PREV_MODE);
    }

    /** Re-applies builder protections after reconnect / server restart while flag is still set. */
    public static void restoreOnLogin(ServerPlayer player) {
        if (!isActive(player)) {
            return;
        }
        if (!ChalkPermissions.canBuilder(player)) {
            disable(player);
            return;
        }
        player.setGameMode(GameType.CREATIVE);
        applyBuilderAbilities(player);
        applySafety(player);
        sync(player);
    }

    public static void tickAbilities(ServerPlayer player) {
        if (!isActive(player)) {
            return;
        }
        applyBuilderAbilities(player);
        applySafety(player);
    }

    private static void applySafety(ServerPlayer player) {
        player.resetFallDistance();
        player.fallDistance = 0.0F;
        if (player.isOnFire()) {
            player.clearFire();
        }
        if (player.getAirSupply() < player.getMaxAirSupply()) {
            player.setAirSupply(player.getMaxAirSupply());
        }
    }

    public static void sync(ServerPlayer player) {
        boolean active = isActive(player);
        int tool = BuilderPlayerState.getTool(player).ordinal();
        String blockId = player.getPersistentData().getString("MagicalChalkBuilderBlock");
        if (blockId.isBlank()) {
            blockId = "minecraft:stone";
        }
        PacketDistributor.sendToPlayer(player, new BuilderModeSyncPayload(active, tool, blockId));
    }

    private static void applyBuilderAbilities(ServerPlayer player) {
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.getAbilities().invulnerable = true;
        player.onUpdateAbilities();

        var move = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (move != null && move.getModifier(SPEED_MODIFIER) == null) {
            move.addTransientModifier(new AttributeModifier(SPEED_MODIFIER, 2.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        var fly = player.getAttribute(Attributes.FLYING_SPEED);
        if (fly != null && fly.getModifier(FLY_SPEED_MODIFIER) == null) {
            fly.addTransientModifier(new AttributeModifier(FLY_SPEED_MODIFIER, 3.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void clearBuilderAbilities(ServerPlayer player) {
        var move = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (move != null) {
            move.removeModifier(SPEED_MODIFIER);
        }
        var fly = player.getAttribute(Attributes.FLYING_SPEED);
        if (fly != null) {
            fly.removeModifier(FLY_SPEED_MODIFIER);
        }
    }

    private static void restoreGameMode(ServerPlayer player) {
        String prev = player.getPersistentData().getString(NBT_PREV_MODE);
        GameType mode = GameType.byName(prev, GameType.CREATIVE);
        player.setGameMode(mode);
    }
}
