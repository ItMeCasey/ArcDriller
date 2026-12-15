package com.itmecasey.arcdriller.net;

import com.itmecasey.arcdriller.ModContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * Tells clients what a drill just broke: how many blocks, for its pops, and what came out of them, to show flying back
 * along the beam.
 */
public record HarvestPayload(int playerId, BlockPos pos, List<ItemStack> drops, int blocks) implements CustomPacketPayload {
    /** More stacks than this are not worth drawing. */
    public static final int MAX_DROPS = 8;
    public static final Type<HarvestPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModContent.MODID, "harvest"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HarvestPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HarvestPayload::playerId,
            BlockPos.STREAM_CODEC, HarvestPayload::pos,
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_DROPS)), HarvestPayload::drops,
            ByteBufCodecs.VAR_INT, HarvestPayload::blocks,
            HarvestPayload::new);

    @Override
    public Type<HarvestPayload> type() {
        return TYPE;
    }
}
