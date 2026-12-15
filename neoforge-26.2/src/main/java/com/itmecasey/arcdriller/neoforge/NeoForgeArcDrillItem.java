package com.itmecasey.arcdriller.neoforge;

import com.itmecasey.arcdriller.item.ArcDrillItem;
import net.minecraft.world.item.ItemStack;

/** The drill on NeoForge. */
public final class NeoForgeArcDrillItem extends ArcDrillItem {
    public NeoForgeArcDrillItem(Properties properties) {
        super(properties);
    }

    /** Charging and mining change the stack; that must not restart the hand animation. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }
}
