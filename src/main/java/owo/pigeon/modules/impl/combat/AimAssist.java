package owo.pigeon.modules.impl.combat;

import net.engio.mbassy.listener.Handler;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import owo.pigeon.event.events.ClientTickEvent;
import owo.pigeon.modules.Category;
import owo.pigeon.modules.Module;
import owo.pigeon.settings.EnableSetting;
import owo.pigeon.settings.FloatSetting;
import owo.pigeon.settings.IntSetting;
import owo.pigeon.settings.ModeSetting;
import owo.pigeon.utils.KeybindUtil;
import owo.pigeon.utils.WorldUtil;
import owo.pigeon.utils.player.PlayerUtil;
import owo.pigeon.utils.player.RotationUtil;
import owo.pigeon.utils.rotation.AngleSmooth;
import owo.pigeon.utils.rotation.FrameRotation;
import owo.pigeon.utils.rotation.InterpolationAngleSmooth;
import owo.pigeon.utils.rotation.LinearAngleSmooth;
import owo.pigeon.utils.rotation.Rotation;
import owo.pigeon.utils.rotation.RotationDelta;
import owo.pigeon.utils.rotation.RotationManager;
import owo.pigeon.utils.rotation.SigmoidAngleSmooth;

import java.util.List;
import java.util.stream.Collectors;

import static owo.pigeon.Pigeon.mc;

public class AimAssist extends Module {
    public AimAssist() {
        super("AimAssist", Category.COMBAT);
    }

    public enum Sort {
        DISTANCE, FOV, HEALTH
    }

    public enum SmoothMode {
        LINEAR, SIGMOID, INTERPOLATION
    }

    public ModeSetting<Sort> sort = setting("sort", Sort.DISTANCE, v -> true);
    public ModeSetting<SmoothMode> smoothMode = setting("smooth-mode", SmoothMode.INTERPOLATION, v -> true);
    public IntSetting horizontalSpeed = setting("horizontal-speed", 30, 0, 100, "%", v -> true);
    public IntSetting verticalSpeed = setting("vertical-speed", 20, 0, 100, "%", v -> true);
    public FloatSetting midpoint = setting("midpoint", 0.3f, 0.0f, 1.0f, v -> smoothMode.getValue() == SmoothMode.SIGMOID || smoothMode.getValue() == SmoothMode.INTERPOLATION);
    public FloatSetting steepness = setting("steepness", 5.0f, 0.0f, 20.0f, v -> smoothMode.getValue() == SmoothMode.SIGMOID);
    public IntSetting directionChange = setting("direction-change", 50, 0, 100, "%", v -> smoothMode.getValue() == SmoothMode.INTERPOLATION);
    public FloatSetting range = setting("range", 4.5f, 3.0f, 8.0f, v -> true);
    public IntSetting fov = setting("fov", 90, 30, 360, v -> true);
    public EnableSetting throughWalls = setting("through-walls", false, v -> true);
    public EnableSetting invisibles = setting("invisibles", false, v -> true);
    public EnableSetting predictTarget = setting("predict-target", false, v -> true);
    public IntSetting predictTicks = setting("predict-ticks", 1, 0, 5, "tick", v -> predictTarget.getValue());

    private long lastPressTime = 0;

    @Override
    public void onDisable() {
        RotationManager.clearRotationTarget(this);
        FrameRotation.clear();
    }

