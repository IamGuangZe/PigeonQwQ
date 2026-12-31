package owo.pigeon.utils.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import owo.pigeon.utils.WorldUtil;
import owo.pigeon.utils.rotation.Rotation;

import static owo.pigeon.Pigeon.mc;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/world/nuker/mode/LegitNukerMode.kt

public final class MiningUtil {
    private MiningUtil() {
    }

    public static BlockHitResult raytraceBlock(double range, Rotation rotation, BlockPos pos) {
        if (mc.level == null) return null;
        return raytraceBlock(range, rotation, pos, mc.level.getBlockState(pos));
    }

    public static BlockHitResult raytraceBlock(double range, Rotation rotation, BlockPos pos, BlockState state) {
        if (WorldUtil.nullCheck()) return null;
        Vec3 start = mc.player.getEyePosition();
        Vec3 end = start.add(rotation.getViewVector().scale(range));
        VoxelShape shape = state.getShape(mc.level, pos, CollisionContext.of(mc.player));
        return mc.level.clipWithInteractionOverride(start, end, pos, shape, state);
    }

    public static boolean doBreak(BlockHitResult hit) {
        if (hit == null || mc.player == null || mc.gameMode == null) return false;
        BlockPos pos = hit.getBlockPos();
        Direction direction = hit.getDirection();

        if (mc.player.isCreative()) {
            mc.gameMode.startDestroyBlock(pos, direction);
            swing();
        }

        if (mc.gameMode.continueDestroyBlock(pos, direction)) {
            swing();
            return true;
        }
        return false;
    }

    public static boolean breakBlock(BlockPos pos, Rotation rotation, double range) {
        return doBreak(raytraceBlock(range, rotation, pos));
    }

    private static void swing() {
        SwingAnimation animation = mc.player.getMainHandItem().getAttackAnimation();
        mc.player.swing(InteractionHand.MAIN_HAND, animation, false);
        if (mc.getConnection() != null) {
            mc.getConnection().send(ServerboundPunchPacket.INSTANCE);
        }
    }

    public static void stopBreaking() {
        if (mc.gameMode != null) {
            mc.gameMode.stopDestroyBlock();
        }
    }
}
