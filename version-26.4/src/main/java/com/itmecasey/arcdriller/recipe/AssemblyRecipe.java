package com.itmecasey.arcdriller.recipe;

import com.itmecasey.arcdriller.Allocation;
import com.itmecasey.arcdriller.ModContent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Something built on the Assembly Table: up to six ingredients, each with a count, in no particular places. */
public class AssemblyRecipe implements Recipe<AssemblyInput> {
    public static final int MAX_INGREDIENTS = 6;

    /** Which group of the table's list a recipe belongs to. */
    public enum Category implements StringRepresentable {
        PART, ASSEMBLY, DRILL, UPGRADE;

        public static final Codec<Category> CODEC = StringRepresentable.fromEnum(Category::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record Counted(Ingredient ingredient, int count) {
        static final Codec<Counted> CODEC = RecordCodecBuilder.create(i -> i.group(
                        Ingredient.CODEC.fieldOf("ingredient").forGetter(Counted::ingredient),
                        ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(Counted::count))
                .apply(i, Counted::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Counted> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, Counted::ingredient, ByteBufCodecs.VAR_INT, Counted::count, Counted::new);
    }

    private static final MapCodec<AssemblyRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                    Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
                    Category.CODEC.fieldOf("category").forGetter(AssemblyRecipe::category),
                    Counted.CODEC.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(AssemblyRecipe::ingredients),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(AssemblyRecipe::result))
            .apply(i, AssemblyRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, AssemblyRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo,
            ByteBufCodecs.VAR_INT.map(n -> Category.values()[n], Category::ordinal), AssemblyRecipe::category,
            Counted.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)), AssemblyRecipe::ingredients,
            ItemStackTemplate.STREAM_CODEC, AssemblyRecipe::result,
            AssemblyRecipe::new);
    public static final RecipeSerializer<AssemblyRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final Recipe.CommonInfo commonInfo;
    private final Category category;
    private final List<Counted> ingredients;
    private final ItemStackTemplate result;

    public AssemblyRecipe(Recipe.CommonInfo commonInfo, Category category, List<Counted> ingredients, ItemStackTemplate result) {
        this.commonInfo = commonInfo;
        this.category = category;
        this.ingredients = ingredients;
        this.result = result;
    }

    public Category category() {
        return category;
    }

    public List<Counted> ingredients() {
        return ingredients;
    }

    public ItemStackTemplate result() {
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
    public ItemStack assemble(AssemblyInput input) {
        return result.create();
    }

    /** Kept out of the vanilla recipe book, which has nowhere to put it. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return commonInfo.showNotification();
    }

    @Override
    public String group() {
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

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
