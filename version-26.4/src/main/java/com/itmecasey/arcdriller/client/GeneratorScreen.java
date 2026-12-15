package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.GeneratorBlockEntity;
import com.itmecasey.arcdriller.menu.GeneratorMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.Gauge;
import com.itmecasey.barelycore.api.client.widget.ProgressBar;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Arc Generator: an energy gauge, the fuel burning and its chips in Core's upgrade strip. */
public class GeneratorScreen extends CoreContainerScreen<GeneratorMenu> {
    private static final int FE_COLOR = 0xFF35D6F0;

    private Gauge gauge;
    private ProgressBar flame;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    protected void initWidgets() {
        gauge = addRenderableWidget(new Gauge(panelLeft() + 10, panelTop() + 20, 14, 52, Component.translatable("gui.arcdriller.energy"), "FE"));
        flame = addRenderableWidget(new ProgressBar(panelLeft() + 34, panelTop() + 47, 16, 4, Component.translatable("gui.arcdriller.burning")));
        UpgradeStrip strip = new UpgradeStrip(panelLeft(), panelTop(), GeneratorMenu.STRIP,
                i -> menu.slots.get(GeneratorMenu.FIRST_CHIP + i).hasItem(),
                java.util.stream.IntStream.range(0, GeneratorBlockEntity.CHIPS.length).mapToObj(GeneratorScreen::chip).toList());
        addRenderableWidget(strip);
        addExtraArea(strip::area);
    }

    @Override
    protected void updateWidgets() {
        hideChipCounts();
        gauge.update(menu.energy(), menu.capacity(), FE_COLOR);
        flame.update(Math.round(menu.flame() * 1000), 1000);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int x = panelLeft();
        int y = panelTop();
        canvas.text(Component.translatable("tooltip.arcdriller.energy", menu.energy(), menu.capacity()), x + 34, y + 22,
                canvas.color(Color.TEXT));
        canvas.text(Component.translatable("gui.arcdriller.rate", menu.rate()), x + 34, y + 33, canvas.color(Color.TEXT_MUTED));
    }

    private static ItemStack chip(int index) {
        return new ItemStack(ModContent.items().get(GeneratorBlockEntity.CHIPS[index] + "_upgrade"));
    }

    private boolean isChip(Slot slot) {
        int index = menu.slots.indexOf(slot);
        return index >= GeneratorMenu.FIRST_CHIP && index < GeneratorBlockEntity.SLOTS;
    }

    /** A chip shows its level as a badge, so its slot draws no stack count of its own. */
    private void hideChipCounts() {
        for (GuiEventListener child : children()) {
            if (child instanceof SlotWidget widget && isChip(widget.slot()) && widget.slot().hasItem()) {
                widget.overrideItemToRender(widget.slot().getItem(), "");
            }
        }
    }

    @Override
    protected void extractSlots(GuiGraphicsExtractor graphics) {
        super.extractSlots(graphics);
        graphics.pose().pushMatrix();
        graphics.pose().translate(leftPos, topPos);
        for (Slot slot : menu.slots) {
            if (slot.isActive() && isChip(slot) && slot.hasItem() && slot.getItem().getCount() > 1) {
                LevelBadge.draw(Canvas.of(graphics), slot.x, slot.y, slot.getItem().getCount());
            }
        }
        graphics.pose().popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        for (int i = 0; i < GeneratorBlockEntity.CHIPS.length; i++) {
            Slot slot = menu.slots.get(GeneratorMenu.FIRST_CHIP + i);
            int x = panelLeft() + slot.x;
            int y = panelTop() + slot.y;
            if (!slot.hasItem() && menu.getCarried().isEmpty() && mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                Canvas.of(graphics).tooltip(List.of(chip(i).getHoverName()), mouseX, mouseY);
            }
        }
    }
}
