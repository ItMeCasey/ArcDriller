package com.itmecasey.arcdriller.dev;

import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import net.minecraft.core.BlockPos;
import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.client.MachineSounds;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A development-only camera tour of the beam: a flat world, a wall to drill, screenshots into {@code run/screenshots}, then
 * quit. Runs only when {@code ARCDRILLER_SHOTS} is set. It drives the game through its own key mapping and never touches the
 * real mouse or keyboard.
 */
public final class ShotTour {
    private static final Logger LOGGER = LoggerFactory.getLogger("ArcDriller");
    private static final String WORLD = "arcdriller_shots";

    private record Step(int delay, Runnable action) {
    }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean loading;
    private static boolean planned;
    private static boolean drilling;
    private static int idle;
    private static int wait;
    private static int ground;

    private ShotTour() {
    }

    public static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.mouseHandler.isMouseGrabbed()) {
            minecraft.mouseHandler.releaseMouse();
        }
        if (!loading) {
            createWorld(minecraft);
        } else if (!planned) {
            if (minecraft.level != null && minecraft.player != null && minecraft.gui.screen() == null && ++idle > 60) {
                planned = true;
                ground = minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                plan();
            }
        } else {
            minecraft.options.keyUse.setDown(drilling);
            if (wait > 0) {
                wait--;
                return;
            }
            Step step = STEPS.poll();
            if (step != null) {
                step.action().run();
                wait = STEPS.isEmpty() ? 0 : STEPS.peek().delay();
            }
        }
    }

    private static void createWorld(Minecraft minecraft) {
        if (minecraft.gui.overlay() != null || minecraft.level != null || minecraft.gui.screen() == null || ++idle < 20) {
            return;
        }
        minecraft.options.pauseOnLostFocus = false;
        minecraft.options.chatVisibility().set(ChatVisiblity.HIDDEN);
        LevelStorageSource source = minecraft.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                LOGGER.warn("ARCDRILLER-SHOTS could not delete the old world", e);
            }
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.SURVIVAL,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        loading = true;
        idle = 0;
        minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                new TitleScreen());
    }

    private static void plan() {
        int g = ground;
        // open air: a mixed wall five blocks in front of the player
        then(1, () -> {
            server("time set noon", "weather clear", "kill @e[type=!player]", "clear @p",
                    "fill -4 " + g + " 5 4 " + (g + 4) + " 8 minecraft:deepslate",
                    "setblock 0 " + (g + 1) + " 5 minecraft:deepslate_redstone_ore",
                    "setblock 1 " + (g + 1) + " 5 minecraft:deepslate_diamond_ore",
                    "setblock -1 " + (g + 2) + " 5 minecraft:deepslate_gold_ore",
                    "setblock 0 " + (g + 2) + " 5 minecraft:deepslate_iron_ore");
            stand(0.0F, 4.0F);
            charge();
        });
        then(60, () -> drilling = true);
        for (int i = 1; i <= 3; i++) {
            shot(i == 1 ? 6 : 7, "first_person_day_" + i);
            then(0, () -> LOGGER.info("ARCDRILLER-SHOTS hums while drilling {}", MachineSounds.playing()));
        }
        then(1, () -> drilling = false);
        // a dim room, watched from the side
        then(10, () -> {
            server("fill -9 " + (g - 1) + " -4 9 " + (g + 6) + " 9 minecraft:deepslate_bricks hollow",
                    "fill -3 " + g + " 5 3 " + (g + 4) + " 8 minecraft:deepslate",
                    "setblock 0 " + (g + 1) + " 5 minecraft:deepslate_redstone_ore",
                    "setblock -3 " + (g + 4) + " 2 minecraft:light[level=12]",
                    "setblock 3 " + (g + 4) + " -1 minecraft:light[level=9]",
                    "setblock -2 " + (g + 3) + " 3 minecraft:light[level=10]",
                    "summon minecraft:armor_stand -4.2 " + (g + 1.3) + " 2.8 {NoGravity:1b,Invisible:1b,Marker:1b,Rotation:[-90f,4f]}",
                    "clear @p");
            stand(0.0F, 4.0F);
            charge();
        });
        shot(40, "idle_room");
        then(5, () -> drilling = true);
        shot(8, "first_person_dark");
        then(1, () -> {
            drilling = false;
            camera(true);
            hud(false);
        });
        String refill = "fill -3 " + g + " 5 3 " + (g + 4) + " 8 minecraft:stone";
        then(20, () -> {
            server(refill);
            charge();
        });
        then(20, () -> drilling = true);
        // one frame per tick, for an animation
        for (int i = 0; i < 40; i++) {
            shot(i == 0 ? 5 : 1, String.format("side_%02d", i));
            if (i % 6 == 5) {
                then(0, () -> server(refill));
            }
        }
        then(10, () -> {
            drilling = false;
            camera(false);
            hud(true);
        });
        // the dock, outdoors: empty, charging, full
        then(10, () -> {
            server("kill @e[type=!player]", "clear @p",
                    "fill -9 " + (g - 1) + " -4 9 " + (g + 6) + " 9 minecraft:air",
                    "fill -9 " + (g - 1) + " -4 9 " + (g - 1) + " 9 minecraft:smooth_stone",
                    "setblock 0 " + g + " 3 arcdriller:charging_station[facing=north]",
                    "summon minecraft:armor_stand -0.2 " + (g + 1.35) + " 2.0 {NoGravity:1b,Invisible:1b,Marker:1b,Rotation:[-27f,28f]}");
            server("tp @p 0.5 " + g + " -3.0 0 0");
        });
        then(30, () -> {
            camera(true);
            hud(false);
        });
        shot(30, "dock_empty");
        then(5, () -> dock(g, 100_000));
        shot(20, "dock_charging_1");
        shot(3, "dock_charging_2");
        shot(3, "dock_charging_3");
        then(0, () -> LOGGER.info("ARCDRILLER-SHOTS hums while charging {}", MachineSounds.playing()));
        for (int i = 0; i < 24; i++) {
            shot(1, String.format("dock_anim_%02d", i));
        }
        then(1, () -> dock(g, DrillRules.DRILL_CAPACITY));
        shot(20, "dock_full");
        then(5, () -> {
            server("kill @e[type=minecraft:armor_stand]",
                    "summon minecraft:armor_stand -0.8 " + (g + 1.45) + " 3.3 {NoGravity:1b,Invisible:1b,Marker:1b,Rotation:[-83f,33f]}");
            dock(g, 550_000);
        });
        then(30, () -> camera(true));
        shot(5, "dock_side");
        for (int tier = 1; tier <= DrillRules.BATTERY_TIERS; tier++) {
            int docked = tier;
            then(1, () -> onServer(server -> {
                if (server.overworld().getBlockEntity(new BlockPos(0, g, 3)) instanceof ChargingStationBlockEntity station) {
                    station.undock();
                    ItemStack pack = new ItemStack(ModContent.BATTERIES.get(docked - 1));
                    ArcDrillItem.setEnergy(pack, DrillRules.batteryCapacity(docked) / 2);
                    station.setEnergy(DrillRules.STATION_CAPACITY);
                    station.dock(pack);
                }
            }));
            shot(20, "dock_battery_" + tier);
        }
        // the assembly table, from the front corner
        then(5, () -> {
            server("kill @e[type=!player]", "setblock 0 " + g + " 3 arcdriller:assembly_table[facing=north]",
                    "summon minecraft:armor_stand -0.35 " + (g + 1.7) + " 1.7 {NoGravity:1b,Invisible:1b,Marker:1b,Rotation:[-25f,27f]}");
        });
        then(30, () -> camera(true));
        shot(10, "table");
        // both machines side by side, to compare their look
        then(5, () -> {
            server("kill @e[type=!player]",
                    "setblock 0 " + g + " 3 minecraft:air",
                    "setblock 1 " + g + " 3 arcdriller:charging_station[facing=north]",
                    "setblock -1 " + g + " 3 arcdriller:assembly_table[facing=north]",
                    "summon minecraft:armor_stand 0.5 " + (g + 1.75) + " 0.9 {NoGravity:1b,Invisible:1b,Marker:1b,Rotation:[0f,29f]}");
            onServer(server -> {
                if (server.overworld().getBlockEntity(new BlockPos(1, g, 3)) instanceof ChargingStationBlockEntity station) {
                    ItemStack drill = new ItemStack(ModContent.DRILL);
                    ArcDrillItem.setEnergy(drill, DrillRules.DRILL_CAPACITY);
                    station.dock(drill);
                }
            });
        });
        then(30, () -> camera(true));
        shot(10, "machines");
        then(5, () -> server("kill @e[type=!player]",
                "setblock 1 " + g + " 3 minecraft:air",
                "setblock -1 " + g + " 3 minecraft:air",
                "setblock 0 " + g + " 3 arcdriller:generator[facing=north]",
                "item replace block 0 " + g + " 3 container.0 with minecraft:coal 64",
                "summon minecraft:armor_stand -0.35 " + (g + 1.7) + " 1.7 {NoGravity:1b,Invisible:1b,Marker:1b,Rotation:[-25f,27f]}"));
        then(30, () -> camera(true));
        shot(10, "generator_lit");
        augments(g);
        wideBeams(g);
        then(40, () -> {
            LOGGER.info("ARCDRILLER-SHOTS done");
            Minecraft.getInstance().stop();
        });
    }

    /** The drill on its own against a dark wall: bare, each augment at its top tier, then everything at once. */
    private static void augments(int g) {
        String[] names = {"speed", "fortune", "capacity", "range", "width", "height", "depth", "efficiency", "silk_touch", "auto_smelt"};
        then(5, () -> {
            server("kill @e[type=!player]", "fill -9 " + g + " -4 9 " + (g + 6) + " 9 minecraft:air",
                    "fill 3 " + g + " -2 3 " + (g + 5) + " 8 minecraft:black_concrete",
                    "summon minecraft:armor_stand -0.75 " + (g + 2.1) + " 1.85 {NoGravity:1b,Invisible:1b,Marker:1b,Rotation:[-59f,20f]}");
        });
        then(20, () -> camera(true));
        augmentShot(g, "aug_none", "");
        StringBuilder low = new StringBuilder();
        StringBuilder high = new StringBuilder();
        for (String name : names) {
            boolean single = name.equals("silk_touch") || name.equals("auto_smelt");
            augmentShot(g, "aug_" + name, name + ":" + (single ? 1 : 5));
            low.append(name).append(":1,");
            high.append(name).append(':').append(single ? 1 : 5).append(',');
        }
        augmentShot(g, "aug_all_1", low.substring(0, low.length() - 1));
        augmentShot(g, "aug_all_5", high.substring(0, high.length() - 1));
        then(2, () -> {
            server("kill @e[type=!player]", "clear @p",
                    "item replace entity @p weapon.mainhand with arcdriller:arc_drill[arcdriller:augments={"
                            + high.substring(0, high.length() - 1) + "},minecraft:custom_model_data={floats:" + floats(high.substring(0, high.length() - 1)) + "}]");
            camera(false);
            hud(true);
            stand(-20.0F, 8.0F);
            Minecraft.getInstance().player.getInventory().setSelectedSlot(0);
        });
        shot(30, "aug_hand");
    }

    /** The beam on a big wall as the cut grows: bare, 3x3, 7x7; in first person and from the side. */
    private static void wideBeams(int g) {
        String wall = "fill -6 " + g + " 6 6 " + (g + 8) + " 8 minecraft:obsidian";
        then(5, () -> {
            server("kill @e[type=!player]", "fill -9 " + g + " -4 9 " + (g + 9) + " 9 minecraft:air", wall,
                    "summon minecraft:armor_stand -5.5 " + (g + 2.6) + " 0.5 {NoGravity:1b,Invisible:1b,Marker:1b,Rotation:[-50f,2f]}");
        });
        for (int tier : new int[] {0, 2, 5}) {
            then(10, () -> {
                server(wall, "item replace entity @p weapon.mainhand with arcdriller:arc_drill[arcdriller:energy=1000000,"
                        + "arcdriller:augments={capacity:5" + (tier == 0 ? "" : ",width:" + tier + ",height:" + tier) + "},"
                        + "minecraft:custom_model_data={floats:" + floats("capacity:5" + (tier == 0 ? "" : ",width:" + tier + ",height:" + tier)) + "}]");
                camera(false);
                hud(true);
                stand(0.0F, -19.0F);
            });
            then(20, () -> drilling = true);
            shot(8, "cut_" + tier);
            then(0, () -> {
                camera(true);
                hud(false);
            });
            shot(3, "cut_side_" + tier);
            then(1, () -> drilling = false);
        }
        then(1, () -> {
            camera(false);
            hud(true);
        });
    }

    /** The tiers an item model reads, as a list of floats, from "speed:3,width:2". */
    private static String floats(String fitted) {
        java.util.Map<String, Integer> tiers = new java.util.HashMap<>();
        for (String entry : fitted.isEmpty() ? new String[0] : fitted.split(",")) {
            tiers.put(entry.split(":")[0], Integer.parseInt(entry.split(":")[1]));
        }
        return com.itmecasey.arcdriller.Names.AUGMENTS.stream().map(name -> tiers.getOrDefault(name, 0) + "f")
                .collect(java.util.stream.Collectors.joining(",", "[", "]"));
    }

    private static void augmentShot(int g, String name, String fitted) {
        then(2, () -> server("kill @e[type=minecraft:item_display]",
                "summon minecraft:item_display 0.5 " + (g + 1.6) + " 2.6 {Rotation:[180f,0f],item_display:\"none\",item:{id:\"arcdriller:arc_drill\","
                        + "components:{\"arcdriller:augments\":{" + fitted + "},\"minecraft:custom_model_data\":{floats:" + floats(fitted) + "}}}}"));
        shot(12, name);
    }

    private static void stand(float yaw, float pitch) {
        server("tp @p 0.5 " + ground + " 0.5 " + yaw + " " + pitch);
    }

    private static void charge() {
        onServer(server -> server.getPlayerList().getPlayers().forEach(player -> {
            ItemStack drill = new ItemStack(ModContent.DRILL);
            ArcDrillItem.setEnergy(drill, DrillRules.DRILL_CAPACITY);
            player.getInventory().setItem(0, drill);
            player.getInventory().setSelectedSlot(0);
        }));
        Minecraft.getInstance().player.getInventory().setSelectedSlot(0);
    }

    private static void dock(int g, int drillEnergy) {
        onServer(server -> {
            if (server.overworld().getBlockEntity(new BlockPos(0, g, 3)) instanceof ChargingStationBlockEntity station) {
                ItemStack drill = new ItemStack(ModContent.DRILL);
                ArcDrillItem.setEnergy(drill, drillEnergy);
                station.setEnergy(DrillRules.STATION_CAPACITY);
                station.dock(drill);
            }
        });
    }

    private static void camera(boolean side) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setCameraEntity(minecraft.player);
        if (side) {
            for (var entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof ArmorStand) {
                    minecraft.setCameraEntity(entity);
                }
            }
        }
    }

    private static void hud(boolean visible) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.hud.isHidden() == visible) {
            minecraft.gui.hud.toggle();
        }
    }

    private static void then(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    private static void shot(int delay, String name) {
        then(delay, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.gui.hud.getChat().clearMessages(false);
            Screenshot.grab(minecraft.gameDirectory, "arcdriller_" + name + ".png", minecraft.gameRenderer.mainRenderTarget(), 1,
                    message -> LOGGER.info("ARCDRILLER-SHOTS saved {}", name));
        });
    }

    private static void onServer(java.util.function.Consumer<MinecraftServer> action) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            server.execute(() -> action.accept(server));
        }
    }

    private static void server(String... commands) {
        onServer(server -> {
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
            }
        });
    }
}
