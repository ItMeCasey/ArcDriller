package com.itmecasey.arcdriller.menu;

import com.itmecasey.arcdriller.Menus;
import com.itmecasey.arcdriller.DrillSettings;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The settings of the drill in the player's hand. Every change arrives as a button number. */
public class DrillSettingsMenu extends AbstractContainerMenu {
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 148;
    public static final int SAFE = 1;
    public static final int VOLUME = 2;
    public static final int WIDTH = 3;
    public static final int HEIGHT = 4;
    public static final int DEPTH = 5;
    public static final int FILTER = 6;
    /** The first filter slot; the value is 0 for the carried item, or an item's number plus one. */
    public static final int ITEM = 10;
    private static final int SHIFT = 20;

    private final InteractionHand hand;

    public DrillSettingsMenu(int id, Inventory inventory) {
        super(Menus.SETTINGS.type(), id);
        this.hand = inventory.player.getMainHandItem().getItem() instanceof ArcDrillItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack held = inventory.player.getItemInHand(hand);
        addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
        // the drill being set up stays where it is
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (slot.getItem() == held) {
                Slot locked = new Slot(slot.container, slot.getContainerSlot(), slot.x, slot.y, slot.getSection()) {
                    @Override
                    public boolean mayPickup(Player player) {
                        return false;
                    }
                };
                locked.index = slot.index;
                slots.set(i, locked);
            }
        }
    }

    public static int button(int what, int value) {
        return what << SHIFT | value;
    }

    public ItemStack drill(Player player) {
        ItemStack held = player.getItemInHand(hand);
        return held.getItem() instanceof ArcDrillItem ? held : ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        ItemStack drill = drill(player);
        if (drill.isEmpty()) {
            return false;
        }
        int what = id >>> SHIFT;
        int value = id & (1 << SHIFT) - 1;
        DrillSettings now = ArcDrillItem.settings(drill);
        DrillSettings next = switch (what) {
            case SAFE -> now.withSafeMining(!now.safeMining());
            case VOLUME -> now.withVolume(value);
            case WIDTH -> now.withSize(value, now.height(), now.depth());
            case HEIGHT -> now.withSize(now.width(), value, now.depth());
            case DEPTH -> now.withSize(now.width(), now.height(), value);
            case FILTER -> now.withFilter(DrillSettings.Filter.values()[(now.filter().ordinal() + 1) % 3]);
            default -> {
                int slot = what - ITEM;
                if (slot < 0 || slot >= DrillSettings.SLOTS) {
                    yield now;
                }
                ItemStack chosen = value == 0 ? getCarried() : new ItemStack(BuiltInRegistries.ITEM.byId(value - 1));
                yield now.withItem(slot, chosen.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(chosen.getItem()).toString());
            }
        };
        if (next.equals(DrillSettings.DEFAULT)) {
            drill.remove(ModContent.SETTINGS);
        } else {
            drill.set(ModContent.SETTINGS, next);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return !drill(player).isEmpty();
    }
}
