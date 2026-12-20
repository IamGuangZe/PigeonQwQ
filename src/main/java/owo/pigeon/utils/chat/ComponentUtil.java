package owo.pigeon.utils.chat;

import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static owo.pigeon.Pigeon.mc;

public final class ComponentUtil {

    public record ClickableComponent(Component component, Style style, ClickEvent clickEvent, String text) {
    }

    private ComponentUtil() {
    }

    public static List<ClickableComponent> collectClickable(Component root) {
        List<ClickableComponent> result = new ArrayList<>();
        collectClickable(root, Style.EMPTY, result);
        return result;
    }

    private static void collectClickable(Component component, Style parentStyle, List<ClickableComponent> result) {
        Style style = component.getStyle().applyTo(parentStyle);
        ClickEvent clickEvent = component.getStyle().getClickEvent();
        if (clickEvent != null) {
            result.add(new ClickableComponent(component, style, clickEvent, component.getString()));
        }
        for (Component sibling : component.getSiblings()) {
            collectClickable(sibling, style, result);
        }
    }

    public static boolean isGreen(Style style, String rawText) {
        TextColor color = style.getColor();
        if (color != null && color.getValue() == TextColor.GREEN.getValue()) return true;
        return rawText.contains("§a[") || rawText.contains("§a§l[");
    }

    public static boolean isBold(Style style, String rawText) {
        return style.isBold() || rawText.contains("§l");
    }

    public static boolean executeClick(ClickEvent clickEvent, String prefix, String debugName) {
        if (clickEvent instanceof ClickEvent.RunCommand(String command)) {
            String finalCommand = command.trim();
            mc.execute(() -> {
                mc.player.connection.sendChat(finalCommand);
                ChatUtil.sendDebugMessage(prefix, debugName + ": " + finalCommand);
            });
            return true;
        }
        if (clickEvent instanceof ClickEvent.Custom(Identifier id, Optional<Tag> payload)) {
            mc.execute(() -> {
                mc.player.connection.send(new ServerboundCustomClickActionPacket(id, payload));
                ChatUtil.sendDebugMessage(prefix, debugName + ": " + id);
            });
            return true;
        }
        return false;
    }
}
