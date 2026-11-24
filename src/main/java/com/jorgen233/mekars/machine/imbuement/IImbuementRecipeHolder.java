package com.jorgen233.mekars.machine.imbuement;

import net.minecraft.core.BlockPos;

/**
 * 「按配方作业的灌注机器」对外暴露的配方选择状态。
 *
 * <p>单方块灌注机与灌注工厂都实现本接口，选择配方的页签与悬浮窗只依赖这三个方法，
 * 因此弹窗、配方格与选择包可以两处共用，互不依赖具体的方块实体类型。</p>
 *
 * <p>三个值都在服务端计算、由容器追踪器同步到客户端：</p>
 * <ul>
 *   <li>{@link #getSelectedIndex()} 与 {@link #getCatalogGeneration()} 一起用于判定「选中位置还对得上当前配方列表」；</li>
 *   <li>{@link #getBlockPos()} 用于把选择结果发回正确的机器。</li>
 * </ul>
 */
public interface IImbuementRecipeHolder {

    /** 机器方块坐标（选择配方的数据包按它定位机器）。 */
    BlockPos getBlockPos();

    /** 选中配方在服务端排序列表中的下标；-1 = 未选择。 */
    int getSelectedIndex();

    /** 配方列表代际；与客户端列表代际不一致时界面不画产物图标。 */
    int getCatalogGeneration();
}