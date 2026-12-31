package owo.pigeon.utils.rotation;

public class InterpolationAngleSmooth extends AngleSmooth {
    private final float horizontalSpeed;
    private final float verticalSpeed;
    private final float directionChangeFactor;
    private final float midpoint;

    public InterpolationAngleSmooth(float horizontalSpeed, float verticalSpeed, float directionChangeFactor, float midpoint) {
        this.horizontalSpeed = horizontalSpeed;
        this.verticalSpeed = verticalSpeed;
        this.directionChangeFactor = directionChangeFactor;
        this.midpoint = midpoint;
    }

    @Override
    public Rotation process(Rotation currentRotation, Rotation targetRotation, boolean fresh) {
        RotationDelta diff = currentRotation.rotationDeltaTo(targetRotation);
        float yawDiff = Math.abs(diff.deltaYaw());
        float pitchDiff = Math.abs(diff.deltaPitch());

        float directionChange = RotationManager.getPreviousTarget() == null
                ? 0.0f
                : normalizeDirectionChange(currentRotation.rotationDeltaLengthTo(targetRotation)) * directionChangeFactor;

        float horizontalFactor = calculateFactor(yawDiff, Math.max(0.0f, Math.min(1.0f, horizontalSpeed)), directionChange);
        float verticalFactor = calculateFactor(pitchDiff, Math.max(0.0f, Math.min(1.0f, verticalSpeed)), directionChange);

        return currentRotation.towardsLinear(targetRotation, horizontalFactor * yawDiff, verticalFactor * pitchDiff);
    }

    private float calculateFactor(float rotationDifference, float turnSpeed, float directionChange) {
        float t = normalizeDirectionChange(rotationDifference);
        float bezierSpeed = bezier(0.05f, 1.0f, 1.0f - t);
        float sigmoidSpeed = sigmoid(t);
        if (t > midpoint) {
            return bezierSpeed * turnSpeed;
        }
        return sigmoidSpeed * Math.max(0.0f, Math.min(1.0f, turnSpeed + directionChange));
    }

    private float normalizeDirectionChange(float angle) {
        return Math.max(0.0f, Math.min(1.0f, angle / 180.0f));
    }

    private float sigmoid(float t) {
        return (float) (1.0 / (1.0 + Math.exp(-0.5 * (t - 0.3))));
    }

    private float bezier(float start, float end, float t) {
        float oneMinusT = 1.0f - t;
        return oneMinusT * oneMinusT * start + 2.0f * oneMinusT * t + t * t * end;
    }
}
