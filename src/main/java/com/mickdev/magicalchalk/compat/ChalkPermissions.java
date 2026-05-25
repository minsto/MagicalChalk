package com.mickdev.magicalchalk.compat;

import net.minecraft.server.level.ServerPlayer;

public final class ChalkPermissions {

    public static final String ADMIN = "magicalchalk.admin";
    public static final String USE = "magicalchalk.use";
    public static final String SELECT = "magicalchalk.select";
    public static final String CREATE = "magicalchalk.create";
    public static final String PLACE = "magicalchalk.place";
    public static final String IMPORT = "magicalchalk.import";
    public static final String CONVERT = "magicalchalk.convert";
    public static final String BUILDER = "magicalchalk.builder";

    private ChalkPermissions() {
    }

    public static boolean canBuilder(ServerPlayer player) {
        return isAdmin(player) || LuckPermsCompat.has(player, BUILDER);
    }

    /** OP 2 or LuckPerms node (optional). All commands are admin-oriented by default. */
    public static boolean isAdmin(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        if (player.hasPermissions(2)) {
            return true;
        }
        return LuckPermsCompat.has(player, ADMIN) || LuckPermsCompat.has(player, USE);
    }

    public static boolean canSelect(ServerPlayer player) {
        return isAdmin(player) || LuckPermsCompat.has(player, SELECT);
    }

    public static boolean canCreate(ServerPlayer player) {
        return isAdmin(player) || LuckPermsCompat.has(player, CREATE);
    }

    public static boolean canPlace(ServerPlayer player) {
        return isAdmin(player) || LuckPermsCompat.has(player, PLACE);
    }

    public static boolean canImport(ServerPlayer player) {
        return isAdmin(player) || LuckPermsCompat.has(player, IMPORT);
    }

    public static boolean canConvert(ServerPlayer player) {
        return isAdmin(player) || LuckPermsCompat.has(player, CONVERT);
    }
}
