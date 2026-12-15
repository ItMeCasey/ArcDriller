package com.itmecasey.arcdriller.compat;

import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** What the in-world info mods show about a Charging Station. Its own energy they already read from the capability. */
public final class DockLines {
    private DockLines() {
    }

    /** The docked item's name and how full it is; nothing for an empty dock or another block. */
    public static List<Component> lines(BlockEntity entity) {
        if (!(entity instanceof ChargingStationBlockEntity station) || station.drill().isEmpty()) {
            return List.of();
        }
        ItemStack docked = station.drill();
        return List.of(Component.empty().append(docked.getHoverName()).append(" " + (int) (fraction(docked) * 100) + "%"));
    }

    public static double fraction(ItemStack docked) {
        return com.itmecasey.arcdriller.Java17.clamp((double) ArcDrillItem.energy(docked) / Math.max(1, ArcDrillItem.capacity(docked)), 0.0, 1.0);
    }
}
