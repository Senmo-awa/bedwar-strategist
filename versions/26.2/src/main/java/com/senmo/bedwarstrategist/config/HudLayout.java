package com.senmo.bedwarstrategist.config;

/**
 * 快捷消息面板的尺寸与坐标解析。
 *
 * <p>配置里的坐标是“GUI 缩放后的像素坐标”，原点在屏幕左上角。X / Y 为负数时表示自动：
 * X 自动贴在屏幕右侧，Y 自动在屏幕内垂直居中。</p>
 */
public final class HudLayout {
    public static final int PANEL_WIDTH = 196;
    public static final int HEADER_HEIGHT = 24;
    public static final int ROW_HEIGHT = 19;
    public static final int FOOTER_HEIGHT = 20;
    public static final int PANEL_HEIGHT = HEADER_HEIGHT + MessageRules.LIST_SIZE * ROW_HEIGHT + FOOTER_HEIGHT;
    public static final int EDGE_MARGIN = 8;

    /** 每一行的数字按键方块与消息文字之间的水平偏移。 */
    public static final int ROW_TEXT_OFFSET = 29;
    /** 消息文字距面板右边缘的留白。 */
    public static final int ROW_RIGHT_PADDING = 8;

    public static final int AUTO = -1;

    private HudLayout() {
    }

    public static int maxX(int screenWidth) {
        return Math.max(0, screenWidth - PANEL_WIDTH);
    }

    public static int maxY(int screenHeight) {
        return Math.max(0, screenHeight - PANEL_HEIGHT);
    }

    public static int resolveX(int configuredX, int screenWidth) {
        int max = maxX(screenWidth);
        if (configuredX < 0) {
            return Math.max(0, max - EDGE_MARGIN);
        }
        return clamp(configuredX, 0, max);
    }

    public static int resolveY(int configuredY, int screenHeight) {
        int max = maxY(screenHeight);
        if (configuredY < 0) {
            return max / 2;
        }
        return clamp(configuredY, 0, max);
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
