package com.jorgen233.mekars.machine.imbuement;

/**
 * 带基座槽的灌注机器。
 *
 * <p>基座格的数量由当前配方决定：配方要几个基座就只显示前几格，其余格子连悬停高亮一起消失，
 * 但容器里的槽位始终存在。界面侧统一通过本接口问「有多少格」「第 i 格在哪」，
 * 不关心是单方块机器还是工厂、也不关心面板多宽。</p>
 *
 * <p>坐标必须由机器自己给：单方块机器的基座行是固定坐标，工厂的基座行要随档位的面板宽度居中，
 * 两边算出来的位置不同。</p>
 */
public interface IImbuementPedestals extends IImbuementRecipeHolder {

    /** 基座槽上限。 */
    int PEDESTAL_MAX = 8;

    /** 当前配方需要的基座数量（0..{@link #PEDESTAL_MAX}）。 */
    int getPedestalCount();

    /** 第 {@code index} 个基座槽的界面 x 坐标。 */
    int pedestalX(int index);

    /** 第 {@code index} 个基座槽的界面 y 坐标。 */
    int pedestalY(int index);
}