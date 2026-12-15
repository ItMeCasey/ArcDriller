package com.itmecasey.arcdriller.item;

import com.itmecasey.arcdriller.Menus;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.Names;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.component.CustomModelData;
import com.itmecasey.arcdriller.menu.DrillSettingsMenu;
import com.itmecasey.arcdriller.DrillSettings;
import com.itmecasey.arcdriller.Upgrades;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import com.itmecasey.barelycore.api.client.tooltip.TooltipLines;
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
public class ArcDrillItem extends Item implements ArcTool {
    public ArcDrillItem(Properties properties) {
        super(properties);
    }

    public static int energy(ItemStack stack) {
        return stack.getItem() instanceof BatteryPackItem ? BatteryPackItem.stored(stack) : stack.getOrDefault(ModContent.ENERGY, 0);
    }

    /** The augments fitted to this drill. */
    public static Upgrades upgrades(ItemStack stack) {
        DrillSettings chosen = settings(stack);
        return new Upgrades(stack.getOrDefault(ModContent.AUGMENTS, Map.of()), chosen.width(), chosen.height(), chosen.depth());
    }

    /** Sets the augments, and the numbers the item model reads to show each one: its tier, in {@link Names#AUGMENTS} order. */
    public static void setAugments(ItemStack stack, Map<String, Integer> augments) {
        if (augments.isEmpty()) {
            stack.remove(ModContent.AUGMENTS);
            stack.remove(DataComponents.CUSTOM_MODEL_DATA);
            return;
        }
        stack.set(ModContent.AUGMENTS, Map.copyOf(augments));
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
                Names.AUGMENTS.stream().map(name -> (float) augments.getOrDefault(name, 0)).toList(), List.of(), List.of(), List.of()));
    }

    /** Drills of the first release have augments but not the model numbers; they get them when carried. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        Map<String, Integer> augments = stack.getOrDefault(ModContent.AUGMENTS, Map.of());
        if (!augments.isEmpty() && !stack.has(DataComponents.CUSTOM_MODEL_DATA)) {
            setAugments(stack, augments);
        }
    }

    public static DrillSettings settings(ItemStack stack) {
        return stack.getOrDefault(ModContent.SETTINGS, DrillSettings.DEFAULT);
    }

    /** How much a drill, another tool or a battery pack can hold. */
    public static int capacity(ItemStack stack) {
        if (stack.getItem() instanceof BatteryPackItem battery) {
            return battery.capacity();
        }
        return stack.getItem() instanceof ArcTool tool ? tool.toolCapacity(stack) : upgrades(stack).capacity();
    }

    /** The augments in chip slot order. */
    public static final List<String> SLOTS = List.of("speed", "capacity", "efficiency", "fortune", "width", "height",
            "depth", "range", "silk_touch", "auto_smelt");

    @Override
    public List<String> augmentSlots() {
        return SLOTS;
    }

    @Override
    public Map<String, Integer> fittedAugments(ItemStack stack) {
        return stack.getOrDefault(ModContent.AUGMENTS, Map.of());
    }

    @Override
    public void applyAugments(ItemStack stack, Map<String, Integer> augments, net.minecraft.core.HolderLookup.Provider registries) {
        setAugments(stack, augments);
    }

    @Override
    public int toolCapacity(ItemStack stack) {
        return upgrades(stack).capacity();
    }

    /** Silk Touch and Fortune exclude each other. */
    @Override
    public boolean conflicts(String augment, String other) {
        return augment.equals("silk_touch") && other.equals("fortune") || augment.equals("fortune") && other.equals("silk_touch");
    }

    @Override
    public net.minecraft.resources.Identifier previewModel() {
        return ModContent.id("arc_drill_preview");
    }

    public static void setEnergy(ItemStack stack, int energy) {
        int clamped = Math.clamp(energy, 0, capacity(stack));
        if (stack.getItem() instanceof BatteryPackItem) {
            BatteryPackItem.store(stack, clamped);
        } else {
            stack.set(ModContent.ENERGY, clamped);
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide()) {
                Menus.SETTINGS.open((ServerPlayer) player, Component.translatable("gui.arcdriller.settings"), true,
                        (id, inventory, who) -> new DrillSettingsMenu(id, inventory));
            }
            return InteractionResult.SUCCESS;
        }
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

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        TooltipLines.build(lines -> lines.value(Component.translatable("tooltip.arcdriller.stored"),
                Component.translatable("tooltip.arcdriller.energy", energy(stack), upgrades(stack).capacity()))).forEach(tooltip);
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
