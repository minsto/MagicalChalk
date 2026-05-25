package com.mickdev.magicalchalk.init;

import com.mickdev.magicalchalk.MagicalChalk;
import com.mickdev.magicalchalk.api.BiomeBindingRegistry;
import com.mickdev.magicalchalk.api.StructureIds;
import com.mickdev.magicalchalk.api.network.ApiRegisterBiomeBindingPayload;
import com.mickdev.magicalchalk.api.network.ApiRegisterStructurePayload;
import com.mickdev.magicalchalk.builder.*;
import com.mickdev.magicalchalk.chalk.*;
import com.mickdev.magicalchalk.client.builder.BuilderClipboardClientCache;
import com.mickdev.magicalchalk.command.ChalkImportHandler;
import com.mickdev.magicalchalk.compat.ChalkPermissions;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModPayloads {

    private ModPayloads() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(MagicalChalk.MODID).versioned("8");

        registrar.playToClient(
                ShowChalkPreviewPayload.TYPE,
                ShowChalkPreviewPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        ChalkPreviewCache.show(payload.min(), payload.max(), payload.markers())
                )
        );

        registrar.playToClient(
                ClearChalkPreviewPayload.TYPE,
                ClearChalkPreviewPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(ChalkPreviewCache::clear)
        );

        registrar.playToClient(
                MagicalChalkStructurePreviewPayload.TYPE,
                MagicalChalkStructurePreviewPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        MagicalChalkClientPreviewCache.set(
                                payload.structureName(),
                                payload.sizeX(),
                                payload.sizeY(),
                                payload.sizeZ(),
                                payload.mode(),
                                payload.blocks()
                        )
                )
        );

        registrar.playToClient(
                ClearMagicalChalkStructurePreviewPayload.TYPE,
                ClearMagicalChalkStructurePreviewPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(MagicalChalkClientPreviewCache::clear)
        );

        registrar.playToClient(
                BuilderClipboardPreviewPayload.TYPE,
                BuilderClipboardPreviewPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        BuilderClipboardClientCache.set(
                                payload.sizeX(),
                                payload.sizeY(),
                                payload.sizeZ(),
                                payload.blocks()
                        )
                )
        );

        registrar.playToClient(
                ClearBuilderClipboardPreviewPayload.TYPE,
                ClearBuilderClipboardPreviewPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(BuilderClipboardClientCache::clear)
        );

        registrar.playToClient(
                ChalkImportOpenPayload.TYPE,
                ChalkImportOpenPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ChalkImportUiBridge.open(payload.entries()))
        );

        registrar.playToServer(
                ChalkImportConfirmPayload.TYPE,
                ChalkImportConfirmPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    ChalkImportHandler.confirmImport(player, payload.importName());
                })
        );

        registrar.playToServer(
                ApiRegisterStructurePayload.TYPE,
                ApiRegisterStructurePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    if (!ChalkPermissions.isAdmin(player)) {
                        return;
                    }
                    boolean ok = StructureBootstrap.registerFromFile(player.server, payload.structureId());
                    if (ok) {
                        MagicalChalk.LOGGER.info("[MagicalChalk] API packet registered structure {}", payload.structureId());
                    }
                })
        );

        registrar.playToServer(
                ApiRegisterBiomeBindingPayload.TYPE,
                ApiRegisterBiomeBindingPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    if (!ChalkPermissions.isAdmin(player)) {
                        return;
                    }
                    BiomeBindingRegistry.bind(
                            StructureIds.parse(payload.structureId()),
                            StructureIds.parse(payload.biomeId())
                    );
                })
        );

        registrar.playToServer(
                BuilderTogglePayload.TYPE,
                BuilderTogglePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    if (!ChalkPermissions.canBuilder(player)) {
                        return;
                    }
                    boolean enabled = BuilderModeService.toggle(player);
                    if (enabled) {
                        BuilderHubHandler.openHub(player);
                    }
                })
        );

        registrar.playToServer(
                BuilderHubActionPayload.TYPE,
                BuilderHubActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    BuilderHubHandler.handleAction(player, payload.action(), payload.data());
                })
        );

        registrar.playToServer(
                BuilderUseToolPayload.TYPE,
                BuilderUseToolPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    BuilderBlockService.useTool(player, payload.pos(), payload.erase(), payload.mode());
                })
        );

        registrar.playToServer(
                BuilderSelectToolPayload.TYPE,
                BuilderSelectToolPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    BuilderBlockService.selectTool(player, BuilderTool.fromOrdinal(payload.toolOrdinal()));
                })
        );

        registrar.playToServer(
                BuilderSelectBlockPayload.TYPE,
                BuilderSelectBlockPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    BuilderBlockService.selectBlock(player, payload.blockId());
                })
        );
    }
}
