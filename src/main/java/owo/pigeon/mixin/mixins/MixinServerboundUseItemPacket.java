package owo.pigeon.mixin.mixins;

import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import owo.pigeon.utils.rotation.Rotation;
import owo.pigeon.utils.rotation.RotationManager;

@Mixin(ServerboundUseItemPacket.class)
public abstract class MixinServerboundUseItemPacket {
    @Mutable
    @Shadow
    @Final
    private float yRot;

    @Mutable
    @Shadow
    @Final
    private float xRot;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onInit(InteractionHand hand, int sequence, float yRot, float xRot, CallbackInfo ci) {
        Rotation rotation = RotationManager.getCurrentRotation();
        if (rotation == null) return;
        this.yRot = RotationManager.continuousYaw(rotation.getYaw());
        this.xRot = rotation.getPitch();
    }
}
