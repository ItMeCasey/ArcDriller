package com.itmecasey.arcdriller.dev;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.ChargingStationBlock;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.DrillMining;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Headless server check, run once at server start. Ends with {@code SELFTEST DONE failures=N} and stops the server. */
public final class SelfTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("ArcDriller");
    private static int failures;
    private static BlockPos protectedPos;

    private SelfTest() {
    }

    public static void install() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> {
            try {
                run(e.getServer());
            } catch (RuntimeException ex) {
                LOGGER.error("self test crashed", ex);
                check("no_crash", false);
            }
            LOGGER.info("SELFTEST DONE failures={}", failures);
            e.getServer().halt(false);
        });
        NeoForge.EVENT_BUS.addListener((BreakBlockEvent e) -> {
            if (e.getPos().equals(protectedPos)) {
                e.setCanceled(true);
            }
        });
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        LOGGER.info("SELFTEST {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static void run(MinecraftServer server) {
        ServerLevel level = server.overworld();
        BlockPos base = level.getRespawnData().pos().atY(200);
        level.getChunk(base);
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        player.setPos(base.getX() + 0.5, base.getY(), base.getZ() - 3.5);
        player.getInventory().clearContent();

        for (String name : new String[] {"arc_drill", "charging_station", "assembly_table", "copper_coil", "quartz_lens", "insulated_casing",
                "arc_exciter", "flux_resonator", "capacitor_bank_cell", "singularity_lens", "cryo_coil"}) {
            check("recipe_" + name, server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, ModContent.id(name))).isPresent());
        }

        BlockPos stationPos = base.offset(4, 0, 0);
        level.setBlock(stationPos, ModContent.STATION.defaultBlockState(), 3);
        ChargingStationBlockEntity station = (ChargingStationBlockEntity) level.getBlockEntity(stationPos);
        EnergyHandler input = level.getCapability(Capabilities.Energy.BLOCK, stationPos, null);
        try (Transaction transaction = Transaction.openRoot()) {
            input.insert(100_000, transaction);
        }
        check("station_rollback", station.energy() == 0);
        try (Transaction transaction = Transaction.openRoot()) {
            check("station_input_limit", input.insert(100_000, transaction) == DrillRules.STATION_INPUT);
            transaction.commit();
        }

        station.dock(new ItemStack(ModContent.DRILL));
        check("docked_state", level.getBlockState(stationPos).getValue(ChargingStationBlock.DOCKED));
        for (int i = 0; i < 10; i++) {
            ChargingStationBlockEntity.serverTick(level, stationPos, level.getBlockState(stationPos), station);
        }
        check("station_charges_drill", ArcDrillItem.energy(station.drill()) == DrillRules.STATION_INPUT && station.energy() == 0);
        BlockState charged = level.getBlockState(stationPos);
        check("gauge_state", charged.getValue(ChargingStationBlock.CHARGE) == DrillRules.gauge(DrillRules.STATION_INPUT));
        ItemStack drill = station.undock();
        check("undock", !drill.isEmpty() && !level.getBlockState(stationPos).getValue(ChargingStationBlock.DOCKED));

        station.dock(drill.copy());
        level.destroyBlock(stationPos, false);
        check("broken_station_drops_drill", level.getEntitiesOfClass(ItemEntity.class, new AABB(stationPos).inflate(2),
                item -> item.getItem().is(ModContent.DRILL)).size() == 1);

        ArcDrillItem.setEnergy(drill, DrillRules.FE_PER_BLOCK);
        BlockPos stone = base;
        level.setBlock(stone, Blocks.STONE.defaultBlockState(), 3);
        int ticks = DrillRules.breakTicks(Blocks.STONE.defaultBlockState().getDestroySpeed(level, stone));
        boolean early = false;
        for (int i = 0; i < ticks - 1; i++) {
            early |= DrillMining.mine(player, drill, stone);
        }
        check("break_takes_time", !early && level.getBlockState(stone).is(Blocks.STONE));
        check("breaks_stone", DrillMining.mine(player, drill, stone) && level.getBlockState(stone).isAir());
        check("drops_to_inventory", player.getInventory().countItem(Items.COBBLESTONE) == 1);
        check("uses_energy", ArcDrillItem.energy(drill) == 0);
        check("empty_drill_does_nothing", !drillFor(player, drill, stone, Blocks.STONE, 0));
        check("bedrock_stays", !drillFor(player, drill, stone, Blocks.BEDROCK, DrillRules.DRILL_CAPACITY));
        check("chest_stays", !drillFor(player, drill, stone, Blocks.CHEST, DrillRules.DRILL_CAPACITY));
        protectedPos = stone;
        check("protected_block_stays", !drillFor(player, drill, stone, Blocks.STONE, DrillRules.DRILL_CAPACITY));
        protectedPos = null;
        level.setBlock(stone, Blocks.AIR.defaultBlockState(), 3);
    }

    /** Places a block and drills it for longer than any block takes. True if it broke. */
    private static boolean drillFor(ServerPlayer player, ItemStack drill, BlockPos pos, Block block, int energy) {
        player.level().setBlock(pos, block.defaultBlockState(), 3);
        ArcDrillItem.setEnergy(drill, energy);
        boolean broke = false;
        for (int i = 0; i < 50; i++) {
            broke |= DrillMining.mine(player, drill, pos);
        }
        return broke || !player.level().getBlockState(pos).is(block);
    }
}
