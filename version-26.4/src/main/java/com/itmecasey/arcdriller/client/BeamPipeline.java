package com.itmecasey.arcdriller.client;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/**
 * The render type beams are drawn with; an addon's beam uses it too. On this version it is vanilla's lightning type: the
 * renderer's pipelines are built differently from 26.3, so there is no custom pipeline to register.
 */
public final class BeamPipeline {
    public static final RenderType TYPE = RenderTypes.lightning();

    private BeamPipeline() {
    }

    /** Kept so the loaders' client setup is the same as on the other versions; nothing to add here. */
    public static void register() {
    }
}
