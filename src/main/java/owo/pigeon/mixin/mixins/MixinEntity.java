package owo.pigeon.mixin.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import owo.pigeon.interfaces.ICameraOverriddenEntity;
import owo.pigeon.modules.impl.render.FreeLook;
import owo.pigeon.modules.impl.render.TrueSight;
import owo.pigeon.utils.ModuleUtil;
import owo.pigeon.utils.movement.MovementUtil;
import owo.pigeon.utils.rotation.Rotation;
import owo.pigeon.utils.rotation.RotationManager;

import static owo.pigeon.Pigeon.mc;

@Mixin(Entity.class)
public class MixinEntity implements ICameraOverriddenEntity {

    @Unique
    private float cameraPitch;

    @Unique
    private float cameraYaw;

    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void onTurn(double xDelta, double yDelta, CallbackInfo ci) {
        if (ModuleUtil.getModule(FreeLook.class).freelooking && (Object) this instanceof LocalPlayer) {
            double pitchDelta = yDelta * 0.15;
            double yawDelta = xDelta * 0.15;
            this.cameraPitch = Mth.clamp(this.cameraPitch + (float) pitchDelta, -90.0f, 90.0f);
            this.cameraYaw += (float) yawDelta;
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method = "moveRelative", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getInputVector(Lnet/minecraft/world/phys/Vec3;FF)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 onMoveRelative(Vec3 original, @Local(argsOnly = true) Vec3 input, @Local(argsOnly = true) float speed) {
        if ((Object) this != mc.player || !RotationManager.shouldCorrectMovement()) return original;
        Rotation rotation = RotationManager.getCurrentRotation();
        if (rotation == null) return original;
        return MovementUtil.getInputVector(input, speed, rotation.getYaw());
    }

    @ModifyReturnValue(method = "isInvisibleTo", at = @At("RETURN"))
    private boolean onIsInvisibleTo(boolean original) {
        return !ModuleUtil.isEnable(TrueSight.class) && original;
    }

    @Override
    @Unique
    public float pigeon$getCameraPitch() {
        return this.cameraPitch;
    }

    @Override
    @Unique
    public float pigeon$getCameraYaw() {
        return this.cameraYaw;
    }

    @Override
    @Unique
    public void pigeon$setCameraPitch(float pitch) {
        this.cameraPitch = pitch;
    }

    @Override
    @Unique
    public void pigeon$setCameraYaw(float yaw) {
        this.cameraYaw = yaw;
    }
}
