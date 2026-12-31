package owo.pigeon.utils.rotation;

import net.minecraft.util.Mth;
import owo.pigeon.utils.player.RotationUtil;

import java.util.function.Consumer;

import static owo.pigeon.Pigeon.mc;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/aiming/RotationTarget.kt

public class RotationTarget {
    private final Rotation rotation;
    private final AngleSmooth smooth;
    private final int ticksUntilReset;
    private final float resetThreshold;
    private final boolean considerInventory;
    private final MovementCorrection movementCorrection;
    private final float tolerance;
    private Consumer<Rotation> onGoing;

    public RotationTarget(Rotation rotation, AngleSmooth smooth, MovementCorrection movementCorrection) {
        this(rotation, smooth, 5, 2.0f, false, movementCorrection, 0.0f);
    }

    public RotationTarget(Rotation rotation, AngleSmooth smooth, int ticksUntilReset, float resetThreshold,
                          boolean considerInventory, MovementCorrection movementCorrection, float tolerance) {
        this.rotation = rotation;
        this.smooth = smooth;
        this.ticksUntilReset = ticksUntilReset;
        this.resetThreshold = resetThreshold;
        this.considerInventory = considerInventory;
        this.movementCorrection = movementCorrection;
        this.tolerance = tolerance;
    }

    public Rotation getRotation() {
        return rotation;
    }

    public AngleSmooth getSmooth() {
        return smooth;
    }

    public int getTicksUntilReset() {
        return ticksUntilReset;
    }

    public float getResetThreshold() {
        return resetThreshold;
    }

    public boolean isConsiderInventory() {
        return considerInventory;
    }

    public MovementCorrection getMovementCorrection() {
        return movementCorrection;
    }

    public float getTolerance() {
        return tolerance;
    }

    public void onGoing(Consumer<Rotation> onGoing) {
        this.onGoing = onGoing;
    }

    public void notifyGoing(Rotation rotation) {
        if (onGoing != null) {
            onGoing.accept(rotation);
            onGoing = null;
        }
    }

    public boolean isMetBy(Rotation current) {
        float margin = Math.max(tolerance, (float) RotationUtil.gcd() / 2.0f);
        RotationDelta delta = current.rotationDeltaTo(rotation);
        return Math.abs(delta.deltaYaw()) <= margin && Math.abs(delta.deltaPitch()) <= margin;
    }

    public Rotation towards(Rotation current, boolean resetting, boolean fresh) {
        Rotation goal = resetting && mc.player != null ? Rotation.fromPlayer(mc.player) : rotation;
        if (smooth == null) return goal;

        RotationDelta turn = smooth.turn(current, goal, fresh);
        return current.add(turn.deltaPitch(), turn.deltaYaw());
    }

    public RotationTarget withTicksUntilReset(int ticksUntilReset) {
        return new RotationTarget(rotation, smooth, ticksUntilReset, resetThreshold, considerInventory, movementCorrection, tolerance);
    }

    public RotationTarget withResetThreshold(float resetThreshold) {
        return new RotationTarget(rotation, smooth, ticksUntilReset, Mth.clamp(resetThreshold, 0.0f, 180.0f), considerInventory, movementCorrection, tolerance);
    }

    public RotationTarget withConsiderInventory(boolean considerInventory) {
        return new RotationTarget(rotation, smooth, ticksUntilReset, resetThreshold, considerInventory, movementCorrection, tolerance);
    }

    public RotationTarget withTolerance(float tolerance) {
        return new RotationTarget(rotation, smooth, ticksUntilReset, resetThreshold, considerInventory, movementCorrection, tolerance);
    }
}
