package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> server: builder hub button action. */
public record BuilderHubActionPayload(String action, String data) implements CustomPacketPayload {

    public static final Type<BuilderHubActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "builder_hub_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuilderHubActionPayload> STREAM_CODEC =
            StreamCodec.of(BuilderHubActionPayload::write, BuilderHubActionPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, BuilderHubActionPayload payload) {
        buf.writeUtf(payload.action() == null ? "" : payload.action());
        buf.writeUtf(payload.data() == null ? "" : payload.data());
    }

    private static BuilderHubActionPayload read(RegistryFriendlyByteBuf buf) {
        return new BuilderHubActionPayload(buf.readUtf(), buf.readUtf());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
