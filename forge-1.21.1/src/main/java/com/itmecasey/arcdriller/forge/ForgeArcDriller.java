package com.itmecasey.arcdriller.forge;

import com.itmecasey.arcdriller.ArcDriller;
import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.LoaderHooks;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arcdriller.client.ArcDrillerClient;
import com.itmecasey.arcdriller.client.BeamRenderer;
import com.itmecasey.arcdriller.compat.PagesSync;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.DrillMining;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Forge entry point. Registration, menus, screens, messages, storage and events go through Barely Core in
 * {@link ArcDriller}; what is left here has no Core counterpart: the block break check protection mods listen to, the
 * drill's energy (its capacity follows the Capacity chips) and the beam's rendering.
 */
@Mod(ModContent.MODID)
public final class ForgeArcDriller {
    public ForgeArcDriller() {
        LoaderHooks.drillFactory = ForgeArcDrillItem::new;
        LoaderHooks.burnTime = stack -> ForgeHooks.getBurnTime(stack, null);
        ArcDriller.init(FMLPaths.GAMEDIR.get());
        MinecraftForge.EVENT_BUS.addGenericListener(ItemStack.class, ForgeArcDriller::attach);
        DrillMining.permission = (level, player, pos, state) ->
                ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos) != -1;
        // joining players and reloads: the table's recipes go to the client in a message of the mod's own
        MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() != null) {
                PagesSync.sendTo(event.getPlayer());
            } else {
                event.getPlayerList().getPlayers().forEach(PagesSync::sendTo);
            }
        });
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ArcDrillerClient.init();
            var modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
            modBus.addListener(ForgeClientEvents::pieces);
            modBus.addListener(ForgeClientEvents::drill);
            MinecraftForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
                if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
                    Minecraft minecraft = Minecraft.getInstance();
                    BeamRenderer.render(new com.mojang.blaze3d.vertex.PoseStack(), minecraft.renderBuffers().bufferSource(), event.getCamera().getPosition(),
                            event.getPartialTick());
                }
            });
        }
        com.itmecasey.arcdriller.DevHook.install(FMLEnvironment.dist == Dist.CLIENT);
    }

    private static void attach(AttachCapabilitiesEvent<ItemStack> event) {
        ItemStack stack = event.getObject();
        if (stack.is(ModContent.DRILL)) {
            LazyOptional<IEnergyStorage> value = LazyOptional.of(() -> energy(stack));
            event.addCapability(ResourceLocation.fromNamespaceAndPath(ModContent.MODID, "energy"), new ICapabilityProvider() {
                @Override
                public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
                    return ForgeCapabilities.ENERGY.orEmpty(capability, value);
                }
            });
        }
    }

    private static IEnergyStorage energy(ItemStack stack) {
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int amount, boolean simulate) {
                int stored = ArcDrillItem.energy(stack);
                int taken = Math.max(0, Math.min(amount, Math.min(DrillRules.CHARGE_RATE, getMaxEnergyStored() - stored)));
                if (taken > 0 && !simulate) {
                    ArcDrillItem.setEnergy(stack, stored + taken);
                }
                return taken;
            }

            @Override
            public int extractEnergy(int amount, boolean simulate) {
                return 0;
            }

            @Override
            public int getEnergyStored() {
                return ArcDrillItem.energy(stack);
            }

            @Override
            public int getMaxEnergyStored() {
                return new Upgrades(stack.getOrDefault(ModContent.AUGMENTS, Map.of())).capacity();
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        };
    }
}
