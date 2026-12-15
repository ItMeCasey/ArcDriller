package com.itmecasey.arcdriller.compat.bei;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.compat.AssemblyPages;
import com.itmecasey.bei.api.BeiPlugin;
import com.itmecasey.bei.api.CardPainter;
import com.itmecasey.bei.api.CustomRecipe;
import com.itmecasey.bei.api.IBeiPlugin;
import com.itmecasey.bei.api.ICategoryRegistration;
import com.itmecasey.bei.api.IRecipeRegistration;
import com.itmecasey.bei.api.RecipeCategory;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Barely Enough Items: the Assembly Table's recipes. BEI finds this class by its annotation, so only BEI loads it. */
@BeiPlugin
public class ArcBeiPlugin implements IBeiPlugin {
    private RecipeCategory category;

    @Override
    public void registerCategories(ICategoryRegistration registration) {
        RecipeCategory.Builder builder = RecipeCategory.builder(AssemblyPages.CATEGORY)
                .title(AssemblyPages.title())
                .station(new ItemStack(ModContent.TABLE))
                .size(AssemblyPages.WIDTH, AssemblyPages.HEIGHT);
        for (int i = 0; i < 6; i++) {
            builder.input(AssemblyPages.inputX(i), AssemblyPages.inputY(i));
        }
        category = builder.output(AssemblyPages.OUTPUT_X, AssemblyPages.OUTPUT_Y).painter(new Arrow()).build();
        registration.register(category);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (AssemblyPages.Page page : AssemblyPages.pages()) {
            CustomRecipe.Builder builder = CustomRecipe.builder().id(page.id().toString());
            for (List<ItemStack> input : page.inputs()) {
                builder.input(input);
            }
            registration.add(category, builder.output(page.output()).build());
        }
    }

    private static final class Arrow implements CardPainter {
        @Override
        public void paint(GuiGraphicsExtractor g, CustomRecipe recipe, int mouseX, int mouseY) {
            int x = AssemblyPages.ARROW_X;
            int y = AssemblyPages.OUTPUT_Y + 8;
            g.fill(x, y, x + 14, y + 2, 0xFF8B8B8B);
            g.fill(x + 14, y - 3, x + 16, y + 5, 0xFF8B8B8B);
        }
    }
}
