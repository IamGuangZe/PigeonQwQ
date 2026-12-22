package owo.pigeon.gui.clickgui.pigeon.panels;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import owo.pigeon.gui.clickgui.pigeon.edits.ListSettingEditScreen;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.ListSetting;

import static owo.pigeon.Pigeon.mc;

public class ListSettingPanel extends SettingPanel {
    private final ListSetting listSetting;

    public ListSettingPanel(AbstractSetting<?> setting, int x, int y, int width, int height) {
        super(setting, x, y, width, height);
        this.listSetting = (ListSetting) setting;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor context) {
        drawValue(context, "&b[" + listSetting.size() + " items]");
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (!hovered) return false;

        if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            mc.gui.setScreen(new ListSettingEditScreen(listSetting));
        }

        return true;
    }
}
