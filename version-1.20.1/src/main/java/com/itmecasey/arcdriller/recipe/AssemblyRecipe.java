package com.itmecasey.arcdriller.recipe;

import com.itmecasey.arcdriller.Allocation;
import com.itmecasey.arcdriller.ModContent;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Something built on the Assembly Table: up to six ingredients, each with a count, in no particular places. */
public class AssemblyRecipe implements Recipe<AssemblyInput> {
    public static final int MAX_INGREDIENTS = 6;

    /** Which group of the table's list a recipe belongs to. */
    public enum Category {
        PART, ASSEMBLY, DRILL, UPGRADE;
    }

    public record Counted(Ingredient ingredient, int count) {
    }

    public static final RecipeSerializer<AssemblyRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public AssemblyRecipe fromJson(ResourceLocation id, JsonObject json) {
            Category category = Category.valueOf(GsonHelper.getAsString(json, "category").toUpperCase(java.util.Locale.ROOT));
            List<Counted> counted = new ArrayList<>();
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "ingredients")) {
                JsonObject entry = GsonHelper.convertToJsonObject(element, "ingredient");
                counted.add(new Counted(Ingredient.fromJson(entry.get("ingredient")), GsonHelper.getAsInt(entry, "count", 1)));
            }
            if (counted.isEmpty() || counted.size() > MAX_INGREDIENTS) {
                throw new JsonSyntaxException("an assembly recipe has 1 to " + MAX_INGREDIENTS + " ingredients");
            }
            return new AssemblyRecipe(id, category, counted, ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result")));
        }

        @Override
        public AssemblyRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Category category = Category.values()[buf.readVarInt()];
            int size = buf.readVarInt();
            List<Counted> counted = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                counted.add(new Counted(Ingredient.fromNetwork(buf), buf.readVarInt()));
            }
            return new AssemblyRecipe(id, category, counted, buf.readItem());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, AssemblyRecipe recipe) {
            buf.writeVarInt(recipe.category.ordinal());
            buf.writeVarInt(recipe.ingredients.size());
            for (Counted counted : recipe.ingredients) {
                counted.ingredient().toNetwork(buf);
                buf.writeVarInt(counted.count());
            }
            buf.writeItem(recipe.result);
        }
    };

    private final ResourceLocation id;
    private final Category category;
    private final List<Counted> ingredients;
    private final ItemStack result;

    public AssemblyRecipe(ResourceLocation id, Category category, List<Counted> ingredients, ItemStack result) {
        this.id = id;
        this.category = category;
        this.ingredients = ingredients;
        this.result = result;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    public Category category() {
        return category;
    }

    public List<Counted> ingredients() {
        return ingredients;
    }

    public ItemStack result() {
        return result;
    }

    /** How many to take from each of the offered stacks to build this once, or null if they are not enough. */
    public int[] plan(AssemblyInput input) {
        int[] need = ingredients.stream().mapToInt(Counted::count).toArray();
        int[] have = new int[input.size()];
        for (int slot = 0; slot < have.length; slot++) {
            have[slot] = input.getItem(slot).getCount();
        }
        return Allocation.plan(need, have, (ingredient, slot) -> ingredients.get(ingredient).ingredient().test(input.getItem(slot)));
    }

    @Override
    public boolean matches(AssemblyInput input, Level level) {
        return plan(input) != null;
    }

    @Override
    public ItemStack assemble(AssemblyInput input, RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return result;
    }

    /** Kept out of the vanilla recipe book, which has nowhere to put it. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public String getGroup() {
        return "";
    }

    @Override
    public RecipeSerializer<AssemblyRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<AssemblyRecipe> getType() {
        return ModContent.ASSEMBLY;
    }
}
