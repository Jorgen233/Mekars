package com.jorgen233.mekars.util;

import mekanism.api.tier.BaseTier;
import mekanism.api.tier.ITier;
import org.jetbrains.annotations.Nullable;

/**
 * 按 {@link BaseTier} 查找实现 {@link ITier} 的档位枚举。
 */
public final class TierLookup {

    private TierLookup() {
    }

    /** 在给定枚举里查找 {@code getBaseTier() == baseTier} 的项；找不到返回 {@code null}。 */
    @Nullable
    public static <T extends Enum<T> & ITier> T fromBaseTier(Class<T> type, @Nullable BaseTier baseTier) {
        if (baseTier == null) {
            return null;
        }
        for (T tier : type.getEnumConstants()) {
            if (tier.getBaseTier() == baseTier) {
                return tier;
            }
        }
        return null;
    }
}
