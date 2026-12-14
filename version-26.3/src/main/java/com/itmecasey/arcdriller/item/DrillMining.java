package com.itmecasey.arcdriller.item;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.net.HarvestPayload;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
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

    /** Tells the loader what a drill harvested, for the clients' beam effect. */
    public interface Harvest {
        void show(ServerPlayer player, BlockPos pos, List<ItemStack> drops);
    }

    public static Harvest harvest = (player, pos, drops) -> { };

    private record Progress(BlockPos pos, long gameTime, int ticks) {
    }

    private static final Map<ServerPlayer, Progress> PROGRESS = new WeakHashMap<>();

    private DrillMining() {
    }

    public static void tick(ServerPlayer player, ItemStack stack) {
        HitResult hit = player.pick(DrillRules.RANGE, 1.0F, false);
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            mine(player, stack, block.getBlockPos());
        } else {
            PROGRESS.remove(player);
        }
    }

    /** One tick of drilling at a position. Returns true if the block broke this tick. */
    public static boolean mine(ServerPlayer player, ItemStack stack, BlockPos pos) {
        ServerLevel level = player.level();
        BlockState state = level.getBlockState(pos);
        boolean creative = player.getAbilities().instabuild;
        if (!drillable(level, pos, state) || (!creative && ArcDrillItem.energy(stack) < DrillRules.FE_PER_BLOCK)) {
            PROGRESS.remove(player);
            return false;
        }
        long now = level.getGameTime();
        Progress last = PROGRESS.get(player);
        boolean continuing = last != null && last.pos().equals(pos) && now - last.gameTime() <= 1;
        int ticks = continuing ? last.ticks() + 1 : 1;
        if (ticks < DrillRules.breakTicks(state.getDestroySpeed(level, pos))) {
            PROGRESS.put(player, new Progress(pos.immutable(), now, ticks));
            return false;
        }
        PROGRESS.remove(player);
        if (!level.mayInteract(player, pos) || !permission.canBreak(level, player, pos, state)) {
            return false;
        }
        var drops = Block.getDrops(state, level, pos, null, player, stack);
        if (!level.destroyBlock(pos, false, player)) {
            return false;
        }
        level.playSound(null, pos, ModContent.BLOCK_POP, SoundSource.BLOCKS, 1.0F, 0.9F + level.getRandom().nextFloat() * 0.25F);
        if (!creative) {
            state.spawnAfterBreak(level, pos, stack, true);
            // copied first: adding to the inventory empties the stacks
            List<ItemStack> shown = drops.stream().limit(HarvestPayload.MAX_DROPS).map(ItemStack::copy).toList();
            if (!shown.isEmpty()) {
                harvest.show(player, pos.immutable(), shown);
            }
            for (ItemStack drop : drops) {
                if (!player.getInventory().add(drop) && !drop.isEmpty()) {
                    Block.popResource(level, player.blockPosition(), drop);
                }
            }
            ArcDrillItem.setEnergy(stack, ArcDrillItem.energy(stack) - DrillRules.FE_PER_BLOCK);
        }
        return true;
    }

    /** Air, fluids, unbreakable blocks, blocks above diamond level and blocks holding contents are left alone. */
    private static boolean drillable(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.isAir() && !state.is(Blocks.WATER) && !state.is(Blocks.LAVA) && !state.hasBlockEntity()
                && !state.is(BlockTags.INCORRECT_FOR_DIAMOND_TOOL) && state.getDestroySpeed(level, pos) >= 0;
    }
}
