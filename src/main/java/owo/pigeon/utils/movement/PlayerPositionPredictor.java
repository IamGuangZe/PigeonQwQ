package owo.pigeon.utils.movement;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import owo.pigeon.utils.WorldUtil;
import owo.pigeon.utils.rotation.RotationManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static owo.pigeon.Pigeon.mc;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/entity/EntityExtensions.kt
// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/movement/MovementUtils.kt

public final class PlayerPositionPredictor {
    public record Prediction(Vec3 position, Vec3 motion, boolean onGround) {
    }

    private PlayerPositionPredictor() {
    }

    public static List<Prediction> predict(int ticks) {
        if (WorldUtil.nullCheck() || ticks <= 0) return Collections.emptyList();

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

    public static boolean isCloseToEdge(double distance) {
        if (WorldUtil.nullCheck()) return false;
        return isCloseToEdge(distance, mc.player.position());
    }

    public static boolean isCloseToEdge(double distance, Vec3 pos) {
        if (WorldUtil.nullCheck()) return false;

        Prediction next = simulateNext(pos);
        if (next == null) return false;

        Vec3 nextVelocity = next.motion();
        Vec3 direction;
        if (nextVelocity.horizontalDistanceSqr() > 0.003 * 0.003) {
            direction = new Vec3(nextVelocity.x, 0.0, nextVelocity.z).normalize();
        } else {
            direction = MovementUtil.getMovementDirectionOfInput(new DirectionalInput(mc.player.input));
            if (direction.lengthSqr() < 1.0e-7) {
                direction = Vec3.directionFromRotation(0.0f, RotationManager.getMovementYaw());
            }
        }

        Vec3 from = pos.add(0.0, -0.1, 0.0);
        Vec3 to = from.add(direction.scale(distance));
        if (findEdgeCollision(from, to, 0.5f) != null) {
            return true;
        }

        Vec3 posInTwoTicks = next.position().add(nextVelocity.x, 0.0, nextVelocity.z);
        return wouldBeCloseToFallOff(pos) || wouldBeCloseToFallOff(posInTwoTicks);
    }

    public static boolean wouldBeCloseToFallOff(Vec3 position) {
        if (WorldUtil.nullCheck()) return false;
        AABB hitbox = mc.player.getDimensions(Pose.STANDING)
                .makeBoundingBox(position)
                .inflate(-0.05, 0.0, -0.05)
                .move(0.0, mc.player.fallDistance - mc.player.maxUpStep(), 0.0);
        return mc.level.noCollision(mc.player, hitbox);
    }

    public static Vec3 findEdgeCollision(Vec3 from, Vec3 to, float allowedDropDown) {
        Vec3 lineVec = to.subtract(from);
        if (lineVec.lengthSqr() <= 1.0e-12) return null;

        List<AABB> boundingBoxes = collectCollisionBoundingBoxes(from, to, allowedDropDown);
        Vec3 currentFrom = from;
        Vec3 extendedFrom = from.add(lineVec.scale(-1000.0));
        Vec3 extendedTo = to.add(lineVec.scale(1000.0));

        while (true) {
            List<AABB> containing = new ArrayList<>();
            for (AABB box : boundingBoxes) {
                if (box.contains(currentFrom)) {
                    containing.add(box);
                }
            }

            if (containing.isEmpty()) {
                return currentFrom;
            }

            for (AABB box : containing) {
                if (box.contains(to)) {
                    return null;
                }
            }

            Vec3 closest = null;
            double closestDist = Double.MAX_VALUE;
            for (AABB box : containing) {
                Optional<Vec3> hit = box.clip(extendedTo, extendedFrom);
                if (hit.isEmpty()) continue;
                double dist = hit.get().distanceToSqr(to);
                if (dist < closestDist) {
                    closestDist = dist;
                    closest = hit.get();
                }
            }

            if (closest == null) {
                return currentFrom;
            }

            currentFrom = closest;
            boundingBoxes.removeAll(containing);
        }
    }

    private static List<AABB> collectCollisionBoundingBoxes(Vec3 from, Vec3 to, float allowedDropDown) {
        EntityDimensions dimensions = mc.player.getDimensions(Pose.STANDING);
        AABB fromBox = dimensions.makeBoundingBox(from);
        AABB toBox = dimensions.makeBoundingBox(to);
        AABB unionBox = fromBox.minmax(toBox);

        BlockPos fromPos = BlockPos.containing(
                unionBox.minX - 0.3 - 1.0e-7,
                unionBox.minY - allowedDropDown - 1.0e-7,
                unionBox.minZ - 0.3 - 1.0e-7
        );
        BlockPos toPos = BlockPos.containing(
                unionBox.maxX + 0.3 + 1.0e-7,
                unionBox.minY + 1.0e-7,
                unionBox.maxZ + 0.3 + 1.0e-7
        );

        Vec3 lineVec = to.subtract(from);
        Vec3 extendedFrom = from.add(lineVec.scale(-1000.0));
        Vec3 extendedTo = to.add(lineVec.scale(1000.0));

        List<AABB> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(fromPos, toPos)) {
            BlockState state = mc.level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(mc.level, pos);
            shape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
                AABB adjusted = new AABB(
                        minX - 0.3,
                        minY - 1.0,
                        minZ - 0.3,
                        maxX + 0.3,
                        maxY + allowedDropDown + 0.05,
                        maxZ + 0.3
                ).move(pos);
                if (adjusted.clip(extendedFrom, extendedTo).isPresent()) {
                    found.add(adjusted);
                }
            });
        }

        return found;
    }

    private static Prediction simulateNext(Vec3 position) {
        if (WorldUtil.nullCheck()) return null;
        Vec2 moveVector = mc.player.input.getMoveVector();
        Input keyPresses = mc.player.input.keyPresses;
        float yaw = RotationManager.getMovementYaw();
        boolean sprinting = mc.player.isSprinting() || keyPresses.sprint();
        SimulatedStep step = simulate(position, mc.player.getBoundingBox(), mc.player.getDeltaMovement(),
                mc.player.onGround(), yaw, moveVector, false, false, sprinting);
        return new Prediction(step.position(), step.motion(), step.onGround());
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
