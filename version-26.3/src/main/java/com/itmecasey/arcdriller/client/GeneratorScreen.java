package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.GeneratorBlockEntity;
import com.itmecasey.arcdriller.menu.GeneratorMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Arc Generator: what it holds and makes, the fuel burning and its chips. */
public class GeneratorScreen extends CoreContainerScreen<GeneratorMenu> {
    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int x = panelLeft();
        int y = panelTop();
        canvas.text(Component.translatable("tooltip.arcdriller.energy", menu.energy(), menu.capacity()), x + 8, y + 20,
                canvas.color(Color.TEXT));
        canvas.text(Component.translatable("gui.arcdriller.rate", menu.rate()), x + 8, y + 31, canvas.color(Color.TEXT_MUTED));
        // the fuel left, over the fuel slot
        canvas.fill(x + 8, y + 45, x + 24, y + 49, canvas.color(Color.SLOT));
        canvas.fill(x + 8, y + 45, x + 8 + Math.round(16 * menu.flame()), y + 49, canvas.color(Color.ACCENT));
        canvas.fill(x + 30, y + 52, x + 110, y + 68, canvas.color(Color.SLOT));
        int filled = (int) (80L * menu.energy() / Math.max(1, menu.capacity()));
        canvas.fill(x + 30, y + 52, x + 30 + filled, y + 68, 0xFF35D6F0);
        // a faded chip in each empty slot says what belongs there
        for (int i = 0; i < GeneratorBlockEntity.CHIPS.length; i++) {
            Slot slot = menu.slots.get(GeneratorMenu.FIRST_CHIP + i);
            if (!slot.hasItem()) {
                canvas.fakeItem(chip(i), x + slot.x, y + slot.y);
                canvas.nextLayer();
                canvas.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xB0000000 | canvas.color(Color.SLOT) & 0xFFFFFF);
            }
        }
    }

    private static ItemStack chip(int index) {
        return new ItemStack(ModContent.items().get(GeneratorBlockEntity.CHIPS[index] + "_upgrade"));
    }

    @Override
    protected void renderSlotContents(GuiGraphicsExtractor graphics, ItemStack stack, Slot slot, String count) {
        int index = menu.slots.indexOf(slot);
        boolean chip = index >= GeneratorMenu.FIRST_CHIP && index < GeneratorBlockEntity.SLOTS;
        super.renderSlotContents(graphics, stack, slot, chip ? "" : count);
        if (chip && stack.getCount() > 1) {
            LevelBadge.draw(Canvas.of(graphics), slot.x, slot.y, stack.getCount());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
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
