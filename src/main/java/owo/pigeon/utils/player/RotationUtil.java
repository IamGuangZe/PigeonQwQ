package owo.pigeon.utils.player;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import owo.pigeon.utils.rotation.Rotation;
import owo.pigeon.utils.rotation.RotationDelta;

import java.util.Optional;

import static owo.pigeon.Pigeon.mc;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/aiming/utils/RotationUtil.kt

public class RotationUtil {
    public static float angleDifference(float a, float b) {
        return Mth.wrapDegrees(a - b);
    }

    public static double gcd() {
        double sensitivity = mc.options.sensitivity().get();
        double factor = sensitivity * 0.6 + 0.2;
        return (float) (factor * factor * factor * 8.0 * 0.15);
    }

    public static RotationDelta mouseTurnDelta(double cursorDeltaX, double cursorDeltaY) {
        float deltaPitch = (float) (cursorDeltaY * 0.15);
        float deltaYaw = (float) (cursorDeltaX * 0.15);
        return new RotationDelta(deltaYaw, deltaPitch);
    }

    public static Rotation applyMouseTurnDelta(Rotation rotation, double cursorDeltaX, double cursorDeltaY) {
        RotationDelta delta = mouseTurnDelta(cursorDeltaX, cursorDeltaY);
        return new Rotation(
                rotation.getYaw() + delta.deltaYaw(),
                Mth.clamp(rotation.getPitch() + delta.deltaPitch(), -90.0f, 90.0f)
        );
    }

    public static Rotation getRotationToBox(AABB boundingBox, Vec3 eyes) {
        Vec3 target = boundingBox.contains(eyes) ? boundingBox.getCenter() : clampVecToBox(eyes, boundingBox);
        return Rotation.lookingAt(target, eyes);
    }

    public static Vec3 clampVecToBox(Vec3 vector, AABB boundingBox) {
        double x = Mth.clamp(vector.x, boundingBox.minX, boundingBox.maxX);
        double y = Mth.clamp(vector.y, boundingBox.minY, boundingBox.maxY);
        double z = Mth.clamp(vector.z, boundingBox.minZ, boundingBox.maxZ);
        return new Vec3(x, y, z);
    }

    public static double distanceToEntity(Entity entity) {
        return distanceToEntity(entity, mc.player.getEyePosition(1.0f));
    }

    public static double distanceToEntity(Entity entity, Vec3 point) {
        float borderSize = entity.getPickRadius();
        AABB boundingBox = entity.getBoundingBox().inflate(borderSize);
        return distanceToBox(boundingBox, point);
    }

    public static double distanceToBox(AABB boundingBox) {
        return distanceToBox(boundingBox, mc.player.getEyePosition(1.0f));
    }

    public static double distanceToBox(AABB boundingBox, Vec3 point) {
        if (boundingBox.contains(point)) {
            return 0.0;
        }
        Vec3 clampedPoint = clampVecToBox(point, boundingBox);
        return clampedPoint.distanceTo(point);
    }

    public static float angleToEntity(Entity entity) {
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        float borderSize = entity.getPickRadius();
        AABB boundingBox = entity.getBoundingBox().inflate(borderSize);
        if (boundingBox.contains(eyePos)) {
            return 0.0f;
        }
        double deltaX = entity.getX() - eyePos.x;
        double deltaZ = entity.getZ() - eyePos.z;
        float targetYaw = (float) Math.toDegrees(Math.atan2(deltaZ, deltaX)) - 90.0f;
        return Math.abs(Mth.wrapDegrees(targetYaw - mc.player.getYRot())) * 2.0f;
    }

    public static float getYawBetween(double x1, double z1, double x2, double z2) {
        float yaw = (float) Math.toDegrees(Math.atan2(z2 - z1, x2 - x1)) - 90.0f;
        return Mth.wrapDegrees(yaw - mc.player.getYRot());
    }

    public static HitResult rayTrace(float yaw, float pitch, double distance, float partialTicks) {
        Vec3 eyePos = mc.player.getEyePosition(partialTicks);
        Vec3 lookVec = Vec3.directionFromRotation(pitch, yaw);
        Vec3 targetPos = eyePos.add(lookVec.scale(distance));
        return mc.level.clip(new ClipContext(eyePos, targetPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
    }

    public static HitResult rayTrace(Entity entity) {
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        float borderSize = entity.getPickRadius();
        Vec3 targetPos = clampVecToBox(eyePos, entity.getBoundingBox().inflate(borderSize));
        return mc.level.clip(new ClipContext(eyePos, targetPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
    }

    public static Optional<Vec3> rayTraceBox(AABB boundingBox, float yaw, float pitch, double distance) {
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 lookVec = Vec3.directionFromRotation(pitch, yaw);
        Vec3 targetPos = eyePos.add(lookVec.scale(distance));
        return boundingBox.clip(eyePos, targetPos);
    }
}
