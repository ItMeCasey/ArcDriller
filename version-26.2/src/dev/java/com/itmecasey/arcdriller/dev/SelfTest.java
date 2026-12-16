package com.itmecasey.arcdriller.dev;

import com.itmecasey.arcdriller.WirelessRules;
import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.arcdriller.GeneratorRules;
import com.itmecasey.arcdriller.block.GeneratorBlock;
import com.itmecasey.arcdriller.block.GeneratorBlockEntity;
import net.minecraft.world.item.crafting.RecipeHolder;
import com.itmecasey.arcdriller.compat.DockLines;
import com.itmecasey.arcdriller.recipe.AssemblyRecipe;
import com.itmecasey.arcdriller.recipe.AssemblyInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.Item;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.List;
import java.util.ArrayList;
import com.itmecasey.arcdriller.DrillRules;
import net.minecraft.world.inventory.ContainerLevelAccess;
import com.itmecasey.arcdriller.menu.AssemblyTableMenu;
import com.itmecasey.arcdriller.DrillSettings;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.ChargingStationBlock;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.DrillMining;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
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
        BarelyCoreEvents.serverStarted(server -> {
            try {
                run(server);
            } catch (RuntimeException ex) {
                LOGGER.error("self test crashed", ex);
                check("no_crash", false);
            }
            LOGGER.info("SELFTEST DONE failures={}", failures);
            server.halt(false);
        });
        // stands in for a protection mod: the drill asks this before every block it breaks
        DrillMining.Permission real = DrillMining.permission;
        DrillMining.permission = (level, player, pos, state) -> !pos.equals(protectedPos) && real.canBreak(level, player, pos, state);
    }

    private static ServerPlayer fake;

    /** A player that is never added to the world, the same on every loader; its connection just collects packets. */
    private static ServerPlayer fakePlayer(ServerLevel level) {
        if (fake == null) {
            var profile = new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("arcdriller-selftest".getBytes()), "ArcDrillerTest");
            fake = new ServerPlayer(level.getServer(), level, profile, net.minecraft.server.level.ClientInformation.createDefault());
            fake.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(level.getServer(),
                    new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), fake,
                    net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false));
        }
        fake.gameMode.changeGameModeForPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        return fake;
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
        ServerPlayer player = fakePlayer(level);
        player.setPos(base.getX() + 0.5, base.getY(), base.getZ() - 3.5);
        player.getInventory().clearContent();

        for (String name : new String[] {"charging_station", "assembly_table", "battery_pack"}) {
            check("recipe_" + name, server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, ModContent.id(name))).isPresent());
        }
        check("drill_only_from_the_table", server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, ModContent.id("arc_drill"))).isEmpty());

        BlockPos stationPos = base.offset(4, 0, 0);
        level.setBlock(stationPos, ModContent.STATION.defaultBlockState(), 3);
        ChargingStationBlockEntity station = (ChargingStationBlockEntity) level.getBlockEntity(stationPos);
        BarelyCoreEnergyStorage input = BarelyCoreTransfers.energy(level, stationPos, null);
        input.insert(100_000, true);
        check("station_rollback", station.energy() == 0);
        check("station_input_limit", input.insert(100_000, false) == DrillRules.STATION_INPUT);

        station.dock(new ItemStack(ModContent.DRILL));
        check("docked_state", level.getBlockState(stationPos).getValue(ChargingStationBlock.DOCKED));
        for (int i = 0; i < 10; i++) {
            ChargingStationBlockEntity.serverTick(level, stationPos, level.getBlockState(stationPos), station);
        }
        check("station_charges_drill", ArcDrillItem.energy(station.drill()) == DrillRules.STATION_INPUT && station.energy() == 0);
        BlockState charged = level.getBlockState(stationPos);
        check("gauge_state", charged.getValue(ChargingStationBlock.CHARGE) == DrillRules.gauge(DrillRules.STATION_INPUT, DrillRules.DRILL_CAPACITY));
        check("dock_info_lines", DockLines.lines(station).size() == 1);
        ItemStack drill = station.undock();
        check("empty_dock_no_lines", DockLines.lines(station).isEmpty());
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
        upgrades(level, player, base.offset(0, 0, 8));
        assemblyRecipes(level);
        battery(level, player, base.offset(0, 0, 8), stationPos);
        table(level, player, base.offset(-4, 0, 0));
        settings(level, player, base.offset(0, 0, 8));
        generator(level, base.offset(8, 0, 0));
        wireless(level, player, base.offset(12, 0, 0));
        check("names_match_content", new java.util.HashSet<>(com.itmecasey.arcdriller.Names.ITEMS).equals(ModContent.items().keySet())
                && new java.util.HashSet<>(com.itmecasey.arcdriller.Names.SOUNDS).equals(ModContent.sounds().keySet()));
        String probe = ModJsProbe.run();
        if (probe != null) {
            LOGGER.info("ModJS probe: {}", probe.isEmpty() ? "ok" : probe);
            check("modjs_global", probe.isEmpty());
        }
        // when the run has the check script (scripts/modjs_check.js), it added one recipe and removed one
        if (java.nio.file.Files.exists(server.getServerDirectory().resolve("modjs/server_scripts/arcdriller_check.js"))) {
            check("modjs_recipe_added", server.getRecipeManager()
                    .byKey(ResourceKey.create(Registries.RECIPE, net.minecraft.resources.Identifier.parse("arctest:dirt"))).isPresent());
            check("modjs_recipe_removed", server.getRecipeManager()
                    .byKey(ResourceKey.create(Registries.RECIPE, ModContent.id("assembly/trigger_assembly"))).isEmpty());
        }
    }

    private static ItemStack chips(String augment, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(ModContent.id(augment + "_upgrade")), count);
    }

    /** Building from the inventory, and fitting and removing chips through the table's slots. */
    private static void table(ServerLevel level, ServerPlayer player, BlockPos pos) {
        level.setBlock(pos, ModContent.TABLE.defaultBlockState(), 3);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() - 1.5);
        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(Items.COPPER_INGOT, 10));
        Identifier coil = ModContent.id("assembly/copper_coil");
        check("build_needs_everything", !AssemblyTableMenu.build(player, coil) && player.getInventory().countItem(Items.COPPER_INGOT) == 10);
        player.getInventory().setItem(1, new ItemStack(Items.IRON_INGOT, 1));
        check("build_takes_and_gives", AssemblyTableMenu.build(player, coil) && player.getInventory().countItem(Items.COPPER_INGOT) == 2
                && player.getInventory().countItem(Items.IRON_INGOT) == 0
                && player.getInventory().countItem(ModContent.items().get("copper_coil")) == 1);

        player.getInventory().clearContent();
        AssemblyTableMenu menu = new AssemblyTableMenu(1, player.getInventory(), ContainerLevelAccess.create(level, pos));
        int speed = AssemblyTableMenu.FIRST_CHIP + AssemblyTableMenu.AUGMENTS.indexOf("speed");
        int fortune = AssemblyTableMenu.FIRST_CHIP + AssemblyTableMenu.AUGMENTS.indexOf("fortune");
        int silk = AssemblyTableMenu.FIRST_CHIP + AssemblyTableMenu.AUGMENTS.indexOf("silk_touch");
        int capacity = AssemblyTableMenu.FIRST_CHIP + AssemblyTableMenu.AUGMENTS.indexOf("capacity");
        check("chips_need_a_drill", !menu.getSlot(speed).mayPlace(chips("speed", 1)));
        menu.getSlot(AssemblyTableMenu.DRILL_SLOT).set(new ItemStack(ModContent.DRILL));
        check("chip_goes_only_in_its_slot", menu.getSlot(speed).mayPlace(chips("speed", 1)) && !menu.getSlot(speed).mayPlace(chips("fortune", 1)));
        menu.getSlot(speed).set(chips("speed", 3));
        menu.getSlot(capacity).set(chips("capacity", 2));
        ItemStack drill = menu.getSlot(AssemblyTableMenu.DRILL_SLOT).getItem();
        check("fitting_writes_the_drill", Map.of("speed", 3, "capacity", 2).equals(drill.get(ModContent.AUGMENTS)));
        menu.getSlot(fortune).set(chips("fortune", 1));
        check("silk_touch_excludes_fortune", !menu.getSlot(silk).mayPlace(chips("silk_touch", 1)));
        ArcDrillItem.setEnergy(drill, Integer.MAX_VALUE);
        menu.getSlot(capacity).remove(2);
        check("removing_capacity_trims", ArcDrillItem.energy(drill) == DrillRules.DRILL_CAPACITY);
        menu.removed(player);
        ItemStack back = player.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(ModContent.DRILL)).findFirst().orElse(ItemStack.EMPTY);
        check("closing_returns_the_drill_with_its_chips", Map.of("speed", 3, "fortune", 1).equals(back.get(ModContent.AUGMENTS)));
        check("closing_gives_no_chips_back", player.getInventory().countItem(chips("speed", 1).getItem()) == 0);
        // shift-click moves the drill in from the inventory and back out
        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(ModContent.DRILL));
        AssemblyTableMenu shift = new AssemblyTableMenu(3, player.getInventory(), ContainerLevelAccess.create(level, pos));
        int hotbar = shift.slots.stream().filter(sl -> sl.container == player.getInventory() && sl.getContainerSlot() == 0).findFirst().get().index;
        shift.quickMoveStack(player, hotbar);
        check("shift_click_drill_in", shift.getSlot(AssemblyTableMenu.DRILL_SLOT).getItem().is(ModContent.DRILL)
                && player.getInventory().getItem(0).isEmpty());
        shift.quickMoveStack(player, AssemblyTableMenu.DRILL_SLOT);
        check("shift_click_drill_out", shift.getSlot(AssemblyTableMenu.DRILL_SLOT).getItem().isEmpty()
                && player.getInventory().countItem(ModContent.DRILL) == 1);
        // Eject puts the drill and its chips back in the inventory and empties the slots
        player.getInventory().clearContent();
        AssemblyTableMenu eject = new AssemblyTableMenu(2, player.getInventory(), ContainerLevelAccess.create(level, pos));
        eject.getSlot(AssemblyTableMenu.DRILL_SLOT).set(new ItemStack(ModContent.DRILL));
        eject.getSlot(speed).set(chips("speed", 2));
        check("eject_works", eject.clickMenuButton(player, AssemblyTableMenu.EJECT));
        ItemStack ejected = player.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(ModContent.DRILL)).findFirst().orElse(ItemStack.EMPTY);
        check("eject_returns_the_drill_with_its_chips", Map.of("speed", 2).equals(ejected.get(ModContent.AUGMENTS))
                && eject.getSlot(AssemblyTableMenu.DRILL_SLOT).getItem().isEmpty() && eject.getSlot(speed).getItem().isEmpty());
        check("eject_with_no_drill_does_nothing", !eject.clickMenuButton(player, AssemblyTableMenu.EJECT));
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    private static void generator(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, ModContent.GENERATOR.defaultBlockState(), 3);
        level.setBlock(pos.east(), Blocks.AIR.defaultBlockState(), 3);
        GeneratorBlockEntity generator = (GeneratorBlockEntity) level.getBlockEntity(pos);
        check("recipe_generator", level.getServer().getRecipeManager()
                .byKey(ResourceKey.create(Registries.RECIPE, ModContent.id("generator"))).isPresent());
        check("generator_takes_fuel_only", generator.canPlaceItem(0, new ItemStack(Items.COAL))
                && !generator.canPlaceItem(0, new ItemStack(Items.DIRT)) && !generator.canPlaceItem(1, new ItemStack(Items.COAL)));
        generator.setItem(0, new ItemStack(Items.COAL, 2));
        tick(level, pos, generator);
        check("generator_makes_power", generator.energy() == GeneratorRules.rate(0) && generator.getItem(0).getCount() == 1);
        check("generator_lights", level.getBlockState(pos).getValue(GeneratorBlock.LIT));
        for (int i = 0; i < 400; i++) {
            tick(level, pos, generator);
        }
        // one piece of coal is 1600 burn ticks
        check("generator_coal_value", generator.getItem(0).isEmpty()
                && generator.energy() == Math.min(2 * GeneratorRules.energyFrom(1600, 0), 401 * GeneratorRules.rate(0)));
        generator.setItem(1, new ItemStack(ModContent.items().get("capacity_upgrade"), 2));
        generator.setItem(2, new ItemStack(ModContent.items().get("speed_upgrade"), 5));
        generator.setItem(3, new ItemStack(ModContent.items().get("efficiency_upgrade"), 5));
        check("generator_chips", generator.capacity() == GeneratorRules.capacity(2) && generator.rate() == GeneratorRules.rate(5)
                && GeneratorRules.energyFrom(1600, 5) == 2 * GeneratorRules.energyFrom(1600, 0));
        generator.setEnergy(generator.capacity());
        generator.setItem(0, new ItemStack(Items.COAL));
        tick(level, pos, generator);
        boolean kept = generator.getItem(0).getCount() == 1 || generator.burning();
        check("generator_stops_when_full", kept && generator.energy() == generator.capacity()
                && !level.getBlockState(pos).getValue(GeneratorBlock.LIT));
        level.setBlock(pos.east(), ModContent.STATION.defaultBlockState(), 3);
        ChargingStationBlockEntity station = (ChargingStationBlockEntity) level.getBlockEntity(pos.east());
        tick(level, pos, generator);
        check("generator_fills_the_station", station.energy() == DrillRules.STATION_INPUT);
        // a lava bucket leaves the bucket behind
        level.setBlock(pos.above(2), ModContent.GENERATOR.defaultBlockState(), 3);
        GeneratorBlockEntity lava = (GeneratorBlockEntity) level.getBlockEntity(pos.above(2));
        lava.setItem(0, new ItemStack(Items.LAVA_BUCKET));
        tick(level, pos.above(2), lava);
        check("generator_keeps_the_bucket", lava.getItem(0).is(Items.BUCKET) && lava.energy() > 0);
    }

    private static void tick(ServerLevel level, BlockPos pos, GeneratorBlockEntity generator) {
        GeneratorBlockEntity.serverTick(level, pos, level.getBlockState(pos), generator);
    }

    private static void wireless(ServerLevel level, ServerPlayer player, BlockPos pos) {
        level.setBlock(pos, ModContent.WIRELESS.defaultBlockState(), 3);
        var charger = (com.itmecasey.arcdriller.block.WirelessChargerBlockEntity) level.getBlockEntity(pos);
        var recipes = level.getServer().getRecipeManager();
        for (String name : new String[] {"wireless_charger", "parallel_upgrade"}) {
            check("recipe_" + name, recipes.byKey(ResourceKey.create(Registries.RECIPE, ModContent.id("assembly/" + name))).isPresent());
        }
        check("wireless_input_limit", BarelyCoreTransfers.energy(level, pos, null).insert(1_000_000, false) == WirelessRules.INPUT);
        check("wireless_ranks", charger.rank(new ItemStack(Items.IRON_HELMET)) == 0 && charger.rank(new ItemStack(ModContent.DRILL)) == 1
                && charger.rank(new ItemStack(ModContent.BATTERIES.get(0))) == 2 && charger.rank(new ItemStack(Items.STICK)) == 3);

        player.getInventory().clearContent();
        // the pack sits ahead of the drill in the inventory, and the drill must still charge first
        player.getInventory().setItem(10, new ItemStack(ModContent.BATTERIES.get(0)));
        player.getInventory().setItem(20, new ItemStack(ModContent.DRILL));
        ItemStack pack = player.getInventory().getItem(10);
        ItemStack drill = player.getInventory().getItem(20);
        charger.setEnergy(1_000_000);
        check("wireless_one_at_a_time", charger.charge(player) == 1);
        check("wireless_weapon_before_cell", ArcDrillItem.energy(drill) == WirelessRules.rate(0) && ArcDrillItem.energy(pack) == 0);
        check("wireless_loss", charger.energy() == 1_000_000 - WirelessRules.cost(WirelessRules.rate(0), 0));
        ArcDrillItem.setEnergy(drill, ArcDrillItem.capacity(drill));
        check("wireless_next_in_line", charger.charge(player) == 1 && ArcDrillItem.energy(pack) == WirelessRules.rate(0));

        ArcDrillItem.setEnergy(drill, 0);
        charger.setItem(4, chips("parallel", 1));
        check("wireless_parallel_two", charger.charge(player) == 2 && ArcDrillItem.energy(drill) == WirelessRules.rate(0));
        for (int slot = 0; slot < 6; slot++) {
            player.getInventory().setItem(slot, new ItemStack(ModContent.DRILL));
        }
        charger.setItem(4, chips("parallel", 4));
        check("wireless_parallel_five", charger.charge(player) == 5);

        player.getInventory().clearContent();
        player.getInventory().setItem(10, new ItemStack(ModContent.BATTERIES.get(0)));
        player.getInventory().setItem(20, new ItemStack(ModContent.DRILL));
        pack = player.getInventory().getItem(10);
        drill = player.getInventory().getItem(20);
        charger.setItem(4, ItemStack.EMPTY);
        charger.movePriority(2, -1);
        check("wireless_priority_moves", java.util.Arrays.equals(charger.order(), new int[] {0, 2, 1, 3}));
        check("wireless_priority_charges_cell_first", charger.charge(player) == 1
                && ArcDrillItem.energy(pack) == WirelessRules.rate(0) && ArcDrillItem.energy(drill) == 0);
        charger.setBlacklisted(0, pack);
        check("wireless_blacklist", charger.charge(player) == 1
                && ArcDrillItem.energy(pack) == WirelessRules.rate(0) && ArcDrillItem.energy(drill) == WirelessRules.rate(0));
        var saved = charger.saveWithoutMetadata(level.registryAccess());
        charger.setBlacklisted(0, ItemStack.EMPTY);
        charger.movePriority(2, -1);
        charger.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), saved));
        check("wireless_settings_saved", java.util.Arrays.equals(charger.order(), new int[] {0, 2, 1, 3})
                && charger.charge(player) == 1 && ArcDrillItem.energy(pack) == WirelessRules.rate(0));
        charger.setBlacklisted(0, ItemStack.EMPTY);

        charger.setItem(0, chips("range", 5));
        charger.setItem(1, chips("capacity", 5));
        charger.setItem(2, chips("speed", 5));
        charger.setItem(3, chips("efficiency", 5));
        check("wireless_chips", charger.range() == 48 && charger.capacity() == 250_000_000 && charger.rate() == 100_000);
        charger.setEnergy(0);
        check("wireless_empty_charges_nothing", charger.charge(player) == 0);
        var block = com.itmecasey.arcdriller.block.WirelessChargerBlock.STATUS;
        com.itmecasey.arcdriller.block.WirelessChargerBlockEntity.serverTick(level, pos, level.getBlockState(pos), charger);
        check("wireless_no_power_state", level.getBlockState(pos).getValue(block) == com.itmecasey.arcdriller.block.WirelessChargerBlock.Status.NO_POWER);
        charger.setEnergy(charger.capacity());
        com.itmecasey.arcdriller.block.WirelessChargerBlockEntity.serverTick(level, pos, level.getBlockState(pos), charger);
        BlockState full = level.getBlockState(pos);
        check("wireless_idle_full", full.getValue(block) == com.itmecasey.arcdriller.block.WirelessChargerBlock.Status.IDLE
                && full.getValue(com.itmecasey.arcdriller.block.WirelessChargerBlock.CHARGE) == 4);
        player.getInventory().clearContent();
    }

    private static void settings(ServerLevel level, ServerPlayer player, BlockPos target) {
        player.getInventory().clearContent();
        ItemStack open = new ItemStack(ModContent.DRILL);
        open.set(ModContent.SETTINGS, DrillSettings.DEFAULT.withSafeMining(false));
        check("unsafe_takes_chests", drillFor(player, open, target, Blocks.CHEST, DrillRules.DRILL_CAPACITY));
        level.setBlock(target, Blocks.CHEST.defaultBlockState(), 3);
        level.setBlock(target, Blocks.AIR.defaultBlockState(), 3);

        ItemStack capped = fitted(Map.of("width", 5, "height", 5, "depth", 2, "capacity", 5));
        capped.set(ModContent.SETTINGS, DrillSettings.DEFAULT.withSize(3, 1, 8));
        check("size_turned_down", cut(player, capped, target, Blocks.STONE) == 3 * 1 * 3);

        ItemStack filtered = fitted(Map.of());
        filtered.set(ModContent.SETTINGS, DrillSettings.DEFAULT.withItem(0, "minecraft:cobblestone").withFilter(DrillSettings.Filter.VOID));
        cut(player, filtered, target, Blocks.STONE);
        check("void_filter", player.getInventory().countItem(Items.COBBLESTONE) == 0);
        filtered.set(ModContent.SETTINGS, filtered.get(ModContent.SETTINGS).withFilter(DrillSettings.Filter.KEEP));
        cut(player, filtered, target, Blocks.STONE);
        check("keep_filter_keeps", player.getInventory().countItem(Items.COBBLESTONE) == 1);
        cut(player, filtered, target, Blocks.DIRT);
        check("keep_filter_drops_the_rest", player.getInventory().countItem(Items.DIRT) == 0);
    }

    /** Each assembly recipe builds from exactly its ingredients, and not from one item fewer. */
    private static void assemblyRecipes(ServerLevel level) {
        int count = 0;
        List<String> wrong = new ArrayList<>();
        for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
            if (!(holder.value() instanceof AssemblyRecipe recipe)) {
                continue;
            }
            count++;
            List<ItemStack> stacks = new ArrayList<>();
            for (AssemblyRecipe.Counted counted : recipe.ingredients()) {
                Item item = counted.ingredient().items().findFirst().orElseThrow().value();
                stacks.add(new ItemStack(item, counted.count()));
            }
            ItemStack made = recipe.matches(new AssemblyInput(stacks), level) ? recipe.assemble(new AssemblyInput(stacks)) : ItemStack.EMPTY;
            stacks.get(0).shrink(1);
            if (made.isEmpty() || !holder.id().identifier().getPath().equals("assembly/" + BuiltInRegistries.ITEM.getKey(made.getItem()).getPath())
                    || recipe.matches(new AssemblyInput(stacks), level)) {
                wrong.add(holder.id().identifier().toString());
            }
        }
        // 16 parts, 3 assemblies, the drill, the wireless charger, a chip for each of the 10 augments and the Parallel chip
        check("assembly_recipe_count_" + count, count == 32);
        check("chips_stack_to_their_levels", new ItemStack(BuiltInRegistries.ITEM.getValue(ModContent.id("speed_upgrade"))).getMaxStackSize() == 5
                && new ItemStack(BuiltInRegistries.ITEM.getValue(ModContent.id("silk_touch_upgrade"))).getMaxStackSize() == 1);
        check("assembly_recipes_build " + wrong, wrong.isEmpty());
    }

    private static void battery(ServerLevel level, ServerPlayer player, BlockPos target, BlockPos stationPos) {
        player.getInventory().clearContent();
        ItemStack pack = new ItemStack(ModContent.BATTERIES.get(0));
        ArcDrillItem.setEnergy(pack, Integer.MAX_VALUE);
        check("battery_fills", ArcDrillItem.energy(pack) == DrillRules.BATTERY_CAPACITY);
        player.getInventory().setItem(9, pack);
        ItemStack empty = new ItemStack(ModContent.DRILL);
        check("battery_feeds_drill", drillFor(player, empty, target, Blocks.STONE, 0));
        // nothing made or lost: what left the pack is in the drill, less the block
        check("battery_drains", ArcDrillItem.energy(pack) < DrillRules.BATTERY_CAPACITY
                && ArcDrillItem.energy(pack) + ArcDrillItem.energy(empty) == DrillRules.BATTERY_CAPACITY - DrillRules.FE_PER_BLOCK);
        player.getInventory().clearContent();

        String[] materials = {"gold_ingot", "diamond", "netherite_ingot"};
        int[] counts = {4, 4, 2};
        for (int tier = 2; tier <= DrillRules.BATTERY_TIERS; tier++) {
            ItemStack old = new ItemStack(ModContent.BATTERIES.get(tier - 2));
            ArcDrillItem.setEnergy(old, 1234);
            Item material = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(materials[tier - 2]));
            List<ItemStack> grid = new ArrayList<>();
            grid.add(old);
            for (int i = 0; i < 8; i++) {
                grid.add(i < counts[tier - 2] ? new ItemStack(material) : ItemStack.EMPTY);
            }
            CraftingInput input = CraftingInput.of(3, 3, grid);
            ItemStack made = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
            check("battery_tier_" + tier + "_keeps_charge",
                    made.is(ModContent.BATTERIES.get(tier - 1)) && ArcDrillItem.energy(made) == 1234);
        }

        level.setBlock(stationPos, ModContent.STATION.defaultBlockState(), 3);
        ChargingStationBlockEntity station = (ChargingStationBlockEntity) level.getBlockEntity(stationPos);
        station.setEnergy(DrillRules.STATION_CAPACITY);
        station.dock(new ItemStack(ModContent.BATTERIES.get(0)));
        ChargingStationBlockEntity.serverTick(level, stationPos, level.getBlockState(stationPos), station);
        BlockState docked = level.getBlockState(stationPos);
        check("dock_charges_battery", ArcDrillItem.energy(station.drill()) == DrillRules.CHARGE_RATE);
        check("dock_shows_battery", docked.getValue(ChargingStationBlock.BATTERY) == 1 && !docked.getValue(ChargingStationBlock.DOCKED));
        check("dock_returns_battery", station.undock().is(ModContent.BATTERIES.get(0))
                && level.getBlockState(stationPos).getValue(ChargingStationBlock.BATTERY) == 0);
        for (int tier = 2; tier <= DrillRules.BATTERY_TIERS; tier++) {
            station.dock(new ItemStack(ModContent.BATTERIES.get(tier - 1)));
            check("dock_shows_tier_" + tier, level.getBlockState(stationPos).getValue(ChargingStationBlock.BATTERY) == tier);
            station.undock();
        }
        level.setBlock(stationPos, Blocks.AIR.defaultBlockState(), 3);
    }

    private static ItemStack fitted(Map<String, Integer> augments) {
        ItemStack drill = new ItemStack(ModContent.DRILL);
        ArcDrillItem.setAugments(drill, augments);
        ArcDrillItem.setEnergy(drill, Integer.MAX_VALUE);
        return drill;
    }

    /** Fills a box, drills its middle from the north until it breaks, and counts what went. */
    private static int cut(ServerPlayer player, ItemStack drill, BlockPos target, Block block) {
        ServerLevel level = player.level();
        BlockPos from = target.offset(-5, -5, 0);
        BlockPos to = target.offset(5, 5, 10);
        BlockPos.betweenClosed(from, to).forEach(at -> level.setBlock(at, block.defaultBlockState(), 2));
        player.getInventory().clearContent();
        for (int i = 0; i < 300 && !DrillMining.mine(player, drill, target, Direction.NORTH); i++) {
        }
        int gone = 0;
        for (BlockPos at : BlockPos.betweenClosed(from, to)) {
            gone += level.getBlockState(at).isAir() ? 1 : 0;
        }
        BlockPos.betweenClosed(from, to).forEach(at -> level.setBlock(at, Blocks.AIR.defaultBlockState(), 2));
        return gone;
    }

    private static void upgrades(ServerLevel level, ServerPlayer player, BlockPos target) {
        ItemStack big = fitted(Map.of("width", 2, "height", 2, "depth", 2, "capacity", 5));
        check("capacity_fills_higher", ArcDrillItem.energy(big) == 50_000_000);
        DrillMining.Harvest real = DrillMining.harvest;
        int[] pops = new int[1];
        DrillMining.harvest = (who, at, drops, blocks) -> pops[0] += blocks;
        check("cut_3x3x3", cut(player, big, target, Blocks.STONE) == 27);
        DrillMining.harvest = real;
        check("reports_blocks_broken", pops[0] == 27);
        check("cut_drops", player.getInventory().countItem(Items.COBBLESTONE) == 27);
        check("cut_uses_energy", ArcDrillItem.energy(big) == 50_000_000 - 27 * DrillRules.FE_PER_BLOCK);
        ArcDrillItem.setEnergy(big, 5 * DrillRules.FE_PER_BLOCK);
        check("cut_stops_at_empty", cut(player, big, target, Blocks.STONE) == 5 && ArcDrillItem.energy(big) == 0);
        check("biggest_cut", cut(player, fitted(Map.of("width", 5, "height", 5, "depth", 5, "capacity", 5)), target, Blocks.STONE) == 392);

        cut(player, fitted(Map.of("silk_touch", 1)), target, Blocks.STONE);
        check("silk_touch", player.getInventory().countItem(Items.STONE) == 1);
        cut(player, fitted(Map.of("auto_smelt", 1)), target, Blocks.IRON_ORE);
        check("auto_smelt", player.getInventory().countItem(Items.IRON_INGOT) == 1);
        cut(player, fitted(Map.of("fortune", 5, "width", 5, "height", 5)), target, Blocks.DIAMOND_ORE);
        check("fortune", player.getInventory().countItem(Items.DIAMOND) > 80);

        ItemStack fast = fitted(Map.of("speed", 5));
        level.setBlock(target, Blocks.STONE.defaultBlockState(), 3);
        int ticks = 1;
        while (ticks < 50 && !DrillMining.mine(player, fast, target, Direction.NORTH)) {
            ticks++;
        }
        check("speed", ticks == 3);

        // seven and a half blocks to its face: past the bare reach, within the first Range tier
        Vec3 eyes = player.getEyePosition();
        BlockPos far = BlockPos.containing(eyes.x, eyes.y, eyes.z + 8);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        // a living entity looks where its head points, so turn that too
        player.setYHeadRot(0.0F);
        player.yHeadRotO = 0.0F;
        for (int tier = 0; tier <= 1; tier++) {
            level.setBlock(far, Blocks.STONE.defaultBlockState(), 3);
            ItemStack drill = fitted(Map.of("range", tier));
            for (int i = 0; i < 20; i++) {
                DrillMining.tick(player, drill);
            }
            check("range_tier_" + tier, level.getBlockState(far).isAir() == (tier == 1));
        }
        level.setBlock(far, Blocks.AIR.defaultBlockState(), 3);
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
