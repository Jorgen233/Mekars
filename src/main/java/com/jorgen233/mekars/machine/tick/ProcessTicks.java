package com.jorgen233.mekars.machine.tick;

import mekanism.api.Upgrade;
import mekanism.common.tile.interfaces.IUpgradeTile;
import mekanism.common.util.MekanismUtils;
import net.minecraft.util.Mth;

import java.util.function.BiConsumer;
import java.util.function.IntSupplier;

/**
 * 单次处理所需 tick 的缓存与换算（本模组所有带进度的机器共用）。
 *
 * <p>换算是**直接调 Mek 的 {@link MekanismUtils#getTicks}**，公式与 Mek 机器完全一致
 * （含 {@code maxUpgradeMultiplier} 配置与下限 1 tick），不自己抄一遍。</p>
 *
 * <p>只在速度卡数量或配置的基础耗时变化时才重算，并顺手把已推进的进度按比例换算：装卡不会把已经跑的时间抹掉，
 * 卸卡也不会。进度字段属于各机器（单进度或每槽数组），所以缩放动作通过回调交给机器自己做。</p>
 *
 * <p>用法：机器持有一个实例，<b>每 tick 开头</b>调 {@link #refresh}（配置改动也能立刻生效），
 * 进度显示读 {@link #get()}，容器同步的写回走 {@link #setSynced(int)}，
 * 拆装 / 读档 / 安装器升级后调 {@link #invalidate()} 让下一轮强制重算。</p>
 */
public final class ProcessTicks {

    /** 已装速度卡数量，{@code -1} 表示「还没算过」。 */
    private int appliedSpeedUpgrades = -1;
    /** 上次换算用的基础耗时，{@code -1} 表示「还没算过」。 */
    private int appliedBaseTicks = -1;
    /** 当前单次耗时；{@code 0} 表示尚未初始化。 */
    private int ticks;

    /**
     * @param baseTicks 初始基础耗时（未装速度卡时的 tick 数），至少按 1 处理
     */
    public ProcessTicks(int baseTicks) {
        this.ticks = Math.max(1, baseTicks);
    }

    /** 当前单次耗时（tick），至少为 1。 */
    public int get() {
        return Math.max(1, ticks);
    }

    /** 容器同步写回：客户端把服务端同步下来的耗时塞回来。 */
    public void setSynced(int value) {
        this.ticks = Math.max(1, value);
    }

    /** 让下一轮 {@link #refresh} 强制重算（拆装、读档、升级后调用）。 */
    public void invalidate() {
        this.appliedSpeedUpgrades = -1;
        this.appliedBaseTicks = -1;
    }

    /**
     * 按已装速度卡与配置的基础耗时重算单次耗时；两者都没变时什么都不做。
     *
     * @param tile    机器（取升级组件用）
     * @param baseTicks 基础耗时，每次调用都会重新读取，配置改动即时生效
     * @param onScale 耗时发生变化时的回调，参数为 {@code (旧 tick, 新 tick)}，由机器把进度按比例缩放
     */
    public void refresh(IUpgradeTile tile, IntSupplier baseTicks, BiConsumer<Integer, Integer> onScale) {
        int speed = tile.getComponent().getUpgrades(Upgrade.SPEED);
        int base = Math.max(1, baseTicks.getAsInt());
        if (speed == appliedSpeedUpgrades && base == appliedBaseTicks) {
            return;
        }
        appliedSpeedUpgrades = speed;
        appliedBaseTicks = base;
        int next = Math.max(1, MekanismUtils.getTicks(tile, base));
        int old = get();
        ticks = next;
        if (old != next) {
            onScale.accept(old, next);
        }
    }

    /** 把单个进度按耗时变化等比例缩放，结果落在 {@code [0, newTicks - 1]}。 */
    public static int scaleProgress(int progress, int oldTicks, int newTicks) {
        double done = oldTicks <= 0 ? 0.0D : progress / (double) oldTicks;
        return Mth.clamp((int) Math.round(done * newTicks), 0, newTicks - 1);
    }

    /** 把整组进度按耗时变化等比例缩放。 */
    public static void scaleProgress(int[] progress, int oldTicks, int newTicks) {
        for (int i = 0; i < progress.length; i++) {
            progress[i] = scaleProgress(progress[i], oldTicks, newTicks);
        }
    }
}