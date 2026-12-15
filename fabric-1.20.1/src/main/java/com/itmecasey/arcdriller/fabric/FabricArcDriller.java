package com.itmecasey.arcdriller.fabric;

import com.itmecasey.arcdriller.ArcDriller;
import com.itmecasey.arcdriller.DevHook;
import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arcdriller.compat.PagesSync;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.DrillMining;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.EnergyStorage;

/**
 * Fabric entry point. Registration, menus, screens, messages, storage and events go through Barely Core in
 * {@link ArcDriller}; what is left here has no Core counterpart: the block break check protection mods listen to and
 * the drill's energy (its capacity follows the Capacity chips).
 */
public final class FabricArcDriller implements ModInitializer {
    @Override
    public void onInitialize() {
        com.itmecasey.arcdriller.LoaderHooks.drillFactory = FabricArcDrillItem::new;
        com.itmecasey.arcdriller.LoaderHooks.burnTime = stack -> {
            Integer ticks = net.fabricmc.fabric.api.registry.FuelRegistry.INSTANCE.get(stack.getItem());
            return ticks == null ? 0 : ticks;
        };
        ArcDriller.init(FabricLoader.getInstance().getGameDir());
        // the drill is built when the content registers, which Core has done by the time this runs
        EnergyStorage.ITEM.registerForItems((stack, context) -> new DrillEnergy(context), ModContent.DRILL);
        DrillMining.permission = (level, player, pos, state) ->
                PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, level.getBlockEntity(pos));
        // joining players and reloads: the table's recipes go to the client in a message of the mod's own
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> PagesSync.sendTo(handler.player));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) ->
                server.getPlayerList().getPlayers().forEach(PagesSync::sendTo));
        DevHook.install(FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT);
    }

    /** The drill's charge, held in its own data component and changed through the item context so a cancelled transfer undoes it. */
    private static final class DrillEnergy implements EnergyStorage {
        private final ContainerItemContext context;

        DrillEnergy(ContainerItemContext context) {
            this.context = context;
        }

        private boolean isDrill() {
            return context.getItemVariant().isOf(ModContent.DRILL);
        }

        private ItemStack stack() {
            return context.getItemVariant().toStack(1);
        }

        @Override
        public long insert(long wanted, TransactionContext transaction) {
            if (!isDrill() || wanted <= 0) {
                return 0;
            }
            ItemStack stack = stack();
            int stored = ArcDrillItem.energy(stack);
            int accepted = (int) Math.max(0, Math.min(wanted, Math.min(DrillRules.CHARGE_RATE, capacity(stack) - stored)));
            if (accepted <= 0) {
                return 0;
            }
            ArcDrillItem.setEnergy(stack, stored + accepted);
            return context.exchange(ItemVariant.of(stack), 1, transaction) == 1 ? accepted : 0;
        }

        @Override
        public long extract(long wanted, TransactionContext transaction) {
            return 0;
        }

        @Override
        public boolean supportsExtraction() {
            return false;
        }

        @Override
        public long getAmount() {
            return isDrill() ? ArcDrillItem.energy(stack()) * context.getAmount() : 0;
        }

        @Override
        public long getCapacity() {
            return isDrill() ? capacity(stack()) * context.getAmount() : 0;
        }

        private static int capacity(ItemStack stack) {
            return new Upgrades(ModContent.AUGMENTS.getOrDefault(stack, Map.of())).capacity();
        }
    }
}
