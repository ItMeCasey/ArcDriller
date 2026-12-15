package com.itmecasey.arcdriller.compat;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.recipe.AssemblyRecipe;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * What every recipe viewer shows for the Assembly Table: the recipes the server sent, and one layout for them. No viewer
 * classes are used here, so it loads with or without any viewer installed.
 */
public final class AssemblyPages {
    /** Built from the constant alone: viewers load their plugins before the items exist. */
    public static final ResourceLocation CATEGORY = ResourceLocation.fromNamespaceAndPath(ModContent.MODID, "assembly");
    public static final ResourceLocation FUEL_CATEGORY = ResourceLocation.fromNamespaceAndPath(ModContent.MODID, "generator_fuel");
    public static final int SLOT = 18;
    public static final int PAD = 6;
    public static final int WIDTH = 116;
    public static final int HEIGHT = 2 * PAD + 2 * SLOT;
    public static final int ARROW_X = PAD + 3 * SLOT + 5;
    public static final int OUTPUT_X = WIDTH - PAD - SLOT;
    public static final int OUTPUT_Y = PAD + SLOT / 2;

    /** One recipe: up to six stacks of alternatives, each alternative with its count, and what comes out. */
    public record Page(ResourceLocation id, List<List<ItemStack>> inputs, ItemStack output) {
    }

    private static List<Page> pages = List.of();

    private AssemblyPages() {
    }

    public static int inputX(int slot) {
        return PAD + slot % 3 * SLOT;
    }

    public static int inputY(int slot) {
        return PAD + slot / 3 * SLOT;
    }

    public static Component title() {
        return Component.translatable("block.arcdriller.assembly_table");
    }

    public static List<Page> pages() {
        return pages;
    }

    /** What the viewers and the table show, from the pages the server sent. */
    public static void setPages(List<Page> sent) {
        pages = List.copyOf(sent);
    }

    /** The server's pages, grouped parts first and chips last. */
    public static List<Page> collect(net.minecraft.server.MinecraftServer server) {
        return server.getRecipeManager().getAllRecipesFor(ModContent.ASSEMBLY).stream()
                .map(holder -> java.util.Map.entry(holder.id(), holder.value())).map(AssemblyPages::sorted).toList()
                .stream().sorted(Comparator.<Sorted, AssemblyRecipe.Category>comparing(s -> s.recipe().category())
                        .thenComparing(s -> s.id().toString()))
                .map(s -> page(s.id(), s.recipe())).toList();
    }

    private record Sorted(ResourceLocation id, AssemblyRecipe recipe) {
    }

    private static Sorted sorted(java.util.Map.Entry<ResourceLocation, AssemblyRecipe> entry) {
        return new Sorted(entry.getKey(), entry.getValue());
    }

    /** Takes the recipes the server has just sent, grouped parts first and chips last. */
    public static void set(List<? extends java.util.Map.Entry<ResourceLocation, AssemblyRecipe>> recipes) {
        pages = recipes.stream()
                .sorted(Comparator.<java.util.Map.Entry<ResourceLocation, AssemblyRecipe>, AssemblyRecipe.Category>comparing(e -> e.getValue().category())
                        .thenComparing(e -> e.getKey().toString()))
                .map(e -> page(e.getKey(), e.getValue()))
                .toList();
    }

    private static Page page(ResourceLocation id, AssemblyRecipe recipe) {
        List<List<ItemStack>> inputs = recipe.ingredients().stream()
                .map(counted -> java.util.Arrays.stream(counted.ingredient().getItems()).map(item -> item.copyWithCount(counted.count())).toList())
                .toList();
        return new Page(id, inputs, recipe.result().copy());
    }
}
