package com.itmecasey.arcdriller.net;

import com.itmecasey.arcdriller.ModContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Tells clients what a drill just pulled out of a block, so they can show it flying back along the beam. */
public record HarvestPayload(int playerId, BlockPos pos, List<ItemStack> drops) implements CustomPacketPayload {
    /** More stacks than this are not worth drawing. */
    public static final int MAX_DROPS = 8;
    public static final Type<HarvestPayload> TYPE = new Type<>(ModContent.id("harvest"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HarvestPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HarvestPayload::playerId,
            BlockPos.STREAM_CODEC, HarvestPayload::pos,
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_DROPS)), HarvestPayload::drops,
            HarvestPayload::new);

    @Override
    public Type<HarvestPayload> type() {
        return TYPE;
    }
}
