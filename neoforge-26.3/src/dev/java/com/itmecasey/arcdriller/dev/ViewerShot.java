package com.itmecasey.arcdriller.dev;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development only: opens the Assembly Table category in the recipe viewer named by {@code ARCDRILLER_VIEWER}, takes a
 * picture and quits. Uses the play world.
 */
public final class ViewerShot {
    private static final Logger LOGGER = LoggerFactory.getLogger("ArcDriller");
    private static int ticks;

    private ViewerShot() {
    }

    public static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(System.getenv("ARCDRILLER_VIEWER")));
    }

    private static void tick(String viewer) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        ticks++;
        if (ticks == 180) {
            // viewers open their pages over a screen
            minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
        } else if (ticks == 200) {
            LOGGER.info("ARCDRILLER-VIEWER {} recipes received {}", viewer,
                    com.itmecasey.arcdriller.compat.AssemblyPages.pages().size());
            try {
                open(viewer);
            } catch (ReflectiveOperationException e) {
                LOGGER.error("ARCDRILLER-VIEWER could not open " + viewer, e);
            }
        } else if (ticks == 260) {
            Screenshot.grab(minecraft.gameDirectory, "arcdriller_viewer_" + viewer + ".png", minecraft.gameRenderer.mainRenderTarget(),
                    1, message -> { });
        } else if (ticks == 300) {
            LOGGER.info("ARCDRILLER-SHOTS done");
            minecraft.stop();
        }
    }

    /** By reflection: only one viewer is in the client at a time. */
    private static void open(String viewer) throws ReflectiveOperationException {
        switch (viewer) {
            case "bei" -> Class.forName("com.itmecasey.bei.client.RecipePopup").getMethod("openType", String.class)
                    .invoke(null, "arcdriller:assembly");
            case "jei" -> Class.forName("com.itmecasey.arcdriller.compat.jei.ArcJeiPlugin").getMethod("show").invoke(null);
            default -> Class.forName("com.itmecasey.arcdriller.compat.rei.ArcReiPlugin").getMethod("show").invoke(null);
        }
    }
}
