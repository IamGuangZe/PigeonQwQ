package owo.pigeon.utils.rotation;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/aiming/features/processors/anglesmooth/impl/SigmoidAngleSmooth.kt

public class SigmoidAngleSmooth extends AngleSmooth {
    private final float horizontalTurnSpeed;
    private final float verticalTurnSpeed;
    private final float steepness;
    private final float midpoint;

    public SigmoidAngleSmooth(float horizontalTurnSpeed, float verticalTurnSpeed, float steepness, float midpoint) {
        this.horizontalTurnSpeed = horizontalTurnSpeed;
        this.verticalTurnSpeed = verticalTurnSpeed;
        this.steepness = steepness;
        this.midpoint = midpoint;
    }

    @Override
    public Rotation process(Rotation currentRotation, Rotation targetRotation, boolean fresh) {
        float rotationDifference = Math.min(currentRotation.rotationDeltaLengthTo(targetRotation), 180.0f);
        float horizontalFactor = computeFactor(rotationDifference, horizontalTurnSpeed);
        float verticalFactor = computeFactor(rotationDifference, verticalTurnSpeed);
        return currentRotation.towardsLinear(targetRotation, horizontalFactor, verticalFactor);
    }

    private float computeFactor(float rotationDifference, float turnSpeed) {
        float scaledDifference = rotationDifference / 120.0f;
        float sigmoid = (float) (1.0 / (1.0 + Math.exp(-steepness * (scaledDifference - midpoint))));
        float interpolatedSpeed = sigmoid * turnSpeed;
        return Math.max(0.0f, Math.min(180.0f, interpolatedSpeed));
    }
}
