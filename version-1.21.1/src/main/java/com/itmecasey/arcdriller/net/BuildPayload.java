package com.itmecasey.arcdriller.net;

import com.itmecasey.arcdriller.ModContent;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The Assembly Table's Build button: which recipe. */
public record BuildPayload(ResourceLocation recipe) implements CustomPacketPayload {
    public static final Type<BuildPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModContent.MODID, "build"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BuildPayload> CODEC =
            StreamCodec.composite(ResourceLocation.STREAM_CODEC, BuildPayload::recipe, BuildPayload::new);

    @Override
    public Type<BuildPayload> type() {
        return TYPE;
    }
}
