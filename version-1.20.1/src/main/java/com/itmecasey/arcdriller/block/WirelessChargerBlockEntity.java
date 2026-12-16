package com.itmecasey.arcdriller.block;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.WirelessRules;
import com.itmecasey.arcdriller.block.WirelessChargerBlock.Status;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.ArcTool;
import com.itmecasey.arcdriller.item.BatteryPackItem;
import com.itmecasey.arcdriller.item.UpgradeChipItem;
import com.itmecasey.arcdriller.menu.WirelessChargerMenu;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Holds FE and five chips, and feeds the items of every player in range: armor, then weapons, then cells, then the rest. */
public class WirelessChargerBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    /** Set by the client, for the arcs drawn while charging. */
    public static Consumer<WirelessChargerBlockEntity> clientTick = charger -> { };

    /** The chip slots, in this order. */
    public static final String[] CHIPS = {"range", "capacity", "speed", "efficiency", "parallel"};
    public static final int SLOTS = CHIPS.length;

    public static final int ARMOR = 0;
    public static final int WEAPON = 1;
    public static final int CELL = 2;
    public static final int OTHER = 3;

    /** How many items the blacklist holds. */
    public static final int BLACKLIST = 9;
    private static final int[] NO_SLOTS = new int[0];
    /** How long the block keeps showing that it charges after the last FE moved, so it does not blink. */
    private static final int LINGER = 10;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private BarelyCoreBattery battery = new BarelyCoreBattery(WirelessRules.capacity(0), WirelessRules.INPUT, 0, this::setChanged);
    private int charging;
    /** The four kinds of item, first served first. */
    private int[] order = {ARMOR, WEAPON, CELL, OTHER};
    /** Ids of items this charger leaves alone, empty for a free place. */
    private final String[] blacklist = emptyBlacklist();
    private int linger;
    /** Entity ids of the players being charged, sent to clients for the arcs. */
    private int[] targets = new int[0];

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> energy() & 0xFFFF;
                case 1 -> energy() >>> 16;
                case 2 -> capacity() & 0xFFFF;
                case 3 -> capacity() >>> 16;
                case 4 -> rate() & 0xFFFF;
                case 5 -> rate() >>> 16;
                case 6 -> charging;
                case 7 -> range();
                case 8 -> packOrder(order);
                default -> blacklisted(index - 9);
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 9 + BLACKLIST;
        }
    };

    private static String[] emptyBlacklist() {
        String[] empty = new String[BLACKLIST];
        Arrays.fill(empty, "");
        return empty;
    }

    /** The order as one number, two bits a place, for the menu and the save. */
    public static int packOrder(int[] order) {
        int packed = 0;
        for (int i = 0; i < order.length; i++) {
            packed |= order[i] << i * 2;
        }
        return packed;
    }

    /** The order in a packed number, or the default one if the number is not an order. */
    public static int[] unpackOrder(int packed) {
        int[] order = new int[4];
        int seen = 0;
        for (int i = 0; i < 4; i++) {
            order[i] = packed >> i * 2 & 3;
            seen |= 1 << order[i];
        }
        return seen == 15 ? order : new int[] {ARMOR, WEAPON, CELL, OTHER};
    }

    public int[] order() {
        return order.clone();
    }

    /** Swaps the kind at a place with the one {@code by} places further down. */
    public void movePriority(int place, int by) {
        int other = place + by;
        if (place < 0 || place >= order.length || other < 0 || other >= order.length) {
            return;
        }
        int kind = order[place];
        order[place] = order[other];
        order[other] = kind;
        setChanged();
    }

    public void setBlacklisted(int place, ItemStack stack) {
        if (place < 0 || place >= BLACKLIST) {
            return;
        }
        blacklist[place] = stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        setChanged();
    }

    /** The blacklisted item at a place as its registry number plus one, 0 for none. */
    private int blacklisted(int place) {
        if (blacklist[place].isEmpty()) {
            return 0;
        }
        ResourceLocation id = ResourceLocation.tryParse(blacklist[place]);
        return id == null || !BuiltInRegistries.ITEM.containsKey(id) ? 0 : BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.get(id)) + 1;
    }

    private boolean refused(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        for (String entry : blacklist) {
            if (entry.equals(id)) {
                return true;
            }
        }
        return false;
    }

    private int place(int kind) {
        for (int i = 0; i < order.length; i++) {
            if (order[i] == kind) {
                return i;
            }
        }
        return order.length;
    }

    public WirelessChargerBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.WIRELESS_ENTITY, pos, state);
    }

    /** The battery other blocks fill, sized for the chips fitted now. */
    public BarelyCoreBattery battery() {
        int capacity = capacity();
        if (battery.capacity() != capacity) {
            int kept = Math.min(battery.amount(), capacity);
            battery = new BarelyCoreBattery(capacity, WirelessRules.INPUT, 0, this::setChanged);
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

    private int level(int chip) {
        return items.get(chip).getCount();
    }

    public int range() {
        return WirelessRules.range(level(0));
    }

    public int capacity() {
        return WirelessRules.capacity(level(1));
    }

    public int rate() {
        return WirelessRules.rate(level(2));
    }

    public int parallel() {
        return WirelessRules.parallel(level(4));
    }

    public int[] targets() {
        return targets;
    }

    /** One item that could take FE, with its place in the queue. */
    private record Candidate(int rank, IntUnaryOperator room, IntUnaryOperator insert) {
    }

    /** Where an item stands in the queue. */
    public static int rank(ItemStack stack) {
        if (stack.getItem() instanceof BatteryPackItem) {
            return CELL;
        }
        var item = stack.getItem();
        if (item instanceof net.minecraft.world.item.Equipable worn && worn.getEquipmentSlot().getType() == EquipmentSlot.Type.ARMOR) {
            return ARMOR;
        }
        boolean weapon = item instanceof ArcTool || item instanceof net.minecraft.world.item.SwordItem || item instanceof net.minecraft.world.item.AxeItem
                || item instanceof net.minecraft.world.item.TridentItem || item instanceof net.minecraft.world.item.ProjectileWeaponItem;
        return weapon ? WEAPON : OTHER;
    }

    private static boolean ours(ItemStack stack) {
        return stack.getItem() instanceof ArcTool || stack.getItem() instanceof BatteryPackItem;
    }

    private void add(List<Candidate> queue, ItemStack stack) {
        if (ours(stack) && stack.getCount() == 1 && !refused(stack)) {
            int room = ArcDrillItem.capacity(stack) - ArcDrillItem.energy(stack);
            if (room > 0) {
                queue.add(new Candidate(rank(stack), max -> Math.min(max, room), amount -> {
                    ArcDrillItem.setEnergy(stack, ArcDrillItem.energy(stack) + amount);
                    return amount;
                }));
            }
        }
    }

    /** Barely Core reaches another mod's energy only through a player's hand, so those charge while held. */
    private void addHeld(List<Candidate> queue, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() || ours(stack) || refused(stack)) {
            return;
        }
        var storage = BarelyCoreTransfers.energy(player, hand);
        if (storage != null && storage.insert(1, true) > 0) {
            queue.add(new Candidate(rank(stack), max -> storage.insert(max, true), amount -> storage.insert(amount, false)));
        }
    }

    /** Charges one player's items for a tick and returns how many took FE. */
    public int charge(Player player) {
        List<Candidate> queue = new ArrayList<>();
        // worn armor first; the sort below is stable, so it stays ahead of armor in the bags
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            add(queue, player.getItemBySlot(slot));
        }
        for (ItemStack stack : player.getInventory().items) {
            add(queue, stack);
        }
        add(queue, player.getItemBySlot(EquipmentSlot.OFFHAND));
        addHeld(queue, player, InteractionHand.MAIN_HAND);
        addHeld(queue, player, InteractionHand.OFF_HAND);
        queue.sort(Comparator.comparingInt((Candidate candidate) -> place(candidate.rank())));
        int served = 0;
        for (Candidate candidate : queue) {
            if (served >= parallel()) {
                break;
            }
            int offered = Math.min(rate(), WirelessRules.affordable(energy(), level(3)));
            if (offered <= 0) {
                break;
            }
            int wanted = candidate.room().applyAsInt(offered);
            int given = wanted > 0 ? candidate.insert().applyAsInt(wanted) : 0;
            if (given > 0) {
                setEnergy(Math.max(0, energy() - WirelessRules.cost(given, level(3))));
                served++;
            }
        }
        return served;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WirelessChargerBlockEntity charger) {
        int served = 0;
        List<Integer> reached = new ArrayList<>();
        if (charger.energy() > 0) {
            double range = charger.range();
            for (Player player : level.players()) {
                if (player.isSpectator() || !player.isAlive()
                        || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > range * range) {
                    continue;
                }
                int count = charger.charge(player);
                if (count > 0) {
                    served += count;
                    reached.add(player.getId());
                }
            }
        }
        charger.charging = served;
        charger.linger = served > 0 ? LINGER : Math.max(0, charger.linger - 1);
        if (served > 0) {
            charger.setChanged();
        }
        int[] now = reached.stream().mapToInt(Integer::intValue).toArray();
        if (!Arrays.equals(now, charger.targets)) {
            charger.targets = now;
            level.sendBlockUpdated(pos, state, state, 2);
        }
        int energy = charger.energy();
        Status status = charger.linger > 0 ? Status.CHARGING : energy > 0 ? Status.IDLE : Status.NO_POWER;
        int bars = energy == 0 ? 0 : (int) Math.ceil(energy * 4.0 / charger.capacity());
        BlockState wanted = state.setValue(WirelessChargerBlock.STATUS, status).setValue(WirelessChargerBlock.CHARGE, bars);
        if (wanted != state) {
            level.setBlock(pos, wanted, 3);
        }
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag() {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putIntArray("targets", targets);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new WirelessChargerMenu(id, inventory, this, data);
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

    public static boolean fits(int slot, ItemStack stack) {
        return stack.getItem() instanceof UpgradeChipItem chip && chip.augment().equals(CHIPS[slot]);
    }

    // the slots hold chips only, which hoppers and pipes leave alone

    @Override
    public int[] getSlotsForFace(Direction side) {
        return NO_SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        battery().save(out, "energy");
        out.putInt("order", packOrder(order));
        out.putString("blacklist", String.join(";", blacklist));
    }

    @Override
    public void load(net.minecraft.nbt.CompoundTag input) {
        super.load(input);
        targets = input.getIntArray("targets");
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        battery = new BarelyCoreBattery(capacity(), WirelessRules.INPUT, 0, this::setChanged);
        battery.load(input, "energy");
        order = unpackOrder(input.contains("order") ? input.getInt("order") : packOrder(new int[] {ARMOR, WEAPON, CELL, OTHER}));
        String[] saved = input.getString("blacklist").split(";", -1);
        for (int i = 0; i < BLACKLIST; i++) {
            blacklist[i] = i < saved.length ? saved[i] : "";
        }
    }
}
