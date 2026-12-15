package com.itmecasey.arcdriller.neoforge;

import com.itmecasey.arcdriller.ArcDriller;
import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arcdriller.client.ArcDrillerClient;
import com.itmecasey.arcdriller.compat.AssemblyPages;
import com.itmecasey.arcdriller.item.DrillMining;
import java.util.Map;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;

/**
 * NeoForge entry point. Registration, menus, screens, messages, storage and events all go through Barely Core in
 * {@link ArcDriller}; what is left here has no Core counterpart: the block break check protection mods listen to, the
 * recipe sync the viewers need, and the drill's energy, whose capacity changes with its chips.
 */
@Mod(ModContent.MODID)
public final class NeoForgeArcDriller {
    public NeoForgeArcDriller(IEventBus modBus) {
        ArcDriller.init(FMLPaths.GAMEDIR.get());
        modBus.addListener(NeoForgeArcDriller::capabilities);
        DrillMining.permission = (level, player, pos, state) ->
                !CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state).isCanceled();
        // the server sends the assembly recipes, so that recipe viewers (and the table) have them on the client
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(ModContent.ASSEMBLY));
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            ArcDrillerClient.init();
            NeoForge.EVENT_BUS.addListener((RecipesReceivedEvent event) -> AssemblyPages.set(event.getRecipeMap()
                    .byType(ModContent.ASSEMBLY).stream()
                    .map(holder -> Map.entry(holder.id().identifier(), holder.value())).toList()));
        }
        devTools();
    }

    /** Starts the dev checks when the build has them (-PdevTools) and they were asked for. */
    private static void devTools() {
        if (Boolean.getBoolean("arcdriller.selftest")) {
            installDev("SelfTest");
        }
        if (FMLEnvironment.getDist() == Dist.CLIENT && System.getenv("ARCDRILLER_SHOTS") != null) {
            installDev("ShotTour");
        }
        if (FMLEnvironment.getDist() == Dist.CLIENT && System.getenv("ARCDRILLER_PLAY") != null) {
            installDev("PlayWorld");
        }
        if (FMLEnvironment.getDist() == Dist.CLIENT && System.getenv("ARCDRILLER_VIEWER") != null) {
            installDev("PlayWorld");
            installDev("ui".equals(System.getenv("ARCDRILLER_VIEWER")) ? "ScreenShot" : "ViewerShot");
        }
    }

    private static void installDev(String name) {
        try {
            Class.forName("com.itmecasey.arcdriller.dev." + name).getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("The build has no " + name + "; add -PdevTools", e);
        }
    }

    /** The drill's energy: its capacity follows the Capacity chips, which Core's fixed-size held storage cannot. */
    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.Energy.ITEM,
                (stack, access) -> new ItemAccessEnergyHandler(access, ModContent.ENERGY,
                        new Upgrades(access.getResource().getOrDefault(ModContent.AUGMENTS, Map.of())).capacity(), DrillRules.CHARGE_RATE, 0),
                ModContent.DRILL);
    }
}
