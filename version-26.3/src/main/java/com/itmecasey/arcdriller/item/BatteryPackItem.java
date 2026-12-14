package com.itmecasey.arcdriller.item;

import com.itmecasey.arcdriller.DrillRules;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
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

    public int tier() {
        return tier;
    }

    public int capacity() {
        return capacity;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.arcdriller.energy", ArcDrillItem.energy(stack), capacity)
                .withStyle(ChatFormatting.AQUA));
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
