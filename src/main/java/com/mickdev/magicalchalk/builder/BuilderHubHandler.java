package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.api.StructureIds;
import com.mickdev.magicalchalk.chalk.ChalkStructureSavedData;
import com.mickdev.magicalchalk.command.ChalkCommands;
import com.mickdev.magicalchalk.compat.ChalkPermissions;
import com.mickdev.magicalchalk.init.StructureBootstrap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.List;

public final class BuilderHubHandler {

    public static final String ACTION_CHALK = "chalk";
    public static final String ACTION_CANCEL = "cancel";
    public static final String ACTION_RELOAD = "reload";
    public static final String ACTION_BIND = "bind";
    public static final String ACTION_LIST = "list";
    public static final String ACTION_EXIT = "exit";
    public static final String ACTION_HIDE = "hide";
    public static final String ACTION_HINT_EXPORT = "hint_export";
    public static final String ACTION_HINT_CONVERT = "hint_convert";
    public static final String ACTION_HINT_CREATE = "hint_create";
    public static final String ACTION_HINT_IMPORT = "hint_import";
    public static final String ACTION_LAYER_UP = "layer_up";
    public static final String ACTION_LAYER_DOWN = "layer_down";
    public static final String ACTION_UNDO = "undo";
    public static final String ACTION_REDO = "redo";
    public static final String ACTION_PASTE = "paste";
    public static final String ACTION_OPEN_HUB = "open_hub";

    private BuilderHubHandler() {
    }

    public static void openHub(ServerPlayer player) {
        if (!ChalkPermissions.canBuilder(player)) {
            return;
        }
        if (!BuilderModeService.isActive(player)) {
            BuilderModeService.enable(player);
        }
        List<String> names = ChalkStructureSavedData.get(player.server.overworld().getDataStorage())
                .getStructures().values().stream()
                .map(s -> StructureIds.displayName(s.getName()))
                .sorted(Comparator.naturalOrder())
                .toList();
        PacketDistributor.sendToPlayer(player, new BuilderHubOpenPayload(names));
    }

    public static void handleAction(ServerPlayer player, String action, String data) {
        if (!ChalkPermissions.canBuilder(player)) {
            return;
        }
        switch (action) {
            case ACTION_CHALK -> ChalkCommands.giveChalkAndSelect(player);
            case ACTION_CANCEL -> ChalkCommands.cancelSelection(player);
            case ACTION_RELOAD -> {
                StructureBootstrap.loadAll(player.server);
                player.sendSystemMessage(Component.translatable("magicalchalk.command.reloaded"));
                openHub(player);
            }
            case ACTION_BIND -> {
                if (data != null && !data.isBlank()) {
                    ChalkCommands.bindStructure(player, data);
                }
            }
            case ACTION_LIST -> ChalkCommands.listStructures(player);
            case ACTION_LAYER_UP -> teleportLayer(player, 1);
            case ACTION_LAYER_DOWN -> teleportLayer(player, -1);
            case ACTION_UNDO -> BuilderBlockService.undo(player);
            case ACTION_REDO -> BuilderBlockService.redo(player);
            case ACTION_PASTE -> BuilderBlockService.pasteAtLook(player);
            case ACTION_EXIT -> BuilderModeService.disable(player);
            case ACTION_HIDE, ACTION_HINT_EXPORT, ACTION_HINT_CONVERT, ACTION_HINT_CREATE, ACTION_HINT_IMPORT -> {
            }
            case ACTION_OPEN_HUB -> openHub(player);
            default -> {
            }
        }
    }

    private static void teleportLayer(ServerPlayer player, int delta) {
        var pos = player.position();
        player.teleportTo(player.serverLevel(), pos.x, pos.y + delta, pos.z, player.getYRot(), player.getXRot());
        player.sendSystemMessage(Component.translatable("magicalchalk.builder.msg.layer_y",
                (int) Math.floor(player.getY())));
    }
}
