package owo.pigeon.mixin.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import owo.pigeon.utils.rotation.RotationManager;

import static owo.pigeon.Pigeon.mc;

@Mixin(LivingEntityRenderer.class)
public class MixinLivingEntityRenderer {
    @ModifyExpressionValue(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;solveBodyRot(Lnet/minecraft/world/entity/LivingEntity;FF)F"))
    private float onBodyYaw(float original, @Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true) float tickDelta) {
        if (entity != mc.player) return original;
        return RotationManager.modelYaw(RotationManager.BodyPart.BODY, tickDelta, original);
    }

    @ModifyExpressionValue(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;rotLerp(FFF)F"))
    private float onHeadYaw(float original, @Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true) float tickDelta) {
        if (entity != mc.player) return original;
        return RotationManager.modelYaw(RotationManager.BodyPart.HEAD, tickDelta, original);
    }

    @ModifyExpressionValue(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getXRot(F)F"))
    private float onPitch(float original, @Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true) float tickDelta) {
        if (entity != mc.player) return original;
        return RotationManager.modelPitch(tickDelta, original);
    }
}
