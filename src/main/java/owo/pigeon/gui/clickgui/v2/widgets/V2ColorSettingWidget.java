package owo.pigeon.gui.clickgui.v2.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.ColorSetting;
import owo.pigeon.utils.render.FontUtil;

import java.awt.*;

public class V2ColorSettingWidget extends V2SettingWidget {
    private final ColorSetting colorSetting;
    private int draggingChannel = -1;
    private boolean editing;
    private V2TextInput inlineInput;

    public V2ColorSettingWidget(AbstractSetting<?> setting) {
        super(setting);
        this.colorSetting = (ColorSetting) setting;
    }

    @Override
    public int getHeight() {
        return 58;
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor context, int x, int y, int width, int height, int accent, float alpha) {
        drawLabel(context, x, y, width, 22, V2Renderer.withAlpha(0xFFE6EAF2, alpha));

        int inputWidth = getInlineInputWidth(width);
        int inputX = getInlineInputX(x, width);
        if (editing && inlineInput != null) {
            context.fill(inputX, y + 21, inputX + inputWidth, y + 23, V2Renderer.withAlpha(accent, alpha));
            inlineInput.render(context, inputX, y, inputWidth, 22, V2Renderer.withAlpha(0xFFE6EAF2, alpha), accent, alpha);
        } else {
            String hex = getHex();
            int hexWidth = FontUtil.font.width(hex);
            context.text(
                    FontUtil.font,
                    hex,
                    x + width - 24 - hexWidth,
                    V2Renderer.textY(y, 22),
                    V2Renderer.withAlpha(0xFFB8C2D4, alpha),
                    false
            );
            V2Renderer.roundedRect(context, x + width - 18, y + 7, 8, 8, 2, V2Renderer.withAlpha(colorSetting.getRGB(), alpha));
        }

        int sliderStartY = y + 24;
        int sliderSpacing = 8;
        int barX = x + 10;
        int barWidth = width - 20;
        for (int i = 0; i < 4; i++) {
            int rowY = sliderStartY + i * sliderSpacing;
            int barY = rowY + 3;
            int channelValue = getChannelValue(i);
            float percent = channelValue / 255.0f;
            int channelColor = getChannelColor(i);

            V2Renderer.roundedRect(context, barX, barY, barWidth, 2, 1, V2Renderer.withAlpha(0x22FFFFFF, alpha));
            int filledWidth = (int) (barWidth * percent);
            if (filledWidth > 0) {
                V2Renderer.roundedRect(context, barX, barY, Math.max(2, filledWidth), 2, 1, V2Renderer.withAlpha(channelColor, alpha));
            }
            int knobX = (int) (barX + percent * barWidth - 1);
            V2Renderer.roundedRect(context, knobX, barY - 2, 2, 6, 1, V2Renderer.withAlpha(0xFFFFFFFF, alpha));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (!isHovered((int) mouseX, (int) mouseY, x, y, width, height)) return false;
        if (editing) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && isInsideInput(mouseX, x, width)) {
                inlineInput.setCursorFromMouse(mouseX, getInlineInputX(x, width), getInlineInputWidth(width));
                return true;
            }
            return false;
        }
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            if (mouseY < y + 22 && mouseX >= getInlineInputX(x, width)) {
                inlineInput = new V2TextInput(getHex());
                editing = true;
                return true;
            }
            int channel = getChannelAt(mouseY, y);
            if (channel >= 0) {
                draggingChannel = channel;
                updateFromMouse(mouseX, x, width, channel);
            }
        }
        return true;
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        draggingChannel = -1;
    }

    @Override
    public void mouseDragged(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (draggingChannel >= 0 && button == InputConstants.MOUSE_BUTTON_LEFT) {
            updateFromMouse(mouseX, x, width, draggingChannel);
        }
    }

    @Override
    public boolean isInlineEditing() {
        return editing;
    }

    @Override
    public boolean handleInlineClick(double mouseX, double mouseY, int button) {
        if (!editing) return false;
        if (mouseX < lastX || mouseX > lastX + lastWidth || mouseY < lastY || mouseY > lastY + lastHeight) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT && isInsideInput(mouseX, lastX, lastWidth)) {
            inlineInput.setCursorFromMouse(mouseX, getInlineInputX(lastX, lastWidth), getInlineInputWidth(lastWidth));
            return true;
        }
        return mouseY < lastY + 22;
    }

    @Override
    public boolean handleInlineKey(KeyEvent input) {
        if (!editing) return false;
        if (input.isEscape()) {
            editing = false;
            return true;
        }
        if (input.isConfirmation()) {
            if (applyHexValue()) {
                editing = false;
            }
            return true;
        }
        if (inlineInput != null) {
            inlineInput.handleKey(input, 9);
        }
        return true;
    }

    @Override
    public boolean handleInlineChar(CharacterEvent event) {
        if (!editing || inlineInput == null) return false;
        String value = event.codepointAsString();
        if (!value.isEmpty()) {
            char c = value.charAt(0);
            boolean allowed = c == '#' || (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (allowed) {
                inlineInput.insert(value, 9);
            }
        }
        return true;
    }

    @Override
    public void commitInlineEdit() {
        if (!editing) return;
        applyHexValue();
        editing = false;
    }

    @Override
    public void cancelInlineEdit() {
        editing = false;
    }

    private boolean applyHexValue() {
        if (inlineInput == null) return false;
        String value = inlineInput.getText().trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        try {
            if (value.length() == 6) {
                int rgb = Integer.parseInt(value, 16);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                colorSetting.setValue(new Color(r, g, b, colorSetting.getAlpha()));
                return true;
            }
            if (value.length() == 8) {
                long rgba = Long.parseLong(value, 16);
                int r = (int) ((rgba >> 24) & 0xFF);
                int g = (int) ((rgba >> 16) & 0xFF);
                int b = (int) ((rgba >> 8) & 0xFF);
                int a = (int) (rgba & 0xFF);
                colorSetting.setValue(new Color(r, g, b, a));
                return true;
            }
        } catch (NumberFormatException ignored) {
            return false;
        }
        return false;
    }

    private String getHex() {
        return String.format("#%02X%02X%02X%02X", colorSetting.getRed(), colorSetting.getGreen(), colorSetting.getBlue(), colorSetting.getAlpha());
    }

    private boolean isInsideInput(double mouseX, int x, int width) {
        int inputX = getInlineInputX(x, width);
        return mouseX >= inputX && mouseX <= inputX + getInlineInputWidth(width);
    }

    private int getInlineInputWidth(int width) {
        return Math.min(110, Math.max(70, width / 2));
    }

    private int getInlineInputX(int x, int width) {
        return x + width - 10 - getInlineInputWidth(width);
    }

    private int getChannelAt(double mouseY, int y) {
        int sliderStartY = y + 24;
        for (int i = 0; i < 4; i++) {
            int rowY = sliderStartY + i * 8;
            if (mouseY >= rowY - 2 && mouseY <= rowY + 7) return i;
        }
        return -1;
    }

    private void updateFromMouse(double mouseX, int x, int width, int channel) {
        int barX = x + 10;
        int barWidth = width - 20;
        double percent = (mouseX - barX) / Math.max(1.0, barWidth);
        percent = Math.max(0.0, Math.min(1.0, percent));
        setChannelValue(channel, (int) Math.round(percent * 255.0));
    }

    private int getChannelValue(int index) {
        return switch (index) {
            case 0 -> colorSetting.getRed();
            case 1 -> colorSetting.getGreen();
            case 2 -> colorSetting.getBlue();
            case 3 -> colorSetting.getAlpha();
            default -> 0;
        };
    }

    private void setChannelValue(int index, int value) {
        switch (index) {
            case 0 -> colorSetting.setRed(value);
            case 1 -> colorSetting.setGreen(value);
            case 2 -> colorSetting.setBlue(value);
            case 3 -> colorSetting.setAlpha(value);
        }
    }

    private int getChannelColor(int index) {
        return switch (index) {
            case 0 -> 0xFFFF5555;
            case 1 -> 0xFF55FF55;
            case 2 -> 0xFF5599FF;
            case 3 -> 0xFFFFFFFF;
            default -> 0xFFFFFFFF;
        };
    }
}
