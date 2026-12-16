package com.jorgen233.mekars.machine.converter;

import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Conversion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * 魔源提炼机的物品级转化值快照。
 *
 * <p>按物品记录最终魔源值、渠道和余料属性，机器 tick 只查表，不重新计算公式，也不比较多个渠道。
 * 快照在服务器启动、数据包重载、配置重载和服务器停止时失效；失效后下一次查询一次性重建。</p>
 *
 * <p>缓存以默认栈计算，同一物品带自定义食物组件等非默认栈变体不单独区分。</p>
 */
public final class ConverterSourceCache {

    private static final Object LOCK = new Object();
    private static volatile Map<Item, Conversion> table;

    private ConverterSourceCache() {
    }

    /** 取物品的最终转化结果；不在表中表示不可加工。 */
    public static Conversion get(ItemStack stack) {
        if (stack.isEmpty()) {
            return Conversion.EMPTY;
        }
        Conversion conversion = table().get(stack.getItem());
        return conversion == null ? Conversion.EMPTY : conversion;
    }

    /**
     * 本 tick 是否可加工以及加工值。
     *
     * <p>带余料的物品在输入槽里多于 1 件时不加工，避免销毁任何余料。该规则只影响开工，
     * 不影响物品是否能放进输入槽。</p>
     */
    public static int processValue(ItemStack stack) {
        Conversion conversion = get(stack);
        if (conversion.source() <= 0) {
            return 0;
        }
        if (conversion.hasRemainder() && stack.getCount() > 1) {
            return 0;
        }
        return conversion.source();
    }

    /** 该物品是否能被输入槽接收；只看物品类型，不看堆叠件数。 */
    public static boolean isConvertible(ItemStack stack) {
        return get(stack).source() > 0;
    }

    /** 让下一次查询重新建表。 */
    public static void invalidate() {
        table = null;
    }

    /** 立即重建快照。 */
    public static void rebuild() {
        synchronized (LOCK) {
            table = ConverterSourceValues.buildTable();
        }
    }

    private static Map<Item, Conversion> table() {
        Map<Item, Conversion> snapshot = table;
        if (snapshot != null) {
            return snapshot;
        }
        synchronized (LOCK) {
            snapshot = table;
            if (snapshot == null) {
                snapshot = ConverterSourceValues.buildTable();
                table = snapshot;
            }
            return snapshot;
        }
    }
}
