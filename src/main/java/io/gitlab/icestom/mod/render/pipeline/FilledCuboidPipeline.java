package io.gitlab.icestom.mod.render.pipeline;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.gitlab.icestom.mod.IceStomMod;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.pipeline.RenderPipelines;

@Environment(EnvType.CLIENT)
public abstract class FilledCuboidPipeline<RenderState> extends IcestomRenderPipeline<RenderState> {
    // No depth state at all, so it renders through walls (same approach as the Fabric docs example).
    public static final RenderPipeline FILLED_THROUGH_WALLS = RenderPipelines
            .register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(IceStomMod.id("pipeline/debug_filled_box_through_walls"))
                    .withDepthStencilState(Optional.empty())
                    .build());

    // Inherits the depth state from DEBUG_FILLED_SNIPPET, which depth tests (vanilla's debug
    // filled box does not render through walls). It also needs its own location: the old code
    // registered both pipelines under the same id.
    private static final RenderPipeline FILLED = RenderPipelines
            .register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(IceStomMod.id("pipeline/debug_filled_box"))
                    .build());

    protected abstract boolean depthTest();

    @Override
    RenderPipeline getPipeline() {
        return depthTest() ? FILLED : FILLED_THROUGH_WALLS;
    }
}