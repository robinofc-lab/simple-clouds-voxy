package dev.nonamecrackers2.simpleclouds.client.voxy.pipeline;

import org.joml.Matrix4f;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;

import dev.nonamecrackers2.simpleclouds.client.framebuffer.FrameBufferUtils;
import dev.nonamecrackers2.simpleclouds.client.framebuffer.WeightedBlendingTarget;
import dev.nonamecrackers2.simpleclouds.client.mesh.generator.CloudMeshGenerator;
import dev.nonamecrackers2.simpleclouds.client.renderer.SimpleCloudsRenderer;
import dev.nonamecrackers2.simpleclouds.client.renderer.pipeline.CloudsRenderPipeline;
import dev.nonamecrackers2.simpleclouds.client.world.FogRenderMode;
import dev.nonamecrackers2.simpleclouds.common.config.SimpleCloudsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.material.FogType;
import nonamecrackers2.crackerslib.common.compat.CompatHelper;

public class VoxySupportPipeline implements CloudsRenderPipeline
{

	public static final VoxySupportPipeline INSTANCE = new VoxySupportPipeline();

	private VoxySupportPipeline()
	{
	}

	/**
	 * Some renderer methods (renderCloudsOpaque/Transparency, translateClouds)
	 * still take a PoseStack in 1.21.1. Build one whose top pose matches viewMat.
	 */
	private static PoseStack poseStackFromMatrix(Matrix4f mat)
	{
		PoseStack stack = new PoseStack();
		stack.last().pose().set(mat);
		return stack;
	}

	// -----------------------------------------------------------------------
	// prepare — no-op
	// -----------------------------------------------------------------------
	@Override
	public void prepare(Minecraft mc, SimpleCloudsRenderer renderer,
			Matrix4f viewMat, Matrix4f projMat, float partialTick,
			double camX, double camY, double camZ, Frustum frustum)
	{
	}

	@Override
	public void afterSky(Minecraft mc, SimpleCloudsRenderer renderer,
			Matrix4f viewMat, Matrix4f projMat, float partialTick,
			double camX, double camY, double camZ, Frustum frustum)
	{
	}

	// -----------------------------------------------------------------------
	// beforeWeather — screen-space fog only
	// doScreenSpaceWorldFog takes Matrix4f in 1.21.1, NOT PoseStack
	// -----------------------------------------------------------------------
	@Override
	public void beforeWeather(Minecraft mc, SimpleCloudsRenderer renderer,
			Matrix4f viewMat, Matrix4f projMat, float partialTick,
			double camX, double camY, double camZ, Frustum frustum)
	{
		if (SimpleCloudsConfig.CLIENT.fogMode.get() == FogRenderMode.SCREEN_SPACE
				&& mc.gameRenderer.getMainCamera().getFluidInCamera() == FogType.NONE)
		{
			renderer.doScreenSpaceWorldFog(viewMat, projMat, partialTick);
			mc.getMainRenderTarget().bindWrite(false);
		}
	}

	// -----------------------------------------------------------------------
	// afterLevel — fires at TAIL of renderLevel, after Voxy has rendered.
	// -----------------------------------------------------------------------
	@Override
	public void afterLevel(Minecraft mc, SimpleCloudsRenderer renderer,
			Matrix4f viewMat, Matrix4f projMat, float partialTick,
			double camX, double camY, double camZ, Frustum frustum)
	{
		if (!CompatHelper.areShadersRunning())
		{
			PoseStack poseStack = poseStackFromMatrix(viewMat);
			SimpleCloudsRenderer.renderCloudsOpaque(renderer.getMeshGenerator(), poseStack, projMat,
					renderer.getFogStart(), renderer.getFogEnd(), partialTick,
					1.0f, 1.0f, 1.0f, frustum, false);
			SimpleCloudsRenderer.renderCloudsTransparency(renderer.getMeshGenerator(), poseStack, projMat,
					renderer.getFogStart(), renderer.getFogEnd(), partialTick,
					1.0f, 1.0f, 1.0f, frustum, false);
		}
		
		renderer.copyDepthFromCloudsToMain();
		renderer.doStormPostProcessing(viewMat, partialTick, projMat, camX, camY, camZ, 1.0f, 1.0f, 1.0f);
		renderer.doBlurPostProcessing(partialTick);
		renderer.doFinalCompositePass(viewMat, partialTick, projMat);
	}
}
