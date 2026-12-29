package owo.pigeon.gui.clickgui.v2.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.BlockSetting;
import owo.pigeon.settings.CharSetting;
import owo.pigeon.settings.StringSetting;
import owo.pigeon.utils.ColorUtil;
import owo.pigeon.utils.render.FontUtil;

public class V2TextSettingWidget extends V2SettingWidget {
    private final AbstractSetting<?> textSetting;
    private boolean editing;
    private float editProgress;
    private V2TextInput inlineInput;

    public V2TextSettingWidget(AbstractSetting<?> setting) {
        super(setting);
        this.textSetting = setting;
    }

    @Override
    public int getHeight() {
        return 26 + Math.round(27 * ease(editProgress));
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        float target = editing ? 1.0f : 0.0f;
        editProgress += (target - editProgress) * Math.min(1.0f, delta * 14.0f);
        if (Math.abs(target - editProgress) < 0.01f) {
            editProgress = target;
        }
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor context, int x, int y, int width, int height, int accent, float alpha) {
        drawLabel(context, x, y, width, 26, V2Renderer.withAlpha(0xFFE6EAF2, alpha));

        if (!editing) {
            String value = getValueDisplay();
            int maxWidth = Math.max(20, width - FontUtil.font.width(ColorUtil.removeColor(getRenderedDisplayName())) - 36);
            if (FontUtil.font.width(value) > maxWidth) {
                while (value.length() > 1 && FontUtil.font.width(value + "...") > maxWidth) {
                    value = value.substring(0, value.length() - 1);
                }
                value = value + "...";
            }
            drawValueRight(context, value, x, y, width, 26, V2Renderer.withAlpha(0xFFB8C2D4, alpha));
        }

        if ((editing || editProgress > 0.01f) && inlineInput != null) {
            int inputX = x + 10;
            int inputY = y + 26;
            int inputWidth = width - 20;
            int inputHeight = Math.min(18, Math.max(0, height - 26 - 9));
            if (inputHeight > 4) {
                V2Renderer.roundedBorder(
                        context,
                        inputX,
                        inputY,
                        inputWidth,
                        inputHeight,
                        6,
                        V2Renderer.withAlpha(accent, 0.55f * alpha),
                        V2Renderer.withAlpha(0x55000000, alpha)
                );
                inlineInput.render(context, inputX + 6, inputY, inputWidth - 12, inputHeight, V2Renderer.withAlpha(0xFFE6EAF2, alpha), accent, alpha);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (!isHovered((int) mouseX, (int) mouseY, x, y, width, height)) return false;
        if (editing) return true;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            inlineInput = new V2TextInput(getInitialValue());
            editing = true;
        }
        return true;
    }

    @Override
    public boolean isInlineEditing() {
        return editing;
    }

    @Override
    public boolean handleInlineClick(double mouseX, double mouseY, int button) {
        if (!editing) return false;
        if (mouseX < lastX || mouseX > lastX + lastWidth || mouseY < lastY || mouseY > lastY + lastHeight) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT && inlineInput != null) {
            int inputX = lastX + 10;
            int inputY = lastY + 26;
            int inputWidth = lastWidth - 20;
            int inputHeight = Math.min(18, Math.max(0, lastHeight - 26 - 9));
            if (mouseX >= inputX && mouseX <= inputX + inputWidth && mouseY >= inputY && mouseY <= inputY + inputHeight) {
                inlineInput.setCursorFromMouse(mouseX, inputX + 6, inputWidth - 12);
            } else if (applyInlineValue()) {
                editing = false;
            }
        }
        return true;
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
            inlineInput.handleKey(input, getMaxLength());
        }
        return true;
    }

    @Override
    public boolean handleInlineChar(CharacterEvent event) {
        if (!editing || inlineInput == null) return false;
        int codepoint = event.codepoint();
        if (codepoint >= 32 && codepoint != 127) {
            inlineInput.insert(event.codepointAsString(), getMaxLength());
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
        String value = inlineInput.getText();
        if (textSetting instanceof BlockSetting blockSetting) {
            Identifier id = Identifier.tryParse(value.trim().toLowerCase());
            if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
                blockSetting.setValue(BuiltInRegistries.BLOCK.getValue(id));
                return true;
            }
            return false;
        }
        if (textSetting instanceof CharSetting charSetting) {
            if (!value.isEmpty()) {
                charSetting.setValue(value.charAt(0));
                return true;
            }
            return false;
        }
        if (textSetting instanceof StringSetting stringSetting) {
            stringSetting.setValue(value);
            return true;
        }
        return false;
    }

    private String getInitialValue() {
        if (textSetting instanceof BlockSetting blockSetting) {
            return BuiltInRegistries.BLOCK.getKey(blockSetting.getValue()).toString();
        }
        if (textSetting instanceof CharSetting charSetting) {
            return String.valueOf(charSetting.getValue());
        }
        if (textSetting instanceof StringSetting stringSetting) {
            return stringSetting.getValue();
        }
        return "";
    }

    private String getValueDisplay() {
        if (textSetting instanceof BlockSetting blockSetting) {
            return blockSetting.getValue().getName().getString();
        }
        if (textSetting instanceof CharSetting charSetting) {
            return "'" + charSetting.getValue() + "'";
        }
        if (textSetting instanceof StringSetting stringSetting) {
            return "\"" + stringSetting.getValue() + "\"";
        }
        return "";
    }

    private int getMaxLength() {
        if (textSetting instanceof CharSetting) return 1;
        if (textSetting instanceof BlockSetting) return 128;
        if (textSetting instanceof StringSetting) return 512;
        return 128;
    }

    private static float ease(float t) {
        float clamped = Math.max(0.0f, Math.min(1.0f, t));
        return clamped * clamped * (3.0f - 2.0f * clamped);
    }
}
