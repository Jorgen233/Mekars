package com.jorgen233.mekars.machine.source;

/**
 * 魔源罐与机器之间每 tick 的搬运额度。
 *
 * <p>每台机器各持有一个实例；{@code gameTime} 变化时清零本 tick 用量，
 * 未用完的额度不顺延到下一 tick。</p>
 */
public final class SourceJarTransferBudget {

    /** 每 tick 最多搬运的魔源量：20 TPS 下为 20000/秒。 */
    public static final int PER_TICK = 1000;

    /** 上次结算的游戏时间。 */
    private long lastGameTime = Long.MIN_VALUE;
    /** 本 tick 已搬运的魔源量。 */
    private int used;

    /**
     * 从本 tick 的剩余额度里放行一次搬运。
     *
     * @param requested 本次想搬运的量
     * @param gameTime  当前游戏时间
     * @return 实际允许搬运的量；本 tick 额度用完时为 0
     */
    public int take(int requested, long gameTime) {
        if (gameTime != lastGameTime) {
            lastGameTime = gameTime;
            used = 0;
        }
        int remaining = Math.max(0, PER_TICK - used);
        int moved = Math.min(Math.max(0, requested), remaining);
        used += moved;
        return moved;
    }
}
