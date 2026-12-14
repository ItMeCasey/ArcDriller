package com.itmecasey.arcdriller.block;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.BatteryPackItem;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Holds FE and the docked drill or battery pack, and moves energy from one into the other. */
public class ChargingStationBlockEntity extends BlockEntity {
    /** Set by the client, for the sound while charging. */
    public static Consumer<ChargingStationBlockEntity> clientTick = station -> { };

    private int energy;
    private ItemStack drill = ItemStack.EMPTY;

    public ChargingStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.STATION_ENTITY, pos, state);
    }

    public int energy() {
        return energy;
    }

    public void setEnergy(int value) {
        energy = Math.clamp(value, 0, DrillRules.STATION_CAPACITY);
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
        int moved = DrillRules.chargeAmount(station.energy, ArcDrillItem.energy(station.drill),
                ArcDrillItem.capacity(station.drill));
        if (moved > 0) {
            station.energy -= moved;
            ArcDrillItem.setEnergy(station.drill, ArcDrillItem.energy(station.drill) + moved);
            station.setChanged();
        }
        station.refresh(moved > 0);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !drill.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), drill);
            drill = ItemStack.EMPTY;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("energy", energy);
        if (!drill.isEmpty()) {
            output.store("drill", ItemStack.CODEC, drill);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        setEnergy(input.getIntOr("energy", 0));
        drill = input.read("drill", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }
}
