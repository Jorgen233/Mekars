package com.jorgen233.mekars.sourcepipe;

import mekanism.api.tier.BaseTier;
import mekanism.api.tier.ITier;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源管道的四档数值。
 *
 * <p>管道数值不复用 Mek 机械管道的 {@code PipeTier}：基础档容量 1,000、每个 {@code PULL} 面每 tick 抽取 50，
 * 之后每档容量与抽速都翻倍。这样同档管道的速率始终低于 Ars 中转器，避免管道比中转器更快。</p>
 */
public enum SourcePipeTier implements ITier {

    BASIC(BaseTier.BASIC, 1_000, 50),
    ADVANCED(BaseTier.ADVANCED, 2_000, 100),
    ELITE(BaseTier.ELITE, 4_000, 200),
    ULTIMATE(BaseTier.ULTIMATE, 8_000, 400);

    private final BaseTier baseTier;
    private final int capacity;
    private final int pull;

    SourcePipeTier(BaseTier baseTier, int capacity, int pull) {
        this.baseTier = baseTier;
        this.capacity = capacity;
        this.pull = pull;
    }

    /** 注册名 / 资源名前缀：{@code basic} / {@code advanced} / {@code elite} / {@code ultimate}。 */
    public String id() {
        return this.baseTier.getLowerName();
    }

    /** 单根管道的魔源容量。 */
    public int capacity() {
        return this.capacity;
    }

    /** 每个 {@code PULL} 面每 tick 的抽取上限。 */
    public int pull() {
        return this.pull;
    }

    @Override
    public BaseTier getBaseTier() {
        return this.baseTier;
    }

    @Nullable
    public static SourcePipeTier fromBaseTier(@Nullable BaseTier baseTier) {
        for (SourcePipeTier tier : values()) {
            if (tier.baseTier == baseTier) {
                return tier;
            }
        }
        return null;
    }
}
