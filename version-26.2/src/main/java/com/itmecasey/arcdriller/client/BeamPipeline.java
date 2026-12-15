package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Vanilla's lightning pipeline without the depth write. Blocks still hide the beam, but the soft edges of one ribbon no
 * longer cut dark notches out of the ribbons behind it.
 */
public final class BeamPipeline {
    public static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath(ModContent.MODID, "pipeline/beam"))
            .withVertexShader("core/rendertype_lightning")
            .withFragmentShader("core/rendertype_lightning")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(com.mojang.blaze3d.PrimitiveTopology.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    /** The render type beams are drawn with; an addon's beam uses it too. */
    public static final RenderType TYPE = RenderType.create("arcdriller_beam",
            RenderSetup.builder(PIPELINE).sortOnUpload().createRenderSetup());

    private BeamPipeline() {
    }

    /**
     * Adds the pipeline to vanilla's list, so it is compiled with the others. NeoForge does this through an event;
     * Forge and Fabric have none, so the list is opened by reflection (call it once on the client, before the first frame).
     */
    @SuppressWarnings("unchecked")
    public static void register() {
        try {
            java.lang.reflect.Field field = RenderPipelines.class.getDeclaredField("PIPELINES_BY_LOCATION");
            field.setAccessible(true);
            ((java.util.Map<net.minecraft.resources.Identifier, RenderPipeline>) field.get(null)).put(PIPELINE.getLocation(), PIPELINE);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Arc Driller could not add its beam pipeline", e);
        }
    }
}
