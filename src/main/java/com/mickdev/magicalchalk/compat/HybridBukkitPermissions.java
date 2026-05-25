package com.mickdev.magicalchalk.compat;

import com.mickdev.magicalchalk.MagicalChalk;

/**
 * Youer / Mohist / Paper: register Bukkit permission nodes defaulting to OP only.
 * LuckPerms can override; without LP, only OPs pass {@link ChalkPermissions#isAdmin}.
 */
public final class HybridBukkitPermissions {

    private static final String[] PERMISSION_NODES = {
            ChalkPermissions.ADMIN,
            ChalkPermissions.USE,
            ChalkPermissions.SELECT,
            ChalkPermissions.CREATE,
            ChalkPermissions.PLACE,
            ChalkPermissions.IMPORT,
            ChalkPermissions.CONVERT,
            "magicalchalk.command",
            "magicalchalk.command.chalk",
            "magicalchalk.command.magicalchalk",
            "magicalchalk.builder"
    };

    private HybridBukkitPermissions() {
    }

    public static void registerDefaultsForOperators() {
        if (!BukkitDetector.isBukkitPresent()) {
            return;
        }

        try {
            Class<?> bukkitClass = Class.forName("org.bukkit.Bukkit");
            Object pluginManager = bukkitClass.getMethod("getPluginManager").invoke(null);
            Class<?> permClass = Class.forName("org.bukkit.permissions.Permission");
            Class<?> defaultClass = Class.forName("org.bukkit.permissions.PermissionDefault");

            @SuppressWarnings({"unchecked", "rawtypes"})
            Object defaultOp = Enum.valueOf((Class) defaultClass, "OP");

            for (String node : PERMISSION_NODES) {
                registerNode(pluginManager, permClass, defaultOp, node);
            }

            MagicalChalk.LOGGER.info("[MagicalChalk] Bukkit permissions registered (default OP) for Youer/Mohist.");
        } catch (Throwable t) {
            MagicalChalk.LOGGER.warn("[MagicalChalk] Bukkit permission registration failed: {}", t.getMessage());
        }
    }

    private static void registerNode(Object pluginManager, Class<?> permClass, Object defaultOp, String node) {
        try {
            Object existing = pluginManager.getClass().getMethod("getPermission", String.class).invoke(pluginManager, node);
            if (existing != null) {
                return;
            }
        } catch (Throwable ignored) {
        }

        try {
            Object perm = permClass.getConstructor(String.class, defaultOp.getClass().getDeclaringClass())
                    .newInstance(node, defaultOp);
            pluginManager.getClass().getMethod("addPermission", permClass).invoke(pluginManager, perm);
        } catch (Throwable ignored) {
        }
    }
}
