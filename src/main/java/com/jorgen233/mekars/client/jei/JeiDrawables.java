package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.client.source.SourceFormat;
import com.jorgen233.mekars.client.source.SourceVisuals;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

import java.math.BigInteger;

/**
 * JEI 三个配方页共用的贴图引用、槽底绘制、进度箭头与悬停数字格式。
 */
final class JeiDrawables {

    static final int SLOT_SIZE = 18;
    static final int SLOT_OFFSET = -1;
    static final long ARROW_CYCLE_MS = 1000L;

    static final ResourceLocation ARROW_RIGHT = mekanism("gui/progress/right.png");
    static final ResourceLocation ARROW_LARGE_RIGHT = mekanism("gui/progress/large_right.png");
    static final ResourceLocation BAR_BASE = mekanism("gui/bar/base.png");
    static final ResourceLocation ENERGY_FILL = mekanism("gui/bar/vertical_power.png");
    static final ResourceLocation SLOT_INPUT = mekanism("gui/slot/input.png");
    static final ResourceLocation SLOT_OUTPUT = mekanism("gui/slot/output.png");
    static final ResourceLocation SLOT_INPUT_2 = mekanism("gui/slot/input_2.png");
    static final ResourceLocation SLOT_EXTRA = mekanism("gui/slot/extra.png");
    static final ResourceLocation SLOT_NORMAL = mekanism("gui/slot/normal.png");
    static final ResourceLocation SLOT_POWER = mekanism("gui/slot/power.png");
    static final ResourceLocation SLOT_OVERLAY_POWER = mekanism("gui/slot/overlay_power.png");

    private static ResourceLocation mekanism(String path) {
        return ResourceLocation.fromNamespaceAndPath("mekanism", path);
    }

    /**
     * 取一张 18×18 的 Mek 槽贴图。
     *
     * <p>必须显式声明贴图尺寸：JEI 的 {@code createDrawable} 默认按 256×256 的图集算 UV，
     * 用在小图上只会采到左上角几个像素，拉伸后整格都变成描边色。</p>
     */
    static IDrawable slot(IGuiHelper helper, ResourceLocation texture) {
        return helper.drawableBuilder(texture, 0, 0, SLOT_SIZE, SLOT_SIZE)
                .setTextureSize(SLOT_SIZE, SLOT_SIZE)
                .build();
    }

    /** 取方块图集里的魔源流动贴图；每次查询而不是跨帧缓存，资源重载后不会留下旧 sprite。 */
    static TextureAtlasSprite manaSprite() {
        return Minecraft.getInstance()
                .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                .apply(SourceVisuals.MANA_STILL);
    }

    /** 画三行贴图的进度箭头：空箭头底 → 按进度填充。 */
    static void drawArrow(GuiGraphics graphics, ResourceLocation texture, int x, int y,
                          int width, int height, float progress) {
        graphics.blit(texture, x, y, 0.0F, 0.0F, width, height, width, height * 3);
        int filled = (int) (progress * width);
        if (filled > 0) {
            graphics.blit(texture, x, y, 0.0F, (float) height,
                    filled, height, width, height * 3);
        }
    }

    /** 1 秒走满一圈的箭头进度。 */
    static float cycleProgress() {
        return (System.currentTimeMillis() % ARROW_CYCLE_MS) / (float) ARROW_CYCLE_MS;
    }

    static boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    /** 悬停数值：默认缩写，按住 SHIFT 显示精确整数。 */
    static String tooltipNumber(int value) {
        return Screen.hasShiftDown() ? Integer.toString(value) : SourceFormat.of(value);
    }

    static String tooltipNumber(BigInteger value) {
        return Screen.hasShiftDown() ? value.toString() : SourceFormat.of(value);
    }

    private JeiDrawables() {
    }
}
