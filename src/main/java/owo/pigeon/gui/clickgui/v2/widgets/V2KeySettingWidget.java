package owo.pigeon.gui.clickgui.v2.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.KeySetting;

public class V2KeySettingWidget extends V2SettingWidget {
    private final KeySetting keySetting;
    private boolean waitingForKey;

    public V2KeySettingWidget(AbstractSetting<?> setting) {
        super(setting);
        this.keySetting = (KeySetting) setting;
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor context, int x, int y, int width, int height, int accent, float alpha) {
        drawLabel(context, x, y, width, height, V2Renderer.withAlpha(0xFFE6EAF2, alpha));
        String value;
        if (waitingForKey) {
            value = "Press a key...";
        } else if (keySetting.getValue() > 0) {
            value = InputConstants.Type.KEYBOARD
                    .getOrCreate(keySetting.getValue())
                    .getName()
                    .replace("key.keyboard.", "")
                    .replace(".", " ")
                    .toLowerCase();
            if (!value.isEmpty()) {
                value = value.substring(0, 1).toUpperCase() + value.substring(1);
            }
        } else {
            value = "NONE";
        }
        int color = waitingForKey ? accent : 0xFFB8C2D4;
        drawValueRight(context, value, x, y, width, height, V2Renderer.withAlpha(color, alpha));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (!isHovered((int) mouseX, (int) mouseY, x, y, width, height)) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            waitingForKey = !waitingForKey;
        }
        return true;
    }

    @Override
    public void keyPressed(KeyEvent input) {
        if (!waitingForKey) return;
        if (input.input() == InputConstants.KEY_ESCAPE) {
            keySetting.setValue(-1);
        } else {
            keySetting.setValue(input.input());
        }
        waitingForKey = false;
    }

    @Override
    public boolean isWaitingForKey() {
        return waitingForKey;
    }

    @Override
    public void clearWaiting() {
        waitingForKey = false;
    }
}
