package com.itmecasey.arcdriller.menu;

import com.itmecasey.arcdriller.Menus;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.UpgradeChipItem;
import com.itmecasey.arcdriller.recipe.AssemblyInput;
import com.itmecasey.barelycore.api.inventory.MenuTransfers;
import com.itmecasey.barelycore.api.inventory.PlayerInventorySlots;
import com.itmecasey.barelycore.api.inventory.SlotRange;
import com.itmecasey.arcdriller.recipe.AssemblyRecipe;
import com.itmecasey.arcdriller.script.ScriptEvents;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Assembly Table: parts are built from the player's inventory, and chips are fitted to a drill put in the drill
 * slot. The chip slots mirror the drill's augments, so the drill carries them and the table keeps nothing.
 */
public class AssemblyTableMenu extends AbstractContainerMenu {
    /** The augments in chip slot order. */
    public static final List<String> AUGMENTS = List.of("speed", "capacity", "efficiency", "fortune", "width", "height",
            "depth", "range", "silk_touch", "auto_smelt");
    /** Where each chip slot sits on the Upgrade tab, in the same order. */
    private static final int[][] CHIP_AT = {{20, 42}, {20, 62}, {20, 82}, {20, 102}, {140, 42}, {140, 62}, {140, 82},
            {140, 102}, {50, 112}, {110, 112}};
    public static final int DRILL_SLOT = 0;
    /** The button number of Eject. */
    public static final int EJECT = 1;
    public static final int FIRST_CHIP = 1;
    private static final int FIRST_INVENTORY = 1 + 10;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 150;

    private final ContainerLevelAccess access;
    private final Player owner;
    private final Table table = new Table();
    /** Which tab the client shows; the server does not care. */
    private boolean upgrading;

    public AssemblyTableMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public AssemblyTableMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(Menus.TABLE.type(), id);
        this.access = access;
        owner = inventory.player;
        addSlot(new Slot(table, DRILL_SLOT, 80, 112) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ArcDrillItem;
            }

