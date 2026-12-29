package com.senmo.bedwarstrategist.ui;

import com.senmo.bedwarstrategist.BedwarStrategistClient;
import com.senmo.bedwarstrategist.chat.QuickChatController;
import com.senmo.bedwarstrategist.chat.QuickChatRenderer;
import com.senmo.bedwarstrategist.config.HudLayout;
import com.senmo.bedwarstrategist.config.MessageRules;
import com.senmo.bedwarstrategist.config.StrategistConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 模组配置界面：三个分页（两套消息列表 + 位置与预览），所有修改先写入草稿，点击“保存并返回”才落盘。
 *
 * <p>位置页的预览卡片会按照当前草稿里的 X / Y 实时移动，并使用与 HUD 完全相同的绘制函数。</p>
 */
public final class StrategistConfigScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger("bedwar-strategist");

    private static final int TAB_GAP = 4;
    private static final int BUTTON_GAP = 6;
    private static final int BUTTON_HEIGHT = 20;

    private static final int COLOR_TITLE = 0xFFFFD166;
    private static final int COLOR_HINT = 0xFF9AA8BC;
    private static final int COLOR_NORMAL = 0xFFE8EDF5;
    private static final int COLOR_ERROR = 0xFFFF6B6B;
    private static final int COLOR_ACCENT_GOLD = 0xFFFFC857;
    private static final int COLOR_ACCENT_CYAN = 0xFF57D7F2;

    private enum Tab {
        LIST_1("消息列表 1"),
        LIST_2("消息列表 2"),
        POSITION("位置与预览");

        private final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private final Screen parent;
    private final List<String> draftList1;
    private final List<String> draftList2;
    private int draftX;
    private int draftY;

    private Tab activeTab = Tab.POSITION;

    private final ButtonWidget[] tabButtons = new ButtonWidget[Tab.values().length];
    private TextFieldWidget[] messageFields = new TextFieldWidget[0];
    private CoordinateSlider xSlider;
    private CoordinateSlider ySlider;

    // 公共布局
    private int tabX0;
    private int tabY;
    private int tabWidth;
    private int tabHeight;
    private int contentTop;
    private int bottomY;

    // 消息页布局
    private int messageBlockX;
    private int messageBlockWidth;
    private int messageRowsTop;
    private int messageRowHeight;
    private int messageFieldHeight;
    private boolean messageHintsVisible;

    // 位置页布局
    private int controlsX;
    private int controlsWidth;
    private int sliderY1;
    private int sliderY2;
    private int previewCardX;
    private int previewCardY;
    private int previewCardWidth;
    private int previewCardHeight;
    private double previewScale = 1.0;

    private String statusMessage = "";

    public StrategistConfigScreen(Screen parent) {
        super(Text.literal("起床战争战术家 · 配置"));
        this.parent = parent;
        StrategistConfig config = BedwarStrategistClient.config();
        this.draftList1 = MessageRules.normalizeList(config.list1, MessageRules.DEFAULT_LIST_1);
        this.draftList2 = MessageRules.normalizeList(config.list2, MessageRules.DEFAULT_LIST_2);
        this.draftX = config.x;
        this.draftY = config.y;
    }

    @Override
    protected void init() {
        this.tabY = 21;
        this.tabHeight = 20;
        this.contentTop = 47;
        this.bottomY = this.height - 26;

        this.tabWidth = Math.max(64, Math.min(120, (this.width - 24 - 2 * TAB_GAP) / 3));
        this.tabX0 = (this.width - (3 * this.tabWidth + 2 * TAB_GAP)) / 2;

        this.computeMessageLayout();
        this.computePositionLayout();

        if (this.draftX >= 0) {
            this.draftX = HudLayout.clamp(this.draftX, 0, HudLayout.maxX(this.width));
        }
        if (this.draftY >= 0) {
            this.draftY = HudLayout.clamp(this.draftY, 0, HudLayout.maxY(this.height));
        }

        this.statusMessage = "";

        for (int i = 0; i < Tab.values().length; i++) {
            Tab tab = Tab.values()[i];
            this.tabButtons[i] = this.addDrawableChild(ButtonWidget.builder(this.tabLabel(tab), button -> this.switchTab(tab))
                    .dimensions(this.tabX0 + i * (this.tabWidth + TAB_GAP), this.tabY, this.tabWidth, this.tabHeight)
                    .build());
        }

        if (this.activeTab == Tab.POSITION) {
            this.messageFields = new TextFieldWidget[0];
            int resolvedX = HudLayout.resolveX(this.draftX, this.width);
            int resolvedY = HudLayout.resolveY(this.draftY, this.height);

            this.xSlider = this.addDrawableChild(new CoordinateSlider(
                    this.controlsX, this.sliderY1, this.controlsWidth,
                    "X 坐标", "（自动靠右）", HudLayout.maxX(this.width), resolvedX, this.draftX < 0,
                    value -> this.draftX = value
            ));
            this.ySlider = this.addDrawableChild(new CoordinateSlider(
                    this.controlsX, this.sliderY2, this.controlsWidth,
                    "Y 坐标", "（自动居中）", HudLayout.maxY(this.height), resolvedY, this.draftY < 0,
                    value -> this.draftY = value
            ));

            this.addBottomButtons(this.controlsX, this.controlsWidth, "恢复默认");
        } else {
            this.xSlider = null;
            this.ySlider = null;

            this.buildMessageFields();
            int buttonWidth = Math.min(100, (this.messageBlockWidth - 2 * BUTTON_GAP) / 3);
            int totalWidth = buttonWidth * 3 + 2 * BUTTON_GAP;
            int startX = this.messageBlockX + (this.messageBlockWidth - totalWidth) / 2;
            this.addBottomButtons(startX, totalWidth, "恢复本页默认");
        }
    }

    private void computeMessageLayout() {
        this.messageBlockWidth = Math.min(360, this.width - 24);
        this.messageBlockX = (this.width - this.messageBlockWidth) / 2;

        int rowsBottom = this.bottomY - 4;
        int rowsTopWithHints = this.contentTop + 26;
        this.messageHintsVisible = rowsBottom - rowsTopWithHints >= 9 * 15;

        int top = this.messageHintsVisible ? rowsTopWithHints : this.contentTop + 2;
        int available = Math.max(9 * 12, rowsBottom - top);
        this.messageRowHeight = Math.max(12, Math.min(24, available / 9));
        this.messageFieldHeight = Math.max(10, Math.min(20, this.messageRowHeight - 2));
        int used = this.messageRowHeight * 9;
        this.messageRowsTop = top + Math.max(0, available - used) / 2;
    }

    private void computePositionLayout() {
        int margin = 14;
        int gap = 12;
        this.controlsX = margin;
        this.controlsWidth = Math.max(180, Math.min(300, (int) ((this.width - 2 * margin - gap) * 0.46)));

        int previewX = this.controlsX + this.controlsWidth + gap;
        this.previewCardX = previewX;
        this.previewCardY = this.contentTop;
        this.previewCardWidth = Math.max(48, this.width - margin - previewX);
        this.previewCardHeight = Math.max(48, this.bottomY - 4 - this.contentTop);

        this.sliderY1 = this.contentTop + 42;
        this.sliderY2 = this.sliderY1 + 26;

        // 预留约 16% 的移动空间，保证在较小的 GUI 尺寸下推 Y 滑块时预览也会明显移动。
        double headroom = 1.16;
        double fitX = (this.previewCardWidth - 16.0) / (HudLayout.PANEL_WIDTH * headroom);
        double fitY = (this.previewCardHeight - 16.0) / (HudLayout.PANEL_HEIGHT * headroom);
        this.previewScale = Math.max(0.1, Math.min(1.0, Math.min(fitX, fitY)));
    }

    private void addBottomButtons(int startX, int totalWidth, String resetLabel) {
        int buttonWidth = (totalWidth - 2 * BUTTON_GAP) / 3;
        int y = this.bottomY;

        this.addDrawableChild(ButtonWidget.builder(Text.literal(resetLabel), button -> this.resetCurrentTab())
                .dimensions(startX, y, buttonWidth, BUTTON_HEIGHT).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("保存并返回"), button -> this.saveAndClose())
                .dimensions(startX + buttonWidth + BUTTON_GAP, y, buttonWidth, BUTTON_HEIGHT).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("取消"), button -> this.close())
                .dimensions(startX + 2 * (buttonWidth + BUTTON_GAP), y, buttonWidth, BUTTON_HEIGHT).build());
    }

    private void buildMessageFields() {
        List<String> messages = this.activeTab == Tab.LIST_1 ? this.draftList1 : this.draftList2;
        this.messageFields = new TextFieldWidget[MessageRules.LIST_SIZE];

        int fieldX = this.messageBlockX + 20;
        int fieldWidth = this.messageBlockWidth - 20;
        for (int i = 0; i < MessageRules.LIST_SIZE; i++) {
            final int index = i;
            int y = this.messageRowsTop + i * this.messageRowHeight
                    + (this.messageRowHeight - this.messageFieldHeight) / 2;

            TextFieldWidget field = new TextFieldWidget(
                    this.textRenderer, fieldX, y, fieldWidth, this.messageFieldHeight, Text.literal("")
            );
            field.setMaxLength(MessageRules.MAX_MESSAGE_LENGTH);
            field.setText(messages.get(i));
            field.setPlaceholder(Text.literal("（留空）"));
            field.setChangedListener(value -> messages.set(index, value));

            this.messageFields[i] = this.addDrawableChild(field);
        }
    }

    private Text tabLabel(Tab tab) {
        boolean active = tab == this.activeTab;
        String prefix = active ? "● " : "";
        return Text.literal(prefix + tab.label).formatted(active ? Formatting.GOLD : Formatting.GRAY);
    }

    private void switchTab(Tab tab) {
        if (this.activeTab == tab) {
            return;
        }
        // 点击回调执行期间不直接清空控件列表；延后到下一帧重建，避免在原版点击流程中替换焦点元素。
        this.client.execute(() -> {
            if (this.client.currentScreen != this) {
                return;
            }
            this.activeTab = tab;
            this.statusMessage = "";
            // 草稿已由输入框监听器 / 滑块回调实时保存；重建控件即可切换页面。
            this.clearAndInit();
        });
    }

    private void resetCurrentTab() {
        this.statusMessage = "";
        if (this.activeTab == Tab.POSITION) {
            this.draftX = HudLayout.AUTO;
            this.draftY = HudLayout.AUTO;
            if (this.xSlider != null) {
                this.xSlider.setDisplayed(HudLayout.resolveX(HudLayout.AUTO, this.width), true);
            }
            if (this.ySlider != null) {
                this.ySlider.setDisplayed(HudLayout.resolveY(HudLayout.AUTO, this.height), true);
            }
            return;
        }

        List<String> defaults = this.activeTab == Tab.LIST_1 ? MessageRules.DEFAULT_LIST_1 : MessageRules.DEFAULT_LIST_2;
        List<String> target = this.activeTab == Tab.LIST_1 ? this.draftList1 : this.draftList2;
        for (int i = 0; i < MessageRules.LIST_SIZE; i++) {
            String value = MessageRules.sanitize(defaults.get(i));
            target.set(i, value);
            if (this.messageFields[i] != null) {
                this.messageFields[i].setText(value);
            }
        }
    }

    private void saveAndClose() {
        StrategistConfig candidate = new StrategistConfig();
        candidate.x = this.draftX;
        candidate.y = this.draftY;
        candidate.list1 = new ArrayList<>(this.draftList1);
        candidate.list2 = new ArrayList<>(this.draftList2);
        candidate.normalize();

        try {
            candidate.save(StrategistConfig.defaultPath());
            BedwarStrategistClient.replaceConfig(candidate);
            this.close();
        } catch (IOException exception) {
            LOGGER.error("保存配置失败", exception);
            this.statusMessage = "保存失败，请查看日志";
        }
    }

    @Override
    public void close() {
        this.client.setScreen(this.parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        if (this.activeTab == Tab.POSITION) {
            this.renderPreviewCard(context);
        }

        super.render(context, mouseX, mouseY, deltaTicks);
        this.renderChrome(context);
    }

    private void renderPreviewCard(DrawContext context) {
        int x = this.previewCardX;
        int y = this.previewCardY;
        int w = this.previewCardWidth;
        int h = this.previewCardHeight;

        // 卡片阴影、描边与底色
        context.fill(x + 3, y + 4, x + w + 3, y + h + 4, 0x33000000);
        context.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xCC3B4D68);
        context.fillGradient(x, y, x + w, y + h, 0xF0121A28, 0xF0080D15);

        // 淡淡的网格，让预览卡片看起来像一块“屏幕”
        for (int gx = x + 20; gx < x + w - 2; gx += 20) {
            context.fill(gx, y + 1, gx + 1, y + h - 1, 0x10FFFFFF);
        }
        for (int gy = y + 20; gy < y + h - 2; gy += 20) {
            context.fill(x + 1, gy, x + w - 1, gy + 1, 0x10FFFFFF);
        }

        // 假准星与假快捷栏，仅作位置参照
        int centerX = x + w / 2;
        int centerY = y + h / 2;
        context.fill(centerX - 4, centerY, centerX + 5, centerY + 1, 0x556E86A6);
        context.fill(centerX, centerY - 4, centerX + 1, centerY + 5, 0x556E86A6);

        int hotbarWidth = Math.min(120, Math.max(36, w * 2 / 5));
        int hotbarX = centerX - hotbarWidth / 2;
        int hotbarY = y + h - 15;
        context.fill(hotbarX - 1, hotbarY - 1, hotbarX + hotbarWidth + 1, hotbarY + 8, 0x884A5D7A);
        context.fill(hotbarX, hotbarY, hotbarX + hotbarWidth, hotbarY + 7, 0xCC0A0F18);

        // 卡片标题与缩放比例
        context.drawTextWithShadow(this.textRenderer, "位置预览", x + 6, y + 5, 0xFFE8D9A8);
        String zoom = "缩放 " + (int) Math.round(this.previewScale * 100.0) + "%";
        context.drawTextWithShadow(this.textRenderer, zoom,
                x + w - 6 - this.textRenderer.getWidth(zoom), y + 5, COLOR_HINT);

        int resolvedX = HudLayout.resolveX(this.draftX, this.width);
        int resolvedY = HudLayout.resolveY(this.draftY, this.height);
        int maxX = HudLayout.maxX(this.width);
        int maxY = HudLayout.maxY(this.height);

        double normX = maxX > 0 ? (double) resolvedX / maxX : 0.0;
        double normY = maxY > 0 ? (double) resolvedY / maxY : 0.0;
        double drawWidth = HudLayout.PANEL_WIDTH * this.previewScale;
        double drawHeight = HudLayout.PANEL_HEIGHT * this.previewScale;

        float drawX = (float) (x + 8 + (w - 16 - drawWidth) * normX);
        float drawY = (float) (y + 8 + (h - 16 - drawHeight) * normY);

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(drawX, drawY);
        context.getMatrices().scale((float) this.previewScale, (float) this.previewScale);
        QuickChatRenderer.renderPanel(context, this.textRenderer, 0, 0,
                QuickChatController.LIST_1, this.draftList1, true);
        context.getMatrices().popMatrix();
    }

    private void renderChrome(DrawContext context) {
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 7, COLOR_TITLE);

        int activeIndex = this.activeTab.ordinal();
        int accent = this.activeTab == Tab.LIST_2 ? COLOR_ACCENT_CYAN : COLOR_ACCENT_GOLD;
        int underlineX = this.tabX0 + activeIndex * (this.tabWidth + TAB_GAP);
        context.fill(underlineX, this.tabY + this.tabHeight, underlineX + this.tabWidth,
                this.tabY + this.tabHeight + 2, accent);

        if (this.activeTab == Tab.POSITION) {
            this.renderPositionChrome(context, accent);
        } else {
            this.renderMessageChrome(context, accent);
        }
    }

    private void renderMessageChrome(DrawContext context, int accent) {
        int listId = this.activeTab == Tab.LIST_1 ? 1 : 2;
        String listKey = listId == 1 ? "Z" : "X";

        if (this.messageHintsVisible) {
            int hintColor = this.statusMessage.isEmpty() ? COLOR_HINT : COLOR_ERROR;
            String hint1 = this.statusMessage.isEmpty()
                    ? "游戏内按 " + listKey + " 呼出列表 " + listId + "，再按 1-9 发送。"
                    : this.statusMessage;
            String hint2 = "以 / 开头的内容会作为指令发送；留空则不发送。";
            this.drawFitted(context, hint1, this.messageBlockX + 4, this.contentTop,
                    this.messageBlockWidth - 8, hintColor);
            this.drawFitted(context, hint2, this.messageBlockX + 4, this.contentTop + 11,
                    this.messageBlockWidth - 8, COLOR_HINT);
        }

        for (int i = 0; i < this.messageFields.length; i++) {
            TextFieldWidget field = this.messageFields[i];
            if (field == null) {
                continue;
            }
            context.drawTextWithShadow(this.textRenderer, Integer.toString(i + 1),
                    this.messageBlockX + 4, field.getY() + (field.getHeight() - 9) / 2, accent);
        }
    }

    private void renderPositionChrome(DrawContext context, int accent) {
        int maxWidth = this.controlsWidth - 4;
        int lineY = this.contentTop;
        String hint1 = this.statusMessage.isEmpty() ? "拖动滑块调整面板位置" : this.statusMessage;
        this.drawFitted(context, hint1, this.controlsX + 2, lineY, maxWidth,
                this.statusMessage.isEmpty() ? COLOR_HINT : COLOR_ERROR);
        this.drawFitted(context, "X / Y 为面板左上角坐标", this.controlsX + 2, lineY + 11, maxWidth, COLOR_HINT);
        this.drawFitted(context, "-1 表示自动（靠右居中）", this.controlsX + 2, lineY + 22, maxWidth, COLOR_HINT);

        int resolvedX = HudLayout.resolveX(this.draftX, this.width);
        int resolvedY = HudLayout.resolveY(this.draftY, this.height);
        boolean isAuto = this.draftX < 0 || this.draftY < 0;
        String info = "当前坐标  X=" + resolvedX + "  Y=" + resolvedY + (isAuto ? "（自动）" : "");
        this.drawFitted(context, info, this.controlsX + 2, this.sliderY2 + 24, maxWidth, accent);
    }

    private void drawFitted(DrawContext context, String text, int x, int y, int maxWidth, int color) {
        if (maxWidth <= 0) {
            return;
        }
        String fitted = QuickChatRenderer.fitText(this.textRenderer, text, maxWidth);
        context.drawTextWithShadow(this.textRenderer, fitted, x, y, color);
    }
}
