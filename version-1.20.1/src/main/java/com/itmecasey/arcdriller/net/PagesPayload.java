package com.itmecasey.arcdriller.net;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.compat.AssemblyPages;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Every Assembly Table recipe, ready to show: the server sends it when a player joins and after a reload. */
public record PagesPayload(List<AssemblyPages.Page> pages) implements BarelyCorePayload {
    public static final PayloadType<PagesPayload> TYPE = new PayloadType<>(new ResourceLocation(ModContent.MODID, "pages"));

    private static void write(FriendlyByteBuf buf, AssemblyPages.Page page) {
        buf.writeResourceLocation(page.id());
        buf.writeVarInt(page.inputs().size());
        for (List<ItemStack> choices : page.inputs()) {
            buf.writeVarInt(choices.size());
            choices.forEach(buf::writeItem);
        }
        buf.writeItem(page.output());
    }

    private static AssemblyPages.Page read(FriendlyByteBuf buf) {
        ResourceLocation id = buf.readResourceLocation();
        int slots = buf.readVarInt();
        List<List<ItemStack>> inputs = new ArrayList<>();
        for (int i = 0; i < slots; i++) {
            int choices = buf.readVarInt();
            List<ItemStack> list = new ArrayList<>();
            for (int j = 0; j < choices; j++) {
                list.add(buf.readItem());
            }
            inputs.add(list);
        }
        return new AssemblyPages.Page(id, inputs, buf.readItem());
    }

    public static final PayloadCodec<PagesPayload> CODEC = PayloadCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.pages().size());
                payload.pages().forEach(page -> write(buf, page));
            },
            buf -> {
                int count = buf.readVarInt();
                List<AssemblyPages.Page> pages = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    pages.add(read(buf));
                }
                return new PagesPayload(pages);
            });

    @Override
    public PayloadType<PagesPayload> type() {
        return TYPE;
    }
}
