package com.itmecasey.arcdriller.item;

import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/**
 * A handheld that the Assembly Table fits chips to, and the Charging Station and battery packs fill. The drill is one; an
 * addon makes another by implementing this on its item class and fitting chips through {@link com.itmecasey.arcdriller.Augments}.
 *
 * <p>The fitted chips live in {@code ModContent.AUGMENTS} on the stack, as augment name to level. A chip's stack size
 * is its level, so an addon's chips are {@link UpgradeChipItem}s that stack to the highest level the augment has.
 */
public interface ArcTool {
    /** The most chip slots the Upgrade tab has. */
    int MAX_SLOTS = 12;

    /** The augments this tool takes, in chip slot order. No more than {@link #MAX_SLOTS}. */
    List<String> augmentSlots();

    /** The chips fitted to this stack, augment name to level. */
    Map<String, Integer> fittedAugments(ItemStack stack);

    /**
     * Stores the chips on the stack, with whatever else the tool shows or gains for them (its model numbers, an enchantment).
     * The registries are those of the world the table stands in.
     */
    void applyAugments(ItemStack stack, Map<String, Integer> augments, net.minecraft.core.HolderLookup.Provider registries);

    /** How much FE this stack holds at most, with its chips. */
    int toolCapacity(ItemStack stack);

    /** True if the two augments cannot be fitted together. */
    default boolean conflicts(String augment, String other) {
        return false;
    }

    /** How large the tool is drawn in the Charging Station's cradle. The drill's is 0.85; a longer tool is smaller. */
    default float dockScale() {
        return 0.85F;
    }

    /** Model units to move the tool along its length in the cradle, to center it there; positive is toward the back. */
    default float dockShift() {
        return 0.0F;
    }

    /**
     * The stack the table draws large in the bay (this version has no item model component, so the tool marks a copy
     * for its own model to read), or null to show only the flat icon in the slot.
     */
    default ItemStack previewStack(ItemStack stack) {
        return null;
    }
}
