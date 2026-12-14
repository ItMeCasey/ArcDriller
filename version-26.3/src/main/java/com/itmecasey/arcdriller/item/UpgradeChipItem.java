package com.itmecasey.arcdriller.item;

import net.minecraft.world.item.Item;

/** A chip that fits one augment, at one tier, to a drill. */
public class UpgradeChipItem extends Item {
    private final String augment;
    private final int tier;

    public UpgradeChipItem(Properties properties, String augment, int tier) {
        super(properties);
        this.augment = augment;
        this.tier = tier;
    }

    public String augment() {
        return augment;
    }

    public int tier() {
        return tier;
    }
}
