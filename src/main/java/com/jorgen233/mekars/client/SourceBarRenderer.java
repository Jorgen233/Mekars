package com.jorgen233.mekars.client;

import mekanism.client.gui.GuiUtils;
import mekanism.client.gui.GuiUtils.TilingDirection;
import mekanism.client.render.IFancyFontRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 魔源条的公共绘制：100×15 的横向条，条体 13 高，1 像素纯黑边框、透明底、
 * 按比例平铺 Ars 的 {@code mana_still}，纯白无阴影文字，超出宽度时横向滚动。
 *
 * <p>不依赖 Jade，Jade 面板只通过自己的元素适配器调用这里；绘制规格只需改这一处。</p>
 */
public final class SourceBarRenderer implements IFancyFontRenderer {

    public static final SourceBarRenderer INSTANCE = new SourceBarRenderer();

    public static final int BAR_WIDTH = 100;
    public static final int BAR_HEIGHT = 13;
    public static final int ELEMENT_HEIGHT = BAR_HEIGHT + 2;

    private static final int BORDER_COLOR = 0xFF000000;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final ResourceLocation MANA_STILL =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");

    private SourceBarRenderer() {
    }

    @Override
    public int getXSize() {
        return BAR_WIDTH;
    }

    /** 按给定比例和文本画一条魔源条，左上角为 {@code (x, y)}。 */
    public void render(GuiGraphics graphics, float x, float y, Component text, float ratio) {
        float clampedRatio = Mth.clamp(ratio, 0.0F, 1.0F);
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
        int fillWidth = Math.round((BAR_WIDTH - 2) * clampedRatio);
        if (fillWidth > 0) {
            TextureAtlasSprite sprite = Minecraft.getInstance()
                    .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                    .apply(MANA_STILL);
            GuiUtils.drawTiledSprite(graphics, left + 1, bottom - 1, 0, fillWidth, BAR_HEIGHT - 2,
                    sprite, 16, 16, 0, TilingDirection.DOWN_RIGHT);
        }

        // 与 Mek FE 条相同的位置和绘制方式：纯白、无阴影，超出宽度时横向滚动
        drawScrollingString(graphics, text, left, top + 3,
                IFancyFontRenderer.TextAlignment.LEFT, TEXT_COLOR, 4, false);
    }
}
