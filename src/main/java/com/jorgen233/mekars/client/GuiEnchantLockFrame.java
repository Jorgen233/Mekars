package com.jorgen233.mekars.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * 单元锁定时的倒角框 + 「已锁定」标注（纯绘制，不参与命中判定）。
 *
 * <p>由屏幕在 {@code drawForegroundText} 里直接画，<b>不作为控件挂进 renderables</b>：
 * 一旦做成 {@code GuiElement}，它会把覆盖区域内的鼠标点击全部吃掉，槽位就点不动了。</p>
 *
 * <p>贴图是 9×9 的可切片最小单元（切角 3、边宽 1、内芯透明）：四角各取 4×4，四边按像素平铺，
 * 因此任意宽高都能画；工厂里各单元的框与单机同形，只是矩形不同。</p>
 */
public final class GuiEnchantLockFrame {

    /** 9×9 最小单元（GUI blit 不走 {@code textures/} 前缀，路径原样对应 {@code assets/mekars/gui/}）。 */
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekars", "gui/unit_frame.png");
    private static final int TEXTURE_SIZE = 9;
    /** 角块边长（含斜边那一像素）。 */
    private static final int CORNER = 4;
    /** 标注颜色。 */
    private static final int TEXT_COLOR = 0xFF961818;
    /** 边线颜色：与 {@code unit_frame.png} 里的 1px 线色一致（97, 97, 97）。 */
    private static final int LINE_COLOR = 0xFF616161;

    private GuiEnchantLockFrame() {
    }

    /**
     * 画一个单元的锁定框与标注。
     *
     * @param x 面板内相对坐标
     * @param y 面板内相对坐标
     * @param w 框宽（≥ 8）
     * @param h 框高（≥ 8）
     */
    public static void render(GuiGraphics guiGraphics, Font font, int x, int y, int w, int h) {
        drawNineSlice(guiGraphics, x, y, w, h);
        Component label = Component.translatable("mekars.enchant.locked");
        int labelWidth = font.width(label);
        guiGraphics.drawString(font, label, x + (w - labelWidth) / 2, y + h + 2, TEXT_COLOR, false);
    }

    /** 把 9×9 单元画到目标矩形：四角用贴图切片，四条边用 1px 直线填色。
     *
     * <p>边线不逐像素 blit（一个 96×74 的框要 300 多次绘制调用），改成四次 {@code fill}；
     * 填色与贴图里的线色一致，肉眼无差别。</p>
     */
    private static void drawNineSlice(GuiGraphics guiGraphics, int x, int y, int w, int h) {
        guiGraphics.blit(TEXTURE, x, y, 0.0F, 0.0F, CORNER, CORNER, TEXTURE_SIZE, TEXTURE_SIZE);
        guiGraphics.blit(TEXTURE, x + w - CORNER, y, 5.0F, 0.0F, CORNER, CORNER, TEXTURE_SIZE, TEXTURE_SIZE);
        guiGraphics.blit(TEXTURE, x, y + h - CORNER, 0.0F, 5.0F, CORNER, CORNER, TEXTURE_SIZE, TEXTURE_SIZE);
        guiGraphics.blit(TEXTURE, x + w - CORNER, y + h - CORNER, 5.0F, 5.0F, CORNER, CORNER,
                TEXTURE_SIZE, TEXTURE_SIZE);
        int right = x + w;
        int bottom = y + h;
        guiGraphics.fill(x + CORNER, y, right - CORNER, y + 1, LINE_COLOR);
        guiGraphics.fill(x + CORNER, bottom - 1, right - CORNER, bottom, LINE_COLOR);
        guiGraphics.fill(x, y + CORNER, x + 1, bottom - CORNER, LINE_COLOR);
        guiGraphics.fill(right - 1, y + CORNER, right, bottom - CORNER, LINE_COLOR);
    }
}