package com.itmecasey.arcdriller.recipe;

import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** A battery pack plus some material becomes the next tier and keeps its charge (the transmute recipe of newer versions). */
public class BatteryUpgradeRecipe extends CustomRecipe {
    public static final RecipeSerializer<BatteryUpgradeRecipe> SERIALIZER = new RecipeSerializer<>() {
        private Item item(JsonObject json, String key) {
            return BuiltInRegistries.ITEM.get(new ResourceLocation(GsonHelper.getAsString(json, key)));
        }

        @Override
        public BatteryUpgradeRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new BatteryUpgradeRecipe(id, item(json, "input"), item(json, "material"),
                    GsonHelper.getAsInt(json, "material_count"), item(json, "result"));
        }

        @Override
        public BatteryUpgradeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new BatteryUpgradeRecipe(id, buf.readById(BuiltInRegistries.ITEM), buf.readById(BuiltInRegistries.ITEM),
                    buf.readVarInt(), buf.readById(BuiltInRegistries.ITEM));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, BatteryUpgradeRecipe recipe) {
            buf.writeId(BuiltInRegistries.ITEM, recipe.input);
            buf.writeId(BuiltInRegistries.ITEM, recipe.material);
            buf.writeVarInt(recipe.count);
            buf.writeId(BuiltInRegistries.ITEM, recipe.result);
        }
    };

    private final Item input;
    private final Item material;
    private final int count;
    private final Item result;

    public BatteryUpgradeRecipe(ResourceLocation id, Item input, Item material, int count, Item result) {
        super(id, CraftingBookCategory.MISC);
        this.input = input;
        this.material = material;
        this.count = count;
        this.result = result;
    }

    private ItemStack pack(CraftingContainer grid) {
        ItemStack pack = ItemStack.EMPTY;
        int materials = 0;
        for (int slot = 0; slot < grid.getContainerSize(); slot++) {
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
    public boolean matches(CraftingContainer grid, Level level) {
        return !pack(grid).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
        ItemStack made = new ItemStack(result);
        ArcDrillItem.setEnergy(made, ArcDrillItem.energy(pack(grid)));
        return made;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= count + 1;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return new ItemStack(result);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
