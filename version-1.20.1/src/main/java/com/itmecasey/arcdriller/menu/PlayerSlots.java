package com.itmecasey.arcdriller.menu;

import java.util.function.Consumer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** The player's inventory and hotbar slots, in the order every menu of the mod expects (27, then 9). */
final class PlayerSlots {
    private PlayerSlots() {
    }

    static void add(Inventory inventory, int x, int y, Consumer<Slot> adder) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                adder.accept(new Slot(inventory, column + row * 9 + 9, x + column * 18, y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            adder.accept(new Slot(inventory, column, x + column * 18, y + 58));
        }
    }
}
