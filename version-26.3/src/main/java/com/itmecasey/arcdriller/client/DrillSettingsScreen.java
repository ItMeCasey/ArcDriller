package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.DrillSettings;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.menu.DrillSettingsMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.GhostSlot;
import com.itmecasey.barelycore.api.client.widget.SlideSwitch;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Shift and use with the drill: safe mining, volume, cut size, the fitted augments and the item filter. */
public class DrillSettingsScreen extends CoreContainerScreen<DrillSettingsMenu> {
    private static final int WIDTH = 200;
    private static final int HEIGHT = 232;
    private static final int LABEL = 8;
    private static final int CONTROL = 68;

    private final boolean[] sized = new boolean[3];
    private TextButton filter;

    public DrillSettingsScreen(DrillSettingsMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    private ItemStack drill() {
        return menu.drill(minecraft.player);
    }

    private DrillSettings chosen() {
        return ArcDrillItem.settings(drill());
    }

    /** The cut the fitted chips allow, before the player turns it down. */
    private Upgrades fitted() {
        return new Upgrades(drill().getOrDefault(ModContent.AUGMENTS, Map.of()));
    }

    private void send(int what, int value) {
        sendButton(DrillSettingsMenu.button(what, value));
    }

    @Override
    protected void initWidgets() {
        int y = panelTop();
        addRenderableWidget(new SlideSwitch(panelLeft() + LABEL, y + 18, () -> chosen().safeMining(),
                () -> send(DrillSettingsMenu.SAFE, 0), Component.translatable("gui.arcdriller.safe_mining")));
        addRenderableWidget(new ValueSlider(panelLeft() + CONTROL, y + 33, 124, 0, 100, () -> chosen().volume(),
                v -> send(DrillSettingsMenu.VOLUME, v), Component.translatable("gui.arcdriller.volume")));
        size(0, y + 47, "gui.arcdriller.width", DrillSettingsMenu.WIDTH, Upgrades::width, DrillSettings::width);
        size(1, y + 61, "gui.arcdriller.height", DrillSettingsMenu.HEIGHT, Upgrades::height, DrillSettings::height);
        size(2, y + 75, "gui.arcdriller.depth", DrillSettingsMenu.DEPTH, Upgrades::depth, DrillSettings::depth);
        filter = addRenderableWidget(new TextButton(panelLeft() + CONTROL, y + 108, 60, Component.empty(),
                () -> send(DrillSettingsMenu.FILTER, 0)));
        for (int i = 0; i < DrillSettings.SLOTS; i++) {
            int slot = i;
            addRenderableWidget(new GhostSlot(panelLeft() + DrillSettingsMenu.INVENTORY_X - 1 + i * 18, y + 122, () -> item(slot),
                    ItemStack.EMPTY, () -> send(DrillSettingsMenu.ITEM + slot, 0), Component.translatable("gui.arcdriller.filter"))
                    .onDrop(stack -> send(DrillSettingsMenu.ITEM + slot, BuiltInRegistries.ITEM.getId(stack.getItem()) + 1)));
        }
    }

    private ItemStack item(int slot) {
        String id = chosen().items().get(slot);
        return id.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
    }

    /** A size slider, only when the fitted chips make the cut bigger than one block that way. */
    private void size(int index, int y, String name, int what, ToIntFunction<Upgrades> most, ToIntFunction<DrillSettings> chosen) {
        int limit = most.applyAsInt(fitted());
        sized[index] = limit > 1;
        if (sized[index]) {
            addRenderableWidget(new ValueSlider(panelLeft() + CONTROL, y, 124, 1, limit,
                    () -> Math.min(chosen.applyAsInt(chosen()), most.applyAsInt(fitted())),
                    v -> send(what, v >= most.applyAsInt(fitted()) ? DrillSettings.NO_LIMIT : v), Component.translatable(name)));
        }
    }

    @Override
    protected void updateWidgets() {
        filter.setMessage(Component.translatable("gui.arcdriller.filter." + chosen().filter().name().toLowerCase(Locale.ROOT)));
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int x = panelLeft() + LABEL;
        int y = panelTop();
        label(canvas, "gui.arcdriller.volume", x, y + 35);
        String[] names = {"gui.arcdriller.width", "gui.arcdriller.height", "gui.arcdriller.depth"};
        for (int i = 0; i < sized.length; i++) {
            if (sized[i]) {
                label(canvas, names[i], x, y + 49 + i * 14);
            }
        }
        // the fitted augments, a chip each with its level
        int at = x;
        Map<String, Integer> augments = drill().getOrDefault(ModContent.AUGMENTS, Map.of());
        for (Map.Entry<String, Integer> augment : augments.entrySet()) {
            ItemStack chip = new ItemStack(ModContent.items().get(augment.getKey() + "_upgrade"));
            canvas.fakeItem(chip, at, y + 89);
            if (augment.getValue() > 1) {
                canvas.nextLayer();
                canvas.text(Component.literal(Integer.toString(augment.getValue())), at + 11, y + 98, canvas.color(Color.TEXT));
            }
            at += 18;
        }
        label(canvas, "gui.arcdriller.filter", x, y + 110);
    }

    private static void label(Canvas canvas, String key, int x, int y) {
        canvas.text(Component.translatable(key), x, y, canvas.color(Color.TEXT));
    }
}
