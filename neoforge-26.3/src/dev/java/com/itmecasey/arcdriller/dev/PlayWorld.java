package com.itmecasey.arcdriller.dev;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import java.io.IOException;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A development-only world for trying the drill by hand: a big block of stone and ores, and charged drills in the hotbar.
 * Made fresh each time when {@code ARCDRILLER_PLAY} is set, then left to the player.
 */
public final class PlayWorld {
    private static final Logger LOGGER = LoggerFactory.getLogger("ArcDriller");
    private static final String WORLD = "arcdriller_play";

    private static boolean loading;
    private static boolean built;
    private static int idle;

    private PlayWorld() {
    }

    public static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!loading) {
            create(minecraft);
        } else if (!built && minecraft.level != null && minecraft.player != null && ++idle > 40) {
            built = true;
            MinecraftServer server = minecraft.getSingleplayerServer();
            server.execute(() -> build(server));
        }
    }

    private static void create(Minecraft minecraft) {
        if (minecraft.gui.overlay() != null || minecraft.level != null || minecraft.gui.screen() == null || ++idle < 20) {
            return;
        }
        LevelStorageSource source = minecraft.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                LOGGER.warn("ARCDRILLER-PLAY could not delete the old world", e);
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

    private static void build(MinecraftServer server) {
        ServerLevel level = server.overworld();
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
        Block[] ores = {Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.COPPER_ORE, Blocks.GOLD_ORE, Blocks.REDSTONE_ORE,
                Blocks.LAPIS_ORE, Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE};
        Block[] deepOres = {Blocks.DEEPSLATE_COAL_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.DEEPSLATE_COPPER_ORE,
                Blocks.DEEPSLATE_GOLD_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
                Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.DEEPSLATE_EMERALD_ORE};
        Random random = new Random(1);
        for (BlockPos at : BlockPos.betweenClosed(new BlockPos(-30, ground, 6), new BlockPos(30, ground + 23, 70))) {
            boolean deep = at.getY() < ground + 8;
            Block block = random.nextInt(8) == 0 ? (deep ? deepOres : ores)[random.nextInt(ores.length)]
                    : deep ? Blocks.DEEPSLATE : Blocks.STONE;
            level.setBlock(at, block.defaultBlockState(), 2);
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.teleportTo(0.5, ground, 0.5);
            player.getInventory().clearContent();
            player.getInventory().setItem(0, drill(Map.of()));
            player.getInventory().setItem(1, drill(Map.of("capacity", 5, "width", 2, "height", 2, "depth", 2, "range", 3,
                    "speed", 3, "fortune", 3)));
            player.getInventory().setItem(2, drill(Map.of("capacity", 5, "width", 5, "height", 5, "depth", 5, "range", 5,
                    "speed", 5, "fortune", 5, "efficiency", 5, "auto_smelt", 1)));
            for (int slot = 3; slot < 3 + DrillRules.BATTERY_TIERS; slot++) {
                ItemStack pack = new ItemStack(ModContent.BATTERIES.get(slot - 3));
                ArcDrillItem.setEnergy(pack, Integer.MAX_VALUE);
                player.getInventory().setItem(slot, pack);
            }
            // a dock off to the side, already full of power
            BlockPos dock = new BlockPos(3, ground, 2);
            if (level.getBlockState(dock.north()).isAir()) {
                level.setBlock(dock.north(), ModContent.GENERATOR.defaultBlockState(), 3);
                if (level.getBlockEntity(dock.north()) instanceof com.itmecasey.arcdriller.block.GeneratorBlockEntity generator) {
                    generator.setItem(0, new ItemStack(net.minecraft.world.item.Items.COAL, 64));
                }
            }
            level.setBlock(dock, ModContent.STATION.defaultBlockState(), 3);
            if (level.getBlockEntity(dock) instanceof ChargingStationBlockEntity station) {
                station.setEnergy(DrillRules.STATION_CAPACITY);
            }
            // so the inside of a tunnel can be seen
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        }
        LOGGER.info("ARCDRILLER-PLAY ready");
    }

    private static ItemStack drill(Map<String, Integer> augments) {
        ItemStack drill = new ItemStack(ModContent.DRILL);
        ArcDrillItem.setAugments(drill, augments);
        ArcDrillItem.setEnergy(drill, Integer.MAX_VALUE);
        return drill;
    }
}
