package owo.pigeon.gui.clickgui.pigeon.panels;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.EnableSetting;

public class EnableSettingPanel extends SettingPanel {
    private final EnableSetting enableSetting;

    public EnableSettingPanel(AbstractSetting<?> setting, int x, int y, int width, int height) {
        super(setting, x, y, width, height);
        this.enableSetting = (EnableSetting) setting;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor context) {
        drawValue(context, enableSetting.getValue() ? "&atrue" : "&cfalse");
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (!hovered) return false;

        if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            enableSetting.setValue(!enableSetting.getValue());
        }

        return true;
    }
}
