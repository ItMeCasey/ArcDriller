package com.itmecasey.arcdriller.compat.rei;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.compat.AssemblyPages;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import me.shedaniel.rei.plugin.common.BuiltinPlugin;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;

/** REI: the Assembly Table's recipes. REI finds this class by its annotation, so only REI loads it. */
@REIPluginClient
public class ArcReiPlugin implements REIClientPlugin {
    private static final CategoryIdentifier<PageDisplay> ID = CategoryIdentifier.of(AssemblyPages.CATEGORY);

    /** For the dev check: opens the Assembly Table's pages. */
    public static void show() {
        ViewSearchBuilder.builder().addCategory(ID).open();
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new Category());
        registry.configure(ID, config -> config.addWorkstations(EntryStacks.of(ModContent.TABLE)));
        // the generator burns what a furnace burns
        registry.addWorkstations(BuiltinPlugin.FUEL, EntryStacks.of(ModContent.GENERATOR));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (AssemblyPages.Page page : AssemblyPages.pages()) {
            registry.add(new PageDisplay(page));
        }
    }

    /** One recipe as REI sees it. */
    static final class PageDisplay extends BasicDisplay {
        /** These displays never travel, so the serializer only exists because REI asks every display for one. */
        private static final DisplaySerializer<PageDisplay> SERIALIZER = DisplaySerializer.of(
                MapCodec.unit(() -> {
                    throw new UnsupportedOperationException("Arc Driller REI displays are client-side only");
                }),
                StreamCodec.of((buf, display) -> {
                    throw new UnsupportedOperationException("Arc Driller REI displays are client-side only");
                }, buf -> {
                    throw new UnsupportedOperationException("Arc Driller REI displays are client-side only");
                }),
                false);

        PageDisplay(AssemblyPages.Page page) {
            super(page.inputs().stream().map(EntryIngredients::ofItemStacks).toList(),
                    List.of(EntryIngredients.of(page.output())), Optional.of(page.id()));
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return ID;
        }

        @Override
        public DisplaySerializer<? extends PageDisplay> getSerializer() {
            return SERIALIZER;
        }
    }

    private static final class Category implements DisplayCategory<PageDisplay> {
        @Override
        public CategoryIdentifier<? extends PageDisplay> getCategoryIdentifier() {
            return ID;
        }

        @Override
        public Component getTitle() {
            return AssemblyPages.title();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(ModContent.TABLE);
        }

        @Override
        public int getDisplayHeight() {
            return AssemblyPages.HEIGHT + 8;
        }

        @Override
        public int getDisplayWidth(PageDisplay display) {
            return AssemblyPages.WIDTH + 8;
        }

        @Override
        public List<Widget> setupDisplay(PageDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int ox = bounds.x + 4;
            int oy = bounds.y + 4;
            List<EntryIngredient> inputs = display.getInputEntries();
            for (int i = 0; i < inputs.size(); i++) {
                widgets.add(Widgets.createSlot(new Point(ox + AssemblyPages.inputX(i) + 1, oy + AssemblyPages.inputY(i) + 1))
                        .entries(inputs.get(i)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(ox + AssemblyPages.ARROW_X - 2, oy + AssemblyPages.OUTPUT_Y)));
            widgets.add(Widgets.createSlot(new Point(ox + AssemblyPages.OUTPUT_X + 1, oy + AssemblyPages.OUTPUT_Y + 1))
                    .entries(display.getOutputEntries().get(0)).markOutput());
            return widgets;
        }
    }
}
