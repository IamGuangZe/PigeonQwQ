package owo.pigeon.utils.rotation;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import owo.pigeon.utils.player.RotationUtil;

import java.util.Objects;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/aiming/data/Rotation.kt

public final class Rotation {
    public static final Rotation ZERO = new Rotation(0.0f, 0.0f, true);

    private final float yaw;
    private final float pitch;
    private final boolean normalized;

    public Rotation(float yaw, float pitch) {
        this(yaw, pitch, false);
    }

    public Rotation(float yaw, float pitch, boolean normalized) {
        this.yaw = yaw;
        this.pitch = pitch;
        this.normalized = normalized;
    }

    public static Rotation fromPlayer(LocalPlayer player) {
        return new Rotation(player.getYRot(), player.getXRot(), true);
    }

    public static Rotation lookingAt(Vec3 point, Vec3 from) {
        return fromRotationVec(point.subtract(from));
    }

    public static Rotation fromRotationVec(Vec3 lookVec) {
        return fromRotationVec(lookVec.x, lookVec.y, lookVec.z);
    }

    public static Rotation fromRotationVec(double diffX, double diffY, double diffZ) {
        float yaw = (float) Math.toDegrees(Math.atan2(diffZ, diffX)) - 90.0f;
        float pitch = (float) -Math.toDegrees(Math.atan2(diffY, Math.sqrt(diffX * diffX + diffZ * diffZ)));
        return new Rotation(Mth.wrapDegrees(yaw), Mth.wrapDegrees(pitch));
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public boolean isNormalized() {
        return normalized;
    }

    public Vec3 getDirectionVector() {
        return Vec3.directionFromRotation(pitch, yaw);
    }

    public Vec3 getViewVector() {
        return Entity.calculateViewVector(pitch, yaw);
    }

    public Rotation normalize() {
        if (normalized) return this;

        double gcd = RotationUtil.gcd();
        if (gcd <= 0.0) return new Rotation(Mth.wrapDegrees(yaw), Mth.clamp(pitch, -90.0f, 90.0f), true);

        Rotation current = RotationManager.getCurrentRotation();
        if (current == null) {
            current = RotationManager.hasPlayer() ? Rotation.fromPlayer(owo.pigeon.Pigeon.mc.player) : ZERO;
        }

        RotationDelta diff = current.rotationDeltaTo(this);
        double g1 = Math.round(diff.deltaYaw() / gcd) * gcd;
        double g2 = Math.round(diff.deltaPitch() / gcd) * gcd;

        float normalizedYaw = current.yaw + (float) g1;
        float normalizedPitch = Mth.clamp(current.pitch + (float) g2, -90.0f, 90.0f);
        return new Rotation(normalizedYaw, normalizedPitch, true);
    }

    public float directionAngleTo(Rotation other) {
        Vec3 direction = getDirectionVector();
        Vec3 otherDirection = other.getDirectionVector();
        double cross = direction.cross(otherDirection).length();
        double dot = direction.dot(otherDirection);
        return (float) Math.toDegrees(Math.atan2(cross, dot));
    }

    public RotationDelta rotationDeltaTo(Rotation other) {
        return new RotationDelta(
                RotationUtil.angleDifference(other.yaw, yaw),
                other.pitch - pitch
        );
    }

    public float rotationDeltaLengthTo(Rotation other) {
        return rotationDeltaTo(other).length();
    }

    public float rotationDeltaLengthSqrTo(Rotation other) {
        return rotationDeltaTo(other).lengthSqr();
    }

    public Rotation towardsLinear(Rotation other, float horizontalFactor, float verticalFactor) {
        RotationDelta diff = rotationDeltaTo(other);
        float rotationDifference = diff.length();
        if (rotationDifference < 1.0e-5f) return this;

        float straightLineYaw = Math.abs(diff.deltaYaw() / rotationDifference) * horizontalFactor;
        float straightLinePitch = Math.abs(diff.deltaPitch() / rotationDifference) * verticalFactor;

        return add(
                Mth.clamp(diff.deltaPitch(), -straightLinePitch, straightLinePitch),
                Mth.clamp(diff.deltaYaw(), -straightLineYaw, straightLineYaw)
        );
    }

    public Rotation interpolateTo(Rotation other, float factor) {
        float yawDiff = RotationUtil.angleDifference(other.yaw, yaw);
        return new Rotation(
                yaw + factor * yawDiff,
                pitch + factor * (other.pitch - pitch)
        );
    }

    public Rotation add(float deltaPitch, float deltaYaw) {
        return new Rotation(yaw + deltaYaw, pitch + deltaPitch);
    }

    public Rotation withYaw(float newYaw) {
        return new Rotation(newYaw, pitch, normalized);
    }

    public Rotation withPitch(float newPitch) {
        return new Rotation(yaw, Mth.clamp(newPitch, -90.0f, 90.0f), normalized);
    }

    public boolean isDirectionCloseTo(Rotation other, float tolerance) {
        return directionAngleTo(other) <= tolerance;
    }

    public boolean isRotationDeltaCloseTo(Rotation other, float tolerance) {
        return rotationDeltaLengthSqrTo(other) <= tolerance * tolerance;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Rotation rotation)) return false;
        return Float.compare(rotation.yaw, yaw) == 0 && Float.compare(rotation.pitch, pitch) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(yaw, pitch);
    }

    @Override
    public String toString() {
        return "Rotation[yaw=" + yaw + ", pitch=" + pitch + "]";
    }
}
