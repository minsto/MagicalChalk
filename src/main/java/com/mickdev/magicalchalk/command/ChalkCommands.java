package com.mickdev.magicalchalk.command;



import com.mickdev.magicalchalk.api.StructureIds;

import com.mickdev.magicalchalk.chalk.*;

import com.mickdev.magicalchalk.command.ChalkImportHandler;

import com.mickdev.magicalchalk.compat.ChalkPermissions;

import com.mickdev.magicalchalk.init.ModItems;

import com.mickdev.magicalchalk.init.StructureBootstrap;

import com.mickdev.magicalchalk.library.LitematicFormat;
import com.mickdev.magicalchalk.library.SchematicConverter;

import com.mojang.brigadier.arguments.BoolArgumentType;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.commands.Commands;

import net.minecraft.network.chat.Component;

import net.minecraft.resources.ResourceLocation;

import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.InteractionHand;

import net.minecraft.world.item.ItemStack;

import net.neoforged.bus.api.SubscribeEvent;

import net.neoforged.fml.common.EventBusSubscriber;

import net.neoforged.fml.loading.FMLPaths;

import net.neoforged.neoforge.event.RegisterCommandsEvent;



import java.io.IOException;

import java.nio.file.Files;

import java.nio.file.Path;



@EventBusSubscriber(modid = com.mickdev.magicalchalk.MagicalChalk.MODID)

public final class ChalkCommands {



    private ChalkCommands() {

    }



    @SubscribeEvent

    public static void register(RegisterCommandsEvent event) {

        var createNode = Commands.argument("name", StringArgumentType.word())

                .executes(ctx -> ChalkSelectionService.createStructure(

                        ctx.getSource().getPlayerOrException(),

                        StringArgumentType.getString(ctx, "name")

                ));



        event.getDispatcher().register(

                Commands.literal("chalk")

                        .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.isAdmin(sp))

                        .executes(ctx -> begin(ctx.getSource().getPlayerOrException()))

                        .then(Commands.literal("magic")

                                .then(Commands.literal("create")

                                        .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canCreate(sp))

                                        .then(createNode)))

                        .then(Commands.literal("cancel")

                                .executes(ctx -> cancel(ctx.getSource().getPlayerOrException())))

                        .then(Commands.literal("remove")

                                .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canCreate(sp))

