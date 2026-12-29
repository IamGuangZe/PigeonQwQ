package owo.pigeon.gui.clickgui.v2.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.ModeSetting;

public class V2ModeSettingWidget extends V2SettingWidget {
    private final ModeSetting<?> modeSetting;

    public V2ModeSettingWidget(AbstractSetting<?> setting) {
        super(setting);
        this.modeSetting = (ModeSetting<?>) setting;
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor context, int x, int y, int width, int height, int accent, float alpha) {
        drawLabel(context, x, y, width, height, V2Renderer.withAlpha(0xFFE6EAF2, alpha));
        String value = modeSetting.getValue().toString().toUpperCase();
        drawValueRight(context, value, x, y, width, height, V2Renderer.withAlpha(accent, alpha));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (!isHovered((int) mouseX, (int) mouseY, x, y, width, height)) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            cycle(1);
        } else if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            cycle(-1);
        }
        return true;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void cycle(int step) {
        ModeSetting setting = modeSetting;
        Enum<?> current = (Enum<?>) setting.getValue();
        Enum<?>[] values = (Enum<?>[]) current.getDeclaringClass().getEnumConstants();
        int index = Math.floorMod(current.ordinal() + step, values.length);
        setting.setValue(values[index]);
    }
}
