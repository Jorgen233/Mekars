package com.jorgen233.mekars.client.recipeviewer;

/**
 * 魔源附魔室配方页的版面坐标，与机器 GUI 同一套坐标。
 */
public final class SourceEnchantingRecipeLayout {

    public static final int WIDTH = 176;
    public static final int HEIGHT = 88;

    /** 左侧竖向魔源条。 */
    public static final int BAR_X = 7;
    public static final int BAR_Y = 20;
    public static final int BAR_WIDTH = 4;
    public static final int BAR_HEIGHT = 52;
    /** 左侧魔源槽（与灌注页同坐标、同黄色额外槽底）。 */
    public static final int SOURCE_SLOT_X = 17;
    public static final int SOURCE_SLOT_Y = 35;

    /** 右边缘竖向能量条。 */
    public static final int ENERGY_BAR_X = 164;
    public static final int ENERGY_BAR_Y = 16;

    /** 不可交互的电力槽：贴能量条左侧、与能量条垂直居中、间隔 2px。 */
    public static final int POWER_SLOT_X = ENERGY_BAR_X - 2 - RecipeViewerDrawables.SLOT_SIZE;
    public static final int POWER_SLOT_Y = ENERGY_BAR_Y + (BAR_HEIGHT - RecipeViewerDrawables.SLOT_SIZE) / 2;

    /** 基座：4 列 × 2 行，与机器界面同一套坐标（面板内居中）。 */
    public static final int[] PEDESTAL_XS = {53, 71, 89, 107};
    public static final int[] PEDESTAL_YS = {16, 34};

    /** 中心格（输入2，中心物品 / 催化剂）。 */
    public static final int REAGENT_X = 48;
    public static final int REAGENT_Y = 56;
    /** 产物。 */
    public static final int OUTPUT_X = 112;
    public static final int OUTPUT_Y = 56;

    /** Mek 的进度箭头：{@code ProgressType.RIGHT}，32×8，三行（空 / 填充 / 警告填充）。 */
    public static final int ARROW_X = 72;
    public static final int ARROW_Y = 61;
    public static final int ARROW_WIDTH = 32;
    public static final int ARROW_HEIGHT = 8;

    /** 右下角「来源」文本的基线。 */
    public static final int ORIGIN_Y = 78;
    public static final int TEXT_COLOR = 0x404040;
    /** 附魔说明用固定暗红，避免被附魔名自带的样式盖住。 */
    public static final int NOTE_COLOR = 0x961818;

    private SourceEnchantingRecipeLayout() {
    }
}
