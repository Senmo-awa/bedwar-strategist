package com.senmo.bedwarstrategist.ui;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

/**
 * 以整数 GUI 像素为单位的坐标滑块。滑块内部保存 0..1 的归一化值，标签显示真实像素值。
 */
public final class CoordinateSlider extends AbstractSliderButton {
    private final String label;
    private final String autoSuffix;
    private final int maxValue;
    private final IntConsumer onChange;

    private boolean auto;
    private boolean silent;

    public CoordinateSlider(int x, int y, int width, String label, String autoSuffix,
                            int maxValue, int initialValue, boolean auto, IntConsumer onChange) {
        super(x, y, width, 20, Component.literal(""), normalize(initialValue, maxValue));
        this.label = label;
        this.autoSuffix = autoSuffix;
        this.maxValue = Math.max(0, maxValue);
        this.auto = auto;
        this.onChange = onChange;
        this.updateMessage();
    }

    private static double normalize(int value, int maxValue) {
        if (maxValue <= 0) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, (double) value / maxValue));
    }

    private int pixelValue() {
        return (int) Math.round(this.value * this.maxValue);
    }

    /**
     * 由界面代码更新显示值，不触发玩家修改回调。
     */
    public void setDisplayed(int value, boolean auto) {
        this.silent = true;
        this.auto = auto;
        super.setValue(normalize(value, this.maxValue));
        this.silent = false;
        this.updateMessage();
    }

    @Override
    protected void updateMessage() {
        this.setMessage(Component.literal(this.label + ": " + this.pixelValue() + (this.auto ? this.autoSuffix : "")));
    }

    @Override
    protected void applyValue() {
        if (this.silent) {
            return;
        }
        this.auto = false;
        this.onChange.accept(this.pixelValue());
    }
}
