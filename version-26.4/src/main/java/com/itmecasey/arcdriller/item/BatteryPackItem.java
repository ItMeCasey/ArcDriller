package com.itmecasey.arcdriller.item;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.barelycore.api.storage.BarelyCoreHeld;
import java.util.function.Consumer;
import com.itmecasey.barelycore.api.client.tooltip.TooltipLines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** A carried store of FE. A drill that is drilling tops itself up from any in its holder's inventory. */
public class BatteryPackItem extends Item {
    private final int tier;
    private final int capacity;

    public BatteryPackItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        this.capacity = DrillRules.batteryCapacity(tier);
    }

    /** What a pack holds. Packs of the first release kept it in the mod's own component; that is read, then moved. */
    public static int stored(ItemStack stack) {
        Integer old = stack.get(ModContent.ENERGY);
        return old != null ? Math.max(old, BarelyCoreHeld.energy(stack)) : BarelyCoreHeld.energy(stack);
    }

    public static void store(ItemStack stack, int energy) {
        stack.remove(ModContent.ENERGY);
        BarelyCoreHeld.setEnergy(stack, energy);
    }

    public int tier() {
        return tier;
    }

    public int capacity() {
        return capacity;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        TooltipLines.build(lines -> lines.value(Component.translatable("tooltip.arcdriller.stored"),
                Component.translatable("tooltip.arcdriller.energy", ArcDrillItem.energy(stack), capacity))).forEach(tooltip);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.min(13, Math.round(13.0F * ArcDrillItem.energy(stack) / capacity));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(0.52F, 0.85F, 1.0F);
    }
}
