package com.mickdev.magicalchalk.compat;

import net.minecraft.server.level.ServerPlayer;

public final class LuckPermsCompat {

    private static final boolean LUCKPERMS_PRESENT = classPresent("net.luckperms.api.LuckPerms");

    private LuckPermsCompat() {
    }

    public static boolean isPresent() {
        return LUCKPERMS_PRESENT;
    }

    public static boolean has(ServerPlayer player, String node) {
        if (player == null || node == null || node.isBlank()) {
            return false;
        }
        if (!LUCKPERMS_PRESENT) {
            return false;
        }
        try {
            Class<?> providerClass = Class.forName("net.luckperms.api.LuckPermsProvider");
            Object api = providerClass.getMethod("get").invoke(null);
            Object userManager = api.getClass().getMethod("getUserManager").invoke(api);
            Object user = userManager.getClass().getMethod("getUser", java.util.UUID.class).invoke(userManager, player.getUUID());
            if (user == null) {
                return false;
            }
            Object data = user.getClass().getMethod("getCachedData").invoke(user);
            Object permData = data.getClass().getMethod("getPermissionData").invoke(data);
            Object result = permData.getClass().getMethod("checkPermission", String.class).invoke(permData, node);
            return result instanceof Boolean b && b;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean classPresent(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
