package owo.pigeon.utils.rotation;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/aiming/features/processors/anglesmooth/AngleSmooth.kt

public abstract class AngleSmooth {
    public abstract Rotation process(Rotation currentRotation, Rotation targetRotation, boolean fresh);

    public RotationDelta turn(Rotation view, Rotation goal, boolean fresh) {
        return view.rotationDeltaTo(process(view, goal, fresh));
    }

    public int calculateTicks(Rotation currentRotation, Rotation targetRotation) {
        Rotation current = currentRotation;
        int ticks = -1;
        do {
            current = process(current, targetRotation, false);
            ticks++;
        } while (!current.isRotationDeltaCloseTo(targetRotation, 0.1f) && ticks < 80);
        return ticks;
    }
}
