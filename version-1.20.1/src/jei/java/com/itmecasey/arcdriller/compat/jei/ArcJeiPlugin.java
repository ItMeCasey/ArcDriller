package com.itmecasey.arcdriller.compat.jei;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.compat.AssemblyPages;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** JEI: the Assembly Table's recipes. JEI finds this class by its annotation, so only JEI loads it. */
@JeiPlugin
public class ArcJeiPlugin implements IModPlugin {
    private static final RecipeType<AssemblyPages.Page> TYPE = RecipeType.create(AssemblyPages.CATEGORY.getNamespace(), AssemblyPages.CATEGORY.getPath(), AssemblyPages.Page.class);

    private static IJeiRuntime runtime;

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    /** For the dev check: opens the Assembly Table's pages. */
    public static void show() {
        runtime.getRecipesGui().showTypes(List.of(TYPE));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return new net.minecraft.resources.ResourceLocation(ModContent.MODID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TYPE, AssemblyPages.pages());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new net.minecraft.world.item.ItemStack(ModContent.TABLE), TYPE);
        // the generator burns what a furnace burns
        registration.addRecipeCatalyst(new net.minecraft.world.item.ItemStack(ModContent.GENERATOR), RecipeTypes.FUELING);
    }

    private static final class Category implements IRecipeCategory<AssemblyPages.Page> {
        private final IDrawable icon;

        Category(IGuiHelper gui) {
            this.icon = gui.createDrawableItemLike(ModContent.TABLE);
        }

        @Override
        public RecipeType<AssemblyPages.Page> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return AssemblyPages.title();
        }

        @Override
        public int getWidth() {
            return AssemblyPages.WIDTH;
        }

        @Override
        public int getHeight() {
            return AssemblyPages.HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, AssemblyPages.Page page, IFocusGroup focuses) {
            for (int i = 0; i < page.inputs().size(); i++) {
                builder.addInputSlot(AssemblyPages.inputX(i) + 1, AssemblyPages.inputY(i) + 1).setStandardSlotBackground()
                        .addItemStacks(page.inputs().get(i));
            }
            builder.addOutputSlot(AssemblyPages.OUTPUT_X + 1, AssemblyPages.OUTPUT_Y + 1).setOutputSlotBackground().addItemStack(page.output());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, AssemblyPages.Page page, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(AssemblyPages.ARROW_X - 2, AssemblyPages.OUTPUT_Y);
        }

        @Override
        public ResourceLocation getRegistryName(AssemblyPages.Page page) {
            return page.id();
        }
    }
}
