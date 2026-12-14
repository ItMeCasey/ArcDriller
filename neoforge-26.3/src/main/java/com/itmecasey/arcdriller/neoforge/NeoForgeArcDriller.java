package com.itmecasey.arcdriller.neoforge;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.item.DrillMining;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** NeoForge entry point: registration, energy capabilities and the block break check. */
@Mod(ModContent.MODID)
public final class NeoForgeArcDriller {
    public NeoForgeArcDriller(IEventBus modBus) {
        modBus.addListener(NeoForgeArcDriller::register);
        modBus.addListener(NeoForgeArcDriller::capabilities);
        DrillMining.permission = (level, player, pos, state) ->
                !CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state).isCanceled();
        devTools();
    }

    /** Runs the server self test when the build has it (-PdevTools) and it was asked for. */
    private static void devTools() {
        if (!Boolean.getBoolean("arcdriller.selftest")) {
            return;
        }
        try {
            Class.forName("com.itmecasey.arcdriller.dev.SelfTest").getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("arcdriller.selftest is set but the build has no self test; add -PdevTools", e);
        }
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> helper.register(ModContent.id("energy"), ModContent.ENERGY));
        event.register(Registries.BLOCK, helper -> helper.register(ModContent.id("charging_station"), ModContent.STATION));
        event.register(Registries.ITEM, helper -> ModContent.items().forEach((name, item) -> helper.register(ModContent.id(name), item)));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> helper.register(ModContent.id("charging_station"), ModContent.STATION_ENTITY));
        event.register(Registries.CREATIVE_MODE_TAB, helper -> helper.register(ModContent.id("main"), ModContent.creativeTab()));
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModContent.STATION_ENTITY, (station, side) -> new StationInput(station));
        event.registerItem(Capabilities.Energy.ITEM,
                (stack, access) -> new ItemAccessEnergyHandler(access, ModContent.ENERGY, DrillRules.DRILL_CAPACITY, DrillRules.CHARGE_RATE, 0),
                ModContent.DRILL);
    }

    /** The station as cables see it: energy goes in, none comes out. */
    private static final class StationInput extends SnapshotJournal<Integer> implements EnergyHandler {
        private final ChargingStationBlockEntity station;

        StationInput(ChargingStationBlockEntity station) {
            this.station = station;
        }

        @Override
        protected Integer createSnapshot() {
            return station.energy();
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            station.setEnergy(snapshot);
        }

        @Override
        protected void onRootCommit(Integer original) {
            station.setChanged();
        }

        @Override
        public long getAmountAsLong() {
            return station.energy();
        }

        @Override
        public long getCapacityAsLong() {
            return DrillRules.STATION_CAPACITY;
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            int taken = Math.max(0, Math.min(amount, Math.min(DrillRules.STATION_INPUT, DrillRules.STATION_CAPACITY - station.energy())));
            if (taken > 0) {
                updateSnapshots(transaction);
                station.setEnergy(station.energy() + taken);
            }
            return taken;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            return 0;
        }
    }
}