            @Override
            public boolean isActive() {
                return upgrading;
            }
        });
        for (int i = 0; i < AUGMENTS.size(); i++) {
            String augment = AUGMENTS.get(i);
            addSlot(new Slot(table, FIRST_CHIP + i, CHIP_AT[i][0], CHIP_AT[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return fits(stack, augment);
                }

                @Override
                public boolean isActive() {
                    return upgrading;
                }
            });
        }
        addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
    }

    public void showUpgrades(boolean show) {
        upgrading = show;
    }

    public boolean upgrading() {
        return upgrading;
    }

    private boolean fits(ItemStack stack, String augment) {
        if (table.getItem(DRILL_SLOT).isEmpty() || !(stack.getItem() instanceof UpgradeChipItem chip) || !chip.augment().equals(augment)) {
            return false;
        }
        // Silk Touch and Fortune exclude each other
        if (augment.equals("silk_touch")) {
            return table.getItem(FIRST_CHIP + AUGMENTS.indexOf("fortune")).isEmpty();
        }
        return !augment.equals("fortune") || table.getItem(FIRST_CHIP + AUGMENTS.indexOf("silk_touch")).isEmpty();
    }

    /** Builds one recipe from what the player carries. False, and nothing taken, if something is missing. */
    public static boolean build(ServerPlayer player, Identifier id) {
        var holder = player.level().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, id));
        if (holder.isEmpty() || !(holder.get().value() instanceof AssemblyRecipe recipe)) {
            return false;
        }
        List<ItemStack> carried = player.getInventory().getNonEquipmentItems();
        int[] plan = recipe.plan(new AssemblyInput(carried));
        if (plan == null) {
            return false;
        }
        for (int slot = 0; slot < plan.length; slot++) {
            carried.get(slot).shrink(plan[slot]);
        }
        player.getInventory().placeItemBackInInventory(recipe.result().create(), Prediction.SERVER_ONLY);
        player.containerMenu.broadcastChanges();
        if (ScriptEvents.heard("built")) {
            fire("built", player, player.blockPosition(), id.toString(), recipe.result().create().getCount());
        }
        return true;
    }

    public void requestBuild(ServerPlayer player, Identifier recipe) {
        if (stillValid(player) && build(player, recipe)) {
            playWork();
        }
    }

    private static void fire(String name, Player player, BlockPos pos, String subject, int count) {
        ScriptEvents.fire(new ScriptEvents.Event(name, player.getName().getString(), player.level().dimension().identifier().toString(),
                pos.getX(), pos.getY(), pos.getZ(), subject, count, List.of()));
    }

    private void playWork() {
        access.execute((level, pos) -> level.playSound(null, pos, ModContent.TABLE_WORK, SoundSource.BLOCKS, 0.8F, 1.0F));
    }

    /** Eject: the drill, with its chips fitted, goes back to the player. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        ItemStack drill = table.getItem(DRILL_SLOT);
        if (id != EJECT || drill.isEmpty()) {
            return false;
        }
        // emptying the slot also clears the chip slots, which mirror it
        table.setItem(DRILL_SLOT, ItemStack.EMPTY);
        player.getInventory().placeItemBackInInventory(drill, Prediction.SERVER_ONLY);
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = MenuTransfers.moveBetweenMachineAndPlayer(this::moveItemStackTo, stack, new SlotRange(0, FIRST_INVENTORY),
                new PlayerInventorySlots(new SlotRange(FIRST_INVENTORY, FIRST_INVENTORY + 27),
                        new SlotRange(FIRST_INVENTORY + 27, FIRST_INVENTORY + 36)), index);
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
        return stillValid(access, player, ModContent.TABLE);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) {
            ItemStack drill = table.removeItemNoUpdate(DRILL_SLOT);
            if (!drill.isEmpty()) {
                player.getInventory().placeItemBackInInventory(drill, Prediction.SERVER_ONLY);
            }
        }
    }

    /** The drill and the ten chip slots, kept in step with each other. */
    private final class Table extends SimpleContainer {
        private ItemStack shown = ItemStack.EMPTY;
        private boolean syncing;

        Table() {
            super(1 + 10);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            // only the server moves things between the drill and the slots; the client is sent the result
            if (syncing || owner.level().isClientSide()) {
                return;
            }
            syncing = true;
            ItemStack drill = getItem(DRILL_SLOT);
            if (drill != shown) {
                shown = drill;
                load(drill);
            } else if (!drill.isEmpty()) {
                store(drill);
            }
            syncing = false;
        }

        private void load(ItemStack drill) {
            Map<String, Integer> fitted = drill.getOrDefault(ModContent.AUGMENTS, Map.of());
            for (int i = 0; i < AUGMENTS.size(); i++) {
                int level = drill.isEmpty() ? 0 : fitted.getOrDefault(AUGMENTS.get(i), 0);
                setItem(FIRST_CHIP + i, level > 0
                        ? new ItemStack(ModContent.items().get(AUGMENTS.get(i) + "_upgrade"), level) : ItemStack.EMPTY);
            }
        }

        private void store(ItemStack drill) {
            Map<String, Integer> before = drill.getOrDefault(ModContent.AUGMENTS, Map.of());
            Map<String, Integer> now = new HashMap<>();
            boolean more = false;
            for (int i = 0; i < AUGMENTS.size(); i++) {
                int level = getItem(FIRST_CHIP + i).getCount();
                if (level > 0) {
                    now.put(AUGMENTS.get(i), level);
                    if (level > before.getOrDefault(AUGMENTS.get(i), 0)) {
                        more = true;
                        fire("upgraded", owner, owner.blockPosition(), AUGMENTS.get(i), level);
                    }
                }
            }
            if (now.equals(before)) {
                return;
            }
            if (now.isEmpty()) {
                drill.remove(ModContent.AUGMENTS);
            } else {
                drill.set(ModContent.AUGMENTS, now);
            }
            // a smaller Capacity holds less
            ArcDrillItem.setEnergy(drill, ArcDrillItem.energy(drill));
            if (more) {
                playWork();
            }
        }
    }
}
