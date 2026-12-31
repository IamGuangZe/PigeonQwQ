package owo.pigeon.utils.rotation;

import net.engio.mbassy.listener.Handler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerRotationPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import owo.pigeon.event.events.PacketEvent;
import owo.pigeon.event.events.WorldChangeEvent;
import owo.pigeon.modules.impl.client.PigeonQwQ;
import owo.pigeon.modules.impl.render.FreeLook;
import owo.pigeon.utils.ModuleUtil;
import owo.pigeon.utils.WorldUtil;
import owo.pigeon.utils.player.RotationUtil;

import java.util.Objects;

import static owo.pigeon.Pigeon.mc;

public final class RotationManager {
    public static final RotationManager INSTANCE = new RotationManager();

    public enum BodyPart {
        HEAD, BODY
    }

    private static RotationTarget currentTarget;
    private static RotationTarget previousTarget;
    private static Object currentProvider;
    private static int currentPriority = Integer.MIN_VALUE;
    private static int ticksLeft;

    private static Rotation currentRotation;
    private static Rotation lastRotation;
    private static Rotation lastModelRotation;
    private static volatile Rotation actualServerRotation = Rotation.ZERO;
    private static volatile Rotation theoreticalServerRotation = Rotation.ZERO;
    private static volatile float lastSentYaw = Float.NaN;

    private RotationManager() {
    }

    public static boolean hasPlayer() {
        return !WorldUtil.nullCheck();
    }

    public static Rotation getCurrentRotation() {
        return currentRotation;
    }

    public static Rotation getLastRotation() {
        return lastRotation;
    }

    public static Rotation getLastModelRotation() {
        return lastModelRotation;
    }

    public static RotationTarget getActiveTarget() {
        return currentTarget != null ? currentTarget : previousTarget;
    }

    public static RotationTarget getPreviousTarget() {
        return previousTarget;
    }

    public static Rotation getServerRotation() {
        return actualServerRotation;
    }

    public static Rotation getEffectiveRotation() {
        if (currentRotation != null) return currentRotation;
        return hasPlayer() ? Rotation.fromPlayer(mc.player) : Rotation.ZERO;
    }

    public static boolean hasRotation() {
        return currentRotation != null;
    }

    public static boolean shouldCorrectMovement() {
        RotationTarget target = getActiveTarget();
        return currentRotation != null && target != null && target.getMovementCorrection() != MovementCorrection.OFF;
    }

    public static MovementCorrection getMovementCorrection() {
        RotationTarget target = getActiveTarget();
        return target == null ? MovementCorrection.OFF : target.getMovementCorrection();
    }

    public static float getMovementYaw() {
        if (shouldCorrectMovement()) return currentRotation.getYaw();
        return hasPlayer() ? mc.player.getYRot() : 0.0f;
    }

    public static void setRotationTarget(RotationTarget target, int priority, Object provider) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(provider, "provider");
        if (!hasPlayer()) return;

        if (currentTarget != null && currentProvider != provider && priority < currentPriority) {
            return;
        }

