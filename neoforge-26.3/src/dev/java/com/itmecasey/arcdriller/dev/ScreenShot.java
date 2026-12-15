package com.itmecasey.arcdriller.dev;

import com.itmecasey.arcdriller.DrillSettings;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.client.AssemblyTableScreen;
import com.itmecasey.arcdriller.menu.AssemblyTableMenu;
import com.itmecasey.arcdriller.menu.DrillSettingsMenu;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Development only: pictures of the Assembly Table's two tabs and the drill settings page, in the play world. */
public final class ScreenShot {
    private static final Logger LOGGER = LoggerFactory.getLogger("ArcDriller");
    private static int ticks;

    private ScreenShot() {
    }

    public static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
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
                drill.set(ModContent.AUGMENTS, Map.of("speed", 3, "width", 4, "height", 4, "depth", 2, "capacity", 2, "fortune", 2));
                drill.set(ModContent.SETTINGS, DrillSettings.DEFAULT.withItem(0, "minecraft:cobblestone")
                        .withItem(1, "minecraft:dirt").withFilter(DrillSettings.Filter.VOID));
                player.getInventory().setItem(0, drill);
                player.getInventory().setItem(9, new ItemStack(Items.COPPER_INGOT, 20));
                player.getInventory().setItem(10, new ItemStack(Items.IRON_INGOT, 5));
                player.getInventory().setSelectedSlot(0);
                BlockPos pos = player.blockPosition().east(2);
                player.level().setBlock(pos, ModContent.TABLE.defaultBlockState(), 3);
                player.openMenu(new SimpleMenuProvider((id, inventory, who) ->
                        new AssemblyTableMenu(id, inventory, ContainerLevelAccess.create(player.level(), pos)),
                        ModContent.TABLE.getName()));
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
            server(player -> player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new DrillSettingsMenu(id, inventory),
                    Component.translatable("gui.arcdriller.settings"))));
        } else if (ticks == 460) {
            shoot("settings");
        } else if (ticks == 500) {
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
