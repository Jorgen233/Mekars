package com.jorgen233.mekars.client.recipeviewer;

import mekanism.client.gui.GuiUtils;
import mekanism.client.gui.GuiUtils.TilingDirection;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * 配方查看器各配方页共用的 Mek 风格绘制：条框、魔源填充、能量填充、魔源表与电力槽。
 */
public final class RecipeViewerRender {

    /** 蓝框魔源表的底纹（9 宫格，边宽 2）。 */
    private static final ResourceLocation GAUGE_FRAME =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/gauge/blue.png");
    /** 带刻度的魔源表表盘（压在内容物之上）。 */
    private static final ResourceLocation GAUGE_OVERLAY =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/gauge/standard.png");

    /** Mek 的条底纹：9 宫格拉伸，长宽各留 1px 给内侧内容。x、y、width、height 都是外框尺寸。 */
    public static void drawBarFrame(GuiGraphics graphics, int x, int y, int width, int height) {
        GuiUtils.renderExtendedTexture(graphics, RecipeViewerDrawables.BAR_BASE, 2, 2, x, y, width, height);
    }

    /** 魔源条：外框 + 内部满格魔源贴图。x、y、width、height 为外框尺寸。 */
    public static void drawManaBar(GuiGraphics graphics, int x, int y, int width, int height) {
        drawBarFrame(graphics, x, y, width, height);
        drawMana(graphics, x + 1, y + 1, width - 2, height - 2);
    }

    /** 能量条：外框 + 内部满格 FE 绿纹理。x、y、width、height 为外框尺寸。 */
    public static void drawEnergyBar(GuiGraphics graphics, int x, int y, int width, int height) {
        drawBarFrame(graphics, x, y, width, height);
        int innerWidth = width - 2;
        int innerHeight = height - 2;
        graphics.blit(RecipeViewerDrawables.ENERGY_FILL, x + 1, y + 1, 0, 0,
                innerWidth, innerHeight, innerWidth, innerHeight);
    }

    /**
     * 把魔源贴图平铺进条的内部（满格）。
     *
     * <p>{@code GuiUtils.drawTiledSprite} 是**从 y 起点向上**铺的，所以起点要给条的底边，
     * 否则整块贴图会跑到条的正上方去。</p>
     */
    public static void drawMana(GuiGraphics graphics, int x, int y, int width, int height) {
        GuiUtils.drawTiledSprite(graphics, x, y + height, 0, width, height,
                RecipeViewerDrawables.manaSprite(), 16, 16, 0, TilingDirection.UP_RIGHT);
    }

    /** 魔源表：蓝框底纹 → 魔源贴图平铺 → 带刻度的表盘。width、height 为内腔尺寸。 */
    public static void drawGauge(GuiGraphics graphics, int x, int y, int width, int height) {
        GuiUtils.renderExtendedTexture(graphics, GAUGE_FRAME, 2, 2, x, y, width + 2, height + 2);
        drawMana(graphics, x + 1, y + 1, width, height);
        graphics.blit(GAUGE_OVERLAY, x + 1, y + 1, 0.0F, 0.0F,
                width, height, width, height);
    }

    /** 不可交互的电力槽：绿框 + Mek 的闪电叠层。x、y 为槽框左上角。 */
    public static void drawPowerSlot(GuiGraphics graphics, int x, int y) {
        int size = RecipeViewerDrawables.SLOT_SIZE;
        graphics.blit(RecipeViewerDrawables.SLOT_POWER, x, y, 0.0F, 0.0F, size, size, size, size);
        graphics.blit(RecipeViewerDrawables.SLOT_OVERLAY_POWER, x, y, 0.0F, 0.0F, size, size, size, size);
    }

    private RecipeViewerRender() {
    }
}
