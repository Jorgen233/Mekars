package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.client.source.SourceBarRenderer;
import com.jorgen233.mekars.client.source.SourceFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.ui.Element;

/**
 * Jade 面板里的魔源条适配器。
 *
 * <p>绘制逻辑全部委托给 {@link SourceBarRenderer}；本类只负责 Jade 元素尺寸与文本构造。
 * 条内文字普通状态为 {@code 当前量 / 上限 魔源}，走 {@link SourceFormat}（k / M / G，整数不补小数位）；
 * Jade 显示详情状态只显示当前量的完整整数，不带上限；余量夹在 {@code [0, 上限]} 内，
 * 上限至少为 1，避免除零和条溢出。</p>
 */
public class SourceJarBarElement extends Element {

    private static final String TEXT_KEY = "mekars.jade.source_bar";
    private static final String DETAIL_TEXT_KEY = "mekars.jade.source_bar_detail";

    private final Component text;
    private final float ratio;

    public SourceJarBarElement(Component text, float ratio) {
        this.text = text;
        this.ratio = Mth.clamp(ratio, 0.0F, 1.0F);
    }

    /** 按当前量 / 上限构造一条缩写魔源条。 */
    public static SourceJarBarElement of(int amount, int capacity) {
        return of(amount, capacity, false);
    }

    /**
     * 按当前量 / 上限构造一条魔源条，条内文字附带「魔源」标签。
     *
     * @param detailed {@code true} = 只显示当前量的完整整数（不显示上限）；{@code false} = 按 k / M / G 缩写
     */
    public static SourceJarBarElement of(int amount, int capacity, boolean detailed) {
        int cap = Math.max(1, capacity);
        int value = Mth.clamp(amount, 0, cap);
        Component content = detailed
                ? Component.translatable(DETAIL_TEXT_KEY, Integer.toString(value))
                : Component.translatable(TEXT_KEY, SourceFormat.of(value), SourceFormat.of(cap));
        return new SourceJarBarElement(content, (float) value / cap);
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
