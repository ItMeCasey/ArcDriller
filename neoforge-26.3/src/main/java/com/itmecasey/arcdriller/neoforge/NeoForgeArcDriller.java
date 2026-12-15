package com.itmecasey.arcdriller.neoforge;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arcdriller.GeneratorRules;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.block.GeneratorBlockEntity;
import com.itmecasey.arcdriller.client.ReturningItems;
import com.itmecasey.arcdriller.compat.AssemblyPages;
import com.itmecasey.arcdriller.compat.ScriptReads;
import com.itmecasey.arcdriller.script.ArcApi;
import com.itmecasey.arcdriller.script.KubeJsBridge;
import com.itmecasey.arcdriller.script.ModJsBridge;
import com.itmecasey.arcdriller.item.BatteryPackItem;
import com.itmecasey.arcdriller.item.DrillMining;
import com.itmecasey.arcdriller.menu.AssemblyTableMenu;
import com.itmecasey.arcdriller.net.BuildPayload;
import com.itmecasey.arcdriller.net.HarvestPayload;
import com.itmecasey.arcdriller.recipe.AssemblyRecipe;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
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
        modBus.addListener(NeoForgeArcDriller::payloads);
        GeneratorBlockEntity.output = NeoForgeArcDriller::push;
        DrillMining.harvest = (player, pos, drops, blocks) ->
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HarvestPayload(player.getId(), pos, drops, blocks));
        // the server sends the assembly recipes, so that recipe viewers (and later the table) have them on the client
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(ModContent.ASSEMBLY));
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            modBus.addListener(ArcScreens::register);
            NeoForge.EVENT_BUS.addListener((RecipesReceivedEvent event) -> AssemblyPages.set(event.getRecipeMap()
                    .byType(ModContent.ASSEMBLY).stream()
                    .map(holder -> Map.entry(holder.id().identifier(), holder.value())).toList()));
        }
        // optional scripting: the ArcDriller global for ModJS, and a helper script for KubeJS
        ModJsBridge.install();
        KubeJsBridge.install(FMLPaths.GAMEDIR.get());
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> ArcApi.read(new ScriptReads(event.getServer())));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> ArcApi.read(null));
        devTools();
    }

    /** Starts the dev checks when the build has them (-PdevTools) and they were asked for. */
    private static void devTools() {
        if (Boolean.getBoolean("arcdriller.selftest")) {
            installDev("SelfTest");
        }
        if (FMLEnvironment.getDist() == Dist.CLIENT && System.getenv("ARCDRILLER_SHOTS") != null) {
            installDev("ShotTour");
        }
        if (FMLEnvironment.getDist() == Dist.CLIENT && System.getenv("ARCDRILLER_PLAY") != null) {
            installDev("PlayWorld");
        }
        if (FMLEnvironment.getDist() == Dist.CLIENT && System.getenv("ARCDRILLER_VIEWER") != null) {
            installDev("PlayWorld");
            installDev("ui".equals(System.getenv("ARCDRILLER_VIEWER")) ? "ScreenShot" : "ViewerShot");
        }
    }

    private static void installDev(String name) {
        try {
            Class.forName("com.itmecasey.arcdriller.dev." + name).getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("The build has no " + name + "; add -PdevTools", e);
        }
    }

    /** The generator fills whatever around it takes energy. */
    private static void push(ServerLevel level, BlockPos pos, GeneratorBlockEntity generator) {
        for (Direction side : Direction.values()) {
            int offered = Math.min(generator.energy(), GeneratorRules.OUTPUT);
            if (offered <= 0) {
                return;
            }
            EnergyHandler target = level.getCapability(Capabilities.Energy.BLOCK, pos.relative(side), side.getOpposite());
            if (target != null) {
                try (Transaction transaction = Transaction.openRoot()) {
                    generator.setEnergy(generator.energy() - target.insert(offered, transaction));
                    transaction.commit();
                }
            }
        }
    }

    private static void payloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(HarvestPayload.TYPE, HarvestPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> ReturningItems.add(payload)));
        event.registrar("1").playToServer(BuildPayload.TYPE, BuildPayload.CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof AssemblyTableMenu table) {
                table.requestBuild(player, payload.recipe());
            }
        }));
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> helper.register(ModContent.id("energy"), ModContent.ENERGY));
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> helper.register(ModContent.id("augments"), ModContent.AUGMENTS));
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> helper.register(ModContent.id("settings"), ModContent.SETTINGS));
        event.register(Registries.MENU, helper -> {
            helper.register(ModContent.id("assembly_table"), ModContent.TABLE_MENU);
            helper.register(ModContent.id("drill_settings"), ModContent.SETTINGS_MENU);
            helper.register(ModContent.id("generator"), ModContent.GENERATOR_MENU);
        });
        event.register(Registries.SOUND_EVENT, helper -> ModContent.sounds().forEach((name, sound) -> helper.register(ModContent.id(name), sound)));
        event.register(Registries.BLOCK, helper -> {
            helper.register(ModContent.id("charging_station"), ModContent.STATION);
            helper.register(ModContent.id("assembly_table"), ModContent.TABLE);
            helper.register(ModContent.id("generator"), ModContent.GENERATOR);
        });
        event.register(Registries.ITEM, helper -> ModContent.items().forEach((name, item) -> helper.register(ModContent.id(name), item)));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> helper.register(ModContent.id("charging_station"), ModContent.STATION_ENTITY));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> helper.register(ModContent.id("generator"), ModContent.GENERATOR_ENTITY));
        event.register(Registries.RECIPE_TYPE, helper -> helper.register(ModContent.id("assembly"), ModContent.ASSEMBLY));
        event.register(Registries.RECIPE_SERIALIZER, helper -> helper.register(ModContent.id("assembly"), AssemblyRecipe.SERIALIZER));
        event.register(Registries.CREATIVE_MODE_TAB, helper -> helper.register(ModContent.id("main"), ModContent.creativeTab()));
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModContent.STATION_ENTITY, (station, side) -> new StationInput(station));
        event.registerItem(Capabilities.Energy.ITEM,
                (stack, access) -> new ItemAccessEnergyHandler(access, ModContent.ENERGY,
                        new Upgrades(access.getResource().getOrDefault(ModContent.AUGMENTS, Map.of())).capacity(), DrillRules.CHARGE_RATE, 0),
                ModContent.DRILL);
        // the generator only gives energy; hoppers and pipes reach its fuel
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModContent.GENERATOR_ENTITY, (generator, side) -> new GeneratorOutput(generator));
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModContent.GENERATOR_ENTITY,
                (generator, side) -> new WorldlyContainerWrapper(generator, side));
        // a battery pack can also give its energy back to other mods' machines
        for (BatteryPackItem battery : ModContent.BATTERIES) {
            event.registerItem(Capabilities.Energy.ITEM,
                    (stack, access) -> new ItemAccessEnergyHandler(access, ModContent.ENERGY, battery.capacity(),
                            DrillRules.BATTERY_RATE, DrillRules.BATTERY_RATE),
                    battery);
        }
    }

    /** The generator as cables see it: energy comes out, none goes in. */
    private static final class GeneratorOutput extends SnapshotJournal<Integer> implements EnergyHandler {
        private final GeneratorBlockEntity generator;

        GeneratorOutput(GeneratorBlockEntity generator) {
            this.generator = generator;
        }

        @Override
        protected Integer createSnapshot() {
            return generator.energy();
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            generator.setEnergy(snapshot);
        }

        @Override
        protected void onRootCommit(Integer original) {
            generator.setChanged();
        }

        @Override
        public long getAmountAsLong() {
            return generator.energy();
        }

        @Override
        public long getCapacityAsLong() {
            return generator.capacity();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            int given = Math.max(0, Math.min(amount, Math.min(GeneratorRules.OUTPUT, generator.energy())));
            if (given > 0) {
                updateSnapshots(transaction);
                generator.setEnergy(generator.energy() - given);
            }
            return given;
        }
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
