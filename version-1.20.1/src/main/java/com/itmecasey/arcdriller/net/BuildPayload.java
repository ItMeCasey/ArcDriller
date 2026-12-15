package com.itmecasey.arcdriller.net;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import net.minecraft.resources.ResourceLocation;

/** The Assembly Table's Build button: which recipe. */
public record BuildPayload(ResourceLocation recipe) implements BarelyCorePayload {
    public static final PayloadType<BuildPayload> TYPE = new PayloadType<>(new ResourceLocation(ModContent.MODID, "build"));
    public static final PayloadCodec<BuildPayload> CODEC =
            PayloadCodec.of((buf, payload) -> buf.writeResourceLocation(payload.recipe()), buf -> new BuildPayload(buf.readResourceLocation()));

    @Override
    public PayloadType<BuildPayload> type() {
        return TYPE;
    }
}
