package com.senmo.bedwarstrategist.mixin;

import com.senmo.bedwarstrategist.chat.QuickChatController;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在键盘事件进入原版处理链之前截获快捷菜单需要的按键。
 *
 * <p>菜单打开时：1-9 发送、Esc 取消，并且这些按键不会继续触发切换快捷栏 / 打开暂停菜单。
 * Z / X 等列表快捷键不在这里拦截，仍然由 Fabric 按键绑定系统处理，因此玩家改键后照常生效。</p>
 */
@Mixin(Keyboard.class)
public abstract class KeyboardMixin {
    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void bedwarStrategist$handleQuickChatKey(long window, int action, KeyInput input, CallbackInfo ci) {
        if (action != GLFW.GLFW_PRESS || !QuickChatController.isActive()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (window != client.getWindow().getHandle()) {
            return;
        }

        if (QuickChatController.handleRawKey(client, input.getKeycode())) {
            ci.cancel();
        }
    }
}
