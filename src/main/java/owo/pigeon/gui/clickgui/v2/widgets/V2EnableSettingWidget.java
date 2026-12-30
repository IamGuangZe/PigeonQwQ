package owo.pigeon.gui.clickgui.v2.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.EnableSetting;

public class V2EnableSettingWidget extends V2SettingWidget {
    private final EnableSetting enableSetting;
    private float knob;

    public V2EnableSettingWidget(AbstractSetting<?> setting) {
        super(setting);
        this.enableSetting = (EnableSetting) setting;
        this.knob = enableSetting.getValue() ? 1.0f : 0.0f;
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        float target = enableSetting.getValue() ? 1.0f : 0.0f;
        knob += (target - knob) * Math.min(1.0f, delta * 18.0f);
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor context, int x, int y, int width, int height, int accent, float alpha) {
        drawLabel(context, x, y, width, height, V2Renderer.withAlpha(0xFFE6EAF2, alpha));

        int trackWidth = 24;
        int trackHeight = 12;
        int trackX = x + width - 10 - trackWidth;
        int trackY = y + (height - trackHeight) / 2;
        int trackColor = V2Renderer.mix(0x33FFFFFF, accent, knob);
        V2Renderer.roundedRect(context, trackX, trackY, trackWidth, trackHeight, 6, V2Renderer.withAlpha(trackColor, alpha));

        int knobSize = 8;
        int knobX = (int) (trackX + 2 + knob * (trackWidth - knobSize - 4));
        int knobY = trackY + 2;
        V2Renderer.roundedRect(context, knobX, knobY, knobSize, knobSize, 4, V2Renderer.withAlpha(0xFFFFFFFF, alpha));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (!isHovered((int) mouseX, (int) mouseY, x, y, width, height)) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            enableSetting.setValue(!enableSetting.getValue());
        }
        return true;
    }
}
