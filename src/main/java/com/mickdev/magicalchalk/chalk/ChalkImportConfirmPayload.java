package com.mickdev.magicalchalk.chalk;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> server: confirm import of a structure file. */
public record ChalkImportConfirmPayload(String importName) implements CustomPacketPayload {

    public static final Type<ChalkImportConfirmPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "chalk_import_confirm"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChalkImportConfirmPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeUtf(payload.importName() == null ? "" : payload.importName()),
                    buf -> new ChalkImportConfirmPayload(buf.readUtf())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
