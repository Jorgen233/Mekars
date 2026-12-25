package com.jorgen233.mekars.client.recipeviewer;

/**
 * 魔源灌注配方页的版面坐标，与机器 GUI 同一套坐标。
 */
public final class ImbuementRecipeLayout {

    /** 176 宽的主行 + 基座行，高 94。 */
    public static final int WIDTH = 176;
    public static final int HEIGHT = 94;

    public static final int BAR_X = 7;
    public static final int BAR_Y = 15;
    public static final int BAR_WIDTH = 4;
    public static final int BAR_HEIGHT = 52;
    public static final int ENERGY_BAR_X = 164;

    public static final int SOURCE_SLOT_X = 17;
    public static final int POWER_SLOT_X = 143;
    public static final int SLOT_Y = 35;

    public static final int INPUT_X = 51;
    public static final int OUTPUT_X = 109;
    public static final int IO_Y = 43;

    /** Mek 的进度箭头：{@code ProgressType.RIGHT}，32×8，贴图三行（空 / 填充 / 警告填充）。 */
    public static final int ARROW_X = 72;
    public static final int ARROW_Y = 47;
    public static final int ARROW_WIDTH = 32;
    public static final int ARROW_HEIGHT = 8;

    /** 基座行：与机器 GUI 的基座行同坐标（首格 9、步长 20）。 */
    public static final int PEDESTAL_X = 9;
    public static final int PEDESTAL_Y = 72;
    public static final int PEDESTAL_STEP = 20;

    private ImbuementRecipeLayout() {
    }
}
