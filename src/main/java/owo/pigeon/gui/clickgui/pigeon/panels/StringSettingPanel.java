package owo.pigeon.gui.clickgui.pigeon.panels;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import owo.pigeon.gui.clickgui.pigeon.edits.SettingEditScreen;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.StringSetting;

import static owo.pigeon.Pigeon.mc;

public class StringSettingPanel extends SettingPanel {
    private final StringSetting stringSetting;

    public StringSettingPanel(AbstractSetting<?> setting, int x, int y, int width, int height) {
        super(setting, x, y, width, height);
        this.stringSetting = (StringSetting) setting;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor context) {
        drawValue(context, "\"&7" + stringSetting.getValue().replace("&", "&&") + "&r\"");
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (!hovered) return false;

        if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            mc.gui.setScreen(new SettingEditScreen(setting));
        }

        return true;
    }
}
