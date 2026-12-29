package com.senmo.bedwarstrategist.chat;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.DeltaTracker;

/**
 * 注册到 Fabric HUD 层的快捷消息面板（26.1-26.3 的 extractRenderState 带 DeltaTracker 版本）。
 */
public final class QuickChatHud implements HudElement {
    @Override
    public void extractRenderState(GuiGraphicsExtractor context, DeltaTracker deltaTracker) {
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
