package com.itmecasey.arcdriller.block;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.BatteryPackItem;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/** Holds FE and the docked drill or battery pack, and moves energy from one into the other. */
public class ChargingStationBlockEntity extends BlockEntity {
    /** Set by the client, for the sound while charging. */
    public static Consumer<ChargingStationBlockEntity> clientTick = station -> { };

    /** Takes FE in, up to the station's rate, and gives none out; other mods reach it through Barely Core. */
    private final BarelyCoreBattery battery = new BarelyCoreBattery(DrillRules.STATION_CAPACITY, DrillRules.STATION_INPUT, 0, this::setChanged);
    private ItemStack drill = ItemStack.EMPTY;

    public ChargingStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.STATION_ENTITY, pos, state);
    }

    public BarelyCoreBattery battery() {
        return battery;
    }

    public int energy() {
        return battery.amount();
    }

    public void setEnergy(int value) {
        battery.set(value);
    }

    /** What is in the cradle: a drill or a battery pack. */
    public ItemStack drill() {
        return drill;
    }

    public void dock(ItemStack stack) {
        drill = stack;
        changed();
    }

    public ItemStack undock() {
        ItemStack stack = drill;
        drill = ItemStack.EMPTY;
        changed();
        return stack;
    }

    private void changed() {
        setChanged();
        refresh(false);
        // the block state may not change when one tool replaces another, so tell clients what is docked
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Puts what the dock shows (drill, gauge, lamps and arcs) into the block state, which clients already receive. */
    private void refresh(boolean charging) {
        if (level == null) {
            return;
        }
        BlockState now = getBlockState();
        int battery = drill.getItem() instanceof BatteryPackItem pack ? pack.tier() : 0;
        BlockState wanted = now.setValue(ChargingStationBlock.DOCKED, !drill.isEmpty() && battery == 0)
                .setValue(ChargingStationBlock.BATTERY, battery)
                .setValue(ChargingStationBlock.CHARGE, drill.isEmpty() ? 0 : DrillRules.gauge(ArcDrillItem.energy(drill), ArcDrillItem.capacity(drill)))
                .setValue(ChargingStationBlock.CHARGING, charging);
        if (wanted != now) {
            level.setBlock(worldPosition, wanted, 3);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChargingStationBlockEntity station) {
        if (station.drill.isEmpty()) {
            return;
        }
        int moved = DrillRules.chargeAmount(station.energy(), ArcDrillItem.energy(station.drill),
                ArcDrillItem.capacity(station.drill));
        if (moved > 0) {
            station.battery.set(station.energy() - moved);
            ArcDrillItem.setEnergy(station.drill, ArcDrillItem.energy(station.drill) + moved);
            station.setChanged();
        }
        station.refresh(moved > 0);
    }

    /** Clients get what is docked, so the dock can show the tool that is in it. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    /** Drops the docked drill when the block goes. */
    public void dropDrill(BlockPos pos) {
        if (level != null && !drill.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), drill);
            drill = ItemStack.EMPTY;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag output, HolderLookup.Provider registries) {
        super.saveAdditional(output, registries);
        battery.save(output, "energy");
        if (!drill.isEmpty()) {
            output.put("drill", drill.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag input, HolderLookup.Provider registries) {
        super.loadAdditional(input, registries);
        battery.load(input, "energy");
        drill = input.contains("drill") ? ItemStack.parse(registries, input.getCompound("drill")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
    }
}
