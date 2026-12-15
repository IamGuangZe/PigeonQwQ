package owo.pigeon.mixin.mixins;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import owo.pigeon.Pigeon;
import owo.pigeon.event.events.RenderEvent;

import static owo.pigeon.Pigeon.mc;

@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
    @Inject(method = "render", at = @At("RETURN"))
    private void onRender(GraphicsResourceAllocator allocator, boolean renderBlockOutline, CameraRenderState cameraState, GpuBufferSlice fogBuffer, Vector4f fogColor, boolean renderSky, boolean hasPostEffects, CallbackInfo ci) {
        PoseStack stack = new PoseStack();
        stack.pushPose();
        stack.rotate(Axis.XP.rotationDegrees(cameraState.xRot));
        stack.rotate(Axis.YP.rotationDegrees(cameraState.yRot + 180f));

        Pigeon.EVENT_BUS.post(new RenderEvent.Render3DEvent(stack, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true))).now();

        stack.popPose();
    }
}
