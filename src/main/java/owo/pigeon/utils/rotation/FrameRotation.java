package owo.pigeon.utils.rotation;

import net.minecraft.util.Mth;
import owo.pigeon.utils.player.RotationUtil;

import static owo.pigeon.Pigeon.mc;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/combat/ModuleAimbot.kt

public final class FrameRotation {
    private static float pendingYaw;
    private static float pendingPitch;
    private static float lastPartialTicks;
    private static boolean active;
    private static float expectedYaw;
    private static float expectedPitch;
    private static boolean hasExpected;

    private FrameRotation() {
    }

    public static void completePending() {
        if (!active || mc.player == null) {
            active = false;
            return;
        }
        float remaining = 1.0f - lastPartialTicks;
        if (remaining > 0.0f) {
            applyDelta(pendingYaw * remaining, pendingPitch * remaining);
        }
        pendingYaw = 0.0f;
        pendingPitch = 0.0f;
        lastPartialTicks = 0.0f;
        active = false;
    }

    public static void queueDelta(float deltaYaw, float deltaPitch) {
        pendingYaw = deltaYaw;
        pendingPitch = deltaPitch;
        lastPartialTicks = 0.0f;
        active = deltaYaw != 0.0f || deltaPitch != 0.0f;
    }

    public static void applyFrame(float partialTicks) {
        if (!active || mc.player == null) return;
        float progress = Mth.clamp(partialTicks, 0.0f, 1.0f);
        if (progress <= lastPartialTicks) return;
        float factor = progress - lastPartialTicks;
        applyDelta(pendingYaw * factor, pendingPitch * factor);
        lastPartialTicks = progress;
    }

    public static boolean detectExternalRotation() {
        if (!hasExpected || mc.player == null) return false;
        float yawDelta = Math.abs(RotationUtil.angleDifference(mc.player.getYRot(), expectedYaw));
        float pitchDelta = Math.abs(mc.player.getXRot() - expectedPitch);
        boolean external = yawDelta > 0.05f || pitchDelta > 0.05f;
        expectedYaw = mc.player.getYRot();
        expectedPitch = mc.player.getXRot();
        return external;
    }

    public static void clear() {
        pendingYaw = 0.0f;
        pendingPitch = 0.0f;
        lastPartialTicks = 0.0f;
        active = false;
        hasExpected = false;
    }

    private static void applyDelta(float deltaYaw, float deltaPitch) {
        if (deltaYaw == 0.0f && deltaPitch == 0.0f) return;
        mc.player.turn(deltaYaw / 0.15, deltaPitch / 0.15);
        expectedYaw = mc.player.getYRot();
        expectedPitch = mc.player.getXRot();
        hasExpected = true;
    }
}
