package owo.pigeon.utils.rotation;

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
