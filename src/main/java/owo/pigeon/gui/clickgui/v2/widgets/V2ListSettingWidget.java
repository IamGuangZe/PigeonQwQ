package owo.pigeon.gui.clickgui.v2.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.ListSetting;


public class V2ListSettingWidget extends V2SettingWidget {
    private final ListSetting listSetting;

    public V2ListSettingWidget(AbstractSetting<?> setting) {
        super(setting);
        this.listSetting = (ListSetting) setting;
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor context, int x, int y, int width, int height, int accent, float alpha) {
        drawLabel(context, x, y, width, height, V2Renderer.withAlpha(0xFFE6EAF2, alpha));
        drawValueRight(context, "[" + listSetting.size() + " items]", x, y, width, height, V2Renderer.withAlpha(accent, alpha));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (!isHovered((int) mouseX, (int) mouseY, x, y, width, height)) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            owo.pigeon.Pigeon.clickGuiV2Screen.openListEditor(listSetting);
        }
        return true;
    }
}
