package com.itmecasey.arcdriller.fabric;

import com.itmecasey.arcdriller.item.ArcDrillItem;
import net.fabricmc.fabric.api.item.v1.FabricItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The drill on Fabric. */
public final class FabricArcDrillItem extends ArcDrillItem implements FabricItem {
    public FabricArcDrillItem(net.minecraft.world.item.Item.Properties properties) {
        super(properties);
    }

    /** Charging and mining change the stack; that must not restart the hand animation. */
    @Override
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }
}
