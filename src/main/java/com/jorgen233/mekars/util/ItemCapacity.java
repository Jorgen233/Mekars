package com.jorgen233.mekars.util;

import net.minecraft.world.item.ItemStack;

import java.util.function.IntSupplier;
import java.util.function.ToIntFunction;

/**
 * 按物品类型查询魔源容量的通用辅助：本模组物品走自身档位，其余回退到外部基准值。
 */
public final class ItemCapacity {

    private ItemCapacity() {
    }

    /**
     * @param ownType   本模组物品类型
     * @param capacity  本模组物品的容量计算
     * @param fallback  其他物品的回退容量（惰性求值）
     * @return 空栈为 0，其余按上述规则返回容量
     */
    public static <T> int capacityOf(ItemStack stack, Class<T> ownType, ToIntFunction<T> capacity,
                                     IntSupplier fallback) {
        if (stack.isEmpty()) {
            return 0;
        }
        Object item = stack.getItem();
        if (ownType.isInstance(item)) {
            return capacity.applyAsInt(ownType.cast(item));
        }
        return fallback.getAsInt();
    }
}
