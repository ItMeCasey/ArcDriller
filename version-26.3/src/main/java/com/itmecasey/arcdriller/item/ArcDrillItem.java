package com.itmecasey.arcdriller.item;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.Upgrades;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** The handheld drill. Holding use mines the block in front of the player with stored FE. */
public class ArcDrillItem extends Item {
    public ArcDrillItem(Properties properties) {
        super(properties);
    }

    public static int energy(ItemStack stack) {
        return stack.getOrDefault(ModContent.ENERGY, 0);
    }

    /** The augments fitted to this drill. */
    public static Upgrades upgrades(ItemStack stack) {
        return new Upgrades(stack.getOrDefault(ModContent.AUGMENTS, Map.of()));
    }

    /** How much a drill or battery pack can hold. */
    public static int capacity(ItemStack stack) {
        return stack.getItem() instanceof BatteryPackItem ? DrillRules.BATTERY_CAPACITY : upgrades(stack).capacity();
    }

    public static void setEnergy(ItemStack stack, int energy) {
        stack.set(ModContent.ENERGY, Math.clamp(energy, 0, capacity(stack)));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int ticksRemaining) {
        if (user instanceof ServerPlayer player) {
            DrillMining.tick(player, stack);
        }
    }

    /** Charging and mining change the stack; that must not restart the hand animation. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.arcdriller.energy", energy(stack), upgrades(stack).capacity())
                .withStyle(ChatFormatting.AQUA));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.min(13, Math.round(13.0F * energy(stack) / upgrades(stack).capacity()));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(0.52F, 0.85F, 1.0F);
    }
}
