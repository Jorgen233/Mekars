package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.client.SourceFormat;
import mekanism.client.gui.GuiUtils;
import mekanism.client.gui.GuiUtils.TilingDirection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.ui.Element;

/**
 * Jade 面板里的魔源条元素。
 *
 * <p>尺寸与 Mek 自己的 Jade FE 条一致：100×15，其中条体 13 高，上下各留 1 像素；
 * 1 像素纯黑边框，条内透明（与 Jade 流体条一样只靠贴图本身），按比例平铺 Ars 的
 * {@code mana_still} 流动贴图；文字为纯白、无阴影、左对齐。</p>
 */
public class SourceJarBarElement extends Element {

    private static final int BAR_WIDTH = 100;
    private static final int BAR_HEIGHT = 13;
    private static final int ELEMENT_HEIGHT = BAR_HEIGHT + 2;

    private static final int BORDER_COLOR = 0xFF000000;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final ResourceLocation MANA_STILL =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");

    private final Component text;
    private final float ratio;

    public SourceJarBarElement(Component text, float ratio) {
        this.text = text;
        this.ratio = Mth.clamp(ratio, 0.0F, 1.0F);
    }

    /**
     * 按当前量 / 上限构造一条魔源条。
     *
     * <p>数值统一走 {@link SourceFormat}（k / M / G，整数不补小数位），所以创造魔源罐那种
     * {@code Integer.MAX_VALUE} 的上限显示为 {@code 2.1G} 而不是一长串 k；余量夹在
     * {@code [0, 上限]} 内，上限至少为 1，避免除零和条溢出。</p>
     */
    public static SourceJarBarElement of(int amount, int capacity) {
        int cap = Math.max(1, capacity);
        int value = Mth.clamp(amount, 0, cap);
        return new SourceJarBarElement(
                Component.literal(SourceFormat.of(value) + " / " + SourceFormat.of(cap)),
                (float) value / cap);
    }

    @Override
    public Vec2 getSize() {
        return new Vec2(BAR_WIDTH, ELEMENT_HEIGHT);
    }

    @Override
    public void render(GuiGraphics graphics, float x, float y, float width, float height) {
        int left = Mth.floor(x);
        int top = Mth.floor(y) + 1;
        int right = left + BAR_WIDTH;
        int bottom = top + BAR_HEIGHT;

        // 1 像素纯黑边框；条内不画背景板
        graphics.fill(left, top, right, top + 1, BORDER_COLOR);
        graphics.fill(left, bottom - 1, right, bottom, BORDER_COLOR);
        graphics.fill(left, top, left + 1, bottom, BORDER_COLOR);
        graphics.fill(right - 1, top, right, bottom, BORDER_COLOR);

        // 按进度平铺 mana_still；GuiUtils.drawTiledSprite 的 y 是被填区域的底边（见 Mekanism 踩坑记录）
        int fillWidth = Math.round((BAR_WIDTH - 2) * ratio);
        if (fillWidth > 0) {
            TextureAtlasSprite sprite = Minecraft.getInstance()
                    .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                    .apply(MANA_STILL);
            GuiUtils.drawTiledSprite(graphics, left + 1, bottom - 1, 0, fillWidth, BAR_HEIGHT - 2,
                    sprite, 16, 16, 0, TilingDirection.DOWN_RIGHT);
        }

        // 与 Mek FE 条相同的文字位置：条内左上，纯白、无阴影
        graphics.drawString(Minecraft.getInstance().font, text, left + 4, top + 3, TEXT_COLOR, false);
    }
}