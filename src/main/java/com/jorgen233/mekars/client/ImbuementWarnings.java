package com.jorgen233.mekars.client;

import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;

import java.util.function.BooleanSupplier;

/**
 * 红石控制条件的界面侧判定。
 *
 * <p>Mek 原本把「红石条件未满足」拆成三条警告挂在通用警告页签上；本模组的界面把那个页签让给
 * 「选择配方」了，所以由这里给出同样的判定，交给 {@link GuiImbuementWarnings} 一起显示。</p>
 */
final class ImbuementWarnings {

    private ImbuementWarnings() {
    }

    /**
     * 当前是否处于「红石条件未满足」的状态。
     *
     * <p>判据与 Mek 一致：{@code isRedstoneActivated()} 表示「红石条件已满足、机器可以运行」，
     * 它对关闭 / 高电平 / 低电平 / 脉冲分别给出 true / 有信号 / 无信号 / 上升沿。
     * 所以警告 = 控制不是「关闭」且条件未满足；控制模式每帧重新读取，改模式立刻生效。</p>
     */
    static BooleanSupplier redstoneBlocked(TileEntityMekanism tile) {
        return () -> tile.getControlType() != RedstoneControl.DISABLED && !tile.isRedstoneActivated();
    }
}