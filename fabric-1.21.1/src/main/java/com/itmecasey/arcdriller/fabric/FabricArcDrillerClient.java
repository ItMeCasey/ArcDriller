package com.itmecasey.arcdriller.fabric;

import com.itmecasey.arcdriller.client.ArcDrillerClient;
import com.itmecasey.arcdriller.client.BeamRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.client.DrillModel;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;

/** Fabric client entry: the screens and renderers go through Barely Core; the beam is drawn after the level's translucent geometry. */
public final class FabricArcDrillerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ArcDrillerClient.init();
        // the drill is drawn from a base model and one piece per fitted augment
        ModelLoadingPlugin.register(plugin -> {
            plugin.addModels(DrillModel.pieces());
            plugin.modifyModelAfterBake().register((model, context) -> {
                ModelResourceLocation top = context.topLevelId();
                return top != null && top.id().equals(ModContent.id("arc_drill")) && top.getVariant().equals("inventory")
                        ? DrillModel.wrap(model, id -> Minecraft.getInstance().getModelManager().getModel(id)) : model;
            });
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> BeamRenderer.render(context.matrixStack(),
                Minecraft.getInstance().renderBuffers().bufferSource(), context.camera().getPosition(),
                context.tickCounter().getGameTimeDeltaPartialTick(false)));
    }
}
