package com.jorgen233.mekars.client.warning;

import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import org.jetbrains.annotations.NotNull;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 条/表上黄黑警示条所用的警告类型。
 *
 * <p>Mek 的 {@link WarningType} 是封闭枚举，没有「缺魔源」这一项，而条上的警示条只认
 * {@code warning(WarningType, BooleanSupplier)} 这一种挂法。本模组所有界面都吞掉了 Mek 的警告页签、
 * 换上自己的 {@code GuiXxxWarnings}，而那些 tracker 的 {@code trackWarning} 会忽略类型、文案自己给，
 * 所以这里借用的类型只起签名占位作用，不会决定玩家看到的文字。</p>
 *
 * <p>真正的判定条件来自各机器同步过来的状态位（缺电 / 缺魔源 / 输出满），见 {@link #flag}。</p>
 */
public final class MachineWarnings {

    /** 条上警示条统一使用的类型（见类注释：本模组不会用它生成文案）。 */
    public static final WarningType STRIPE = WarningType.NOT_ENOUGH_ENERGY;

    /** 把机器的状态位转成条所需的判定条件：某位为 1 即报警。 */
    public static BooleanSupplier flag(@NotNull IntSupplier flags, int mask) {
        return () -> (flags.getAsInt() & mask) != 0;
    }

    /**
     * 当前是否处于「红石条件未满足」的状态。
     *
     * <p>判据与 Mek 一致：{@code isRedstoneActivated()} 表示「红石条件已满足、机器可以运行」，
     * 对关闭 / 高电平 / 低电平 / 脉冲分别给出 true / 有信号 / 无信号 / 上升沿。
     * 所以警告 = 控制不是「关闭」且条件未满足；控制模式每帧重新读取，改模式立刻生效。</p>
     */
    public static BooleanSupplier redstoneBlocked(@NotNull TileEntityMekanism tile) {
        return () -> tile.getControlType() != RedstoneControl.DISABLED && !tile.isRedstoneActivated();
    }

    private MachineWarnings() {
    }
}