package owo.pigeon.mixin.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import owo.pigeon.utils.rotation.Rotation;
import owo.pigeon.utils.rotation.RotationManager;

@Mixin(LocalPlayer.class)
public class MixinLocalPlayer {
    @ModifyExpressionValue(method = {"sendPosition", "tick"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getYRot()F"))
    private float onGetYRot(float original) {
        Rotation rotation = RotationManager.getCurrentRotation();
        float yaw = rotation == null ? original : rotation.getYaw();
        return RotationManager.continuousYaw(yaw);
    }

    @ModifyExpressionValue(method = {"sendPosition", "tick"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getXRot()F"))
    private float onGetXRot(float original) {
        Rotation rotation = RotationManager.getCurrentRotation();
        return rotation == null ? original : rotation.getPitch();
    }
}
