package owo.pigeon.utils.rotation;

public record RotationDelta(float deltaYaw, float deltaPitch) {
    public float lengthSqr() {
        return deltaYaw * deltaYaw + deltaPitch * deltaPitch;
    }

    public float length() {
        return (float) Math.sqrt(lengthSqr());
    }
}
