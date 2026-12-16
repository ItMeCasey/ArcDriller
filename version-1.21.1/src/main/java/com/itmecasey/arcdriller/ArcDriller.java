package com.itmecasey.arcdriller;

import com.itmecasey.arcdriller.compat.ScriptReads;
import com.itmecasey.arcdriller.menu.AssemblyTableMenu;
import com.itmecasey.arcdriller.menu.DrillSettingsMenu;
import com.itmecasey.arcdriller.menu.GeneratorMenu;
import com.itmecasey.arcdriller.net.BuildPayload;
import com.itmecasey.arcdriller.net.HarvestPayload;
import com.itmecasey.arcdriller.recipe.AssemblyRecipe;
import com.itmecasey.arcdriller.script.ArcApi;
import com.itmecasey.arcdriller.script.KubeJsBridge;
import com.itmecasey.arcdriller.script.ModJsBridge;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations.Entry;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import com.itmecasey.barelycore.api.storage.BarelyCoreHeld;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;

/**
 * Everything the mod registers and wires up, written once against Barely Core so that it does not depend on the loader. A
 * loader's entry point calls {@link #init} from the mod constructor, then adds only what has no Core counterpart.
 *
 * <p>Nothing here may touch {@link ModContent} while it runs: blocks and items can only be built once the game opens its
 * registries, so every value is asked for through a supplier that Core calls at that moment.
 */
public final class ArcDriller {
    private ArcDriller() {
    }

    public static void init(Path gameDir) {
        register(Registries.DATA_COMPONENT_TYPE, List.of("energy", "augments", "settings"),
                name -> () -> switch (name) {
                    case "energy" -> ModContent.ENERGY;
                    case "augments" -> ModContent.AUGMENTS;
                    default -> ModContent.SETTINGS;
                });
        register(Registries.SOUND_EVENT, Names.SOUNDS, name -> () -> ModContent.sounds().get(name));
        register(Registries.BLOCK, Names.BLOCKS, name -> () -> switch (name) {
            case "charging_station" -> ModContent.STATION;
            case "assembly_table" -> ModContent.TABLE;
            case "wireless_charger" -> ModContent.WIRELESS;
            default -> ModContent.GENERATOR;
        });
        register(Registries.ITEM, Names.ITEMS, name -> () -> ModContent.items().get(name));
        register(Registries.BLOCK_ENTITY_TYPE, List.of("charging_station", "generator", "wireless_charger"),
                name -> () -> switch (name) {
                    case "generator" -> ModContent.GENERATOR_ENTITY;
                    case "wireless_charger" -> ModContent.WIRELESS_ENTITY;
                    default -> ModContent.STATION_ENTITY;
                });
        register(Registries.RECIPE_TYPE, List.of("assembly"), name -> () -> ModContent.ASSEMBLY);
        register(Registries.RECIPE_SERIALIZER, List.of("assembly", "battery_upgrade"),
                name -> () -> name.equals("assembly") ? AssemblyRecipe.SERIALIZER : com.itmecasey.arcdriller.recipe.BatteryUpgradeRecipe.SERIALIZER);

        Menus.TABLE = BarelyCoreMenu.register(ModContent.MODID, "assembly_table", BlockPos.STREAM_CODEC,
                (id, inventory, pos) -> new AssemblyTableMenu(id, inventory, ContainerLevelAccess.create(inventory.player.level(), pos)));
        Menus.SETTINGS = BarelyCoreMenu.register(ModContent.MODID, "drill_settings", ByteBufCodecs.BOOL,
                (id, inventory, open) -> new DrillSettingsMenu(id, inventory));
        Menus.GENERATOR = BarelyCoreMenu.register(ModContent.MODID, "generator", BlockPos.STREAM_CODEC,
                (id, inventory, pos) -> new GeneratorMenu(id, inventory));
        Menus.WIRELESS = BarelyCoreMenu.register(ModContent.MODID, "wireless_charger", BlockPos.STREAM_CODEC,
                (id, inventory, pos) -> new com.itmecasey.arcdriller.menu.WirelessChargerMenu(id, inventory));

        BarelyCoreTabs.register(ModContent.MODID, "main", Component.translatable("itemGroup.arcdriller"),
                () -> ModContent.DRILL, output -> ModContent.items().values().forEach(output::accept));

        // what other mods can fill and drain: the station and generator through their batteries, the packs as held items
        BarelyCoreStorages.exposeEnergy(() -> ModContent.STATION_ENTITY, (station, side) -> station.battery());
        BarelyCoreStorages.exposeEnergy(() -> ModContent.GENERATOR_ENTITY, (generator, side) -> generator.battery());
        BarelyCoreStorages.exposeEnergy(() -> ModContent.WIRELESS_ENTITY, (charger, side) -> charger.battery());
        BarelyCoreStorages.exposeItems(() -> ModContent.GENERATOR_ENTITY, (generator, side) -> generator);
        for (int tier = 1; tier <= DrillRules.BATTERY_TIERS; tier++) {
            int index = tier - 1;
            BarelyCoreHeld.exposeEnergy(() -> ModContent.BATTERIES.get(index), DrillRules.batteryCapacity(tier),
                    DrillRules.BATTERY_RATE, DrillRules.BATTERY_RATE);
        }

        BarelyCorePayloads.playToServer(BuildPayload.TYPE, BuildPayload.CODEC, (payload, player) -> {
            if (player.containerMenu instanceof AssemblyTableMenu table) {
                table.requestBuild(player, payload.recipe());
            }
        });
        BarelyCorePayloads.playToClient(HarvestPayload.TYPE, HarvestPayload.CODEC,
                (payload, player) -> com.itmecasey.arcdriller.client.ReturningItems.add(payload));

        BarelyCorePayloads.playToClient(com.itmecasey.arcdriller.net.PagesPayload.TYPE, com.itmecasey.arcdriller.net.PagesPayload.CODEC,
                (payload, player) -> com.itmecasey.arcdriller.compat.AssemblyPages.setPages(payload.pages()));

        BarelyCoreEvents.serverStarted(server -> ArcApi.read(new ScriptReads(server)));
        BarelyCoreEvents.serverStopping(server -> ArcApi.read(null));

        // optional scripting: the ArcDriller global for ModJS, and a helper script for KubeJS
        if (BarelyCoreMods.isLoaded("modjs")) {
            ModJsBridge.install();
        }
        if (BarelyCoreMods.isLoaded("kubejs")) {
            KubeJsBridge.install(gameDir);
        }
    }

    /** Opens the Assembly Table's menu. */
    public static void openTable(ServerPlayer player, Component title, BlockPos pos) {
        Menus.TABLE.open(player, title, pos,
                (id, inventory, opener) -> new AssemblyTableMenu(id, inventory, ContainerLevelAccess.create(player.level(), pos)));
    }

    /** Registers each name in a registry; the value is only asked for when the game registers it. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(ResourceKey<? extends Registry> registry, List<String> names,
            java.util.function.Function<String, Supplier<?>> values) {
        List<Entry> entries = new ArrayList<>();
        for (String name : names) {
            Supplier<?> value = values.apply(name);
            entries.add(new Entry(ModContent.MODID, name, (java.util.function.Function<net.minecraft.resources.ResourceLocation, Object>) id -> value.get()));
        }
        BarelyCoreRegistrations.registerAll((ResourceKey) registry, (Iterable) entries);
    }
}
