package com.itmecasey.arcdriller.neoforge;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.client.BeamRenderer;
import com.itmecasey.arcdriller.client.DrillModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Client-only hooks. Never loaded on a dedicated server. */
@EventBusSubscriber(modid = ModContent.MODID, value = Dist.CLIENT)
public final class NeoForgeClient {
    private NeoForgeClient() {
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

    /** The drill is drawn from its base model and one piece for each fitted augment; the pieces are baked with the others. */
    @SubscribeEvent
    public static void pieces(ModelEvent.RegisterAdditional event) {
        DrillModel.pieces().forEach(id -> event.register(ModelResourceLocation.standalone(id)));
    }

    @SubscribeEvent
    public static void drill(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        models.computeIfPresent(new ModelResourceLocation(ModContent.id("arc_drill"), "inventory"),
                (key, model) -> DrillModel.wrap(model, id -> models.get(ModelResourceLocation.standalone(id))));
    }

    @SubscribeEvent
    public static void beams(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            Minecraft minecraft = Minecraft.getInstance();
            BeamRenderer.render(event.getPoseStack(), minecraft.renderBuffers().bufferSource(), event.getCamera().getPosition(),
                    event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
    }
}
