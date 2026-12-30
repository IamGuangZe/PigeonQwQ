package owo.pigeon.gui.clickgui.v2.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.ExpandSetting;
import owo.pigeon.utils.render.FontUtil;

public class V2ExpandSettingWidget extends V2SettingWidget {
    private final ExpandSetting expandSetting;

    public V2ExpandSettingWidget(AbstractSetting<?> setting) {
        super(setting);
        this.expandSetting = (ExpandSetting) setting;
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor context, int x, int y, int width, int height, int accent, float alpha) {
        drawLabel(context, x, y, width, height, V2Renderer.withAlpha(0xFFE6EAF2, alpha));
        String symbol = expandSetting.getValue() ? "-" : "+";
        int textWidth = FontUtil.font.width(symbol);
        context.text(
                FontUtil.font,
                symbol,
                x + width - 12 - textWidth,
                V2Renderer.textY(y, height),
                V2Renderer.withAlpha(accent, alpha),
                false
        );
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (!isHovered((int) mouseX, (int) mouseY, x, y, width, height)) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            expandSetting.setValue(!expandSetting.getValue());
        }
        return true;
    }
}
