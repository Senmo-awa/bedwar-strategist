package com.senmo.bedwarstrategist.chat;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * 注册到 Fabric HUD 层的快捷消息面板（26.x 的 GuiGraphicsExtractor 抽取式渲染）。
 */
public final class QuickChatHud implements HudElement {
    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.screen() != null || client.gui.hud.isHidden()) {
            return;
        }

        int activeList = QuickChatController.getActiveList();
        if (activeList == QuickChatController.NONE) {
            return;
        }
        QuickChatRenderer.renderHud(context, activeList);
    }
}
