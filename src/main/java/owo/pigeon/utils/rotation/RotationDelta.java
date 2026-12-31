package owo.pigeon.utils.rotation;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/aiming/data/RotationDelta.kt

public record RotationDelta(float deltaYaw, float deltaPitch) {
    public float lengthSqr() {
        return deltaYaw * deltaYaw + deltaPitch * deltaPitch;
    }

    public float length() {
        return (float) Math.sqrt(lengthSqr());
    }
}