                                .then(Commands.argument("name", StringArgumentType.word())

                                        .executes(ctx -> remove(ctx.getSource().getPlayerOrException(),

                                                StringArgumentType.getString(ctx, "name"), false))

                                        .then(Commands.argument("deleteFile", BoolArgumentType.bool())

                                                .executes(ctx -> remove(ctx.getSource().getPlayerOrException(),

                                                        StringArgumentType.getString(ctx, "name"),

                                                        BoolArgumentType.getBool(ctx, "deleteFile"))))))

                        .then(Commands.literal("export")

                                .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canImport(sp))

                                .then(Commands.argument("name", StringArgumentType.word())

                                        .executes(ctx -> exportChalk(ctx.getSource().getPlayerOrException(),

                                                StringArgumentType.getString(ctx, "name")))))

                        .then(Commands.literal("legacyexport")

                                .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canImport(sp))

                                .then(Commands.argument("name", StringArgumentType.word())

                                        .executes(ctx -> exportLegacy(ctx.getSource().getPlayerOrException(),

                                                StringArgumentType.getString(ctx, "name")))))

                        .then(Commands.literal("exportmcstructure")

                                .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canImport(sp))

                                .then(Commands.argument("name", StringArgumentType.word())

                                        .executes(ctx -> exportMcStructure(ctx.getSource().getPlayerOrException(),

                                                StringArgumentType.getString(ctx, "name")))))

                        .then(Commands.literal("import")

                                .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canImport(sp))

                                .executes(ctx -> {

                                    ChalkImportHandler.openImportGui(ctx.getSource().getPlayerOrException());

                                    return 1;

                                })

                                .then(Commands.argument("name", StringArgumentType.word())

                                        .executes(ctx -> importJson(ctx.getSource().getPlayerOrException(),

                                                StringArgumentType.getString(ctx, "name")))))

                        .then(Commands.literal("rename")

                                .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canCreate(sp))

                                .then(Commands.argument("oldName", StringArgumentType.word())

                                        .then(Commands.argument("newName", StringArgumentType.word())

                                                .executes(ctx -> ChalkImportHandler.renameStructure(

                                                        ctx.getSource().getPlayerOrException(),

                                                        StringArgumentType.getString(ctx, "oldName"),

                                                        StringArgumentType.getString(ctx, "newName"))))))

                        .then(Commands.literal("convert")

                                .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canConvert(sp))

                                .then(Commands.argument("file", StringArgumentType.greedyString())

                                        .executes(ctx -> convert(ctx.getSource().getPlayerOrException(),

                                                StringArgumentType.getString(ctx, "file"), null))

                                        .then(Commands.argument("name", StringArgumentType.word())

                                                .executes(ctx -> convert(ctx.getSource().getPlayerOrException(),

                                                        StringArgumentType.getString(ctx, "file"),

                                                        StringArgumentType.getString(ctx, "name"))))))

                        .then(Commands.literal("reload")

                                .executes(ctx -> {

                                    StructureBootstrap.loadAll(ctx.getSource().getServer());

                                    ctx.getSource().sendSuccess(() -> Component.translatable("magicalchalk.command.reloaded"), false);

                                    return 1;

                                }))

        );



        event.getDispatcher().register(

                Commands.literal("magicalchalk")

                        .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canPlace(sp))

                        .executes(ctx -> list(ctx.getSource().getPlayerOrException()))

                        .then(Commands.argument("name", StringArgumentType.word())

                                .executes(ctx -> bind(ctx.getSource().getPlayerOrException(),

                                        StringArgumentType.getString(ctx, "name"))))

                        .then(Commands.literal("info")

                                .then(Commands.argument("name", StringArgumentType.word())

                                        .executes(ctx -> info(ctx.getSource().getPlayerOrException(),

                                                StringArgumentType.getString(ctx, "name")))))

        );

        event.getDispatcher().register(
                Commands.literal("builder")
                        .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canBuilder(sp))
                        .executes(ctx -> {
                            com.mickdev.magicalchalk.builder.BuilderHubHandler.openHub(ctx.getSource().getPlayerOrException());
                            return 1;
                        })
        );

        event.getDispatcher().register(
                Commands.literal("build")
                        .requires(s -> s.getEntity() instanceof ServerPlayer sp && ChalkPermissions.canBuilder(sp))
                        .executes(ctx -> {
                            com.mickdev.magicalchalk.builder.BuilderHubHandler.openHub(ctx.getSource().getPlayerOrException());
                            return 1;
                        })
        );
    }

    public static void giveChalkAndSelect(ServerPlayer player) {
        giveChalkInHand(player);
        ChalkSelectionData data = player.getData(ChalkAttachments.CHALK_SELECTION.get());
        data.resetSelection();
        data.setSelecting(true);
        data.setStage(ChalkSelectionStage.WAITING_CORNER_1);
        player.setData(ChalkAttachments.CHALK_SELECTION.get(), data);
        ChalkSelectionService.clearPreview(player);
        player.sendSystemMessage(Component.translatable("magicalchalk.command.begin"));
    }

    public static void bindStructure(ServerPlayer player, String name) {
        bind(player, name);
    }

    public static void cancelSelection(ServerPlayer player) {
        cancel(player);
    }

    public static void listStructures(ServerPlayer player) {
        list(player);
    }

    private static int begin(ServerPlayer player) {
        giveChalkAndSelect(player);
        return 1;
    }

    private static void giveChalkInHand(ServerPlayer player) {

        ItemStack chalk = ModItems.CHALK.get().getDefaultInstance();

        player.setItemInHand(InteractionHand.MAIN_HAND, chalk);

    }



    private static int cancel(ServerPlayer player) {

        ChalkSelectionData data = player.getData(ChalkAttachments.CHALK_SELECTION.get());

        data.resetSelection();

        player.setData(ChalkAttachments.CHALK_SELECTION.get(), data);

        ChalkSelectionService.clearPreview(player);

        player.sendSystemMessage(Component.translatable("magicalchalk.command.cancel"));

        return 1;

    }



    private static int list(ServerPlayer player) {

        var saved = ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage());

        if (saved.getStructures().isEmpty()) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.no_structures"));

            return 0;

        }

        player.sendSystemMessage(Component.translatable("magicalchalk.command.list_header"));

        saved.getStructures().values().stream()
                .sorted((a, b) -> StructureInfoFormatter.displayTitle(a).compareToIgnoreCase(StructureInfoFormatter.displayTitle(b)))
                .forEach(s -> player.sendSystemMessage(StructureInfoFormatter.listEntry(s)));

        return 1;

    }



    private static int bind(ServerPlayer player, String name) {

        var saved = ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage());

        String key = StructureIds.storageKey(StructureIds.parse(name));

        if (saved.getStructure(key) == null && saved.getStructure(name) == null) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.not_found", name));

            return 0;

        }

        ChalkStructure structure = saved.getStructure(key);

        if (structure == null) {

            structure = saved.getStructure(name);

            key = name.toLowerCase();

        }

        ChalkSelectionData data = player.getData(ChalkAttachments.CHALK_SELECTION.get());

        data.setSelectedStructure(key);

        player.setData(ChalkAttachments.CHALK_SELECTION.get(), data);



        ItemStack stack = ModItems.MAGICAL_CHALK.get().getDefaultInstance();

        MagicalChalkItemData.setStructureData(stack, structure);

        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        player.getPersistentData().remove("MagicalChalkLastPreview");

        for (Component line : StructureInfoFormatter.buildInfoLines(structure)) {
            player.sendSystemMessage(line);
        }
        player.sendSystemMessage(Component.translatable("magicalchalk.command.magic_ready"));

        return 1;

    }



    private static int info(ServerPlayer player, String name) {

        var saved = ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage());

        String key = StructureIds.storageKey(StructureIds.parse(name));

        ChalkStructure structure = saved.getStructure(key);

        if (structure == null) {

            structure = saved.getStructure(name);

        }

        if (structure == null) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.not_found", name));

            return 0;

        }

        for (Component line : StructureInfoFormatter.buildInfoLines(structure)) {

            player.sendSystemMessage(line);

        }

        return 1;

    }



    private static int exportChalk(ServerPlayer player, String name) {

        var saved = ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage());

        ChalkStructure structure = saved.getStructure(name);

        if (structure == null) {

            structure = saved.getStructure(StructureIds.storageKey(StructureIds.parse(name)));

        }

        if (structure == null) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_not_found", name));

            return 0;

        }

        try {

            ChalkShareManager.exportChalk(structure);

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_chalk",
                    StructureIds.toChalkFileName(StructureIds.parse(structure.getName()))));

            return 1;

        } catch (Exception e) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_error", e.getMessage()));

            return 0;

        }

    }



    private static int exportLegacy(ServerPlayer player, String name) {

        var saved = ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage());

        ChalkStructure structure = saved.getStructure(name);

        if (structure == null) {

            structure = saved.getStructure(StructureIds.storageKey(StructureIds.parse(name)));

        }

        if (structure == null) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_not_found", name));

            return 0;

        }

        try {

            ChalkShareManager.exportLegacyJson(structure);

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_json",
                    StructureIds.toFileName(StructureIds.parse(structure.getName()))));

            return 1;

        } catch (Exception e) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_error", e.getMessage()));

            return 0;

        }

    }



    private static int exportMcStructure(ServerPlayer player, String name) {

        var saved = ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage());

        ChalkStructure structure = saved.getStructure(name);

        if (structure == null) {

            structure = saved.getStructure(StructureIds.storageKey(StructureIds.parse(name)));

        }

        if (structure == null) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_not_found", name));

            return 0;

        }

        try {

            ChalkShareManager.exportMcStructure(structure);

            ResourceLocation id = StructureIds.parse(structure.getName());

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_nbt",
                    StructureIds.toMcStructureFileName(id)));

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_datapack",
                    id.getNamespace(), id.getPath()));

            return 1;

        } catch (Exception e) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_error", e.getMessage()));

            return 0;

        }

    }



    private static int importJson(ServerPlayer player, String name) {

        try {

            ChalkStructure structure = ChalkShareManager.importStructure(name);

            if (structure == null) {

                player.sendSystemMessage(Component.translatable("magicalchalk.command.import_not_found", name));

                return 0;

            }

            ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage()).put(structure);

            player.sendSystemMessage(Component.translatable("magicalchalk.command.imported", structure.getName()));

            return 1;

        } catch (Exception e) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.import_error", e.getMessage()));

            return 0;

        }

    }



    private static int convert(ServerPlayer player, String file, String name) {

        try {

            Path path = resolveConvertPath(file);

            if (path == null || !Files.exists(path)) {

                player.sendSystemMessage(Component.translatable("magicalchalk.command.convert_not_found", file));

                return 0;

            }

            String structureName = (name == null || name.isBlank())
                    ? LitematicFormat.isLitematicFile(path)
                        ? LitematicFormat.suggestStructureName(path)
                        : nameFromFile(path)
                    : name;

            ChalkStructure structure = SchematicConverter.convertFile(path, structureName);

            ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage()).put(structure);

            String displayName = StructureIds.displayName(structure.getName());
            player.sendSystemMessage(Component.translatable("magicalchalk.command.converted", displayName, displayName));

            return 1;

        } catch (Exception e) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.convert_error", e.getMessage()));

            return 0;

        }

    }

    private static String nameFromFile(Path path) {

        String fileName = path.getFileName().toString();

        int dot = fileName.lastIndexOf('.');

        return dot > 0 ? fileName.substring(0, dot) : fileName;

    }

    private static Path resolveConvertPath(String file) throws IOException {

        Path direct = Path.of(file);

        if (Files.exists(direct)) {

            return direct;

        }

        Path inStructures = ChalkShareManager.getStructuresFolder().resolve(file);

        if (Files.exists(inStructures)) {

            return inStructures;

        }

        if (!file.contains("/") && !file.contains("\\")) {

            Path inSchematics = FMLPaths.GAMEDIR.get().resolve("schematics").resolve(file);

            if (Files.exists(inSchematics)) {

                return inSchematics;

            }

            try (var stream = Files.list(ChalkShareManager.getStructuresFolder())) {

                return stream
                        .filter(p -> p.getFileName().toString().equalsIgnoreCase(file))
                        .findFirst()
                        .orElse(null);

            }

        }

        return null;

    }



    private static int remove(ServerPlayer player, String name, boolean deleteFile) {

        var saved = ChalkStructureSavedData.get(player.serverLevel().getServer().overworld().getDataStorage());

        String key = StructureIds.storageKey(StructureIds.parse(name));

        if (saved.getStructure(key) == null && saved.getStructure(name) == null) {

            player.sendSystemMessage(Component.translatable("magicalchalk.command.export_not_found", name));

            return 0;

        }

        saved.remove(key);

        saved.remove(name);

        if (deleteFile) {

            try {

                ChalkShareManager.deleteExportedStructure(name);

            } catch (Exception ignored) {

            }

        }

        player.sendSystemMessage(Component.translatable("magicalchalk.command.removed", name));

        return 1;

    }

}

