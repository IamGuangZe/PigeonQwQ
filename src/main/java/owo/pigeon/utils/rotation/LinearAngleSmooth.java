package owo.pigeon.utils.rotation;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/aiming/features/processors/anglesmooth/impl/LinearAngleSmooth.kt

public class LinearAngleSmooth extends AngleSmooth {
    private final float horizontalTurnSpeed;
    private final float verticalTurnSpeed;

    public LinearAngleSmooth(float horizontalTurnSpeed, float verticalTurnSpeed) {
        this.horizontalTurnSpeed = horizontalTurnSpeed;
        this.verticalTurnSpeed = verticalTurnSpeed;
    }

    @Override
    public Rotation process(Rotation currentRotation, Rotation targetRotation, boolean fresh) {
        return currentRotation.towardsLinear(targetRotation, horizontalTurnSpeed, verticalTurnSpeed);
    }
}
