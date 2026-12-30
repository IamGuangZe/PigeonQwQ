package owo.pigeon.gui.clickgui.v2.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.utils.render.FontUtil;

import static owo.pigeon.Pigeon.mc;

public class V2TextInput {
    private String text;
    private int cursor;
    private int selectionAnchor;
    private int viewStart;

    public V2TextInput(String initial) {
        this.text = initial == null ? "" : initial;
        this.cursor = this.text.length();
        this.selectionAnchor = this.cursor;
        this.viewStart = 0;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text == null ? "" : text;
        this.cursor = this.text.length();
        this.selectionAnchor = this.cursor;
        this.viewStart = 0;
    }

    public boolean hasSelection() {
        return cursor != selectionAnchor;
    }

    public int getSelectionStart() {
        return Math.min(cursor, selectionAnchor);
    }

    public int getSelectionEnd() {
        return Math.max(cursor, selectionAnchor);
    }

    public String getSelectedText() {
        if (!hasSelection()) return "";
        return text.substring(getSelectionStart(), getSelectionEnd());
    }

    public void insert(String value, int maxLength) {
        if (value == null || value.isEmpty()) return;
        if (hasSelection()) {
            deleteSelection();
        }
        int room = maxLength - text.length();
        if (room <= 0) return;
        if (value.length() > room) {
            value = value.substring(0, room);
        }
        text = text.substring(0, cursor) + value + text.substring(cursor);
        cursor += value.length();
        selectionAnchor = cursor;
    }

    public void backspace() {
        if (hasSelection()) {
            deleteSelection();
            return;
        }
        if (cursor <= 0) return;
        text = text.substring(0, cursor - 1) + text.substring(cursor);
        cursor--;
        selectionAnchor = cursor;
    }

    public void delete() {
        if (hasSelection()) {
            deleteSelection();
            return;
        }
        if (cursor >= text.length()) return;
        text = text.substring(0, cursor) + text.substring(cursor + 1);
        selectionAnchor = cursor;
    }

    public void selectAll() {
        selectionAnchor = 0;
        cursor = text.length();
    }

    public void copy() {
        if (hasSelection()) {
            mc.keyboardHandler.setClipboard(getSelectedText());
        }
    }

    public void cut() {
        if (hasSelection()) {
            mc.keyboardHandler.setClipboard(getSelectedText());
            deleteSelection();
        }
    }

    public void paste(int maxLength) {
        insert(mc.keyboardHandler.getClipboard(), maxLength);
    }

    public void moveLeft(boolean shift) {
        if (!shift && hasSelection()) {
            setCursor(getSelectionStart(), false);
            return;
        }
        setCursor(cursor - 1, shift);
    }

    public void moveRight(boolean shift) {
        if (!shift && hasSelection()) {
            setCursor(getSelectionEnd(), false);
            return;
        }
        setCursor(cursor + 1, shift);
    }

    public void home(boolean shift) {
        setCursor(0, shift);
    }

    public void end(boolean shift) {
        setCursor(text.length(), shift);
    }

    public boolean handleKey(KeyEvent input, int maxLength) {
        boolean ctrl = input.hasControlDown();
        boolean shift = input.hasShiftDown();
        int key = input.input();

        if (ctrl && key == InputConstants.KEY_A) {
            selectAll();
            return true;
        }
        if (ctrl && key == InputConstants.KEY_C) {
            copy();
            return true;
        }
        if (ctrl && key == InputConstants.KEY_X) {
            cut();
            return true;
        }
        if (ctrl && key == InputConstants.KEY_V) {
            paste(maxLength);
            return true;
        }
        if (key == InputConstants.KEY_LEFT) {
            moveLeft(shift);
            return true;
        }
        if (key == InputConstants.KEY_RIGHT) {
            moveRight(shift);
            return true;
        }
        if (key == InputConstants.KEY_HOME) {
            home(shift);
            return true;
        }
        if (key == InputConstants.KEY_END) {
            end(shift);
            return true;
        }
        if (key == InputConstants.KEY_BACKSPACE) {
            backspace();
            return true;
        }
        if (key == InputConstants.KEY_DELETE) {
            delete();
            return true;
        }
        return false;
    }

    public void setCursorFromMouse(double mouseX, int textX, int width) {
        updateViewStart(Math.max(1, width - 4));
        int target = viewStart;
        for (int i = viewStart; i <= text.length(); i++) {
            int x = textX + FontUtil.font.width(text.substring(viewStart, i));
            if (x >= mouseX) break;
            target = i;
        }
        setCursor(target, false);
    }

    public void render(GuiGraphicsExtractor context, int x, int y, int width, int height, int textColor, int accentColor, float alpha) {
        int maxWidth = Math.max(1, width - 4);
        updateViewStart(maxWidth);

        int visibleEnd = text.length();
        while (visibleEnd > cursor && FontUtil.font.width(text.substring(viewStart, visibleEnd)) > maxWidth) {
            visibleEnd--;
        }
        if (visibleEnd < viewStart) visibleEnd = viewStart;

        int textY = V2Renderer.textY(y, height);
        int highlightHeight = Math.min(10, Math.max(6, height - 6));
        int highlightTop = y + (height - highlightHeight) / 2;
        int selectionStart = getSelectionStart();
        int selectionEnd = getSelectionEnd();
        if (hasSelection()) {
            int drawStart = Math.max(viewStart, selectionStart);
            int drawEnd = Math.min(visibleEnd, selectionEnd);
            if (drawEnd > drawStart) {
                int x1 = x + FontUtil.font.width(text.substring(viewStart, drawStart));
                int x2 = x + FontUtil.font.width(text.substring(viewStart, drawEnd));
                context.fill(x1, highlightTop, x2, highlightTop + highlightHeight, V2Renderer.withAlpha(accentColor, 0.35f * alpha));
            }
        }

        String visible = text.substring(viewStart, visibleEnd);
        context.text(FontUtil.font, visible, x, textY, textColor, false);

        if ((System.currentTimeMillis() / 500L) % 2L == 0L) {
            int cursorIndex = Math.max(viewStart, Math.min(cursor, visibleEnd));
            int cursorX = x + FontUtil.font.width(text.substring(viewStart, cursorIndex));
            context.fill(cursorX, highlightTop, cursorX + 1, highlightTop + highlightHeight, textColor);
        }
    }

    private void updateViewStart(int maxWidth) {
        if (viewStart > cursor) viewStart = cursor;
        while (viewStart > 0 && FontUtil.font.width(text.substring(viewStart - 1, cursor)) <= maxWidth) {
            viewStart--;
        }
        while (viewStart < cursor && FontUtil.font.width(text.substring(viewStart, cursor)) > maxWidth) {
            viewStart++;
        }
    }

    private void setCursor(int newCursor, boolean shift) {
        cursor = Math.max(0, Math.min(text.length(), newCursor));
        if (!shift) {
            selectionAnchor = cursor;
        }
    }

    private void deleteSelection() {
        int start = getSelectionStart();
        int end = getSelectionEnd();
        text = text.substring(0, start) + text.substring(end);
        cursor = start;
        selectionAnchor = start;
    }
}
