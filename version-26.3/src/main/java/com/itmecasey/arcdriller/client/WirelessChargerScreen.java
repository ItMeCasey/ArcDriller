package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.WirelessChargerBlockEntity;
import com.itmecasey.arcdriller.menu.WirelessChargerMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.Gauge;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Arc Wireless Charger: an energy gauge, what it is doing and its chips in Core's upgrade strip. */
public class WirelessChargerScreen extends CoreContainerScreen<WirelessChargerMenu> {
    private static final int FE_COLOR = 0xFF35D6F0;

    private Gauge gauge;

    public WirelessChargerScreen(WirelessChargerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    protected void initWidgets() {
        gauge = addRenderableWidget(new Gauge(panelLeft() + 10, panelTop() + 20, 14, 52, Component.translatable("gui.arcdriller.energy"), "FE"));
        UpgradeStrip strip = new UpgradeStrip(panelLeft(), panelTop(), WirelessChargerMenu.STRIP,
                i -> menu.slots.get(WirelessChargerMenu.FIRST_CHIP + i).hasItem(),
                java.util.stream.IntStream.range(0, WirelessChargerBlockEntity.CHIPS.length).mapToObj(WirelessChargerScreen::chip).toList());
        addRenderableOnly(strip);
        addExtraArea(strip::area);
    }

    @Override
    protected void updateWidgets() {
        gauge.update(menu.energy(), menu.capacity(), FE_COLOR);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int x = panelLeft();
        int y = panelTop();
        canvas.text(Component.translatable("tooltip.arcdriller.energy", menu.energy(), menu.capacity()), x + 34, y + 22,
                canvas.color(Color.TEXT));
        canvas.text(Component.translatable("gui.arcdriller.rate", menu.rate()), x + 34, y + 33, canvas.color(Color.TEXT_MUTED));
        canvas.text(Component.translatable("gui.arcdriller.charger_range", menu.range()), x + 34, y + 48, canvas.color(Color.TEXT_MUTED));
        canvas.text(Component.translatable("gui.arcdriller.charging_items", menu.charging()), x + 34, y + 59, canvas.color(Color.TEXT_MUTED));
    }

    private static ItemStack chip(int index) {
        return new ItemStack(ModContent.items().get(WirelessChargerBlockEntity.CHIPS[index] + "_upgrade"));
    }

    @Override
    protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
        int index = menu.slots.indexOf(slot);
        boolean chip = index >= WirelessChargerMenu.FIRST_CHIP && index < WirelessChargerBlockEntity.SLOTS;
        if (!chip || !slot.hasItem()) {
            super.extractSlot(graphics, slot, mouseX, mouseY);
            return;
        }
        // a chip shows its level as a badge instead of a stack count
        ItemStack stack = slot.getItem();
        graphics.item(stack, slot.x, slot.y, slot.x + slot.y * imageWidth);
        if (stack.getCount() > 1) {
            LevelBadge.draw(Canvas.of(graphics), slot.x, slot.y, stack.getCount());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        for (int i = 0; i < WirelessChargerBlockEntity.CHIPS.length; i++) {
            Slot slot = menu.slots.get(WirelessChargerMenu.FIRST_CHIP + i);
            int x = panelLeft() + slot.x;
            int y = panelTop() + slot.y;
            if (!slot.hasItem() && menu.getCarried().isEmpty() && mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                Canvas.of(graphics).tooltip(List.of(chip(i).getHoverName()), mouseX, mouseY);
            }
        }
    }
}
