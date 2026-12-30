package owo.pigeon.gui.clickgui.v2.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.settings.*;
import owo.pigeon.utils.ColorUtil;
import owo.pigeon.utils.render.FontUtil;

public abstract class V2SettingWidget {
    protected final AbstractSetting<?> setting;
    private float hoverProgress;
    private boolean hovered;
    private float visibilityProgress;
    protected int lastX;
    protected int lastY;
    protected int lastWidth;
    protected int lastHeight;

    protected V2SettingWidget(AbstractSetting<?> setting) {
        this.setting = setting;
        this.visibilityProgress = setting.isVisible() ? 1.0f : 0.0f;
    }

    public static V2SettingWidget create(AbstractSetting<?> setting) {
        if (setting instanceof AbstractNumSetting<?>) return new V2NumSettingWidget(setting);
        if (setting instanceof ColorSetting) return new V2ColorSettingWidget(setting);
        if (setting instanceof EnableSetting) return new V2EnableSettingWidget(setting);
        if (setting instanceof ExpandSetting) return new V2ExpandSettingWidget(setting);
        if (setting instanceof KeySetting) return new V2KeySettingWidget(setting);
        if (setting instanceof ModeSetting<?>) return new V2ModeSettingWidget(setting);
        if (setting instanceof ListSetting) return new V2ListSettingWidget(setting);
        if (setting instanceof BlockSetting || setting instanceof CharSetting || setting instanceof StringSetting) {
            return new V2TextSettingWidget(setting);
        }
        return new V2EnableSettingWidget(setting);
    }

    public AbstractSetting<?> getSetting() {
        return setting;
    }

    public int getHeight() {
        return 26;
    }

    public boolean isVisible() {
        return setting.isVisible();
    }

    public void update(float delta) {
        float target = hovered ? 1.0f : 0.0f;
        hoverProgress += (target - hoverProgress) * Math.min(1.0f, delta * 14.0f);
        float visibleTarget = setting.isVisible() ? 1.0f : 0.0f;
        visibilityProgress += (visibleTarget - visibilityProgress) * Math.min(1.0f, delta * 14.0f);
        if (Math.abs(visibleTarget - visibilityProgress) < 0.01f) {
            visibilityProgress = visibleTarget;
        }
    }

    public boolean isPresent() {
        return setting.isVisible() || visibilityProgress > 0.01f;
    }

    public float getVisibilityProgress() {
        float t = Math.max(0.0f, Math.min(1.0f, visibilityProgress));
        return t * t * (3.0f - 2.0f * t);
    }

    public int getVisibleHeight() {
        return Math.max(0, Math.round(getHeight() * getVisibilityProgress()));
    }

    public void render(GuiGraphicsExtractor context, int x, int y, int width, int height, int mouseX, int mouseY, float delta, int accent, float alpha) {
        lastX = x;
        lastY = y;
        lastWidth = width;
        lastHeight = height;
        hovered = isHovered(mouseX, mouseY, x, y, width, height);
        int background = V2Renderer.mix(0x16FFFFFF, 0x28FFFFFF, hoverProgress);
        V2Renderer.roundedRect(context, x, y, width, height, 8, V2Renderer.withAlpha(background, alpha));
        renderContent(context, x, y, width, height, accent, alpha);
    }

    protected abstract void renderContent(GuiGraphicsExtractor context, int x, int y, int width, int height, int accent, float alpha);

    public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        return false;
    }

    public void mouseReleased(double mouseX, double mouseY, int button) {
    }

    public void mouseDragged(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double amount, int x, int y, int width, int height) {
        return false;
    }

    public void keyPressed(KeyEvent input) {
    }

    public boolean isWaitingForKey() {
        return false;
    }

    public void clearWaiting() {
    }

    public boolean isInlineEditing() {
        return false;
    }

    public boolean handleInlineClick(double mouseX, double mouseY, int button) {
        return false;
    }

    public boolean handleInlineKey(KeyEvent input) {
        return false;
    }

    public boolean handleInlineChar(CharacterEvent event) {
        return false;
    }

    public void commitInlineEdit() {
    }

    public void cancelInlineEdit() {
    }

    protected boolean isHovered(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    protected String getDisplayName() {
        return setting.getName().replaceAll("-and-", "-&&-").replaceAll("-", " ");
    }

    protected String getRenderedDisplayName() {
        return ColorUtil.parseColor(getDisplayName());
    }

    protected void drawLabel(GuiGraphicsExtractor context, int x, int y, int width, int height, int color) {
        context.text(FontUtil.font, getRenderedDisplayName(), x + 10, V2Renderer.textY(y, height), color, false);
    }

    protected void drawValueRight(GuiGraphicsExtractor context, String text, int x, int y, int width, int height, int color) {
        int textWidth = FontUtil.font.width(text);
        context.text(FontUtil.font, text, x + width - 10 - textWidth, V2Renderer.textY(y, height), color, false);
    }
}
