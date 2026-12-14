package com.itmecasey.arcdriller;

import com.itmecasey.arcdriller.block.AssemblyTableBlock;
import com.itmecasey.arcdriller.block.ChargingStationBlock;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseEffects;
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

    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    public static final ArcDrillItem DRILL;
    public static final ChargingStationBlock STATION;
    public static final AssemblyTableBlock TABLE;
    public static final BlockEntityType<ChargingStationBlockEntity> STATION_ENTITY;

    static {
        DRILL = new ArcDrillItem(itemProps("arc_drill").stacksTo(1)
                .component(DataComponents.USE_EFFECTS, new UseEffects(true, true, 1.0F)));
        ITEMS.put("arc_drill", DRILL);
        STATION = new ChargingStationBlock(BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, id("charging_station")))
                .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
        ITEMS.put("charging_station", new BlockItem(STATION, itemProps("charging_station").useBlockDescriptionPrefix()));
        TABLE = new AssemblyTableBlock(BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, id("assembly_table")))
                .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
        ITEMS.put("assembly_table", new BlockItem(TABLE, itemProps("assembly_table").useBlockDescriptionPrefix()));
        STATION_ENTITY = new BlockEntityType<>(ChargingStationBlockEntity::new, Set.of(STATION));
        for (String name : new String[] {"copper_coil", "quartz_lens", "insulated_casing", "arc_exciter", "flux_resonator",
                "capacitor_bank_cell", "singularity_lens", "cryo_coil"}) {
            ITEMS.put(name, new Item(itemProps(name)));
        }
    }

    private ModContent() {
    }

    private static Item.Properties itemProps(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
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
