package owo.pigeon.gui.clickgui.pigeon.panels;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.ModeSetting;

public class ModeSettingPanel extends SettingPanel {
    private final ModeSetting<?> modeSetting;

    public ModeSettingPanel(AbstractSetting<?> setting, int x, int y, int width, int height) {
        super(setting, x, y, width, height);
        this.modeSetting = (ModeSetting<?>) setting;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor context) {
        drawValue(context, "&b" + modeSetting.getValue().toString().toUpperCase());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (!hovered) return false;

        if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            switchMode(1);
        } else if (click.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            switchMode(-1);
        }

        return true;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void switchMode(int step) {
        ModeSetting setting = modeSetting;
        Enum<?> current = (Enum<?>) setting.getValue();
        Enum<?>[] values = current.getDeclaringClass().getEnumConstants();
        int index = Math.floorMod(current.ordinal() + step, values.length);
        setting.setValue(values[index]);
    }
}
