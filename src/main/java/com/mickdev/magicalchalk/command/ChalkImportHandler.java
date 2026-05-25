package com.mickdev.magicalchalk.command;

import com.mickdev.magicalchalk.api.StructureIds;
import com.mickdev.magicalchalk.chalk.ChalkImportCatalog;
import com.mickdev.magicalchalk.chalk.ChalkImportConfirmPayload;
import com.mickdev.magicalchalk.chalk.ChalkImportOpenPayload;
import com.mickdev.magicalchalk.chalk.ChalkShareManager;
import com.mickdev.magicalchalk.chalk.ChalkStructure;
import com.mickdev.magicalchalk.chalk.ChalkStructureSavedData;
import com.mickdev.magicalchalk.chalk.ImportStructureEntry;
import com.mickdev.magicalchalk.compat.ChalkPermissions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ChalkImportHandler {

    private ChalkImportHandler() {
    }

    public static void openImportGui(ServerPlayer player) {
        if (!ChalkPermissions.canImport(player)) {
            return;
        }
        try {
            List<ImportStructureEntry> entries = ChalkImportCatalog.listImportableFiles();
            PacketDistributor.sendToPlayer(player, new ChalkImportOpenPayload(entries));
        } catch (IOException e) {
            player.sendSystemMessage(Component.translatable("magicalchalk.command.import_gui_error", e.getMessage()));
        }
    }

    public static void confirmImport(ServerPlayer player, String importName) {
        if (!ChalkPermissions.canImport(player)) {
            return;
        }
        if (importName == null || importName.isBlank()) {
            return;
        }
        try {
            ChalkStructure structure = ChalkShareManager.importStructure(importName);
            if (structure == null) {
                player.sendSystemMessage(Component.translatable("magicalchalk.command.import_not_found", importName));
                return;
            }
            ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage()).put(structure);
            player.sendSystemMessage(Component.translatable("magicalchalk.command.imported", structure.getName()));
        } catch (Exception e) {
            player.sendSystemMessage(Component.translatable("magicalchalk.command.import_error", e.getMessage()));
        }
    }

    public static int renameStructure(ServerPlayer player, String oldName, String newName) {
        if (!ChalkPermissions.canCreate(player)) {
            return 0;
        }
        if (oldName == null || oldName.isBlank() || newName == null || newName.isBlank()) {
            player.sendSystemMessage(Component.translatable("magicalchalk.command.rename_invalid"));
            return 0;
        }

        ResourceLocation oldId = StructureIds.parse(oldName);
        ResourceLocation newId = StructureIds.parse(newName);
        String oldKey = StructureIds.storageKey(oldId);
        String newKey = StructureIds.storageKey(newId);

        var saved = ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage());
        ChalkStructure structure = saved.getStructure(oldKey);
        if (structure == null) {
            structure = saved.getStructure(oldName);
        }
        if (structure == null) {
            player.sendSystemMessage(Component.translatable("magicalchalk.command.not_found", oldName));
            return 0;
        }
        if (saved.getStructure(newKey) != null && !newKey.equalsIgnoreCase(oldKey)) {
            player.sendSystemMessage(Component.translatable("magicalchalk.command.rename_exists", StructureIds.displayName(newId)));
            return 0;
        }

        if (!saved.rename(oldKey, newId.toString())) {
            player.sendSystemMessage(Component.translatable("magicalchalk.command.rename_failed"));
            return 0;
        }

        try {
            renameExportFiles(oldId, newId);
        } catch (IOException e) {
            player.sendSystemMessage(Component.translatable("magicalchalk.command.rename_file_warning", e.getMessage()));
        }

        player.sendSystemMessage(Component.translatable("magicalchalk.command.renamed",
                StructureIds.displayName(oldId),
                StructureIds.displayName(newId)));
        return 1;
    }

    private static void renameExportFiles(ResourceLocation oldId, ResourceLocation newId) throws IOException {
        moveIfExists(ChalkShareManager.getChalkFile(oldId), ChalkShareManager.getChalkFile(newId));
        moveIfExists(ChalkShareManager.getStructureFile(oldId), ChalkShareManager.getStructureFile(newId));
        moveIfExists(ChalkShareManager.getMcStructureFile(oldId), ChalkShareManager.getMcStructureFile(newId));

        Path folder = ChalkShareManager.getStructuresFolder();
        moveIfExists(folder.resolve(StructureIds.toLegacyChalkFileName(oldId)),
                folder.resolve(StructureIds.toLegacyChalkFileName(newId)));
        moveIfExists(folder.resolve(StructureIds.toLegacyFileName(oldId)),
                folder.resolve(StructureIds.toLegacyFileName(newId)));
    }

    private static void moveIfExists(Path from, Path to) throws IOException {
        if (!Files.exists(from)) {
            return;
        }
        Files.createDirectories(to.getParent());
        Files.move(from, to, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }
}
