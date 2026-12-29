package com.senmo.bedwarstrategist.chat;

import com.senmo.bedwarstrategist.BedwarStrategistClient;
import com.senmo.bedwarstrategist.config.HudLayout;
import com.senmo.bedwarstrategist.config.MessageRules;
import com.senmo.bedwarstrategist.config.StrategistConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/**
 * 快捷消息面板的绘制。HUD 与配置界面的实时预览共用同一套画法，保证“预览即所得”。
 */
public final class QuickChatRenderer {
    private static final int COLOR_BG_TOP = 0xF2131B2A;
    private static final int COLOR_BG_BOTTOM = 0xF20A101A;
    private static final int COLOR_BORDER = 0xE63B4D68;
    private static final int COLOR_PREVIEW_GLOW = 0x66FFD166;
    private static final int COLOR_WHITE = 0xFFF4F7FB;
    private static final int COLOR_TITLE = 0xFFFFF3D6;
    private static final int COLOR_FOOTER = 0xFF93A2B8;
    private static final int COLOR_EMPTY = 0xFF7C8AA0;
    private static final int COLOR_COMMAND = 0xFF9FE8FF;
    private static final int COLOR_NUMBER_TEXT = 0xFF10151F;
    private static final int COLOR_FOOTER_BG = 0x66060A12;
    private static final int COLOR_ACCENT_GOLD = 0xFFFFC857;
    private static final int COLOR_ACCENT_CYAN = 0xFF57D7F2;

    private QuickChatRenderer() {
    }

    public static int accentColor(int listId) {
        return listId == QuickChatController.LIST_2 ? COLOR_ACCENT_CYAN : COLOR_ACCENT_GOLD;
    }

    /**
     * HUD 层入口：仅在菜单打开、没有其他界面、玩家存在且未隐藏 HUD 时绘制。
     */
    public static void renderHud(DrawContext context, int listId) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.currentScreen != null || client.options.hudHidden) {
            return;
        }

        StrategistConfig config = BedwarStrategistClient.config();
        int x = HudLayout.resolveX(config.x, context.getScaledWindowWidth());
        int y = HudLayout.resolveY(config.y, context.getScaledWindowHeight());
        renderPanel(context, client.textRenderer, x, y, listId, config.messages(listId), false);
    }

    /**
     * 在指定 GUI 坐标绘制完整面板。调用方可通过矩阵缩放来做配置界面的缩略预览。
     */
    public static void renderPanel(DrawContext context, TextRenderer textRenderer, int x, int y,
                                   int listId, List<String> messages, boolean preview) {
        int accent = accentColor(listId);
        int right = x + HudLayout.PANEL_WIDTH;
        int bottom = y + HudLayout.PANEL_HEIGHT;

        // 投影与外发光 / 描边
        context.fill(x + 3, y + 4, right + 3, bottom + 4, 0x4D000000);
        if (preview) {
            context.fill(x - 2, y - 2, right + 2, bottom + 2, COLOR_PREVIEW_GLOW);
        }
        context.fill(x - 1, y - 1, right + 1, bottom + 1, preview ? COLOR_ACCENT_GOLD : COLOR_BORDER);

        // 面板底色与标题栏分隔线
        context.fillGradient(x, y, right, bottom, COLOR_BG_TOP, COLOR_BG_BOTTOM);
        context.fillGradient(x, y + HudLayout.HEADER_HEIGHT - 1, right, y + HudLayout.HEADER_HEIGHT,
                accent, accent & 0x00FFFFFF);
        context.fill(x + 1, y + 1, right - 1, y + 4, accent & 0x55FFFFFF);

        // 标题栏
        context.drawTextWithShadow(textRenderer, "战术指令", x + 9, y + 7, COLOR_TITLE);
        String listLabel = "列表 " + listId;
        context.drawTextWithShadow(textRenderer, listLabel,
                right - 9 - textRenderer.getWidth(listLabel), y + 7, accent);

        // 九条消息
        for (int index = 0; index < MessageRules.LIST_SIZE; index++) {
            int rowY = y + HudLayout.HEADER_HEIGHT + index * HudLayout.ROW_HEIGHT;
            context.fill(x + 1, rowY, right - 1, rowY + HudLayout.ROW_HEIGHT,
                    index % 2 == 0 ? 0x55202D44 : 0x2215202F);

            int keyX = x + 8;
            int keyY = rowY + (HudLayout.ROW_HEIGHT - 15) / 2;
            context.fill(keyX, keyY, keyX + 15, keyY + 15, accent);
            context.fill(keyX, keyY, keyX + 15, keyY + 1, 0x66FFFFFF);
            context.drawCenteredTextWithShadow(textRenderer, Integer.toString(index + 1),
                    keyX + 7, keyY + 4, COLOR_NUMBER_TEXT);

            String raw = messages != null && index < messages.size() ? messages.get(index) : "";
            String message = MessageRules.sanitize(raw);
            boolean empty = message.isEmpty();
            int maxWidth = HudLayout.PANEL_WIDTH - HudLayout.ROW_TEXT_OFFSET - HudLayout.ROW_RIGHT_PADDING;
            String display = empty ? "（未设置）" : fitText(textRenderer, message, maxWidth);
            int textColor = empty ? COLOR_EMPTY : (MessageRules.isCommand(message) ? COLOR_COMMAND : COLOR_WHITE);
            context.drawTextWithShadow(textRenderer, display, x + HudLayout.ROW_TEXT_OFFSET,
                    rowY + (HudLayout.ROW_HEIGHT - 9) / 2, textColor);
        }

        // 底部操作提示
        int footerTop = y + HudLayout.HEADER_HEIGHT + MessageRules.LIST_SIZE * HudLayout.ROW_HEIGHT;
        context.fill(x + 1, footerTop, right - 1, bottom - 1, COLOR_FOOTER_BG);
        context.drawCenteredTextWithShadow(textRenderer, "1-9 发送  ·  Esc 取消",
                x + HudLayout.PANEL_WIDTH / 2, footerTop + 5, COLOR_FOOTER);
    }

    /**
     * 把文字压缩到指定像素宽度内，超出时在末尾加省略号；不会切坏代理对。
     */
    public static String fitText(TextRenderer textRenderer, String text, int maxWidth) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (textRenderer.getWidth(text) <= maxWidth) {
            return text;
        }

        String ellipsis = "…";
        int ellipsisWidth = textRenderer.getWidth(ellipsis);
        if (ellipsisWidth >= maxWidth) {
            return ellipsis;
        }

        int end = text.length();
        while (end > 0 && textRenderer.getWidth(text.substring(0, end)) + ellipsisWidth > maxWidth) {
            end--;
        }
        if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }
}
