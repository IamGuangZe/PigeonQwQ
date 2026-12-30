package owo.pigeon.gui.clickgui.v2.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;

public class V2ScrollArea {
    private float scroll;
    private float targetScroll;
    private float maxScroll;
    private boolean dragging;
    private float dragOffset;

    public float getScroll() {
        return scroll;
    }

    public float getMaxScroll() {
        return maxScroll;
    }

    public void setMaxScroll(float maxScroll) {
        this.maxScroll = Math.max(0.0f, maxScroll);
        this.targetScroll = clamp(this.targetScroll, 0.0f, this.maxScroll);
        this.scroll = clamp(this.scroll, 0.0f, this.maxScroll);
    }

    public void scrollBy(double amount, float step) {
        if (maxScroll <= 0.0f || amount == 0.0) return;
        this.targetScroll = clamp(this.targetScroll + (float) (-amount * step), 0.0f, this.maxScroll);
    }

    public void scrollToTop() {
        this.scroll = 0.0f;
        this.targetScroll = 0.0f;
        this.dragging = false;
    }

    public void update(float delta) {
        float t = Math.min(1.0f, delta * 14.0f);
        scroll += (targetScroll - scroll) * t;
        if (Math.abs(targetScroll - scroll) < 0.05f) {
            scroll = targetScroll;
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        if (button != 0 || maxScroll <= 0.0f) return false;
        float thumbHeight = getThumbHeight(height);
        float thumbY = getThumbY(y, height, thumbHeight);
        if (mouseX >= x + width - 6 && mouseX <= x + width && mouseY >= thumbY && mouseY <= thumbY + thumbHeight) {
            dragging = true;
            dragOffset = (float) (mouseY - thumbY);
            return true;
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int x, int y, int width, int height) {
        if (!dragging || maxScroll <= 0.0f) return false;
        float thumbHeight = getThumbHeight(height);
        float thumbY = (float) mouseY - dragOffset;
        float ratio = (thumbY - y) / Math.max(1.0f, height - thumbHeight);
        float newScroll = clamp(ratio * maxScroll, 0.0f, maxScroll);
        scroll = newScroll;
        targetScroll = newScroll;
        return true;
    }

    public void mouseReleased() {
        dragging = false;
    }

    public boolean isDragging() {
        return dragging;
    }

    public void drawScrollbar(GuiGraphicsExtractor context, int x, int y, int width, int height, int accentColor) {
        if (maxScroll <= 0.0f) return;
        float thumbHeight = getThumbHeight(height);
        float thumbY = getThumbY(y, height, thumbHeight);
        int barX = x + width - 4;
        V2Renderer.roundedRect(context, barX, y, 3, height, 1, V2Renderer.withAlpha(0xFFFFFFFF, 0.12f));
        V2Renderer.roundedRect(context, barX, (int) thumbY, 3, (int) thumbHeight, 1, V2Renderer.withAlpha(accentColor, dragging ? 1.0f : 0.85f));
    }

    private float getThumbHeight(int height) {
        if (maxScroll <= 0.0f) return height;
        return Math.max(18.0f, height * height / (height + maxScroll));
    }

    private float getThumbY(int y, int height, float thumbHeight) {
        if (maxScroll <= 0.0f) return y;
        float ratio = clamp(scroll / maxScroll, 0.0f, 1.0f);
        return y + ratio * (height - thumbHeight);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
