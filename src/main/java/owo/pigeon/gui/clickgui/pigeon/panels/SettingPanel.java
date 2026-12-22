package owo.pigeon.gui.clickgui.pigeon.panels;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import owo.pigeon.gui.clickgui.pigeon.AbstractDisplableItem;
import owo.pigeon.settings.*;
import owo.pigeon.utils.ColorUtil;
import owo.pigeon.utils.render.RenderUtil;

import java.awt.*;

import static owo.pigeon.utils.render.FontUtil.font;

public class SettingPanel extends AbstractDisplableItem {
    protected final AbstractSetting<?> setting;
    protected boolean hovered;

    public SettingPanel(AbstractSetting<?> setting, int x, int y, int width, int height) {
        this.setting = setting;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public static SettingPanel create(AbstractSetting<?> setting, int x, int y, int width, int height) {
        if (setting instanceof AbstractNumSetting<?>) {
            return new NumSettingPanel(setting, x, y, width, height);
        }
        if (setting instanceof ColorSetting) {
            return new ColorSettingPanel(setting, x, y, width, height);
        }
        if (setting instanceof EnableSetting) {
            return new EnableSettingPanel(setting, x, y, width, height);
        }
        if (setting instanceof ExpandSetting) {
            return new ExpandSettingPanel(setting, x, y, width, height);
        }
        if (setting instanceof KeySetting) {
            return new KeySettingPanel(setting, x, y, width, height);
        }
        if (setting instanceof ModeSetting<?>) {
            return new ModeSettingPanel(setting, x, y, width, height);
        }
        if (setting instanceof ListSetting) {
            return new ListSettingPanel(setting, x, y, width, height);
        }
        if (setting instanceof BlockSetting) {
            return new BlockSettingPanel(setting, x, y, width, height);
        }
        if (setting instanceof CharSetting) {
            return new CharSettingPanel(setting, x, y, width, height);
        }
        if (setting instanceof StringSetting) {
            return new StringSettingPanel(setting, x, y, width, height);
        }
        return new SettingPanel(setting, x, y, width, height);
    }

    @Override
    public void drawScreen(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        hovered = isHovered(mouseX, mouseY, x, y, width, height);
        context.fill(x, y, x + width, y + height, new Color(0, 0, 0, 100).getRGB());
        drawContent(context);
        if (owo.pigeon.Pigeon.isDebug())
            RenderUtil.drawBorder(context, x, y, width, height, hovered ? Color.YELLOW.getRGB() : Color.GREEN.getRGB());
    }

    protected void drawContent(GuiGraphicsExtractor context) {
        float scale = 0.5f;
        context.pose().pushMatrix();
        context.pose().scale(scale, scale);
        context.text(
                font,
                getDisplayName(),
                (int) ((x + 4) / scale),
                (int) (((y + (float) height / 2) - (float) font.lineHeight / 2 + 1) / scale),
                Color.LIGHT_GRAY.getRGB());
        context.pose().popMatrix();
    }

    protected void drawValue(GuiGraphicsExtractor context, String displayValue) {
        float scale = 0.5f;
        context.pose().pushMatrix();
        context.pose().scale(scale, scale);
        context.text(
                font,
                ColorUtil.parseColor(getDisplayName() + " : " + displayValue),
                (int) ((x + 4) / scale),
                (int) ((y + (float) height / 2 - (float) font.lineHeight * scale / 2) / scale),
                Color.LIGHT_GRAY.getRGB());
        context.pose().popMatrix();
    }

    protected String getDisplayName() {
        return setting.getName().replaceAll("-and-", "-&&-").replaceAll("-", " ");
    }

    public int getPanelHeight(int baseHeight) {
        return baseHeight / 2;
    }

    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        return hovered;
    }

    public void mouseReleased(MouseButtonEvent click) {

    }

    public void mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {

    }

    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        return hovered;
    }

    public void keyPressed(KeyEvent input) {

    }

    public AbstractSetting<?> getSetting() {
        return setting;
    }

    public boolean isWaitingForKey() {
        return false;
    }
}
