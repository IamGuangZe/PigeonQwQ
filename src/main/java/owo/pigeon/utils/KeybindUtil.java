package owo.pigeon.utils;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.sdl.SDLMouse;
import owo.pigeon.mixin.accessors.IAccessorKeyMapping;

import static owo.pigeon.Pigeon.mc;

public class KeybindUtil {
    public static void onPressed(KeyMapping key) {
        if (mc.gui.screen() != null) return;
        KeyMapping.click(((IAccessorKeyMapping) key).pigeon$getKey());
    }

    public static void setPressed(KeyMapping key, boolean pressed) {
        if (mc.gui.screen() != null) return;
        if (key.isUnbound()) return;
        key.setDown(pressed);
    }

    public static boolean isPressed(KeyMapping key) {
        if (mc.getWindow() == null || key.isUnbound()) return false;
        return isPressed(((IAccessorKeyMapping) key).pigeon$getKey());
    }

    public static boolean isPressed(int keyCode) {
        if (mc.getWindow() == null || keyCode == InputConstants.UNKNOWN.getValue()) return false;
        return InputConstants.isKeyDown(keyCode);
    }

    public static boolean isPressed(InputConstants.Key boundKey) {
        if (mc.getWindow() == null || boundKey == InputConstants.UNKNOWN) return false;

        if (boundKey.getType() == InputConstants.Type.MOUSE) {
            int button = boundKey.getValue();
            int mouseState = SDLMouse.SDL_GetMouseState(null, null);
            return button > 0 && (mouseState & (1 << (button - 1))) != 0;
        } else {
            return InputConstants.isKeyDown(boundKey.getValue());
        }
    }

    public static void resetPressed(KeyMapping key) {
        if (mc.gui.screen() != null) return;
        setPressed(key, isPressed(key));
    }

    public static String getKeyDisplayName(int keyCode) {
        if (keyCode == -1) return "NONE";
        return InputConstants.Type.KEYBOARD
                .getOrCreate(keyCode)
                .getName()
                .replace("key.keyboard.", "")
                .toUpperCase();
    }
}
