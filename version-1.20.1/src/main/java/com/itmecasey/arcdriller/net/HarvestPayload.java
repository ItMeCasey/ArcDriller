package com.itmecasey.arcdriller.net;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Tells clients what a drill just broke: how many blocks, for its pops, and what came out of them, to show flying back
 * along the beam.
 */
public record HarvestPayload(int playerId, BlockPos pos, List<ItemStack> drops, int blocks) implements BarelyCorePayload {
    /** More stacks than this are not worth drawing. */
    public static final int MAX_DROPS = 8;
    public static final PayloadType<HarvestPayload> TYPE = new PayloadType<>(new ResourceLocation(ModContent.MODID, "harvest"));
    public static final PayloadCodec<HarvestPayload> CODEC = PayloadCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.playerId());
                buf.writeBlockPos(payload.pos());
                int count = Math.min(MAX_DROPS, payload.drops().size());
                buf.writeVarInt(count);
                for (int i = 0; i < count; i++) {
                    buf.writeItem(payload.drops().get(i));
                }
                buf.writeVarInt(payload.blocks());
            },
            buf -> {
                int player = buf.readVarInt();
                BlockPos pos = buf.readBlockPos();
                int count = Math.min(MAX_DROPS, buf.readVarInt());
                List<ItemStack> drops = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    drops.add(buf.readItem());
                }
                return new HarvestPayload(player, pos, drops, buf.readVarInt());
            });

    @Override
    public PayloadType<HarvestPayload> type() {
        return TYPE;
    }
}
