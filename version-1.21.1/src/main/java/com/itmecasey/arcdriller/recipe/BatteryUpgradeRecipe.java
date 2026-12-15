package com.itmecasey.arcdriller.recipe;

import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** A battery pack plus some material becomes the next tier and keeps its charge (the transmute recipe of newer versions). */
public class BatteryUpgradeRecipe extends CustomRecipe {
    private static final MapCodec<BatteryUpgradeRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("input").forGetter(r -> r.input),
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("material").forGetter(r -> r.material),
                    ExtraCodecs.POSITIVE_INT.fieldOf("material_count").forGetter(r -> r.count),
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("result").forGetter(r -> r.result))
            .apply(i, BatteryUpgradeRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, BatteryUpgradeRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(net.minecraft.core.registries.Registries.ITEM), r -> r.input,
            ByteBufCodecs.registry(net.minecraft.core.registries.Registries.ITEM), r -> r.material,
            ByteBufCodecs.VAR_INT, r -> r.count,
            ByteBufCodecs.registry(net.minecraft.core.registries.Registries.ITEM), r -> r.result,
            BatteryUpgradeRecipe::new);
    public static final RecipeSerializer<BatteryUpgradeRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<BatteryUpgradeRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BatteryUpgradeRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    };

    private final Item input;
    private final Item material;
    private final int count;
    private final Item result;

    public BatteryUpgradeRecipe(Item input, Item material, int count, Item result) {
        super(CraftingBookCategory.MISC);
        this.input = input;
        this.material = material;
        this.count = count;
        this.result = result;
    }

    private ItemStack pack(CraftingInput grid) {
        ItemStack pack = ItemStack.EMPTY;
        int materials = 0;
        for (int slot = 0; slot < grid.size(); slot++) {
            ItemStack stack = grid.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(input) && pack.isEmpty()) {
                pack = stack;
            } else if (stack.is(material)) {
                materials++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return materials == count ? pack : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput grid, Level level) {
        return !pack(grid).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput grid, HolderLookup.Provider registries) {
        ItemStack made = new ItemStack(result);
        ArcDrillItem.setEnergy(made, ArcDrillItem.energy(pack(grid)));
        return made;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= count + 1;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(result);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
