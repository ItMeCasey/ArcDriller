package com.itmecasey.arcdriller;

import com.itmecasey.arcdriller.menu.AssemblyTableMenu;
import com.itmecasey.arcdriller.menu.DrillSettingsMenu;
import com.itmecasey.arcdriller.menu.GeneratorMenu;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import net.minecraft.core.BlockPos;

/** The three menus, made by Barely Core when {@link ArcDriller#init} runs. */
public final class Menus {
    public static BarelyCoreMenu<AssemblyTableMenu, BlockPos> TABLE;
    public static BarelyCoreMenu<DrillSettingsMenu, Boolean> SETTINGS;
    public static BarelyCoreMenu<GeneratorMenu, BlockPos> GENERATOR;

    public static BarelyCoreMenu<com.itmecasey.arcdriller.menu.WirelessChargerMenu, BlockPos> WIRELESS;

    private Menus() {
    }
}
