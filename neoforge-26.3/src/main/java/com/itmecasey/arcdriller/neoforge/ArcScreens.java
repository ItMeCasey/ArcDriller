package com.itmecasey.arcdriller.neoforge;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.client.AssemblyTableScreen;
import com.itmecasey.arcdriller.client.DrillSettingsScreen;
import com.itmecasey.arcdriller.client.GeneratorScreen;
import com.itmecasey.arcdriller.net.BuildPayload;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Client only: which screen each menu opens, and what the screens send. */
final class ArcScreens {
    private ArcScreens() {
    }

    static void register(RegisterMenuScreensEvent event) {
        AssemblyTableScreen.sendBuild = recipe -> ClientPacketDistributor.sendToServer(new BuildPayload(recipe));
        event.register(ModContent.TABLE_MENU, AssemblyTableScreen::new);
        event.register(ModContent.SETTINGS_MENU, DrillSettingsScreen::new);
        event.register(ModContent.GENERATOR_MENU, GeneratorScreen::new);
    }
}
