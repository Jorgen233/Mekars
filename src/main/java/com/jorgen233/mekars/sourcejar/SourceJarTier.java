package com.jorgen233.mekars.sourcejar;

import com.hollingsworth.arsnouveau.common.block.tile.SourceJarTile;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.util.ItemCapacity;
import com.jorgen233.mekars.util.LazyIntProbe;
import com.jorgen233.mekars.util.SaturatedMath;
import com.jorgen233.mekars.util.TierLookup;
import mekanism.api.tier.BaseTier;
import mekanism.api.tier.ITier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * 四档 Mek 魔源罐的等级定义。
 *
 * <p>容量不是写死的常量，而是按 Ars 源罐的<b>实际</b>容量推导：每档乘配置倍率
 * （{@code sourceJarCapacityMultiplier}，默认 4，即基础档是 Ars 的 4 倍，之后每档再乘 4）。
 * Ars 把容量硬编码在 {@code SourceJarTile#createDefaultStorage()} 里（5.13.5 没有配置项），
 * 所以这里在首次需要容量时构造一个 Ars 的 {@link SourceJarTile} 探针，直接读它的
 * {@code SourceStorage#getSourceCapacity()}：整合包用 mixin 改 Ars 容量、或未来 Ars 改成配置项时，
 * 四档会自动跟随。探针不接触世界、不注册能力，构造只做方块状态校验，因此开销是一次性的。</p>
 *
 * <p>调用时机：所有容量查询都必须发生在注册完成之后（方块实体创建、tooltip、物品模型谓词、
 * 配方组装、罐槽灌装、JEI 展示）。注册阶段与静态初始化阶段不得调用 {@link #capacity()}，
 * 否则 Ars 的注册表可能还没就绪。</p>
 */
public enum SourceJarTier implements ITier {

    /** 基础魔源罐：Ars 源罐的配置倍率（默认 4 倍）。 */
    BASIC("basic_source_jar", BaseTier.BASIC),
    /** 高级魔源罐：基础的配置倍率（默认 4 倍）。 */
    ADVANCED("advanced_source_jar", BaseTier.ADVANCED),
    /** 精英魔源罐：高级的配置倍率（默认 4 倍）。 */
    ELITE("elite_source_jar", BaseTier.ELITE),
    /** 终极魔源罐：精英的配置倍率（默认 4 倍）。 */
    ULTIMATE("ultimate_source_jar", BaseTier.ULTIMATE);

    /** 探针失败时的回退容量（Ars 5.13.5 的默认值）。 */
    public static final int FALLBACK_ARS_CAPACITY = 10_000;

    /** Ars 源罐容量的惰性探针。 */
    private static final LazyIntProbe ARS_CAPACITY = new LazyIntProbe(
            "Ars 源罐容量",
            FALLBACK_ARS_CAPACITY,
            () -> new SourceJarTile(BlockPos.ZERO, BlockRegistry.SOURCE_JAR.defaultBlockState())
                    .getSourceStorage().getSourceCapacity(),
            base -> "Ars 源罐基准容量 = " + base + "，四档魔源罐容量 = "
                    + capacityFromBase(base, BASIC) + "/"
                    + capacityFromBase(base, ADVANCED) + "/"
                    + capacityFromBase(base, ELITE) + "/"
                    + capacityFromBase(base, ULTIMATE));

    private final String id;
    private final BaseTier baseTier;

    SourceJarTier(String id, BaseTier baseTier) {
        this.id = id;
        this.baseTier = baseTier;
    }

    /** 方块 / 物品的注册名（资源路径）。 */
    public String id() {
        return id;
    }

    @Override
    public BaseTier getBaseTier() {
        return baseTier;
    }

    /** 本档容量：Ars 实际容量 × 配置倍率^(等级序号 + 1)。 */
    public int capacity() {
        return capacityFromBase(arsJarCapacity(), this);
    }

    private static int capacityFromBase(int base, SourceJarTier tier) {
        int capacity = base;
        for (int i = 0; i <= tier.ordinal(); i++) {
            capacity = SaturatedMath.saturatedScale(capacity, Config.sourceJarCapacityMultiplier);
        }
        return capacity;
    }

    @Nullable
    public static SourceJarTier fromBaseTier(@Nullable BaseTier baseTier) {
        return TierLookup.fromBaseTier(SourceJarTier.class, baseTier);
    }

    /**
     * 物品的容量。
     *
     * <p>本模组的四档罐按等级返回；其余物品（Ars 原版罐、其他模组复用
     * {@code ars_nouveau:block_fill_contents} 组件的罐子）回退到 Ars 的实际容量——
     * 这也是「罐槽灌装」对未知容器的保守上限。</p>
     */
    public static int capacityOf(ItemStack stack) {
        return ItemCapacity.capacityOf(stack, MekarsSourceJarItem.class,
                item -> item.tier().capacity(),
                SourceJarTier::arsJarCapacity);
    }

    /**
     * Ars 源罐的实际容量，惰性探测并缓存。
     *
     * <p>探针只用 Ars 自己的方块默认状态；{@link SourceJarTile} 的构造不会访问 level，
     * {@code getSourceStorage()} 只在 level 非空时才通知能力失效，因此这里是纯读取。</p>
     */
    public static int arsJarCapacity() {
        return ARS_CAPACITY.get();
    }
}
