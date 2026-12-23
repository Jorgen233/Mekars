package com.jorgen233.mekars.registry;

import mekanism.common.tier.FactoryTier;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.function.Function;

/**
 * 按 {@link FactoryTier} 索引的工厂注册结果。
 *
 * <p>统一用 {@link EnumMap} 保存并按档位顺序暴露，同时提供 {@code <tier>_<suffix>} 命名规则。</p>
 */
final class TierMap<T> {

    private final EnumMap<FactoryTier, T> values;

    private TierMap(EnumMap<FactoryTier, T> values) {
        this.values = values;
    }

    /** 按给定档位列表依次创建，结果仍按枚举顺序保存。 */
    static <T> TierMap<T> of(Iterable<FactoryTier> tiers, Function<FactoryTier, T> factory) {
        EnumMap<FactoryTier, T> values = new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : tiers) {
            values.put(tier, factory.apply(tier));
        }
        return new TierMap<>(values);
    }

    /** 四档全部创建。 */
    static <T> TierMap<T> all(Function<FactoryTier, T> factory) {
        return of(Arrays.asList(FactoryTier.values()), factory);
    }

    @Nullable
    T get(FactoryTier tier) {
        return values.get(tier);
    }

    Collection<T> values() {
        return values.values();
    }

    /** 工厂注册名：{@code <tier>_<suffix>}。 */
    static String id(FactoryTier tier, String suffix) {
        return tier.getBaseTier().getLowerName() + "_" + suffix;
    }
}
