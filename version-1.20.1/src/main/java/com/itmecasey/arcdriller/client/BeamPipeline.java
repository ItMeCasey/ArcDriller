package com.itmecasey.arcdriller.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/**
 * Vanilla's lightning draw state without the depth write. Blocks still hide the beam, but the soft edges of one ribbon no
 * longer cut dark notches out of the ribbons behind it.
 */
public final class BeamPipeline {
    /** Opens the protected render states and the composite state of vanilla, which only a subclass of the render type may name. */
    private static final class States extends RenderType {
        private States() {
            super("arcdriller", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false, () -> { }, () -> { });
        }

        static RenderType create() {
            return RenderType.create("arcdriller_beam", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                            .setWriteMaskState(COLOR_WRITE)
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setOutputState(WEATHER_TARGET)
                            .createCompositeState(false));
        }
    }

    /** The render type beams are drawn with; an addon's beam uses it too. */
    public static final RenderType TYPE = States.create();

    private BeamPipeline() {
    }

    /** Nothing to register: a render type needs no list on this version. */
    public static void register() {
    }
}
