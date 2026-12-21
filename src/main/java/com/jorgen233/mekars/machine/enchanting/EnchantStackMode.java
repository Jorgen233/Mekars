package com.jorgen233.mekars.machine.enchanting;

import org.jetbrains.annotations.Nullable;

/**
 * 魔源附魔室与四档附魔工厂的强制堆叠档位。
 *
 * <p>档位顺序就是界面左下角页签的循环顺序；每一档直接给出红格与黄格允许容纳的物品数量，
 * 不按物品自己的原版最大堆叠数截断。蓝格产物槽不受档位影响，始终是一组 64。
 * 默认 1，与未启用堆叠时的行为一致。</p>
 */
public enum EnchantStackMode {
    ONE(1),
    FOUR(4),
    SIXTEEN(16),
    SIXTY_FOUR(64);

    private static final EnchantStackMode[] VALUES = values();

    private final int limit;

    EnchantStackMode(int limit) {
        this.limit = limit;
    }

    /** 槽位容量，也是界面页签上显示的数字。 */
    public int limit() {
        return limit;
    }

    /** 页签循环的下一档。 */
    public EnchantStackMode next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    /** 按容量查找档位；非法值返回 {@code null}（网络包校验用）。 */
    @Nullable
    public static EnchantStackMode byLimit(int limit) {
        for (EnchantStackMode mode : VALUES) {
            if (mode.limit == limit) {
                return mode;
            }
        }
        return null;
    }

    /** 按容量查找档位；非法值回退到 1 档（存档 / 同步容错用）。 */
    public static EnchantStackMode fromLimit(int limit) {
        EnchantStackMode mode = byLimit(limit);
        return mode == null ? ONE : mode;
    }
}
