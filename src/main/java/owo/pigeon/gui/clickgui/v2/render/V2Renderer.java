package owo.pigeon.gui.clickgui.v2.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class V2Renderer {
    private static final Identifier ROUNDED_TEXTURE = Identifier.fromNamespaceAndPath("pigeonqwq", "textures/gui/rounded.png");
    private static final int TEXTURE_SIZE = 96;
    private static final int CORNER_SIZE = 24;
    private static final int MIDDLE_SIZE = 48;

    private V2Renderer() {
    }

    public static int textY(int y, int height) {
        return y + (height - 8) / 2;
    }

    public static int withAlpha(int color, float alpha) {
        int a = (int) (((color >>> 24) & 0xFF) * Math.max(0.0f, Math.min(1.0f, alpha)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int mix(int colorA, int colorB, float ratio) {
        float t = Math.max(0.0f, Math.min(1.0f, ratio));
        int a = (int) (((colorA >>> 24) & 0xFF) + (((colorB >>> 24) & 0xFF) - ((colorA >>> 24) & 0xFF)) * t);
        int r = (int) (((colorA >>> 16) & 0xFF) + (((colorB >>> 16) & 0xFF) - ((colorA >>> 16) & 0xFF)) * t);
        int g = (int) (((colorA >>> 8) & 0xFF) + (((colorB >>> 8) & 0xFF) - ((colorA >>> 8) & 0xFF)) * t);
        int b = (int) ((colorA & 0xFF) + ((colorB & 0xFF) - (colorA & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static void roundedRect(GuiGraphicsExtractor context, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) return;
        int r = Math.min(radius, Math.min(width / 2, height / 2));
        if (r <= 0) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }

        int x0 = x;
        int x1 = x + r;
        int x2 = x + width - r;
        int x3 = x + width;
        int y0 = y;
        int y1 = y + r;
        int y2 = y + height - r;
        int y3 = y + height;

        blitCell(context, x0, y0, x1, y1, 0, 0, CORNER_SIZE, CORNER_SIZE, color);
        blitCell(context, x1, y0, x2, y1, CORNER_SIZE, 0, MIDDLE_SIZE, CORNER_SIZE, color);
        blitCell(context, x2, y0, x3, y1, CORNER_SIZE + MIDDLE_SIZE, 0, CORNER_SIZE, CORNER_SIZE, color);

        blitCell(context, x0, y1, x1, y2, 0, CORNER_SIZE, CORNER_SIZE, MIDDLE_SIZE, color);
        blitCell(context, x1, y1, x2, y2, CORNER_SIZE, CORNER_SIZE, MIDDLE_SIZE, MIDDLE_SIZE, color);
        blitCell(context, x2, y1, x3, y2, CORNER_SIZE + MIDDLE_SIZE, CORNER_SIZE, CORNER_SIZE, MIDDLE_SIZE, color);

        blitCell(context, x0, y2, x1, y3, 0, CORNER_SIZE + MIDDLE_SIZE, CORNER_SIZE, CORNER_SIZE, color);
        blitCell(context, x1, y2, x2, y3, CORNER_SIZE, CORNER_SIZE + MIDDLE_SIZE, MIDDLE_SIZE, CORNER_SIZE, color);
        blitCell(context, x2, y2, x3, y3, CORNER_SIZE + MIDDLE_SIZE, CORNER_SIZE + MIDDLE_SIZE, CORNER_SIZE, CORNER_SIZE, color);
    }

    public static void roundedBorder(GuiGraphicsExtractor context, int x, int y, int width, int height, int radius, int borderColor, int fillColor) {
        roundedRect(context, x, y, width, height, radius, borderColor);
        if (width > 2 && height > 2) {
            roundedRect(context, x + 1, y + 1, width - 2, height - 2, Math.max(0, radius - 1), fillColor);
        }
    }

    private static void blitCell(GuiGraphicsExtractor context, int x0, int y0, int x1, int y1, int u, int v, int uWidth, int vHeight, int color) {
        int width = x1 - x0;
        int height = y1 - y0;
        if (width <= 0 || height <= 0) return;
        context.blit(
                RenderPipelines.GUI_TEXTURED,
                ROUNDED_TEXTURE,
                x0,
                y0,
                u,
                v,
                width,
                height,
                uWidth,
                vHeight,
                TEXTURE_SIZE,
                TEXTURE_SIZE,
                color
        );
    }
}
