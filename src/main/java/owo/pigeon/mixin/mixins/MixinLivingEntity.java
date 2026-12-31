package owo.pigeon.mixin.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import owo.pigeon.modules.impl.movement.NoJumpDelay;
import owo.pigeon.utils.ModuleUtil;
import owo.pigeon.utils.rotation.Rotation;
import owo.pigeon.utils.rotation.RotationManager;

import static owo.pigeon.Pigeon.mc;

@Mixin(LivingEntity.class)
public class MixinLivingEntity {
    @Shadow
    private int noJumpDelay;

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void onAiStep(CallbackInfo ci) {
        if (ModuleUtil.isEnable(NoJumpDelay.class)) noJumpDelay = 0;
    }

    @ModifyExpressionValue(method = "jumpFromGround", at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 onJumpFromGround(Vec3 original) {
        if ((Object) this != mc.player || !RotationManager.shouldCorrectMovement()) return original;
        Rotation rotation = RotationManager.getCurrentRotation();
        if (rotation == null) return original;
        float yaw = rotation.getYaw() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw) * 0.2f, 0.0, Mth.cos(yaw) * 0.2f);
    }

    @ModifyExpressionValue(method = "updateFallFlyingMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getXRot()F"))
    private float onFallFlyingPitch(float original) {
        if ((Object) this != mc.player || !RotationManager.shouldCorrectMovement()) return original;
        Rotation rotation = RotationManager.getCurrentRotation();
        return rotation == null ? original : rotation.getPitch();
    }

    @ModifyExpressionValue(method = "updateFallFlyingMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 onFallFlyingLookAngle(Vec3 original) {
        if ((Object) this != mc.player || !RotationManager.shouldCorrectMovement()) return original;
        Rotation rotation = RotationManager.getCurrentRotation();
        return rotation == null ? original : rotation.getDirectionVector();
    }
}
