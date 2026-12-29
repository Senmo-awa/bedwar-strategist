package com.senmo.bedwarstrategist.chat;

import com.senmo.bedwarstrategist.BedwarStrategistClient;
import com.senmo.bedwarstrategist.config.MessageRules;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * 快捷消息的开关状态与发送逻辑（26.x 的 Mojang 映射名）。
 *
 * <p>菜单打开时并不打开 Minecraft 的 Screen，而是让底层按键钩子吞掉 1-9 / Esc，
 * 这样玩家仍然可以正常移动、视角与攻击。</p>
 */
public final class QuickChatController {
    public static final int NONE = 0;
    public static final int LIST_1 = 1;
    public static final int LIST_2 = 2;

    private static int activeList = NONE;

    private QuickChatController() {
    }

    public static int getActiveList() {
        return activeList;
    }

    public static boolean isActive() {
        return activeList != NONE;
    }

    /**
     * 按下列表快捷键：未打开时打开对应列表；已经打开同一列表时关闭；打开另一列表时直接切换。
     */
    public static void toggle(int listId) {
        if (listId != LIST_1 && listId != LIST_2) {
            return;
        }
        activeList = activeList == listId ? NONE : listId;
    }

    public static void close() {
        activeList = NONE;
    }

    /**
     * 底层按键入口。返回 true 表示这个按键已经被快捷菜单消费，调用方应取消原版处理。
     */
    public static boolean handleRawKey(Minecraft client, int keyCode) {
        if (!isActive()) {
            return false;
        }

        if (client.gui.screen() != null || client.player == null || client.gui.hud.isHidden()) {
            close();
            return false;
        }

        if (keyCode == InputConstants.KEY_ESCAPE) {
            close();
            return true;
        }

        int slot = digitIndex(keyCode);
        if (slot < 0) {
            return false;
        }

        selectAndSend(client, activeList, slot);
        return true;
    }

    /**
     * 把 GLFW 键码映射为 0-8 的列表下标；同时支持主键盘数字行与小键盘数字。
     */
    public static int digitIndex(int keyCode) {
        if (keyCode >= InputConstants.KEY_1 && keyCode <= InputConstants.KEY_9) {
            return keyCode - InputConstants.KEY_1;
        }
        if (keyCode >= InputConstants.KEY_NUMPAD1 && keyCode <= InputConstants.KEY_NUMPAD9) {
            return keyCode - InputConstants.KEY_NUMPAD1;
        }
        return -1;
    }

    private static void selectAndSend(Minecraft client, int listId, int index) {
        String raw = BedwarStrategistClient.config().messageAt(listId, index);
        if (!MessageRules.isSendable(raw)) {
            if (client.player != null) {
                client.player.sendOverlayMessage(
                        Component.literal("这一项为空或内容无效，请先在模组配置里修改喵").withStyle(ChatFormatting.RED)
                );
            }
            // 保持菜单打开，方便玩家直接改选其他条目。
            return;
        }

        send(client, raw);
        close();
    }

    /**
     * 发送一条消息。以 / 开头的内容会走原版指令通道，其余走普通聊天。
     */
    public static boolean send(Minecraft client, String raw) {
        ClientPacketListener connection = client.getConnection();
        String message = MessageRules.sanitize(raw);
        if (connection == null || client.player == null || !MessageRules.isSendable(message)) {
            return false;
        }

        if (MessageRules.isCommand(message)) {
            connection.sendCommand(message.substring(1).strip());
        } else {
            connection.sendChat(message);
        }
        return true;
    }
}
