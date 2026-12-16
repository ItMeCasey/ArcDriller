package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.Menus;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;

/** The client half of {@link com.itmecasey.arcdriller.ArcDriller}, written against Barely Core. Call it on the client only. */
public final class ArcDrillerClient {
    private ArcDrillerClient() {
    }

    public static void init() {
        BarelyCoreClient.screen(Menus.TABLE, AssemblyTableScreen::new);
        BarelyCoreClient.screen(Menus.SETTINGS, DrillSettingsScreen::new);
        BarelyCoreClient.screen(Menus.GENERATOR, GeneratorScreen::new);
        BarelyCoreClient.screen(Menus.WIRELESS, WirelessChargerScreen::new);
        BeamRenderer.LAYERS.add(ChargerArcs::submit);
        com.itmecasey.arcdriller.block.WirelessChargerBlockEntity.clientTick = ChargerArcs::track;
        BarelyCoreClient.blockEntityRenderer(() -> ModContent.STATION_ENTITY, context -> new DockRenderer());
        ChargingStationBlockEntity.clientTick = MachineSounds::dock;
        BarelyCoreClient.tick(minecraft -> MachineSounds.tick());
        ArcBeams.install();
    }
}
