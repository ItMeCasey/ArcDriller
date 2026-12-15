package com.itmecasey.arcdriller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;

/**
 * Where the chip of each augment is found. The mod's own chips are named {@code <augment>_upgrade} and need no entry; an
 * addon registers the chips it adds here, once, while it starts.
 */
public final class Augments {
    private static final Map<String, Supplier<Item>> ADDED = new LinkedHashMap<>();

    private Augments() {
    }

    /** Names the chip item of an augment an addon adds. */
    public static void register(String augment, Supplier<Item> chip) {
        ADDED.put(augment, chip);
    }

    /** The chip item of an augment. */
    public static Item chip(String augment) {
        Supplier<Item> added = ADDED.get(augment);
        return added != null ? added.get() : ModContent.items().get(augment + "_upgrade");
    }
}
