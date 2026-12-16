package com.itmecasey.arcdriller.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ArcDriller;
import com.itmecasey.arcdriller.Menus;
import com.itmecasey.arcdriller.DrillSettings;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.block.GeneratorBlockEntity;
import com.itmecasey.arcdriller.block.WirelessChargerBlock;
import com.itmecasey.arcdriller.block.WirelessChargerBlockEntity;
import com.itmecasey.arcdriller.client.AssemblyTableScreen;
import com.itmecasey.arcdriller.menu.AssemblyTableMenu;
import com.itmecasey.arcdriller.menu.DrillSettingsMenu;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Development only: pictures of the Assembly Table's two tabs and the drill settings page, in the play world. */
public final class ScreenShot {
    private static final Logger LOGGER = LoggerFactory.getLogger("ArcDriller");
    private static int ticks;
    private static volatile BlockPos charger;

    private ScreenShot() {
    }

    public static void install() {
        BarelyCoreClient.tick(minecraft -> tick());
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        ticks++;
        if (ticks == 200) {
            server(player -> {
                ItemStack drill = new ItemStack(ModContent.DRILL);
                ArcDrillItem.setAugments(drill, Map.of("speed", 3, "width", 4, "height", 4, "depth", 2, "capacity", 2, "fortune", 2));
                drill.set(ModContent.SETTINGS, DrillSettings.DEFAULT.withItem(0, "minecraft:cobblestone")
                        .withItem(1, "minecraft:dirt").withFilter(DrillSettings.Filter.VOID));
                player.getInventory().setItem(0, drill);
                player.getInventory().setItem(9, new ItemStack(Items.COPPER_INGOT, 20));
                player.getInventory().setItem(10, new ItemStack(Items.IRON_INGOT, 5));
                player.getInventory().setSelectedSlot(0);
                BlockPos pos = player.blockPosition().east(2);
                player.level().setBlock(pos, ModContent.TABLE.defaultBlockState(), 3);
                ArcDriller.openTable(player, ModContent.TABLE.getName(), pos);
            });
        } else if (ticks == 260) {
            shoot("table_build");
        } else if (ticks == 280 && minecraft.gui.screen() instanceof AssemblyTableScreen table) {
            table.show(true);
            server(player -> {
                // the drill moves from the hotbar into the table
                AssemblyTableMenu menu = (AssemblyTableMenu) player.containerMenu;
                menu.getSlot(AssemblyTableMenu.DRILL_SLOT).set(player.getInventory().getItem(0).copy());
                player.getInventory().setItem(0, ItemStack.EMPTY);
            });
        } else if (ticks == 340) {
            shoot("table_upgrade");
        } else if (ticks == 345) {
            server(player -> ((AssemblyTableMenu) player.containerMenu).clickMenuButton(player, AssemblyTableMenu.EJECT));
        } else if (ticks == 352) {
            shoot("table_empty");
        } else if (ticks == 360) {
            server(player -> {
                player.closeContainer();
                for (int slot = 1; slot < 36; slot++) {
                    if (player.getInventory().getItem(slot).is(ModContent.DRILL) && player.getInventory().getItem(slot).has(ModContent.SETTINGS)) {
                        ItemStack drill = player.getInventory().getItem(slot);
                        player.getInventory().setItem(slot, player.getInventory().getItem(0));
                        player.getInventory().setItem(0, drill);
                    }
                }
            });
        } else if (ticks == 400) {
            server(player -> Menus.SETTINGS.open(player, Component.translatable("gui.arcdriller.settings"), true,
                    (id, inventory, who) -> new DrillSettingsMenu(id, inventory)));
        } else if (ticks == 460) {
            shoot("settings");
        } else if (ticks == 470) {
            server(player -> {
                player.closeContainer();
                BlockPos pos = player.blockPosition().west(2);
                player.level().setBlock(pos, ModContent.GENERATOR.defaultBlockState(), 3);
                if (player.level().getBlockEntity(pos) instanceof GeneratorBlockEntity generator) {
                    generator.setItem(0, new ItemStack(Items.COAL, 12));
                    generator.setItem(1, new ItemStack(ModContent.items().get("capacity_upgrade"), 3));
                    generator.setItem(2, new ItemStack(ModContent.items().get("speed_upgrade"), 4));
                    generator.setEnergy(4_200_000);
                    Menus.GENERATOR.open(player, generator.getDisplayName(), pos, (id, inventory, who) -> generator.createMenu(id, inventory));
                }
            });
        } else if (ticks == 478) {
            shoot("generator");
        } else if (ticks == 480) {
            // for the in-world info mods: a dock with a drill in it, under the crosshair
            server(player -> {
                player.closeContainer();
                BlockPos pos = player.blockPosition().south(2);
                player.level().setBlock(pos, ModContent.STATION.defaultBlockState(), 3);
                if (player.level().getBlockEntity(pos) instanceof ChargingStationBlockEntity station) {
                    ItemStack docked = player.getInventory().getItem(0).copy();
                    ArcDrillItem.setEnergy(docked, ArcDrillItem.capacity(docked) / 3);
                    station.setEnergy(DrillRules.STATION_CAPACITY / 2);
                    station.dock(docked);
                }
                player.teleportTo(player.getX(), player.getY(), player.getZ());
            });
        } else if (ticks >= 500 && ticks < 580) {
            BlockPos pos = minecraft.player.blockPosition().south(2);
            minecraft.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(pos).subtract(0, 0.2, 0));
        } else if (ticks == 580) {
            shoot("look");
        } else if (ticks == 600) {
            server(player -> {
                BlockPos pos = player.blockPosition().north(3);
                charger = pos;
                player.level().setBlock(pos, ModContent.WIRELESS.defaultBlockState()
                        .setValue(WirelessChargerBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
                if (player.level().getBlockEntity(pos) instanceof WirelessChargerBlockEntity block) {
                    block.setItem(0, new ItemStack(ModContent.items().get("range_upgrade"), 2));
                    block.setItem(1, new ItemStack(ModContent.items().get("capacity_upgrade"), 3));
                    block.setItem(4, new ItemStack(ModContent.items().get("parallel_upgrade"), 4));
                    block.setEnergy(block.capacity() * 7 / 10);
                }
                ItemStack empty = new ItemStack(ModContent.DRILL);
                ArcDrillItem.setAugments(empty, Map.of("capacity", 5));
                ArcDrillItem.setEnergy(empty, 0);
                player.getInventory().setItem(20, empty);
                player.getInventory().setSelectedSlot(8);
            });
        } else if (ticks > 605 && ticks < 700 && charger != null) {
            minecraft.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(charger).add(0, 0.3, 0));
        } else if (ticks == 700) {
            shoot("wireless_charging");
        } else if (ticks == 712) {
            server(player -> {
                if (player.level().getBlockEntity(charger) instanceof WirelessChargerBlockEntity block) {
                    Menus.WIRELESS.open(player, block.getDisplayName(), charger, (id, inventory, who) -> block.createMenu(id, inventory));
                }
            });
        } else if (ticks == 750) {
            shoot("wireless_gui");
        } else if (ticks == 760 && minecraft.gui.screen() instanceof com.itmecasey.arcdriller.client.WirelessChargerScreen page) {
            page.show(true);
            server(player -> {
                if (player.level().getBlockEntity(charger) instanceof WirelessChargerBlockEntity block) {
                    block.movePriority(2, -1);
                    block.setBlacklisted(0, new ItemStack(ModContent.BATTERIES.get(3)));
                    block.setBlacklisted(1, new ItemStack(Items.DIAMOND_SWORD));
                }
            });
        } else if (ticks == 800) {
            shoot("wireless_settings");
        } else if (ticks == 820) {
            LOGGER.info("ARCDRILLER-SHOTS done");
            minecraft.stop();
        }
    }

    private static void server(java.util.function.Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void shoot(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        LOGGER.info("ARCDRILLER-SCREEN {} {}", name, minecraft.gui.screen());
        Screenshot.grab(minecraft.gameDirectory, "arcdriller_screen_" + name + ".png", minecraft.gameRenderer.mainRenderTarget(),
                1, message -> { });
    }
}
