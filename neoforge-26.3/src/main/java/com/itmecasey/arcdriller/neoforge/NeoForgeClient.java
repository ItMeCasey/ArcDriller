package com.itmecasey.arcdriller.neoforge;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.client.AugmentTierProperty;
import com.itmecasey.arcdriller.client.BeamPipeline;
import com.itmecasey.arcdriller.client.BeamRenderer;
import com.itmecasey.arcdriller.client.DockRenderer;
import com.itmecasey.arcdriller.client.MachineSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Client-only hooks. Never loaded on a dedicated server. */
@EventBusSubscriber(modid = ModContent.MODID, value = Dist.CLIENT)
public final class NeoForgeClient {
    private NeoForgeClient() {
    }

    @SubscribeEvent
    public static void sounds(ClientTickEvent.Post event) {
        MachineSounds.tick();
    }

    @SubscribeEvent
    public static void itemProperties(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(ModContent.id("augment_tier"), AugmentTierProperty.MAP_CODEC);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.STATION_ENTITY, context -> new DockRenderer());
        ChargingStationBlockEntity.clientTick = MachineSounds::dock;
    }

    @SubscribeEvent
    public static void pipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(BeamPipeline.PIPELINE);
    }

    /** Holds the drill out in both hands while it runs. */
    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return entity.isUsingItem() && entity.getUsedItemHand() == hand ? HumanoidModel.ArmPose.CROSSBOW_HOLD : null;
            }
        }, ModContent.DRILL);
    }

    @SubscribeEvent
    public static void beams(SubmitCustomGeometryEvent event) {
        BeamRenderer.submit(event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState().cameraRenderState.pos,
                Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }
}
