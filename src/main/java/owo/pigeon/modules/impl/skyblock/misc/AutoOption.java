package owo.pigeon.modules.impl.skyblock.misc;

import net.engio.mbassy.listener.Handler;
import net.minecraft.network.chat.Component;
import owo.pigeon.event.events.MessageEvent;
import owo.pigeon.modules.Category;
import owo.pigeon.modules.Module;
import owo.pigeon.settings.EnableSetting;
import owo.pigeon.utils.ColorUtil;
import owo.pigeon.utils.chat.ComponentUtil;
import owo.pigeon.utils.chat.ComponentUtil.ClickableComponent;

import java.util.List;

public class AutoOption extends Module {
    public AutoOption() {
        super("AutoOption", Category.MISC);
    }

    public EnableSetting greenOption = setting("green-option", true, v -> true);
    public EnableSetting boldGreenOption = setting("bold-green-option", false, v -> true);
    public EnableSetting pickUpAbiphone = setting("pick-up-abiphone", false, v -> true);

    @Handler
    public void onChatReceive(MessageEvent.ReceiveMessageEvent event) {
        if (event.isOverlay()) return;

        Component messageText = event.getMessage();
        String message = ColorUtil.removeColor(messageText.getString());

        if (message.startsWith("Select an option:")) {
            List<ClickableComponent> options = ComponentUtil.collectClickable(messageText);

            if (greenOption.getValue() || boldGreenOption.getValue()) {
                for (ClickableComponent option : options) {
                    if (!ComponentUtil.isGreen(option.style(), option.text())) continue;
                    boolean bold = ComponentUtil.isBold(option.style(), option.text());
                    if (bold && !boldGreenOption.getValue()) continue;
                    if (!bold && !greenOption.getValue()) continue;
                    if (ComponentUtil.executeClick(option.clickEvent(), this.name, "Auto Option")) return;
                }
            }
        } else if (pickUpAbiphone.getValue() && message.contains("RING...") && message.contains("[PICK UP]")) {
            for (ClickableComponent option : ComponentUtil.collectClickable(messageText)) {
                if (!ColorUtil.removeColor(option.text()).contains("[PICK UP]")) continue;
                if (ComponentUtil.executeClick(option.clickEvent(), this.name, "Auto Abiphone")) return;
            }
        }
    }
}