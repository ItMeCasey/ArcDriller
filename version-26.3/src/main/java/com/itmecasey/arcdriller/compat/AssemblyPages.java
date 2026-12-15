package com.itmecasey.arcdriller.compat;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.recipe.AssemblyRecipe;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * What every recipe viewer shows for the Assembly Table: the recipes the server sent, and one layout for them. No viewer
 * classes are used here, so it loads with or without any viewer installed.
 */
public final class AssemblyPages {
    /** Built from the constant alone: viewers load their plugins before the items exist. */
    public static final Identifier CATEGORY = Identifier.fromNamespaceAndPath(ModContent.MODID, "assembly");
    public static final Identifier FUEL_CATEGORY = Identifier.fromNamespaceAndPath(ModContent.MODID, "generator_fuel");
    public static final int SLOT = 18;
    public static final int PAD = 6;
    public static final int WIDTH = 116;
    public static final int HEIGHT = 2 * PAD + 2 * SLOT;
    public static final int ARROW_X = PAD + 3 * SLOT + 5;
    public static final int OUTPUT_X = WIDTH - PAD - SLOT;
    public static final int OUTPUT_Y = PAD + SLOT / 2;

    /** One recipe: up to six stacks of alternatives, each alternative with its count, and what comes out. */
    public record Page(Identifier id, List<List<ItemStack>> inputs, ItemStack output) {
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

    /** Takes the recipes the server has just sent, grouped parts first and chips last. */
    public static void set(List<? extends java.util.Map.Entry<Identifier, AssemblyRecipe>> recipes) {
        pages = recipes.stream()
                .sorted(Comparator.<java.util.Map.Entry<Identifier, AssemblyRecipe>, AssemblyRecipe.Category>comparing(e -> e.getValue().category())
                        .thenComparing(e -> e.getKey().toString()))
                .map(e -> page(e.getKey(), e.getValue()))
                .toList();
    }

    private static Page page(Identifier id, AssemblyRecipe recipe) {
        List<List<ItemStack>> inputs = recipe.ingredients().stream()
                .map(counted -> counted.ingredient().items().map(item -> new ItemStack(item.value(), counted.count())).toList())
                .toList();
        return new Page(id, inputs, recipe.result().create());
    }
}
