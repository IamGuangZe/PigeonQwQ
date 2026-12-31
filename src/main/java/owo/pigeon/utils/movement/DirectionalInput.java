package owo.pigeon.utils.movement;

import net.minecraft.client.Options;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;

// Reference: https://github.com/CCBlueX/LiquidBounce/blob/main/src/main/kotlin/net/ccbluex/liquidbounce/utils/movement/DirectionalInput.kt

public record DirectionalInput(boolean forwards, boolean backwards, boolean left, boolean right) {
    public static final DirectionalInput NONE = new DirectionalInput(false, false, false, false);
    public static final DirectionalInput FORWARDS = new DirectionalInput(true, false, false, false);
    public static final DirectionalInput BACKWARDS = new DirectionalInput(false, true, false, false);
    public static final DirectionalInput LEFT = new DirectionalInput(false, false, true, false);
    public static final DirectionalInput RIGHT = new DirectionalInput(false, false, false, true);

    public DirectionalInput(Options options) {
        this(options.keyUp.isDown(), options.keyDown.isDown(), options.keyLeft.isDown(), options.keyRight.isDown());
    }

    public DirectionalInput(Input input) {
        this(input.forward(), input.backward(), input.left(), input.right());
    }

    public DirectionalInput(ClientInput input) {
        this(input.keyPresses);
    }

    public DirectionalInput(float movementForward, float movementSideways) {
        this(movementForward > 0.0f, movementForward < 0.0f, movementSideways > 0.0f, movementSideways < 0.0f);
    }

    public DirectionalInput invert() {
        return new DirectionalInput(backwards, forwards, right, left);
    }

    public Input toInput(boolean jump, boolean sneak, boolean sprint) {
        return new Input(forwards, backwards, left, right, jump, sneak, sprint);
    }

    public boolean isMoving() {
        return forwards != backwards || left != right;
    }
}
