package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.WirelessChargerBlockEntity;
import com.itmecasey.arcdriller.menu.WirelessChargerMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.widget.GhostSlot;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.TabBar;
import com.itmecasey.barelycore.api.gui.Glyph;
import java.util.ArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.Gauge;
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

/** The Arc Wireless Charger: an energy gauge, what it is doing and its chips in Core's upgrade strip. */
public class WirelessChargerScreen extends CoreContainerScreen<WirelessChargerMenu> {
    private static final int FE_COLOR = 0xFF35D6F0;

    private static final String[] KINDS = {"armor", "weapons", "cells", "other"};

    private final List<net.minecraft.client.gui.components.AbstractWidget> settingsWidgets = new ArrayList<>();
    private Gauge gauge;
    private boolean settings;

    public WirelessChargerScreen(WirelessChargerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 230);
    }

    /** For the dev tours. */
    public void show(boolean settingsPage) {
        settings = settingsPage;
    }

    private void send(int what, int value) {
        sendButton(WirelessChargerMenu.button(what, value));
    }

    @Override
    protected void initWidgets() {
        settingsWidgets.clear();
        addRenderableWidget(new TabBar(panelLeft() + 8, panelTop() + 18, 2 * TabBar.TAB_WIDTH, List.of(
                new TabBar.Tab(Glyph.ENERGY, Component.translatable("gui.arcdriller.energy")),
                new TabBar.Tab(Glyph.FILTER_BLACKLIST, Component.translatable("gui.arcdriller.charger_settings"))),
                () -> settings ? 1 : 0, tab -> settings = tab == 1));
        for (int i = 0; i < KINDS.length; i++) {
            int place = i;
            int y = panelTop() + 39 + i * 17;
            if (i > 0) {
                settingsWidgets.add(addRenderableWidget(GlyphButton.plain(panelLeft() + 136, y, GlyphButton.SIZE, Glyph.PRIORITY_UP,
                        () -> false, () -> send(WirelessChargerMenu.UP, place), Component.translatable("gui.arcdriller.move_up"))));
            }
            if (i < KINDS.length - 1) {
                settingsWidgets.add(addRenderableWidget(GlyphButton.plain(panelLeft() + 153, y, GlyphButton.SIZE, Glyph.PRIORITY_DOWN,
                        () -> false, () -> send(WirelessChargerMenu.DOWN, place), Component.translatable("gui.arcdriller.move_down"))));
            }
        }
        for (int i = 0; i < WirelessChargerBlockEntity.BLACKLIST; i++) {
            int place = i;
            settingsWidgets.add(addRenderableWidget(new GhostSlot(panelLeft() + WirelessChargerMenu.INVENTORY_X - 1 + i * 18, panelTop() + 122,
                    () -> menu.blacklisted(place), ItemStack.EMPTY, () -> send(WirelessChargerMenu.ITEM + place, 0),
                    Component.translatable("gui.arcdriller.blacklist"))
                    .onDrop(stack -> send(WirelessChargerMenu.ITEM + place, BuiltInRegistries.ITEM.getId(stack.getItem()) + 1))));
        }
        gauge = addRenderableWidget(new Gauge(panelLeft() + 10, panelTop() + 42, 14, 90, Component.translatable("gui.arcdriller.energy"), "FE"));
        UpgradeStrip strip = new UpgradeStrip(panelLeft(), panelTop(), WirelessChargerMenu.STRIP,
                i -> menu.slots.get(WirelessChargerMenu.FIRST_CHIP + i).hasItem(),
                java.util.stream.IntStream.range(0, WirelessChargerBlockEntity.CHIPS.length).mapToObj(WirelessChargerScreen::chip).toList());
        addRenderableWidget(strip);
        addExtraArea(strip::area);
    }

    @Override
    protected void updateWidgets() {
        hideChipCounts();
        gauge.update(menu.energy(), menu.capacity(), FE_COLOR);
        gauge.setVisible(!settings);
        settingsWidgets.forEach(widget -> widget.setVisible(settings));
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int x = panelLeft();
        int y = panelTop();
        if (settings) {
            int[] order = menu.order();
            for (int i = 0; i < order.length; i++) {
                canvas.text(Component.literal(i + 1 + ".  ").append(Component.translatable("gui.arcdriller.priority." + KINDS[order[i]])),
                        x + 10, y + 42 + i * 17, canvas.color(Color.TEXT));
            }
            canvas.text(Component.translatable("gui.arcdriller.blacklist"), x + 8, y + 111, canvas.color(Color.TEXT));
            return;
        }
        canvas.text(Component.translatable("tooltip.arcdriller.energy", menu.energy(), menu.capacity()), x + 34, y + 44,
                canvas.color(Color.TEXT));
        canvas.text(Component.translatable("gui.arcdriller.rate", menu.rate()), x + 34, y + 55, canvas.color(Color.TEXT_MUTED));
        canvas.text(Component.translatable("gui.arcdriller.charger_range", menu.range()), x + 34, y + 70, canvas.color(Color.TEXT_MUTED));
        canvas.text(Component.translatable("gui.arcdriller.charging_items", menu.charging()), x + 34, y + 81, canvas.color(Color.TEXT_MUTED));
    }

    private static ItemStack chip(int index) {
        return new ItemStack(ModContent.items().get(WirelessChargerBlockEntity.CHIPS[index] + "_upgrade"));
    }

    private boolean isChip(Slot slot) {
        int index = menu.slots.indexOf(slot);
        return index >= WirelessChargerMenu.FIRST_CHIP && index < WirelessChargerBlockEntity.SLOTS;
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
