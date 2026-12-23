package com.jorgen233.mekars.sourcepipe;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.util.SaturatedMath;
import com.jorgen233.mekars.util.TierLookup;
import mekanism.api.tier.BaseTier;
import mekanism.api.tier.ITier;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源管道的四档数值。
 *
 * <p>基础档的容量与每 tick 抽取速率来自配置，之后每档都翻倍。管道数值不复用 Mek 机械管道的
 * {@code PipeTier}：默认基础档容量 1,000、每个 {@code PULL} 面每 tick 抽取 50，同档管道的速率
 * 始终低于 Ars 中转器，避免管道比中转器更快。</p>
 */
public enum SourcePipeTier implements ITier {

    BASIC(BaseTier.BASIC),
    ADVANCED(BaseTier.ADVANCED),
    ELITE(BaseTier.ELITE),
    ULTIMATE(BaseTier.ULTIMATE);

    private final BaseTier baseTier;

    SourcePipeTier(BaseTier baseTier) {
        this.baseTier = baseTier;
    }

    /** 注册名 / 资源名前缀：{@code basic} / {@code advanced} / {@code elite} / {@code ultimate}。 */
    public String id() {
        return this.baseTier.getLowerName();
    }

    /** 单根管道的魔源容量。 */
    public int capacity() {
        return SaturatedMath.saturatedShift(Config.basicSourcePipeCapacity, ordinal());
    }

    /** 每个 {@code PULL} 面每 tick 的抽取上限。 */
    public int pull() {
        return SaturatedMath.saturatedShift(Config.basicSourcePipeTransferRate, ordinal());
    }

    @Override
    public BaseTier getBaseTier() {
        return this.baseTier;
    }

    @Nullable
    public static SourcePipeTier fromBaseTier(@Nullable BaseTier baseTier) {
        return TierLookup.fromBaseTier(SourcePipeTier.class, baseTier);
    }
}
