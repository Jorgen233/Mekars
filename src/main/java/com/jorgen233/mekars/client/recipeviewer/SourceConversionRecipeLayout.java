package com.jorgen233.mekars.client.recipeviewer;

/**
 * 魔源提炼与物品转化为魔源配方页的版面坐标。
 */
public final class SourceConversionRecipeLayout {

    /** 类别尺寸：176×62，高度与 Mek 的化学氧化机配方页一致。 */
    public static final int WIDTH = 176;
    public static final int HEIGHT = 62;

    /** 输入槽（槽坐标 = 物品位置，槽底纹从 -1 开始画）。 */
    public static final int INPUT_X = 21;
    public static final int INPUT_Y = 24;

    /** 白色长箭头（{@code ProgressType.LARGE_RIGHT}，48×8，贴图三行：空 / 填充 / 警告填充）。 */
    public static final int ARROW_X = 64;
    public static final int ARROW_Y = 28;
    public static final int ARROW_WIDTH = 48;
    public static final int ARROW_HEIGHT = 8;

    /** 魔源表：元素 18×60，内腔 16×58（{@code GaugeType.STANDARD}）。 */
    public static final int GAUGE_X = 136;
    public static final int GAUGE_Y = 1;
    public static final int GAUGE_WIDTH = 16;
    public static final int GAUGE_HEIGHT = 58;

    /** 左下角「来源」文本的起点；62 高时魔源表占满右下角，文本只能放在左侧。 */
    public static final int ORIGIN_X = 5;
    public static final int ORIGIN_Y = HEIGHT - 10;
    public static final int TEXT_COLOR = 0x404040;

    private SourceConversionRecipeLayout() {
    }
}