        currentTarget = target;
        currentPriority = priority;
        currentProvider = provider;
        ticksLeft = target.getMovementCorrection() == MovementCorrection.CHANGE_LOOK ? 1 : target.getTicksUntilReset();
    }

    public static void clearRotationTarget(Object provider) {
        if (currentProvider == provider) {
            currentTarget = null;
            currentProvider = null;
            currentPriority = Integer.MIN_VALUE;
            ticksLeft = 0;
        }
    }

    public static void reset() {
        currentTarget = null;
        previousTarget = null;
        currentProvider = null;
        currentPriority = Integer.MIN_VALUE;
        ticksLeft = 0;
        currentRotation = null;
        lastRotation = null;
        lastModelRotation = null;
        actualServerRotation = Rotation.ZERO;
        theoreticalServerRotation = Rotation.ZERO;
        lastSentYaw = Float.NaN;
    }

    public static float continuousYaw(float yaw) {
        float last = lastSentYaw;
        if (Float.isNaN(last)) return yaw;
        return yaw + 360.0f * Math.round((last - yaw) / 360.0f);
    }

    public static void update() {
        if (!hasPlayer()) {
            reset();
            return;
        }

        lastModelRotation = currentRotation;
        RotationTarget target = currentTarget;
        RotationTarget active = target != null ? target : previousTarget;

        if (active != null && isRotatingAllowed(active)) {
            Rotation playerRotation = Rotation.fromPlayer(mc.player);
            Rotation from = currentRotation != null ? currentRotation : playerRotation;
            boolean resetting = target == null;
            boolean fresh = previousTarget == null || active.getSmooth() != previousTarget.getSmooth();

            Rotation turned = active.towards(from, resetting, fresh).normalize();
            if (resetting && turned.rotationDeltaLengthSqrTo(from) == 0.0f) {
                float step = (float) RotationUtil.gcd();
                turned = from.towardsLinear(playerRotation, step, step).normalize();
            }

            float diffSqr = turned.rotationDeltaLengthSqrTo(playerRotation);
            if (resetting && (active.getMovementCorrection() == MovementCorrection.CHANGE_LOOK
                    || diffSqr <= active.getResetThreshold() * active.getResetThreshold())) {
                currentRotation = null;
                previousTarget = null;
            } else {
                lastRotation = currentRotation == null ? playerRotation : currentRotation;
                currentRotation = turned;
                previousTarget = active;
                if (target != null) {
                    target.notifyGoing(turned);
                }
            }
        }

        if (currentTarget != null) {
            ticksLeft--;
            if (ticksLeft <= 0) {
                currentTarget = null;
                currentProvider = null;
                currentPriority = Integer.MIN_VALUE;
            }
        }
    }

    public static boolean isRotatingAllowed(RotationTarget target) {
        if (WorldUtil.nullCheck()) return false;
        return !target.isConsiderInventory() || mc.gui.screen() == null;
    }

    public static void applyChangeLookRotation(float partialTicks) {
        if (!hasPlayer() || currentRotation == null) return;
        RotationTarget target = getActiveTarget();
        if (target == null || target.getMovementCorrection() != MovementCorrection.CHANGE_LOOK) return;

        Rotation last = lastRotation != null ? lastRotation : currentRotation;
        Rotation interpolated = last.interpolateTo(currentRotation, partialTicks);
        applyPlayerRotation(mc.player, interpolated);
    }

    public static void applyPlayerRotation(LocalPlayer player, Rotation rotation) {
        Rotation normalized = rotation.normalize();
        player.xRotO = player.getXRot();
        player.yRotO = player.getYRot();
        player.yBob = normalized.getYaw();
        player.yBobO = normalized.getYaw();
        player.setYRot(normalized.getYaw());
        player.setXRot(normalized.getPitch());
    }

    public static float modelYaw(BodyPart part, float partialTicks, float vanillaYaw) {
        if (!shouldModelRotate(part) || currentRotation == null) return vanillaYaw;
        float from = lastModelRotation != null ? lastModelRotation.getYaw() : vanillaYaw;
        return Mth.rotLerp(partialTicks, from, currentRotation.getYaw());
    }

    public static float modelPitch(float partialTicks, float vanillaPitch) {
        if (!shouldModelRotate(BodyPart.HEAD) || currentRotation == null) return vanillaPitch;
        float from = lastModelRotation != null ? lastModelRotation.getPitch() : vanillaPitch;
        return Mth.lerp(partialTicks, from, currentRotation.getPitch());
    }

    private static boolean shouldModelRotate(BodyPart part) {
        PigeonQwQ config = ModuleUtil.getModule(PigeonQwQ.class);
        if (config == null) return false;
        PigeonQwQ.ThirdPersonRotation mode = config.thirdPersonRotation.getValue();
        if (mode == PigeonQwQ.ThirdPersonRotation.OFF) return false;
        if (mode == PigeonQwQ.ThirdPersonRotation.BOTH) return true;
        return mode == PigeonQwQ.ThirdPersonRotation.HEAD && part == BodyPart.HEAD
                || mode == PigeonQwQ.ThirdPersonRotation.BODY && part == BodyPart.BODY;
    }

    public static HitResult raycastHitResult(float tickProgress, HitResult original) {
        if (!hasPlayer() || currentRotation == null) return original;
        if (ModuleUtil.isEnable(FreeLook.class) && ModuleUtil.getModule(FreeLook.class).freelooking) return original;

        Vec3 eye = mc.player.getEyePosition(tickProgress);
        Vec3 look = currentRotation.getDirectionVector();
        double blockRange = mc.player.blockInteractionRange();
        double entityRange = mc.player.entityInteractionRange();
        double maxRange = Math.max(blockRange, entityRange);
        Vec3 end = eye.add(look.scale(maxRange));

        BlockHitResult blockHit = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        double blockDistSq = blockHit.getType() == HitResult.Type.MISS ? Double.MAX_VALUE : blockHit.getLocation().distanceToSqr(eye);

        AABB searchBox = mc.player.getBoundingBox().expandTowards(look.scale(maxRange)).inflate(1.0);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(mc.player, eye, end, searchBox,
                EntitySelector.CAN_BE_PICKED, maxRange * maxRange);
        if (entityHit != null) {
            double entityDistSq = entityHit.getLocation().distanceToSqr(eye);
            if (entityDistSq < blockDistSq && entityDistSq <= entityRange * entityRange) {
                return entityHit;
            }
        }

        if (blockHit.getType() != HitResult.Type.MISS && blockDistSq <= blockRange * blockRange) {
            return blockHit;
        }

        Direction direction = Direction.getNearest((int) Math.round(look.x), (int) Math.round(look.y), (int) Math.round(look.z), Direction.DOWN);
        return BlockHitResult.miss(eye.add(look), direction, BlockPos.containing(eye));
    }

    private static Rotation normalizeRotation(float yaw, float pitch) {
        return new Rotation(Mth.wrapDegrees(yaw), Mth.wrapDegrees(pitch), true);
    }

    private static Rotation clientboundRotation(float yaw, float pitch, boolean relativeYaw, boolean relativePitch) {
        float absoluteYaw = yaw + (relativeYaw ? actualServerRotation.getYaw() : 0.0f);
        float absolutePitch = pitch + (relativePitch ? actualServerRotation.getPitch() : 0.0f);
        return new Rotation(Mth.wrapDegrees(absoluteYaw), Mth.clamp(Mth.wrapDegrees(absolutePitch), -90.0f, 90.0f), true);
    }

    @Handler
    public void onWorldChange(WorldChangeEvent event) {
        reset();
    }

    @Handler
    public void onPacketSend(PacketEvent.SendPacketEvent event) {
        if (event.getPacket() instanceof ServerboundMovePlayerPacket packet && packet.hasRotation()) {
            float yaw = packet.getYRot(0.0f);
            lastSentYaw = yaw;
            Rotation rotation = normalizeRotation(yaw, packet.getXRot(0.0f));
            actualServerRotation = rotation;
            theoreticalServerRotation = rotation;
        } else if (event.getPacket() instanceof ServerboundUseItemPacket packet) {
            lastSentYaw = packet.yRot();
            Rotation rotation = normalizeRotation(packet.yRot(), packet.xRot());
            actualServerRotation = rotation;
            theoreticalServerRotation = rotation;
        }
    }

    @Handler
    public void onPacketReceive(PacketEvent.ReceivePacketEvent.Pre event) {
        if (event.getPacket() instanceof ClientboundPlayerPositionPacket packet) {
            actualServerRotation = clientboundRotation(
                    packet.change().yRot(),
                    packet.change().xRot(),
                    packet.relatives().contains(Relative.Y_ROT),
                    packet.relatives().contains(Relative.X_ROT)
            );
            theoreticalServerRotation = actualServerRotation;
        } else if (event.getPacket() instanceof ClientboundPlayerRotationPacket packet) {
            actualServerRotation = clientboundRotation(
                    packet.yRot(),
                    packet.xRot(),
                    packet.relativeY(),
                    packet.relativeX()
            );
            theoreticalServerRotation = actualServerRotation;
        }
    }
}
