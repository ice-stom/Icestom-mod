package io.gitlab.icestom.mod.render.pipeline;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext;
import net.minecraft.client.renderer.StagedVertexBuffer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Base class for custom world render pipelines on Minecraft 26.3.
 *
 * Lifecycle per frame:
 *  1. Extraction: your code calls {@link #setRenderState(List)} with immutable render states.
 *  2. Preparation ({@code BEFORE_RENDER_PASS}): {@link #prepare} appends a draw to the shared
 *     {@link StagedVertexBuffer} and lets the subclass write vertices via {@link #fill}.
 *  3. Drawing: vanilla owns the RenderPass now, so {@link #drawAll(RenderPass)} is called from
 *     LevelRendererMixin while the pass is open.
 *  4. {@code END_MAIN}: the shared buffer's frame is ended.
 *
 * Call {@link #register()} once per instance and {@link #closeAll()} from GameRendererMixin.
 */
@Environment(EnvType.CLIENT)
public abstract class IcestomRenderPipeline<RenderState> {
    // Same size you used for the old ByteBufferBuilder allocator. The Fabric docs size this per
    // pipeline (their example uses RenderType.SMALL_BUFFER_SIZE), so tune it if you see issues.
    private static final int BUFFER_SIZE = 786432;

    private static final StagedVertexBuffer STAGED_BUFFER = new StagedVertexBuffer(
            () -> "icestom_mod render pipeline", BUFFER_SIZE);
    private static final List<IcestomRenderPipeline<?>> INSTANCES = new ArrayList<>();
    private static boolean frameHookRegistered;

    private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
    private static final Vector3f MODEL_OFFSET = new Vector3f();
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();

    private volatile List<RenderState> renderState;
    private StagedVertexBuffer.Draw draw;

    /** The pipeline to draw with. Register it with RenderPipelines.register(...). */
    abstract RenderPipeline getPipeline();

    /**
     * Write this frame's vertices. Positions must already be camera-relative, e.g. translate by
     * -context.levelState().cameraRenderState.pos before calling builder.addVertex(...).
     */
    protected abstract void fill(@NotNull LevelTerrainRenderContext context, @NotNull VertexConsumer builder,
                                 @NotNull List<RenderState> renderStates);

    /** Hooks this pipeline into the level render events. Call once, from your client initializer. */
    public final void register() {
        if (!frameHookRegistered) {
            frameHookRegistered = true;
            LevelRenderEvents.END_MAIN.register(_ -> STAGED_BUFFER.endFrame());
        }

        INSTANCES.add(this);
        LevelRenderEvents.BEFORE_RENDER_PASS.register(this::prepare);
    }

    private void prepare(LevelTerrainRenderContext context) {
        this.draw = null;

        List<RenderState> states = this.renderState;
        if (states == null || states.isEmpty()) {
            return;
        }

        RenderPipeline pipeline = this.getPipeline();
        VertexFormat format = pipeline.getVertexFormatBinding(0);
        if (format == null) {
            return;
        }

        PrimitiveTopology topology = pipeline.getPrimitiveTopology();
        StagedVertexBuffer.Draw newDraw = STAGED_BUFFER.appendDraw(format, topology,
                topology == PrimitiveTopology.QUADS ? RenderSystem.getProjectionType().vertexSorting() : null);

        this.fill(context, STAGED_BUFFER.getVertexBuilder(newDraw), states);
        STAGED_BUFFER.upload();

        this.draw = newDraw;
    }

    /**
     * Issues the draw into the render pass vanilla already has open. Override to bind extra
     * uniforms or textures, calling super.draw(renderPass) afterwards or copying the body.
     */
    public void draw(RenderPass renderPass) {
        StagedVertexBuffer.Draw current = this.draw;
        if (current == null) {
            return;
        }

        StagedVertexBuffer.ExecuteInfo info = STAGED_BUFFER.getExecuteInfo(current);
        if (info == null) {
            return;
        }

        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET,
                        TEXTURE_MATRIX);

        renderPass.pushDebugGroup(() -> "icestom_mod render pipeline");
        renderPass.setPipeline(RenderSystem.getCompiledPipeline(this.getPipeline()));

        RenderSystem.bindDefaultUniforms(renderPass);
        renderPass.setUniform("DynamicTransforms", dynamicTransforms);

        renderPass.setVertexBuffer(0, info.vertexBuffer().slice());
        renderPass.setIndexBuffer(info.indexBuffer(), info.indexType());
        renderPass.drawIndexed(info.indexCount(), 1, info.firstIndex(), info.baseVertex(), 0);
        renderPass.popDebugGroup();
    }

    /** Called from LevelRendererMixin. */
    public static void drawAll(RenderPass renderPass) {
        for (IcestomRenderPipeline<?> pipeline : INSTANCES) {
            pipeline.draw(renderPass);
        }
    }

    /** Called from GameRendererMixin when the renderer closes. */
    public static void closeAll() {
        STAGED_BUFFER.close();
    }

    /** Pass an immutable, thread-safe list. It is read during the preparation phase. */
    public void setRenderState(@Nullable List<RenderState> renderState) {
        this.renderState = renderState;
    }

    public @Nullable List<RenderState> getRenderState() {
        return this.renderState;
    }
}