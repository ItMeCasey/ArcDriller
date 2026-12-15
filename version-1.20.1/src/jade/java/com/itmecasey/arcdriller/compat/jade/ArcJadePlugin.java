package com.itmecasey.arcdriller.compat.jade;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.ChargingStationBlock;
import com.itmecasey.arcdriller.compat.DockLines;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade finds this by its annotation; the server sends the dock's lines and the client prints them. */
@WailaPlugin
public class ArcJadePlugin implements IWailaPlugin {
    private static final String TAG = "arcdriller_lines";

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(ServerData.INSTANCE, ChargingStationBlock.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Lines.INSTANCE, ChargingStationBlock.class);
    }

    private enum ServerData implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            BlockEntity entity = accessor.getBlockEntity();
            if (entity != null) {
                ComponentSerialization.CODEC.listOf().encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, DockLines.lines(entity))
                        .result().ifPresent(tag -> data.put(TAG, tag));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return new net.minecraft.resources.ResourceLocation(ModContent.MODID, "dock_data");
        }
    }

    private enum Lines implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            List<Component> lines = accessor.getServerData().contains(TAG)
                    ? ComponentSerialization.CODEC.listOf().parse(net.minecraft.nbt.NbtOps.INSTANCE, accessor.getServerData().get(TAG)).result().orElse(List.of())
                    : List.<Component>of();
            lines.forEach(tooltip::add);
        }

        @Override
        public ResourceLocation getUid() {
            return new net.minecraft.resources.ResourceLocation(ModContent.MODID, "dock");
        }
    }
}
