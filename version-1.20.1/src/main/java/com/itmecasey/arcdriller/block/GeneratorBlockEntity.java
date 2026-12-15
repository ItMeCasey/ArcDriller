package com.itmecasey.arcdriller.block;

import com.itmecasey.arcdriller.GeneratorRules;
import com.itmecasey.arcdriller.LoaderHooks;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.item.UpgradeChipItem;
import com.itmecasey.arcdriller.menu.GeneratorMenu;
import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/** A fuel slot, three chip slots and the FE made from them. */
public class GeneratorBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int FUEL = 0;
    /** The chip slots, after the fuel, in this order. */
    public static final String[] CHIPS = {"capacity", "speed", "efficiency"};
    public static final int SLOTS = 1 + CHIPS.length;

    private static final int[] FUEL_ONLY = {FUEL};

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** Gives FE out and takes none in. Its size follows the Capacity chips, so it is made again when they change. */
    private BarelyCoreBattery battery = new BarelyCoreBattery(GeneratorRules.capacity(0), 0, GeneratorRules.OUTPUT, this::setChanged);
    /** FE still to come from the piece of fuel that is burning, and what it gave in all. */
    private int pool;
    private int poolTotal;

    /** What the screen shows: numbers past a short are sent as two. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> energy() & 0xFFFF;
                case 1 -> energy() >>> 16;
                case 2 -> capacity() & 0xFFFF;
                case 3 -> capacity() >>> 16;
                case 4 -> rate();
                default -> poolTotal == 0 ? 0 : (int) Math.ceil(pool * 1000.0 / poolTotal);
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 6;
        }
    };

    public GeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.GENERATOR_ENTITY, pos, state);
    }

    /** The battery other blocks reach, sized for the chips fitted now. */
    public BarelyCoreBattery battery() {
        int capacity = capacity();
        if (battery.capacity() != capacity) {
            int kept = Math.min(battery.amount(), capacity);
            battery = new BarelyCoreBattery(capacity, 0, GeneratorRules.OUTPUT, this::setChanged);
            battery.set(kept);
        }
        return battery;
    }

    public int energy() {
        return battery().amount();
    }

    public void setEnergy(int value) {
        battery().set(value);
    }

    /** The level of the chip in a slot, by its place in {@link #CHIPS}. */
    private int level(int chip) {
        return items.get(1 + chip).getCount();
    }

    public int capacity() {
        return GeneratorRules.capacity(level(0));
    }

    public int rate() {
        return GeneratorRules.rate(level(1));
    }

    public boolean burning() {
        return pool > 0;
    }

    /** How long the item would burn in a furnace, 0 if it is no fuel. */
    private int burnTicks(ServerLevel level, ItemStack fuel) {
        return LoaderHooks.burnTime.applyAsInt(fuel);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity generator) {
        generator.tick((ServerLevel) level, pos, state);
    }

    private void tick(ServerLevel level, BlockPos pos, BlockState state) {
        int before = energy();
        ItemStack fuel = items.get(FUEL);
        if (pool == 0 && energy() < capacity() && !fuel.isEmpty()) {
            pool = poolTotal = GeneratorRules.energyFrom(burnTicks(level, fuel), level(2));
            if (pool > 0) {
                ItemStack remainder = fuel.getItem().hasCraftingRemainingItem() ? new ItemStack(fuel.getItem().getCraftingRemainingItem()) : ItemStack.EMPTY;
                fuel.shrink(1);
                if (!remainder.isEmpty()) {
                    if (fuel.isEmpty()) {
                        items.set(FUEL, remainder);
                    } else {
                        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), remainder);
                    }
                }
            }
        }
        int made = Math.min(rate(), Math.min(pool, capacity() - energy()));
        setEnergy(energy() + made);
        pool -= made;
        if (energy() > 0) {
            push(level, pos);
        }
        if (made > 0 || energy() != before) {
            setChanged();
        }
        if (state.getValue(GeneratorBlock.LIT) != made > 0) {
            level.setBlock(pos, state.setValue(GeneratorBlock.LIT, made > 0), 3);
        }
    }

    /** Hands FE to whatever around the generator takes it. */
    private void push(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            int offered = Math.min(energy(), GeneratorRules.OUTPUT);
            if (offered <= 0) {
                return;
            }
            BarelyCoreEnergyStorage target = BarelyCoreTransfers.energy(level, pos.relative(side), side.getOpposite());
            if (target != null) {
                setEnergy(energy() - target.insert(offered, false));
            }
        }
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new GeneratorMenu(id, inventory, this, data);
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = ContainerHelper.removeItem(items, slot, amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(net.minecraft.world.entity.player.Player player) {
        return net.minecraft.world.Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    /** What may sit in a slot: any furnace fuel, or the chip that belongs there. */
    public static boolean fits(Level level, int slot, ItemStack stack) {
        return slot == FUEL ? LoaderHooks.burnTime.applyAsInt(stack) > 0
                : stack.getItem() instanceof UpgradeChipItem chip && chip.augment().equals(CHIPS[slot - 1]);
    }

    // hoppers and pipes reach the fuel only, and can take the empty bucket back

    @Override
    public int[] getSlotsForFace(Direction side) {
        return FUEL_ONLY;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == FUEL && fits(level, slot, stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == FUEL && LoaderHooks.burnTime.applyAsInt(stack) <= 0;
    }

    @Override
    protected void saveAdditional(CompoundTag out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        battery().save(out, "energy");
        out.putInt("pool", pool);
        out.putInt("pool_total", poolTotal);
    }

    @Override
    public void load(CompoundTag input) {
        super.load(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        battery = new BarelyCoreBattery(capacity(), 0, GeneratorRules.OUTPUT, this::setChanged);
        battery.load(input, "energy");
        pool = input.getInt("pool");
        poolTotal = input.getInt("pool_total");
    }
}
