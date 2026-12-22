package owo.pigeon.gui.clickgui.pigeon.panels;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.KeySetting;

public class KeySettingPanel extends SettingPanel {
    private final KeySetting keySetting;
    private boolean waitingForKey;

    public KeySettingPanel(AbstractSetting<?> setting, int x, int y, int width, int height) {
        super(setting, x, y, width, height);
        this.keySetting = (KeySetting) setting;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor context) {
        String displayValue;

        if (waitingForKey) {
            displayValue = "Press a key...";
        } else {
            if (keySetting.getValue() > 0) {
                displayValue = InputConstants.Type.KEYBOARD
                        .getOrCreate(keySetting.getValue())
                        .getName()
                        .replace("key.keyboard.", "")
                        .replace(".", " ")
                        .toUpperCase();
            } else {
                displayValue = "&cNone";
            }
        }

        drawValue(context, displayValue);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (!hovered) return false;

        if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            waitingForKey = !waitingForKey;
        }

        return true;
    }

    @Override
    public void keyPressed(KeyEvent input) {
        if (waitingForKey) {
            if (input.input() == InputConstants.KEY_ESCAPE) {
                keySetting.setValue(-1);
            } else {
                keySetting.setValue(input.input());
            }
            waitingForKey = false;
        }
    }

    @Override
    public boolean isWaitingForKey() {
        return waitingForKey;
    }
}
