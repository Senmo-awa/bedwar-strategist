package com.senmo.bedwarstrategist.chat;

import com.senmo.bedwarstrategist.BedwarStrategistClient;
import com.senmo.bedwarstrategist.config.MessageRules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

/**
 * 快捷消息的开关状态与发送逻辑。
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
    public static boolean handleRawKey(MinecraftClient client, int keyCode) {
        if (!isActive()) {
            return false;
        }

        if (client.currentScreen != null || client.player == null || client.options.hudHidden) {
            close();
            return false;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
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
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
            return keyCode - GLFW.GLFW_KEY_1;
        }
        if (keyCode >= GLFW.GLFW_KEY_KP_1 && keyCode <= GLFW.GLFW_KEY_KP_9) {
            return keyCode - GLFW.GLFW_KEY_KP_1;
        }
        return -1;
    }

    private static void selectAndSend(MinecraftClient client, int listId, int index) {
        String raw = BedwarStrategistClient.config().messageAt(listId, index);
        if (!MessageRules.isSendable(raw)) {
            if (client.player != null) {
                client.player.sendMessage(
                        Text.literal("这一项为空或内容无效，请先在模组配置里修改喵").formatted(Formatting.RED),
                        true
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
    public static boolean send(MinecraftClient client, String raw) {
        ClientPlayNetworkHandler networkHandler = client.getNetworkHandler();
        String message = MessageRules.sanitize(raw);
        if (networkHandler == null || client.player == null || !MessageRules.isSendable(message)) {
            return false;
        }

        if (MessageRules.isCommand(message)) {
            networkHandler.sendChatCommand(message.substring(1).strip());
        } else {
            networkHandler.sendChatMessage(message);
        }
        return true;
    }
}
