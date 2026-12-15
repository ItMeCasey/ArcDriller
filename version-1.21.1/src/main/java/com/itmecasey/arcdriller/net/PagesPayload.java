package com.itmecasey.arcdriller.net;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.compat.AssemblyPages;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Every Assembly Table recipe, ready to show: the server sends it when a player joins and after a reload. */
public record PagesPayload(List<AssemblyPages.Page> pages) implements CustomPacketPayload {
    public static final Type<PagesPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModContent.MODID, "pages"));

    private static final StreamCodec<RegistryFriendlyByteBuf, AssemblyPages.Page> PAGE = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, AssemblyPages.Page::id,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(256)).apply(ByteBufCodecs.list(16)), AssemblyPages.Page::inputs,
            ItemStack.STREAM_CODEC, AssemblyPages.Page::output,
            AssemblyPages.Page::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, PagesPayload> CODEC =
            PAGE.apply(ByteBufCodecs.list(1024)).map(PagesPayload::new, PagesPayload::pages);

    @Override
    public Type<PagesPayload> type() {
        return TYPE;
    }
}
