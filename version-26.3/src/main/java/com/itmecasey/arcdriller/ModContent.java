package com.itmecasey.arcdriller;

import com.itmecasey.arcdriller.block.AssemblyTableBlock;
import com.itmecasey.arcdriller.block.ChargingStationBlock;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.block.GeneratorBlock;
import com.itmecasey.arcdriller.block.GeneratorBlockEntity;
import com.itmecasey.arcdriller.menu.GeneratorMenu;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.BatteryPackItem;
import com.itmecasey.arcdriller.item.UpgradeChipItem;
import com.itmecasey.arcdriller.recipe.AssemblyRecipe;
import com.mojang.serialization.Codec;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.network.codec.StreamCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.itmecasey.arcdriller.menu.DrillSettingsMenu;
import com.itmecasey.arcdriller.menu.AssemblyTableMenu;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Every block, item, component and block entity type the mod adds. */
public final class ModContent {
    public static final String MODID = "arcdriller";

    /** FE stored in a drill. */
    public static final DataComponentType<Integer> ENERGY = DataComponentType.<Integer>builder()
            .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();

    /** The augments fitted to a drill: augment name to tier. */
    public static final DataComponentType<Map<String, Integer>> AUGMENTS = DataComponentType.<Map<String, Integer>>builder()
            .persistent(Codec.unboundedMap(Codec.STRING, Codec.intRange(1, 5)))
            .networkSynchronized(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)).build();

    /** What the player chose on the drill's settings page. */
    public static final DataComponentType<DrillSettings> SETTINGS = DataComponentType.<DrillSettings>builder()
            .persistent(RecordCodecBuilder.create(i -> i.group(
                            Codec.BOOL.fieldOf("safe_mining").forGetter(DrillSettings::safeMining),
                            Codec.INT.fieldOf("volume").forGetter(DrillSettings::volume),
                            Codec.INT.fieldOf("width").forGetter(DrillSettings::width),
                            Codec.INT.fieldOf("height").forGetter(DrillSettings::height),
                            Codec.INT.fieldOf("depth").forGetter(DrillSettings::depth),
                            Codec.STRING.xmap(DrillSettings.Filter::valueOf, Enum::name).fieldOf("filter").forGetter(DrillSettings::filter),
                            Codec.STRING.listOf().fieldOf("items").forGetter(DrillSettings::items))
                    .apply(i, DrillSettings::new)))
            .networkSynchronized(StreamCodec.of(
                    (buf, s) -> {
                        buf.writeBoolean(s.safeMining());
                        buf.writeByte(s.volume());
                        buf.writeByte(s.width());
                        buf.writeByte(s.height());
                        buf.writeByte(s.depth());
                        buf.writeByte(s.filter().ordinal());
                        s.items().forEach(item -> ByteBufCodecs.STRING_UTF8.encode(buf, item));
                    },
                    buf -> new DrillSettings(buf.readBoolean(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(),
                            DrillSettings.Filter.values()[buf.readByte()],
                            java.util.stream.IntStream.range(0, DrillSettings.SLOTS).mapToObj(n -> ByteBufCodecs.STRING_UTF8.decode(buf)).toList())))
            .build();

    public static final MenuType<AssemblyTableMenu> TABLE_MENU = new MenuType<>(AssemblyTableMenu::new, FeatureFlags.VANILLA_SET);
    public static final MenuType<DrillSettingsMenu> SETTINGS_MENU = new MenuType<>(DrillSettingsMenu::new, FeatureFlags.VANILLA_SET);

    /** The Assembly Table's recipe type, {@code arcdriller:assembly}. */
    public static final RecipeType<AssemblyRecipe> ASSEMBLY = new RecipeType<>() {
        @Override
        public String toString() {
            return MODID + ":assembly";
        }
    };

    /** The augments with five levels, then those with one. */
    public static final List<String> TIERED_AUGMENTS = List.of("speed", "fortune", "capacity", "range", "width", "height",
            "depth", "efficiency");
    public static final List<String> SINGLE_AUGMENTS = List.of("silk_touch", "auto_smelt");

    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    private static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<>();

    public static final SoundEvent BEAM_HUM = sound("beam_hum");
    public static final SoundEvent DOCK_HUM = sound("dock_hum");
    public static final SoundEvent BLOCK_POP = sound("block_pop");
    public static final SoundEvent TABLE_WORK = sound("assembly_table");

    public static final ArcDrillItem DRILL;
    /** The battery packs, tier I first. */
    public static final List<BatteryPackItem> BATTERIES = new ArrayList<>();
    public static final ChargingStationBlock STATION;
    public static final AssemblyTableBlock TABLE;
    public static final BlockEntityType<ChargingStationBlockEntity> STATION_ENTITY;
    public static final GeneratorBlock GENERATOR;
    public static final BlockEntityType<GeneratorBlockEntity> GENERATOR_ENTITY;
    public static final MenuType<GeneratorMenu> GENERATOR_MENU = new MenuType<>(GeneratorMenu::new, FeatureFlags.VANILLA_SET);

    static {
        DRILL = new ArcDrillItem(itemProps("arc_drill").stacksTo(1)
                .component(DataComponents.USE_EFFECTS, new UseEffects(true, true, 1.0F)));
        ITEMS.put("arc_drill", DRILL);
        for (int tier = 1; tier <= DrillRules.BATTERY_TIERS; tier++) {
            String name = tier == 1 ? "battery_pack" : "battery_pack_" + tier;
            BatteryPackItem battery = new BatteryPackItem(itemProps(name).stacksTo(1), tier);
            BATTERIES.add(battery);
            ITEMS.put(name, battery);
        }
        STATION = new ChargingStationBlock(BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, id("charging_station")))
                .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
        ITEMS.put("charging_station", new BlockItem(STATION, itemProps("charging_station").useBlockDescriptionPrefix()));
        TABLE = new AssemblyTableBlock(BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, id("assembly_table")))
                .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
        ITEMS.put("assembly_table", new BlockItem(TABLE, itemProps("assembly_table").useBlockDescriptionPrefix()));
        STATION_ENTITY = new BlockEntityType<>(ChargingStationBlockEntity::new, Set.of(STATION));
        GENERATOR = new GeneratorBlock(BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, id("generator")))
                .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
                .lightLevel(state -> state.getValue(GeneratorBlock.LIT) ? 10 : 0));
        ITEMS.put("generator", new BlockItem(GENERATOR, itemProps("generator").useBlockDescriptionPrefix()));
        GENERATOR_ENTITY = new BlockEntityType<>(GeneratorBlockEntity::new, Set.of(GENERATOR));
        for (String name : new String[] {"copper_coil", "quartz_lens", "insulated_casing", "arc_exciter", "flux_resonator",
                "capacitor_bank_cell", "singularity_lens", "cryo_coil", "drill_chassis", "pistol_grip", "trigger_assembly", "power_conduit", "control_board",
                "emitter_barrel", "focusing_prongs", "emitter_head", "grip_assembly", "power_pack"}) {
            ITEMS.put(name, new Item(itemProps(name)));
        }
        // a stack of chips is one level a chip
        TIERED_AUGMENTS.forEach(augment -> chip(augment, 5));
        SINGLE_AUGMENTS.forEach(augment -> chip(augment, 1));
    }

    private ModContent() {
    }

    private static void chip(String augment, int levels) {
        String name = augment + "_upgrade";
        ITEMS.put(name, new UpgradeChipItem(itemProps(name).stacksTo(levels), augment));
    }

    private static Item.Properties itemProps(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    private static SoundEvent sound(String name) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(id(name));
        SOUNDS.put(name, event);
        return event;
    }

    public static Map<String, SoundEvent> sounds() {
        return SOUNDS;
    }

    public static Map<String, Item> items() {
        return ITEMS;
    }

    public static CreativeModeTab creativeTab() {
        return CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.arcdriller"))
                .icon(() -> new ItemStack(DRILL))
                .displayItems((params, output) -> ITEMS.values().forEach(output::accept))
                .build();
    }
}
