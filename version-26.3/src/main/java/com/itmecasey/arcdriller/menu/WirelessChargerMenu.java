package com.itmecasey.arcdriller.menu;

import com.itmecasey.arcdriller.Menus;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.WirelessChargerBlockEntity;
import com.itmecasey.barelycore.api.inventory.MenuTransfers;
import com.itmecasey.barelycore.api.inventory.PlayerInventorySlots;
import com.itmecasey.barelycore.api.inventory.SlotRange;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Arc Wireless Charger: five chip slots and the player's inventory. */
public class WirelessChargerMenu extends AbstractContainerMenu {
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 84;
    public static final int FIRST_CHIP = 0;
    /** The strip of chip slots on the panel's right edge. */
    public static final UpgradeStripLayout STRIP = new UpgradeStripLayout(176, WirelessChargerBlockEntity.CHIPS.length);

    private final Container charger;
    private final ContainerData data;

    public WirelessChargerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(WirelessChargerBlockEntity.SLOTS), new SimpleContainerData(8));
    }

    public WirelessChargerMenu(int id, Inventory inventory, Container charger, ContainerData data) {
        super(Menus.WIRELESS.type(), id);
        this.charger = charger;
        this.data = data;
        for (int i = 0; i < WirelessChargerBlockEntity.CHIPS.length; i++) {
            // one pixel inside the strip's frames
            addSlot(slot(FIRST_CHIP + i, STRIP.slot(i).x() + 1, STRIP.slot(i).y() + 1));
        }
        addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
        addDataSlots(data);
    }

    private Slot slot(int index, int x, int y) {
        return new Slot(charger, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return WirelessChargerBlockEntity.fits(index, stack);
            }
        };
    }

    private int pair(int low) {
        return (data.get(low) & 0xFFFF) | data.get(low + 1) << 16;
    }

    public int energy() {
        return pair(0);
    }

    public int capacity() {
        return pair(2);
    }

    /** FE a tick into each item. */
    public int rate() {
        return pair(4);
    }

    /** How many items took FE in the last tick. */
    public int charging() {
        return data.get(6);
    }

    public int range() {
        return data.get(7);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int machine = WirelessChargerBlockEntity.SLOTS;
        boolean moved = MenuTransfers.moveBetweenMachineAndPlayer(this::moveItemStackTo, stack, new SlotRange(0, machine),
                new PlayerInventorySlots(new SlotRange(machine, machine + 27), new SlotRange(machine + 27, machine + 36)), index);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return charger.stillValid(player);
    }
}
