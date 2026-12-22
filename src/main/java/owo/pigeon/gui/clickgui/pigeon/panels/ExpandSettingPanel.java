package owo.pigeon.gui.clickgui.pigeon.panels;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.ExpandSetting;
import owo.pigeon.utils.ColorUtil;

import java.awt.*;

import static owo.pigeon.utils.render.FontUtil.font;

public class ExpandSettingPanel extends SettingPanel {
    private final ExpandSetting expandSetting;

    public ExpandSettingPanel(AbstractSetting<?> setting, int x, int y, int width, int height) {
        super(setting, x, y, width, height);
        this.expandSetting = (ExpandSetting) setting;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor context) {
        boolean value = expandSetting.getValue();
        float scale = 0.5f;
        int textY = (int) ((y + (float) height / 2 - (float) font.lineHeight * scale / 2) / scale);

        context.pose().pushMatrix();
        context.pose().scale(scale, scale);
        context.text(
                font,
                ColorUtil.parseColor(getDisplayName() + " :"),
                (int) ((x + 4) / scale),
                textY,
                Color.LIGHT_GRAY.getRGB());

        String symbol = value ? "-" : "+";
        int color = value ? Color.RED.getRGB() : Color.GREEN.getRGB();
        context.text(
                font,
                symbol,
                (int) ((x + width - font.width(symbol) * scale - 4) / scale),
                textY,
                color);
        context.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (!hovered) return false;

        if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            expandSetting.setValue(!expandSetting.getValue());
        }

        return true;
    }
}
