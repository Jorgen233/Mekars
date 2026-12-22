package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.client.SourceBarRenderer;
import com.jorgen233.mekars.client.SourceFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.ui.Element;

/**
 * Jade 面板里的魔源条适配器。
 *
 * <p>绘制逻辑全部委托给 {@link SourceBarRenderer}；本类只负责 Jade 元素尺寸与文本构造。
 * 条内文字为 {@code 当前量 / 上限 魔源}，数值统一走 {@link SourceFormat}（k / M / G，整数不补小数位），
 * 所以创造魔源罐那种 {@code Integer.MAX_VALUE} 的上限显示为 {@code 2.1G} 而不是一长串 k；
 * 余量夹在 {@code [0, 上限]} 内，上限至少为 1，避免除零和条溢出。</p>
 */
public class SourceJarBarElement extends Element {

    private static final String TEXT_KEY = "mekars.jade.source_bar";

    private final Component text;
    private final float ratio;

    public SourceJarBarElement(Component text, float ratio) {
        this.text = text;
        this.ratio = Mth.clamp(ratio, 0.0F, 1.0F);
    }

    /**
     * 按当前量 / 上限构造一条魔源条，条内文字附带「魔源」标签。
     */
    public static SourceJarBarElement of(int amount, int capacity) {
        int cap = Math.max(1, capacity);
        int value = Mth.clamp(amount, 0, cap);
        return new SourceJarBarElement(
                Component.translatable(TEXT_KEY, SourceFormat.of(value), SourceFormat.of(cap)),
                (float) value / cap);
    }

    @Override
    public Vec2 getSize() {
        return new Vec2(SourceBarRenderer.BAR_WIDTH, SourceBarRenderer.ELEMENT_HEIGHT);
    }

    public int getXSize() {
        return SourceBarRenderer.BAR_WIDTH;
    }

    @Override
    public void render(GuiGraphics graphics, float x, float y, float width, float height) {
        SourceBarRenderer.INSTANCE.render(graphics, x, y, text, ratio);
    }
}
