package com.mickdev.magicalchalk.compat;

public final class BukkitDetector {

    private static final boolean BUKKIT = classPresent("org.bukkit.Bukkit");

    private BukkitDetector() {
    }

    public static boolean isBukkitPresent() {
        return BUKKIT;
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
