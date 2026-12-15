package com.itmecasey.arcdriller.recipe;

import java.util.List;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** The stacks offered to an assembly recipe: in the table, the player's inventory. */
public class AssemblyInput extends SimpleContainer {
    private final List<ItemStack> items;

    public AssemblyInput(List<ItemStack> items) {
        super(items.toArray(new ItemStack[0]));
        this.items = items;
    }

    public List<ItemStack> items() {
        return items;
    }

    public int size() {
        return items.size();
    }
}
