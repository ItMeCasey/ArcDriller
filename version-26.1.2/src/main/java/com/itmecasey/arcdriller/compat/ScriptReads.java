package com.itmecasey.arcdriller.compat;

import com.itmecasey.arcdriller.DrillSettings;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.block.GeneratorBlockEntity;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.script.ArcApi;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** The world as scripts read it. Never loads a chunk. */
public final class ScriptReads implements ArcApi.Reader {
    private final MinecraftServer server;

    public ScriptReads(MinecraftServer server) {
        this.server = server;
    }

    @Override
    public Map<String, Object> dockAt(String dimension, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().identifier().toString().equals(dimension) && level.isLoaded(pos)
                    && level.getBlockEntity(pos) instanceof ChargingStationBlockEntity station) {
                ItemStack docked = station.drill();
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("energy", station.energy());
                out.put("item", docked.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(docked.getItem()).toString());
                out.put("itemEnergy", docked.isEmpty() ? 0 : ArcDrillItem.energy(docked));
                out.put("itemCapacity", docked.isEmpty() ? 0 : ArcDrillItem.capacity(docked));
                return out;
            }
        }
        return null;
    }

    @Override
    public Map<String, Object> generatorAt(String dimension, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().identifier().toString().equals(dimension) && level.isLoaded(pos)
                    && level.getBlockEntity(pos) instanceof GeneratorBlockEntity generator) {
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("energy", generator.energy());
                out.put("capacity", generator.capacity());
                out.put("rate", generator.rate());
                out.put("burning", generator.burning());
                return out;
            }
        }
        return null;
    }

    @Override
    public Map<String, Object> heldDrill(String name) {
        ServerPlayer player = server.getPlayerList().getPlayerByName(name);
        if (player == null) {
            return null;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(ModContent.DRILL)) {
                DrillSettings chosen = ArcDrillItem.settings(stack);
                Map<String, Object> out = new LinkedHashMap<>(ArcApi.stats(ArcDrillItem.upgrades(stack)));
                out.put("energy", ArcDrillItem.energy(stack));
                out.put("augments", stack.getOrDefault(ModContent.AUGMENTS, Map.of()));
                out.put("safeMining", chosen.safeMining());
                out.put("volume", chosen.volume());
                out.put("filter", chosen.filter().name().toLowerCase(java.util.Locale.ROOT));
                return out;
            }
        }
        return null;
    }
}
