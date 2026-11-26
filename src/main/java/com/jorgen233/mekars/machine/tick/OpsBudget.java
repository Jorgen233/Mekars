package com.jorgen233.mekars.machine.tick;

import mekanism.common.tile.interfaces.IUpgradeTile;
import mekanism.common.util.MekanismUtils;
import net.minecraft.util.Mth;

/**
 * 亚刻（sub-tick）的工作量预算。
 *
 * <p>Mek 用 {@code getOperationsPerTick} 表达「速度卡叠到单次耗时不足 1 tick 之后，每 tick 该做几次」。
 * 本模组不复用 Mek 的配方循环，所以要自己把这份额度发货出去，并处理两件事：</p>
 *
 * <ul>
 *   <li><b>顺延</b>：这一 tick 因为缺电 / 缺魔源 / 输出没位置没干完的额度，留到下一 tick 接着用，
 *       不会凭空蒸发；</li>
 *   <li><b>封顶</b>：顺延量本身也受 {@code drygmyMaxOpsPerTick} 限制，停机久了不会攒出一波爆发。</li>
 * </ul>
 *
 * <p>额度单位是「一个 tick 的工作量」：推进 {@code processTicks} 个单位正好完成一次结算，
 * 与未亚刻时「每 tick 推进 1 格」的计费口径一致。</p>
 */
public final class OpsBudget {

    /** 单次最多欠多少额度。 */
    private int cap;
    /** 上一 tick 顺延下来的额度。 */
    private int pending;

    public OpsBudget(int cap) {
        this.cap = Math.max(1, cap);
    }

    /** 配置重载后跟上新的上限。 */
    public void setCap(int cap) {
        this.cap = Math.max(1, cap);
        pending = Math.min(pending, this.cap);
    }

    /** 当前顺延中的额度（存档 / 升级数据用）。 */
    public int pending() {
        return pending;
    }

    /** 直接写回顺延额度（读档 / 安装器升级用），自动夹到上限内。 */
    public void setPending(int value) {
        pending = Mth.clamp(value, 0, cap);
    }

    /** 机器停机（没罐、红石关）时清空，避免下次开机先白跑一波。 */
    public void reset() {
        pending = 0;
    }

    /**
     * 取本 tick 可用额度：Mek 的亚刻换算 + 上一 tick 的顺延，封顶 {@code cap}。
     *
     * @param tile      机器（读速度卡数量）
     * @param baseTicks 单次结算的基础耗时
     * @return 本 tick 最多可推进的单位数（≥ 1）
     */
    public int take(IUpgradeTile tile, int baseTicks) {
        int ops = MekanismUtils.getOperationsPerTick(tile, Math.max(1, baseTicks), 1);
        int total = Math.min(ops + pending, cap);
        pending = 0;
        return total;
    }

    /** 没用完的额度顺延到下一 tick（自动夹到上限内）。 */
    public void carry(int leftover) {
        pending = Mth.clamp(leftover, 0, cap);
    }
}