package com.senmo.bedwarstrategist.chat;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

/**
 * 注册到 Fabric HUD 层的快捷消息面板。
 */
public final class QuickChatHud implements HudElement {
    @Override
    public void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.currentScreen != null || client.options.hudHidden) {
            return;
        }

        int activeList = QuickChatController.getActiveList();
        if (activeList == QuickChatController.NONE) {
            return;
        }
        QuickChatRenderer.renderHud(context, activeList);
    }
}
