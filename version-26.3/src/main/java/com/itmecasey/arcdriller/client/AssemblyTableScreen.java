package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.Augments;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.item.ArcTool;
import com.itmecasey.arcdriller.compat.AssemblyPages;
import com.itmecasey.arcdriller.menu.AssemblyTableMenu;
import com.itmecasey.arcdriller.net.BuildPayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.ScrollList;
import com.itmecasey.barelycore.api.client.widget.TabBar;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Assembly Table: a Build tab with every recipe and an Upgrade tab around the drill. */
public class AssemblyTableScreen extends CoreContainerScreen<AssemblyTableMenu> {
    private static final int WIDTH = 176;
    private static final int HEIGHT = 234;

    private int picked;
    private ScrollList list;
    private TextButton build;
    private GlyphButton eject;
    private boolean hadDrill;

    /** Where the drill sits on the Upgrade tab: a framed bay in the middle of the chip slots. */
    private static final int BAY_LEFT = 50;
    private static final int BAY_TOP = 46;
    private static final int BAY_RIGHT = 126;
    private static final int BAY_BOTTOM = 108;

    public AssemblyTableScreen(AssemblyTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    /** For the dev tours. */
    public void show(boolean upgrades) {
        menu.showUpgrades(upgrades);
    }

    @Override
    protected void initWidgets() {
        addRenderableWidget(new TabBar(panelLeft() + 8, panelTop() + 18, 2 * TabBar.TAB_WIDTH, List.of(
                new TabBar.Tab(Glyph.CRAFT_ALL, Component.translatable("gui.arcdriller.build")),
                new TabBar.Tab(Glyph.UPGRADE_SPEED, Component.translatable("gui.arcdriller.upgrade"))),
                () -> menu.upgrading() ? 1 : 0, tab -> menu.showUpgrades(tab == 1)));
        list = addRenderableWidget(new ScrollList(panelLeft() + 8, panelTop() + 34, 160, 74,
                () -> AssemblyPages.pages().stream()
                        .map(page -> new ScrollList.Entry(page.output(), page.output().getHoverName())).toList(),
                () -> picked, index -> picked = index));
        eject = addRenderableWidget(GlyphButton.plain(panelLeft() + 82, panelTop() + 32, GlyphButton.SIZE, Glyph.MODE_EXPORT,
                () -> false, () -> sendButton(AssemblyTableMenu.EJECT), Component.translatable("gui.arcdriller.eject")));
        build = addRenderableWidget(new TextButton(panelLeft() + 120, panelTop() + 18, 48,
                Component.translatable("gui.arcdriller.build"), () -> {
                    if (page() != null) {
                        BarelyCorePayloads.sendToServer(new BuildPayload(page().id()));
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
        boolean drill = menu.slots.get(AssemblyTableMenu.DRILL_SLOT).hasItem();
        // a drill that arrives while the Build tab is showing (shift-click) opens the tab it sits on
        if (drill && !hadDrill && !menu.upgrading()) {
            menu.showUpgrades(true);
        }
        hadDrill = drill;
        eject.visible = menu.upgrading() && drill;
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int x = panelLeft();
        int y = panelTop();
        if (menu.upgrading()) {
            drawBay(canvas);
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
            // two rows of three under the list, each count beside its icon; no recipe has more than six
            int left = x + 8 + i % 3 * 54;
            int top = y + 112 + i / 3 * 18;
            ItemStack shown = input.get((int) (System.currentTimeMillis() / 1000 % input.size()));
            canvas.fakeItem(shown, left, top);
            int need = shown.getCount();
            int have = carried(input);
            canvas.text(Component.literal(Math.min(have, 99) + "/" + need), left + 19, top + 4,
                    canvas.color(have >= need ? Color.ACCENT : Color.TEXT_MUTED));
        }
    }

    /** The frame the drill sits in, and a faded drill in the slot below when there is none. */
    private void drawBay(Canvas canvas) {
        int x = panelLeft();
        int y = panelTop();
        int accent = canvas.color(Color.ACCENT);
        canvas.fill(x + BAY_LEFT, y + BAY_TOP, x + BAY_RIGHT, y + BAY_TOP + 1, accent);
        canvas.fill(x + BAY_LEFT, y + BAY_BOTTOM - 1, x + BAY_RIGHT, y + BAY_BOTTOM, accent);
        canvas.fill(x + BAY_LEFT, y + BAY_TOP, x + BAY_LEFT + 1, y + BAY_BOTTOM, accent);
        canvas.fill(x + BAY_RIGHT - 1, y + BAY_TOP, x + BAY_RIGHT, y + BAY_BOTTOM, accent);
        Slot slot = menu.slots.get(AssemblyTableMenu.DRILL_SLOT);
        if (!slot.hasItem()) {
            canvas.fakeItem(new ItemStack(ModContent.DRILL), x + slot.x, y + slot.y);
            canvas.nextLayer();
            canvas.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xB0000000 | canvas.color(Color.SLOT) & 0xFFFFFF);
        }
    }

    private boolean inBay(double x, double y) {
        return menu.upgrading() && x >= panelLeft() + BAY_LEFT && x < panelLeft() + BAY_RIGHT
                && y >= panelTop() + BAY_TOP && y < panelTop() + BAY_BOTTOM;
    }

    /** A tool dragged onto the bay goes in when it is let go. */
    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        Slot bay = menu.slots.get(AssemblyTableMenu.DRILL_SLOT);
        if (inBay(event.x(), event.y()) && !bay.hasItem() && bay.mayPlace(menu.getCarried())) {
            minecraft.gameMode.handleContainerInput(menu.containerId, AssemblyTableMenu.DRILL_SLOT, 0, ContainerInput.PICKUP, minecraft.player);
        }
        return super.mouseReleased(event);
    }

    /** Clicking the bay takes the drill out, or puts the one in hand in, as clicking its slot does. */
    @Override
    protected boolean onClick(double x, double y, MouseKey key) {
        if (menu.upgrading() && key != MouseKey.OTHER && x >= panelLeft() + BAY_LEFT && x < panelLeft() + BAY_RIGHT
                && y >= panelTop() + BAY_TOP && y < panelTop() + BAY_BOTTOM) {
            minecraft.gameMode.handleContainerInput(menu.containerId, AssemblyTableMenu.DRILL_SLOT, key == MouseKey.RIGHT ? 1 : 0,
                    ContainerInput.PICKUP, minecraft.player);
            return true;
        }
        return super.onClick(x, y, key);
    }

    /** A faded chip in each empty augment slot says what belongs there. */
    private void drawEmptyChips(Canvas canvas) {
        for (int i = 0; i < menu.augments().size(); i++) {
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

    private ItemStack chip(int index) {
        return new ItemStack(Augments.chip(menu.augments().get(index)));
    }

    @Override
    protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
        int index = menu.slots.indexOf(slot);
        boolean chip = index >= AssemblyTableMenu.FIRST_CHIP && index < AssemblyTableMenu.FIRST_CHIP + menu.augments().size();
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

    /** The drill, large, between the chip slots. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        ItemStack drill = menu.slots.get(AssemblyTableMenu.DRILL_SLOT).getItem();
        if (menu.upgrading() && !drill.isEmpty()) {
            // the model as held, with every augment on it, in place of the flat icon; its item file draws it large
            ItemStack preview = drill.copy();
            if (drill.getItem() instanceof ArcTool tool && tool.previewModel() != null) {
                preview.set(DataComponents.ITEM_MODEL, tool.previewModel());
            }
            graphics.item(preview, panelLeft() + 80, panelTop() + 66);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        Canvas canvas = Canvas.of(graphics);
        for (int i = 0; menu.upgrading() && i < menu.augments().size(); i++) {
            Slot slot = menu.slots.get(AssemblyTableMenu.FIRST_CHIP + i);
            int x = panelLeft() + slot.x;
            int y = panelTop() + slot.y;
            if (!slot.hasItem() && menu.getCarried().isEmpty() && mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                canvas.tooltip(List.of(chip(i).getHoverName()), mouseX, mouseY);
            }
        }
    }
}
