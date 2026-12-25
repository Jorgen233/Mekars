package com.jorgen233.mekars.client.recipeviewer;

import com.jorgen233.mekars.client.source.SourceFormat;
import com.jorgen233.mekars.client.source.SourceVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

import java.math.BigInteger;

/**
 * 配方查看器各配方页共用的贴图引用、进度箭头与悬停数字格式。
 */
public final class RecipeViewerDrawables {

    public static final int SLOT_SIZE = 18;
    public static final int SLOT_OFFSET = -1;
    public static final long ARROW_CYCLE_MS = 1000L;

    public static final ResourceLocation ARROW_RIGHT = mekanism("gui/progress/right.png");
    public static final ResourceLocation ARROW_LARGE_RIGHT = mekanism("gui/progress/large_right.png");
    public static final ResourceLocation BAR_BASE = mekanism("gui/bar/base.png");
    public static final ResourceLocation ENERGY_FILL = mekanism("gui/bar/vertical_power.png");
    public static final ResourceLocation SLOT_INPUT = mekanism("gui/slot/input.png");
    public static final ResourceLocation SLOT_OUTPUT = mekanism("gui/slot/output.png");
    public static final ResourceLocation SLOT_INPUT_2 = mekanism("gui/slot/input_2.png");
    public static final ResourceLocation SLOT_EXTRA = mekanism("gui/slot/extra.png");
    public static final ResourceLocation SLOT_NORMAL = mekanism("gui/slot/normal.png");
    public static final ResourceLocation SLOT_POWER = mekanism("gui/slot/power.png");
    public static final ResourceLocation SLOT_OVERLAY_POWER = mekanism("gui/slot/overlay_power.png");

    private static ResourceLocation mekanism(String path) {
        return ResourceLocation.fromNamespaceAndPath("mekanism", path);
    }

    /** 取方块图集里的魔源流动贴图；每次查询而不是跨帧缓存，资源重载后不会留下旧 sprite。 */
    public static TextureAtlasSprite manaSprite() {
        return Minecraft.getInstance()
                .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                .apply(SourceVisuals.MANA_STILL);
    }

    /** 画三行贴图的进度箭头：空箭头底 → 按进度填充。 */
    public static void drawArrow(GuiGraphics graphics, ResourceLocation texture, int x, int y,
                                 int width, int height, float progress) {
        graphics.blit(texture, x, y, 0.0F, 0.0F, width, height, width, height * 3);
        int filled = (int) (progress * width);
        if (filled > 0) {
            graphics.blit(texture, x, y, 0.0F, (float) height,
                    filled, height, width, height * 3);
        }
    }

    /** 1 秒走满一圈的箭头进度。 */
    public static float cycleProgress() {
        return (System.currentTimeMillis() % ARROW_CYCLE_MS) / (float) ARROW_CYCLE_MS;
    }

    public static boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    /** 悬停数值：默认缩写，按住 SHIFT 显示精确整数。 */
    public static String tooltipNumber(int value) {
        return Screen.hasShiftDown() ? Integer.toString(value) : SourceFormat.of(value);
    }

    public static String tooltipNumber(BigInteger value) {
        return Screen.hasShiftDown() ? value.toString() : SourceFormat.of(value);
    }

    private RecipeViewerDrawables() {
    }
}
