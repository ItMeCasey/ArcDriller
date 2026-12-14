package com.itmecasey.arcdriller.item;

import net.minecraft.world.item.Item;

/** A chip for one augment. How many are fitted to a drill is the augment's level. */
public class UpgradeChipItem extends Item {
    private final String augment;

    public UpgradeChipItem(Properties properties, String augment) {
        super(properties);
        this.augment = augment;
    }

    public String augment() {
        return augment;
    }
}
