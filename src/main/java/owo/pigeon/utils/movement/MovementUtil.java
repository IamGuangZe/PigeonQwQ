package owo.pigeon.utils.movement;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import owo.pigeon.mixin.accessors.IAccessorClientInput;
import owo.pigeon.utils.rotation.MovementCorrection;
import owo.pigeon.utils.rotation.Rotation;
import owo.pigeon.utils.rotation.RotationManager;

import static owo.pigeon.Pigeon.mc;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/movement/MovementUtils.kt

public final class MovementUtil {
    private MovementUtil() {
    }

    public static float calculateImpulse(boolean positive, boolean negative) {
        if (positive == negative) return 0.0f;
        return positive ? 1.0f : -1.0f;
    }

    public static Vec3 getInputVector(Vec3 input, float speed, float yaw) {
        double lengthSqr = input.lengthSqr();
        if (lengthSqr < 1.0e-7) return Vec3.ZERO;

        Vec3 normalized = lengthSqr > 1.0 ? input.normalize() : input;
        Vec3 scaled = normalized.scale(speed);
        float sin = Mth.sin(yaw * Mth.DEG_TO_RAD);
        float cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        return new Vec3(
                scaled.x * cos - scaled.z * sin,
                scaled.y,
                scaled.z * cos + scaled.x * sin
        );
    }

    public static float getDegreesRelativeToView(Vec3 positionRelativeToPlayer, float yaw) {
        float optimalYaw = (float) Math.toDegrees(Math.atan2(positionRelativeToPlayer.z, positionRelativeToPlayer.x)) - 90.0f;
        return Mth.wrapDegrees(optimalYaw - Mth.wrapDegrees(yaw));
    }

    public static DirectionalInput getDirectionalInputForDegrees(DirectionalInput input, float degrees, float deadAngle) {
        boolean forwards = input.forwards();
        boolean backwards = input.backwards();
        boolean left = input.left();
        boolean right = input.right();

        if (degrees > -90.0f + deadAngle && degrees < 90.0f - deadAngle) {
            forwards = true;
        } else if (degrees < -90.0f - deadAngle || degrees > 90.0f + deadAngle) {
            backwards = true;
        }

        if (degrees > deadAngle && degrees < 180.0f - deadAngle) {
            left = true;
        } else if (degrees > -180.0f + deadAngle && degrees < -deadAngle) {
            right = true;
        }

        return new DirectionalInput(forwards, backwards, left, right);
    }

    public static float inputFrameYaw() {
        if (RotationManager.getMovementCorrection() == MovementCorrection.STRICT
                && RotationManager.getCurrentRotation() != null) {
            return RotationManager.getMovementYaw();
        }
        return mc.player.getYRot();
    }

    public static DirectionalInput getDirectionalInputForMovementYaw(float forward, float strafe, float frameYaw) {
        Rotation rotation = RotationManager.getCurrentRotation();
        if (rotation == null || RotationManager.getMovementCorrection() != MovementCorrection.SILENT) {
            return new DirectionalInput(forward, strafe);
        }

        float delta = (frameYaw - rotation.getYaw()) * Mth.DEG_TO_RAD;
        float cos = Mth.cos(delta);
        float sin = Mth.sin(delta);
        for (int z = -1; z <= 1; z++) {
            for (int x = -1; x <= 1; x++) {
                int turnedX = Math.round(x * cos - z * sin);
                int turnedZ = Math.round(z * cos + x * sin);
                if (turnedX == (int) strafe && turnedZ == (int) forward) {
                    return new DirectionalInput((float) z, (float) x);
                }
            }
        }
        return new DirectionalInput(forward, strafe);
    }

    public static void applySilentCorrection(ClientInput input) {
        if (!RotationManager.shouldCorrectMovement()) return;
        if (RotationManager.getMovementCorrection() != MovementCorrection.SILENT) return;

        Rotation rotation = RotationManager.getCurrentRotation();
        if (rotation == null || mc.player == null) return;

        Input original = input.keyPresses;
        float forward = calculateImpulse(original.forward(), original.backward());
        float sideways = calculateImpulse(original.left(), original.right());
        if (forward == 0.0f && sideways == 0.0f) return;

        float deltaYaw = (mc.player.getYRot() - rotation.getYaw()) * Mth.DEG_TO_RAD;
        float cos = Mth.cos(deltaYaw);
        float sin = Mth.sin(deltaYaw);
        float newX = sideways * cos - forward * sin;
        float newZ = forward * cos + sideways * sin;

        int roundedX = Math.round(newX);
        int roundedZ = Math.round(newZ);
        Input corrected = new Input(
                roundedZ > 0,
                roundedZ < 0,
                roundedX > 0,
                roundedX < 0,
                original.jump(),
                original.shift(),
                original.sprint()
        );
        input.keyPresses = corrected;
        ((IAccessorClientInput) input).pigeon$setMoveVector(new Vec2(roundedX, roundedZ).normalized());
    }

    public static Vec3 getMovementDirectionOfInput(DirectionalInput input) {
        float forward = calculateImpulse(input.forwards(), input.backwards());
        float sideways = calculateImpulse(input.left(), input.right());
        Vec3 inputVector = new Vec3(sideways, 0.0, forward);
        if (inputVector.lengthSqr() < 1.0e-7) return Vec3.ZERO;
        return getInputVector(inputVector, 1.0f, RotationManager.getMovementYaw()).normalize();
    }

    public static void setPlayerRotation(LocalPlayer player, Rotation rotation) {
        RotationManager.applyPlayerRotation(player, rotation);
    }
}
