package owo.pigeon.gui.clickgui.v2.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.settings.AbstractNumSetting;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.FloatSetting;
import owo.pigeon.settings.IntSetting;

public class V2NumSettingWidget extends V2SettingWidget {
    private final AbstractNumSetting<?> numberSetting;
    private boolean dragging;
    private boolean editing;
    private V2TextInput inlineInput;

    public V2NumSettingWidget(AbstractSetting<?> setting) {
        super(setting);
        this.numberSetting = (AbstractNumSetting<?>) setting;
    }

    @Override
    public int getHeight() {
        return 38;
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor context, int x, int y, int width, int height, int accent, float alpha) {
        int topHeight = height - 12;
        drawLabel(context, x, y, width, topHeight, V2Renderer.withAlpha(0xFFE6EAF2, alpha));

        int inputWidth = getInlineInputWidth(width);
        int inputX = x + width - 10 - inputWidth;
        if (editing && inlineInput != null) {
            context.fill(inputX, y + 19, inputX + inputWidth, y + 21, V2Renderer.withAlpha(accent, alpha));
            inlineInput.render(context, inputX, y, inputWidth, topHeight, V2Renderer.withAlpha(0xFFE6EAF2, alpha), accent, alpha);
        } else {
            String value;
            if (numberSetting instanceof FloatSetting floatSetting) {
                value = formatFloat(floatSetting.getValue());
                if (floatSetting.getUnit() != null && !floatSetting.getUnit().isEmpty()) {
                    value = value + " " + floatSetting.getUnit();
                }
            } else if (numberSetting instanceof IntSetting intSetting) {
                value = String.valueOf(intSetting.getValue());
                if (intSetting.getUnit() != null && !intSetting.getUnit().isEmpty()) {
                    value = value + " " + intSetting.getUnit();
                }
            } else {
                value = String.valueOf(numberSetting.getValue());
            }
            drawValueRight(context, value, x, y, width, topHeight, V2Renderer.withAlpha(accent, alpha));
        }

        int barX = x + 10;
        int barWidth = width - 20;
        int barY = y + height - 10;
        int barHeight = 2;
        double min = numberSetting.getMinValue().doubleValue();
        double max = numberSetting.getMaxValue().doubleValue();
        double valueDouble = numberSetting.getValue().doubleValue();
        double percent = max == min ? 0.0 : (valueDouble - min) / (max - min);
        percent = Math.max(0.0, Math.min(1.0, percent));

        V2Renderer.roundedRect(context, barX, barY, barWidth, barHeight, 1, V2Renderer.withAlpha(0x33FFFFFF, alpha));
        int filledWidth = (int) (barWidth * percent);
        if (filledWidth > 0) {
            V2Renderer.roundedRect(context, barX, barY, Math.max(2, filledWidth), barHeight, 1, V2Renderer.withAlpha(accent, alpha));
        }

        int knobWidth = 2;
        int knobHeight = 6;
        int knobX = (int) (barX + percent * barWidth - knobWidth / 2.0);
        int knobY = barY + barHeight / 2 - knobHeight / 2;
        V2Renderer.roundedRect(context, knobX, knobY, knobWidth, knobHeight, 1, V2Renderer.withAlpha(0xFFFFFFFF, alpha));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (!isHovered((int) mouseX, (int) mouseY, x, y, width, height)) return false;
        if (editing) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && isInsideInput(mouseX, x, width)) {
                inlineInput.setCursorFromMouse(mouseX, x + width - 10 - getInlineInputWidth(width), getInlineInputWidth(width));
                return true;
            }
            return false;
        }
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            if (mouseY >= y + height - 16) {
                dragging = true;
                updateFromMouse(mouseX, x, width);
            } else {
                inlineInput = new V2TextInput(getInitialValue());
                editing = true;
            }
        }
        return true;
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
    }

    @Override
    public void mouseDragged(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (dragging && button == InputConstants.MOUSE_BUTTON_LEFT) {
            updateFromMouse(mouseX, x, width);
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
            int inputWidth = getInlineInputWidth(lastWidth);
            inlineInput.setCursorFromMouse(mouseX, lastX + lastWidth - 10 - inputWidth, inputWidth);
            return true;
        }
        return mouseY < lastY + lastHeight - 16;
    }

    @Override
    public boolean handleInlineKey(KeyEvent input) {
        if (!editing) return false;
        if (input.isEscape()) {
            editing = false;
            return true;
        }
        if (input.isConfirmation()) {
            if (applyInlineValue()) {
                editing = false;
            }
            return true;
        }
        if (inlineInput != null) {
            inlineInput.handleKey(input, 32);
        }
        return true;
    }

    @Override
    public boolean handleInlineChar(CharacterEvent event) {
        if (!editing || inlineInput == null) return false;
        int codepoint = event.codepoint();
        if (codepoint >= 32 && codepoint != 127) {
            inlineInput.insert(event.codepointAsString(), 32);
        }
        return true;
    }

    @Override
    public void commitInlineEdit() {
        if (!editing) return;
        applyInlineValue();
        editing = false;
    }

    @Override
    public void cancelInlineEdit() {
        editing = false;
    }

    private boolean applyInlineValue() {
        if (inlineInput == null) return false;
        String value = inlineInput.getText().trim();
        if (numberSetting instanceof FloatSetting floatSetting) {
            try {
                floatSetting.setValue(Float.parseFloat(value));
                return true;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        if (numberSetting instanceof IntSetting intSetting) {
            try {
                intSetting.setValue(Integer.parseInt(value));
                return true;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        return false;
    }

    private String getInitialValue() {
        if (numberSetting instanceof FloatSetting floatSetting) {
            return formatFloat(floatSetting.getValue());
        }
        if (numberSetting instanceof IntSetting intSetting) {
            return String.valueOf(intSetting.getValue());
        }
        return String.valueOf(numberSetting.getValue());
    }

    private boolean isInsideInput(double mouseX, int x, int width) {
        int inputWidth = getInlineInputWidth(width);
        int inputX = x + width - 10 - inputWidth;
        return mouseX >= inputX && mouseX <= inputX + inputWidth;
    }

    private int getInlineInputWidth(int width) {
        return Math.min(110, Math.max(60, width / 2));
    }

    private void updateFromMouse(double mouseX, int x, int width) {
        double min = numberSetting.getMinValue().doubleValue();
        double max = numberSetting.getMaxValue().doubleValue();
        int barX = x + 10;
        int barWidth = width - 20;
        double percent = (mouseX - barX) / Math.max(1.0, barWidth);
        percent = Math.max(0.0, Math.min(1.0, percent));
        double newValue = min + percent * (max - min);

        if (numberSetting instanceof FloatSetting floatSetting) {
            newValue = Math.round(newValue * 100.0) / 100.0;
            floatSetting.setValue((float) newValue);
        } else if (numberSetting instanceof IntSetting intSetting) {
            intSetting.setValue((int) Math.round(newValue));
        }
    }

    private static String formatFloat(float value) {
        if (value == (int) value) return String.valueOf((int) value);
        return String.valueOf(Math.round(value * 100.0f) / 100.0f);
    }
}
