package owo.pigeon.gui.clickgui.pigeon.panels;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import owo.pigeon.gui.clickgui.pigeon.edits.SettingEditScreen;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.BlockSetting;

import static owo.pigeon.Pigeon.mc;

public class BlockSettingPanel extends SettingPanel {
    private final BlockSetting blockSetting;

    public BlockSettingPanel(AbstractSetting<?> setting, int x, int y, int width, int height) {
        super(setting, x, y, width, height);
        this.blockSetting = (BlockSetting) setting;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor context) {
        drawValue(context, blockSetting.getValue().getName().getString());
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
