package com.mickdev.magicalchalk.builder;

import com.mickdev.magicalchalk.MagicalChalk;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Server -> client: open builder hub with structure list. */
public record BuilderHubOpenPayload(List<String> structureNames) implements CustomPacketPayload {

    public static final Type<BuilderHubOpenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalChalk.MODID, "builder_hub_open"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuilderHubOpenPayload> STREAM_CODEC =
            StreamCodec.of(BuilderHubOpenPayload::write, BuilderHubOpenPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, BuilderHubOpenPayload payload) {
        List<String> names = payload.structureNames() == null ? List.of() : payload.structureNames();
        buf.writeVarInt(names.size());
        for (String name : names) {
            buf.writeUtf(name);
        }
    }

    private static BuilderHubOpenPayload read(RegistryFriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<String> names = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            names.add(buf.readUtf());
        }
        return new BuilderHubOpenPayload(names);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
