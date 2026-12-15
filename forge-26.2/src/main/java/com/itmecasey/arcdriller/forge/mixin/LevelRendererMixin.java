package com.itmecasey.arcdriller.forge.mixin;

import com.itmecasey.arcdriller.client.BeamRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge has no event for adding level geometry, so the beams join after the level's own features. */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Inject(method = "submitFeatures", at = @At("TAIL"))
    private void arcdriller$beams(LevelRenderState state, SubmitNodeCollector collector, boolean flag, CallbackInfo info) {
        BeamRenderer.submit(new PoseStack(), collector, state.cameraRenderState.pos,
                Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }
}
