package owo.pigeon.utils.movement;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import owo.pigeon.utils.rotation.RotationManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static owo.pigeon.Pigeon.mc;

public final class PlayerPositionPredictor {
    public record Prediction(Vec3 position, Vec3 motion, boolean onGround) {
    }

    private PlayerPositionPredictor() {
    }

    public static List<Prediction> predict(int ticks) {
        if (mc.player == null || mc.level == null || ticks <= 0) return Collections.emptyList();

        List<Prediction> results = new ArrayList<>(ticks);
        Vec3 position = mc.player.position();
        Vec3 motion = mc.player.getDeltaMovement();
        boolean onGround = mc.player.onGround();
        AABB box = mc.player.getBoundingBox();
        Vec2 moveVector = mc.player.input.getMoveVector();
        Input keyPresses = mc.player.input.keyPresses;
        float yaw = RotationManager.getMovementYaw();
        boolean sneaking = keyPresses.shift();
        boolean sprinting = mc.player.isSprinting() || keyPresses.sprint();

        for (int i = 0; i < ticks; i++) {
            SimulatedStep step = simulate(position, box, motion, onGround, yaw, moveVector,
                    keyPresses.jump(), sneaking, sprinting);
            position = step.position();
            box = step.box();
            motion = step.motion();
            onGround = step.onGround();
            results.add(new Prediction(position, motion, onGround));
        }

        return results;
    }

    public static Prediction predictNext() {
        List<Prediction> predictions = predict(1);
        return predictions.isEmpty() ? null : predictions.getFirst();
    }

    public static Vec3 getPredictedPosition(int ticks) {
        List<Prediction> predictions = predict(ticks);
        return predictions.isEmpty() ? null : predictions.getLast().position();
    }

    public static Prediction findLanding(int maxTicks) {
        List<Prediction> predictions = predict(maxTicks);
        for (Prediction prediction : predictions) {
            if (prediction.onGround()) return prediction;
        }
        return predictions.isEmpty() ? null : predictions.getLast();
    }

    public static boolean isAtEdge() {
        if (mc.player == null || mc.level == null) return false;
        return isAtEdge(mc.player.position(), mc.player.getBoundingBox(), mc.player.onGround());
    }

    public static boolean isAtEdge(Vec3 position, AABB box, boolean onGround) {
        if (mc.player == null || mc.level == null) return false;
        return onGround && !hasSupport(position);
    }

    public static boolean willBeAtEdge(int ticks) {
        if (mc.player == null || mc.level == null) return false;
        if (isAtEdge()) return true;
        for (Prediction prediction : predict(ticks)) {
            if (prediction.onGround() && !hasSupport(prediction.position())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasSupport(Vec3 position) {
        BlockPos below = BlockPos.containing(position.x, position.y - 1.0, position.z);
        return !mc.level.getBlockState(below).getCollisionShape(mc.level, below).isEmpty();
    }

    private static SimulatedStep simulate(Vec3 position, AABB box, Vec3 motion, boolean onGround, float yaw,
                                          Vec2 moveVector, boolean jump, boolean sneaking, boolean sprinting) {
        double speed = mc.player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        if (sprinting) speed *= 1.3;
        if (sneaking) speed *= 0.3;

        Vec3 wish = MovementUtil.getInputVector(new Vec3(moveVector.x, 0.0, moveVector.y), (float) speed, yaw);
        motion = motion.add(wish.x, 0.0, wish.z);

        if (jump && onGround) {
            motion = new Vec3(motion.x, 0.42, motion.z);
            onGround = false;
        }

        double dx = motion.x;
        if (dx != 0.0 && mc.level.noCollision(mc.player, box.move(dx, 0.0, 0.0))) {
            position = position.add(dx, 0.0, 0.0);
            box = box.move(dx, 0.0, 0.0);
        } else if (dx != 0.0) {
            motion = new Vec3(0.0, motion.y, motion.z);
        }

        double dz = motion.z;
        if (dz != 0.0 && mc.level.noCollision(mc.player, box.move(0.0, 0.0, dz))) {
            position = position.add(0.0, 0.0, dz);
            box = box.move(0.0, 0.0, dz);
        } else if (dz != 0.0) {
            motion = new Vec3(motion.x, motion.y, 0.0);
        }

        double dy = motion.y;
        if (dy != 0.0 && mc.level.noCollision(mc.player, box.move(0.0, dy, 0.0))) {
            position = position.add(0.0, dy, 0.0);
            box = box.move(0.0, dy, 0.0);
            onGround = false;
        } else if (dy != 0.0) {
            if (dy < 0.0) onGround = true;
            motion = new Vec3(motion.x, 0.0, motion.z);
        } else if (!onGround) {
            onGround = !mc.level.noCollision(mc.player, box.move(0.0, -0.01, 0.0));
        }

        double friction = onGround ? 0.546 : 0.91;
        motion = new Vec3(
                motion.x * friction,
                (motion.y - 0.08) * 0.98,
                motion.z * friction
        );

        return new SimulatedStep(position, box, motion, onGround);
    }

    private record SimulatedStep(Vec3 position, AABB box, Vec3 motion, boolean onGround) {
    }
}
