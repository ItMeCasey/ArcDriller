package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.compat.AssemblyPages;
import com.itmecasey.arcdriller.menu.AssemblyTableMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.ScrollList;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Assembly Table: a Build tab with every recipe and an Upgrade tab around the drill. */
public class AssemblyTableScreen extends CoreContainerScreen<AssemblyTableMenu> {
    /** Sends the Build button to the server; the loader sets it. */
    public static Consumer<Identifier> sendBuild = id -> { };

    private static final int WIDTH = 176;
    private static final int HEIGHT = 234;
    private static final int TAB_WIDTH = 60;

    private int picked;
    private ScrollList list;
    private TextButton build;

    public AssemblyTableScreen(AssemblyTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    /** For the dev tours. */
    public void show(boolean upgrades) {
        menu.showUpgrades(upgrades);
    }

    @Override
    protected void initWidgets() {
        addRenderableWidget(new TextButton(panelLeft() + 8, panelTop() + 18, TAB_WIDTH,
                Component.translatable("gui.arcdriller.build"), () -> menu.showUpgrades(false)));
        addRenderableWidget(new TextButton(panelLeft() + 8 + TAB_WIDTH + 2, panelTop() + 18, TAB_WIDTH,
                Component.translatable("gui.arcdriller.upgrade"), () -> menu.showUpgrades(true)));
        list = addRenderableWidget(new ScrollList(panelLeft() + 8, panelTop() + 34, 160, 74,
                () -> AssemblyPages.pages().stream()
                        .map(page -> new ScrollList.Entry(page.output(), page.output().getHoverName())).toList(),
                () -> picked, index -> picked = index));
        build = addRenderableWidget(new TextButton(panelLeft() + 130, panelTop() + 116, 38,
                Component.translatable("gui.arcdriller.build"), () -> {
                    if (page() != null) {
                        sendBuild.accept(page().id());
                    }
                }));
    }

    private AssemblyPages.Page page() {
        List<AssemblyPages.Page> pages = AssemblyPages.pages();
        return picked < pages.size() ? pages.get(picked) : null;
    }

    /** How many of an ingredient the player carries. */
    private int carried(List<ItemStack> alternatives) {
        int total = 0;
        for (ItemStack stack : minecraft.player.getInventory().getNonEquipmentItems()) {
            if (alternatives.stream().anyMatch(wanted -> wanted.is(stack.getItem()))) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private boolean ready() {
        return page() != null && page().inputs().stream()
                .allMatch(input -> !input.isEmpty() && carried(input) >= input.get(0).getCount());
    }

    @Override
    protected void updateWidgets() {
        list.visible = !menu.upgrading();
        build.visible = !menu.upgrading();
        build.active = ready();
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int x = panelLeft();
        int y = panelTop();
        // the accent line under the chosen tab
        int tab = x + 8 + (menu.upgrading() ? TAB_WIDTH + 2 : 0);
        canvas.fill(tab, y + 30, tab + TAB_WIDTH, y + 31, canvas.color(Color.ACCENT));
        if (menu.upgrading()) {
            drawEmptyChips(canvas);
            return;
        }
        AssemblyPages.Page page = page();
        if (page == null) {
            return;
        }
        for (int i = 0; i < page.inputs().size(); i++) {
            List<ItemStack> input = page.inputs().get(i);
            if (input.isEmpty()) {
                continue;
            }
            // one row under the list, the count under each; no recipe has more than six
            int left = x + 8 + i * 20;
            int top = y + 112;
            ItemStack shown = input.get((int) (System.currentTimeMillis() / 1000 % input.size()));
            canvas.fakeItem(shown, left, top);
            int need = shown.getCount();
            int have = carried(input);
            canvas.text(Component.literal(Math.min(have, 99) + "/" + need), left, top + 16,
                    canvas.color(have >= need ? Color.ACCENT : Color.TEXT_MUTED));
        }
    }

    /** A faded chip in each empty augment slot says what belongs there. */
    private void drawEmptyChips(Canvas canvas) {
        for (int i = 0; i < AssemblyTableMenu.AUGMENTS.size(); i++) {
            Slot slot = menu.slots.get(AssemblyTableMenu.FIRST_CHIP + i);
            if (!slot.hasItem()) {
                int x = panelLeft() + slot.x;
                int y = panelTop() + slot.y;
                canvas.fakeItem(chip(i), x, y);
                canvas.nextLayer();
                canvas.fill(x, y, x + 16, y + 16, 0xB0000000 | canvas.color(Color.SLOT) & 0xFFFFFF);
            }
        }
    }

    private static ItemStack chip(int index) {
        return new ItemStack(ModContent.items().get(AssemblyTableMenu.AUGMENTS.get(index) + "_upgrade"));
    }

    @Override
    protected void renderSlotContents(GuiGraphicsExtractor graphics, ItemStack stack, Slot slot, String count) {
        int index = menu.slots.indexOf(slot);
        boolean chip = index >= AssemblyTableMenu.FIRST_CHIP && index < AssemblyTableMenu.FIRST_CHIP + AssemblyTableMenu.AUGMENTS.size();
        super.renderSlotContents(graphics, stack, slot, chip ? "" : count);
        if (chip && stack.getCount() > 1) {
            LevelBadge.draw(Canvas.of(graphics), slot.x, slot.y, stack.getCount());
        }
    }

    /** The drill, large, between the chip slots. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        ItemStack drill = menu.slots.get(AssemblyTableMenu.DRILL_SLOT).getItem();
        if (menu.upgrading() && !drill.isEmpty()) {
            // the model as held, with every augment on it, in place of the flat icon; its item file draws it large
            ItemStack preview = drill.copy();
            preview.set(DataComponents.ITEM_MODEL, ModContent.id("arc_drill_preview"));
            graphics.item(preview, panelLeft() + 80, panelTop() + 66);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        Canvas canvas = Canvas.of(graphics);
        for (int i = 0; menu.upgrading() && i < AssemblyTableMenu.AUGMENTS.size(); i++) {
            Slot slot = menu.slots.get(AssemblyTableMenu.FIRST_CHIP + i);
            int x = panelLeft() + slot.x;
            int y = panelTop() + slot.y;
            if (!slot.hasItem() && menu.getCarried().isEmpty() && mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                canvas.tooltip(List.of(chip(i).getHoverName()), mouseX, mouseY);
            }
        }
    }
}
