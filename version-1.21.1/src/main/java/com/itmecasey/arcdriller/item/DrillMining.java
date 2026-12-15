package com.itmecasey.arcdriller.item;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.DrillSettings;
import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arcdriller.net.HarvestPayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.arcdriller.script.ScriptEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** The server side of drilling: progress on the targeted block, then breaking it and returning its drops to the player. */
public final class DrillMining {
    /** Asks the loader whether the player may break a block (protection mods listen to that event). */
    public interface Permission {
        boolean canBreak(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state);
    }

    public static Permission permission = (level, player, pos, state) -> true;

    /** Tells the loader what a drill broke and harvested, for the clients' beam effect and pops. */
    public interface Harvest {
        void show(ServerPlayer player, BlockPos pos, List<ItemStack> drops, int blocks);
    }

    public static Harvest harvest = (player, pos, drops, blocks) ->
            BarelyCorePayloads.sendToTracking(player.serverLevel(), pos, new HarvestPayload(player.getId(), pos, drops, blocks));

    private record Progress(BlockPos pos, long gameTime, int ticks) {
    }

    private static final Map<ServerPlayer, Progress> PROGRESS = new WeakHashMap<>();

    private DrillMining() {
    }

    public static void tick(ServerPlayer player, ItemStack stack) {
        HitResult hit = player.pick(ArcDrillItem.upgrades(stack).range(), 1.0F, false);
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            mine(player, stack, block.getBlockPos(), block.getDirection());
        } else {
            PROGRESS.remove(player);
        }
    }

    /** One tick of drilling at a block, from the side the player is facing. */
    public static boolean mine(ServerPlayer player, ItemStack stack, BlockPos pos) {
        return mine(player, stack, pos, player.getDirection().getOpposite());
    }

    /** One tick of drilling at a block face. Returns true if the cut broke this tick. */
    public static boolean mine(ServerPlayer player, ItemStack stack, BlockPos pos, Direction face) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        Upgrades upgrades = ArcDrillItem.upgrades(stack);
        boolean creative = player.getAbilities().instabuild;
        if (!creative) {
            refill(player, stack);
        }
        int cost = upgrades.energyPerBlock();
        DrillSettings chosen = ArcDrillItem.settings(stack);
        boolean safe = chosen.safeMining();
        if (!drillable(level, pos, state, safe) || (!creative && ArcDrillItem.energy(stack) < cost)) {
            PROGRESS.remove(player);
            return false;
        }
        List<BlockPos> cut = cut(player, upgrades, pos, face, safe);
        if (!creative) {
            cut = cut.subList(0, Math.min(cut.size(), ArcDrillItem.energy(stack) / cost));
        }
        long now = level.getGameTime();
        Progress last = PROGRESS.get(player);
        boolean continuing = last != null && last.pos().equals(pos) && now - last.gameTime() <= 1;
        int ticks = continuing ? last.ticks() + 1 : 1;
        if (ticks < upgrades.breakTicks(state.getDestroySpeed(level, pos), cut.size())) {
            PROGRESS.put(player, new Progress(pos.immutable(), now, ticks));
            return false;
        }
        PROGRESS.remove(player);
        ItemStack tool = enchanted(level, stack, upgrades);
        List<ItemStack> haul = new ArrayList<>();
        int broken = 0;
        for (BlockPos at : cut) {
            boolean target = at.equals(pos);
            BlockState there = level.getBlockState(at);
            if (!level.mayInteract(player, at) || !permission.canBreak(level, player, at, there)) {
                if (target) {
                    return false;
                }
                continue;
            }
            List<ItemStack> drops = Block.getDrops(there, level, at, level.getBlockEntity(at), player, tool);
            // only the targeted block bursts: hundreds of break effects at once would stall clients
            if (!(target ? level.destroyBlock(at, false, player) : level.removeBlock(at, false))) {
                continue;
            }
            broken++;
            if (!creative) {
                there.spawnAfterBreak(level, at, tool, true);
                for (ItemStack drop : drops) {
                    ItemStack result = upgrades.autoSmelt() ? smelted(level, drop) : drop;
                    // what the filter throws away never reaches the player
                    if (chosen.keeps(BuiltInRegistries.ITEM.getKey(result.getItem()).toString())) {
                        collect(haul, result);
                    }
                }
            }
        }
        if (broken == 0) {
            return false;
        }
        // copied first: adding to the inventory empties the stacks
        List<ItemStack> shown = haul.stream().limit(HarvestPayload.MAX_DROPS).map(ItemStack::copy).toList();
        harvest.show(player, pos.immutable(), shown, broken);
        if (ScriptEvents.heard("mined")) {
            List<Map<String, Object>> drops = haul.stream().map(drop -> Map.<String, Object>of(
                    "item", BuiltInRegistries.ITEM.getKey(drop.getItem()).toString(), "count", drop.getCount())).toList();
            ScriptEvents.fire(new ScriptEvents.Event("mined", player.getName().getString(), level.dimension().location().toString(),
                    pos.getX(), pos.getY(), pos.getZ(), "", broken, drops));
        }
        if (!creative) {
            for (ItemStack drop : haul) {
                if (!player.getInventory().add(drop) && !drop.isEmpty()) {
                    Block.popResource(level, player.blockPosition(), drop);
                }
            }
            ArcDrillItem.setEnergy(stack, ArcDrillItem.energy(stack) - broken * cost);
        }
        return true;
    }

    /** Moves energy from carried battery packs into the drill, so it stays full while they last. */
    private static void refill(ServerPlayer player, ItemStack drill) {
        int energy = ArcDrillItem.energy(drill);
        int wanted = Math.min(DrillRules.BATTERY_RATE, ArcDrillItem.upgrades(drill).capacity() - energy);
        Inventory inventory = player.getInventory();
        int taken = 0;
        for (int slot = 0; slot < inventory.getContainerSize() && taken < wanted; slot++) {
            ItemStack battery = inventory.getItem(slot);
            if (battery.getItem() instanceof BatteryPackItem) {
                int moved = Math.min(wanted - taken, ArcDrillItem.energy(battery));
                if (moved > 0) {
                    ArcDrillItem.setEnergy(battery, ArcDrillItem.energy(battery) - moved);
                    taken += moved;
                }
            }
        }
        if (taken > 0) {
            ArcDrillItem.setEnergy(drill, energy + taken);
        }
    }

    /** Where a block of the cut is: {@code face} is the side drilled, {@code looking} the way the player is turned. */
    public static BlockPos place(BlockPos pos, Direction face, Direction looking, Upgrades.Offset offset) {
        Direction forward = face.getOpposite();
        // on a floor or ceiling, "up" the cut is the way the player is looking
        Direction heading = forward.getAxis().isHorizontal() ? forward : looking;
        Direction up = forward.getAxis().isHorizontal() ? Direction.UP : heading;
        return pos.relative(heading.getClockWise(), offset.right()).relative(up, offset.up()).relative(forward, offset.forward());
    }

    /** The drillable blocks of the cut behind a face, the targeted block first. */
    private static List<BlockPos> cut(ServerPlayer player, Upgrades upgrades, BlockPos pos, Direction face, boolean safe) {
        ServerLevel level = player.serverLevel();
        List<BlockPos> blocks = new ArrayList<>();
        for (Upgrades.Offset offset : upgrades.cut()) {
            BlockPos at = place(pos, face, player.getDirection(), offset);
            if (level.isInWorldBounds(at) && level.isLoaded(at) && drillable(level, at, level.getBlockState(at), safe)) {
                blocks.add(at.immutable());
            }
        }
        return blocks;
    }

    /** The drill as the loot tables see it: Fortune and Silk Touch augments act as those enchantments. */
    private static ItemStack enchanted(ServerLevel level, ItemStack stack, Upgrades upgrades) {
        ItemStack tool = stack.copy();
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (upgrades.fortune() > 0) {
            tool.enchant(enchantments.getOrThrow(Enchantments.FORTUNE), upgrades.fortune());
        }
        if (upgrades.silkTouch()) {
            tool.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
        }
        return tool;
    }

    private static ItemStack smelted(ServerLevel level, ItemStack drop) {
        SingleRecipeInput input = new SingleRecipeInput(drop);
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess()))
                .filter(result -> !result.isEmpty())
                .map(result -> result.copyWithCount(result.getCount() * drop.getCount()))
                .orElse(drop);
    }

    /** Adds a drop to the haul, in stacks no bigger than the item allows. */
    private static void collect(List<ItemStack> haul, ItemStack drop) {
        ItemStack rest = drop.copy();
        for (ItemStack stack : haul) {
            if (!rest.isEmpty() && ItemStack.isSameItemSameComponents(stack, rest)) {
                int moved = Math.min(rest.getCount(), stack.getMaxStackSize() - stack.getCount());
                stack.grow(moved);
                rest.shrink(moved);
            }
        }
        while (!rest.isEmpty()) {
            haul.add(rest.split(rest.getMaxStackSize()));
        }
    }

    /** Air, fluids, unbreakable blocks and blocks above diamond level are left alone; with safe mining, block entities too. */
    private static boolean drillable(ServerLevel level, BlockPos pos, BlockState state, boolean safe) {
        return !state.isAir() && !state.is(Blocks.WATER) && !state.is(Blocks.LAVA) && !(safe && state.hasBlockEntity())
                && !state.is(BlockTags.INCORRECT_FOR_DIAMOND_TOOL) && state.getDestroySpeed(level, pos) >= 0;
    }
}
