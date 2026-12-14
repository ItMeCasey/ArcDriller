package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Vanilla's lightning pipeline without the depth write. Blocks still hide the beam, but the soft edges of one ribbon no
 * longer cut dark notches out of the ribbons behind it.
 */
public final class BeamPipeline {
    public static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.LIGHTNING_SNIPPET)
            .withLocation(ModContent.id("pipeline/beam"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    static final RenderType TYPE = RenderType.create("arcdriller_beam",
            RenderSetup.builder(PIPELINE).setOitPipelines(RenderPipelines.OIT_LIGHTNING).sortOnUpload().createRenderSetup());

    private BeamPipeline() {
    }
}
