package owo.pigeon.mixin.mixins;

import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import owo.pigeon.Pigeon;
import owo.pigeon.event.events.MessageEvent;

@Mixin(ChatListener.class)
public class MixinChatListener {
    @Inject(method = "handleSystemMessage", at = @At("HEAD"), cancellable = true)
    private void onHandleSystemMessage(Component message, boolean server, CallbackInfo ci) {
        MessageEvent.ReceiveMessageEvent event = new MessageEvent.ReceiveMessageEvent(message, false);
        Pigeon.EVENT_BUS.post(event).now();

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method = "handleOverlay", at = @At("HEAD"), cancellable = true)
    private void onHandleOverlay(Component message, CallbackInfo ci) {
        MessageEvent.ReceiveMessageEvent event = new MessageEvent.ReceiveMessageEvent(message, true);
        Pigeon.EVENT_BUS.post(event).now();

        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
