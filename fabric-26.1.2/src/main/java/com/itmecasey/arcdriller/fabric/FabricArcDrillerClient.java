package com.itmecasey.arcdriller.fabric;

import com.itmecasey.arcdriller.client.ArcDrillerClient;
import com.itmecasey.arcdriller.client.BeamPipeline;
import com.itmecasey.arcdriller.client.BeamRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;

/** Fabric client entry: the screens and renderers go through Barely Core; the beam is added to the level's own submits. */
public final class FabricArcDrillerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BeamPipeline.register();
        ArcDrillerClient.init();
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> BeamRenderer.submit(context.poseStack(), context.submitNodeCollector(),
                context.levelState().cameraRenderState.pos, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)));
    }
}