    @Handler
    public void onTickPre(ClientTickEvent.Pre event) {
        if (WorldUtil.nullCheck()) return;

        boolean playerAiming = FrameRotation.detectExternalRotation();
        FrameRotation.completePending();

        if (mc.gui.screen() != null) {
            RotationManager.clearRotationTarget(this);
            FrameRotation.clear();
            return;
        }

        boolean attacking = KeybindUtil.isPressed(mc.options.keyAttack);
        boolean lookingAtBlock = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;

        if (attacking) {
            lastPressTime = System.currentTimeMillis();
        }

        if (!attacking && lookingAtBlock) {
            RotationManager.clearRotationTarget(this);
            FrameRotation.clear();
            return;
        }

        if (!attacking && System.currentTimeMillis() - lastPressTime > 350L) {
            RotationManager.clearRotationTarget(this);
            FrameRotation.clear();
            return;
        }

        List<Player> targets = mc.level.players()
                .stream()
                .filter(this::isValidTarget)
                .sorted(this::compareTargets)
                .collect(Collectors.toList());

        if (targets.isEmpty()) {
            RotationManager.clearRotationTarget(this);
            FrameRotation.clear();
            return;
        }

        if (targets.stream().anyMatch(this::isInReach)) {
            targets.removeIf(player -> !isInReach(player));
        }

        Player target = targets.getFirst();

        if (RotationUtil.distanceToEntity(target) <= 0.0) {
            RotationManager.clearRotationTarget(this);
            FrameRotation.clear();
            return;
        }

        AABB targetBox = target.getBoundingBox().inflate(target.getPickRadius());
        if (predictTarget.getValue() && predictTicks.getValue() > 0) {
            targetBox = targetBox.move(target.getDeltaMovement().scale(predictTicks.getValue()));
        }

        float currentYaw = mc.player.getYRot();
        float currentPitch = mc.player.getXRot();

        Vec3 eyes = mc.player.getEyePosition(1.0f);
        Vec3 look = Vec3.directionFromRotation(currentPitch, currentYaw);
        double distance = targetBox.getCenter().distanceTo(eyes);
        Vec3 sample = eyes.add(look.scale(distance));
        Vec3 aimPoint = RotationUtil.clampVecToBox(sample, targetBox);

        Rotation targetRotation = Rotation.lookingAt(aimPoint, eyes);
        Rotation currentRotation = new Rotation(currentYaw, currentPitch, true);
        RotationDelta delta = createSmooth().turn(currentRotation, targetRotation, false);

        float assistScale = playerAiming ? 0.5f : 1.0f;
        float deltaYaw = Mth.clamp(delta.deltaYaw() * assistScale, -25.0f, 25.0f);
        float deltaPitch = Mth.clamp(delta.deltaPitch() * assistScale, -25.0f, 25.0f);

        FrameRotation.queueDelta(deltaYaw, deltaPitch);
    }

    private AngleSmooth createSmooth() {
        float hSpeed = horizontalSpeed.getValue();
        float vSpeed = verticalSpeed.getValue();
        return switch (smoothMode.getValue()) {
            case LINEAR -> new LinearAngleSmooth(hSpeed * 0.6f, vSpeed * 0.6f);
            case SIGMOID -> new SigmoidAngleSmooth(hSpeed * 0.6f, vSpeed * 0.6f, steepness.getValue(), midpoint.getValue());
            case INTERPOLATION -> new InterpolationAngleSmooth(hSpeed / 100.0f, vSpeed / 100.0f, directionChange.getValue() / 100.0f, midpoint.getValue(), true);
        };
    }

    private boolean isValidTarget(Player player) {
        if (player == mc.player || player == mc.player.getVehicle() || player.isDeadOrDying() || player.isSpectator())
            return false;
        if (RotationUtil.distanceToEntity(player) > this.range.getValue()) return false;
        if (RotationUtil.angleToEntity(player) > this.fov.getValue()) return false;
        if (!this.invisibles.getValue() && player.isInvisible()) return false;
        if (PlayerUtil.isBot(player)) return false;
        return this.throughWalls.getValue() || RotationUtil.rayTrace(player).getType() != HitResult.Type.BLOCK;
    }

    private boolean isInReach(Player player) {
        return RotationUtil.distanceToEntity(player) <= 3.0;
    }

    private int compareTargets(Player e1, Player e2) {
        return switch (this.sort.getValue()) {
            case FOV -> Float.compare(RotationUtil.angleToEntity(e1), RotationUtil.angleToEntity(e2));
            case HEALTH -> Float.compare(e1.getHealth(), e2.getHealth());
            default -> Double.compare(RotationUtil.distanceToEntity(e1), RotationUtil.distanceToEntity(e2));
        };
    }
}
