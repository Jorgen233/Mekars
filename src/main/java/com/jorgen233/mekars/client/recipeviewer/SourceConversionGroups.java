package com.jorgen233.mekars.client.recipeviewer;

import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Conversion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 魔源提炼配方页的按值归桶。
 *
 * <p>火山、菌丝渠道各自按真实魔源值把物品归成一桶（不用夹紧后的机器值），不读取物品标签、不限制常见分类，
 * 也不排除食物。桶内输入按物品类型聚合排序：取注册 ID 路径的最后一个非数字词作为类型键
 * （如白色羊毛和红色羊毛都是 wool，各种木头按钮都是 button），同类型再按物品注册 ID 排序。
 * 桶按魔源值升序排列。调用方只把至少两件的桶展示为多候选分组，单件桶退回普通单条。</p>
 */
final class SourceConversionGroups {

    /** 某个渠道、某个真实魔源值下的全部物品。 */
    record Bucket(BigInteger source, List<ItemStack> inputs) {
    }

    /** 同类型排在一起；类型键取注册 ID 路径的最后一个非数字词。 */
    private static final Comparator<Item> DISPLAY_ORDER = Comparator
            .comparing(SourceConversionGroups::typeKey)
            .thenComparing(item -> BuiltInRegistries.ITEM.getKey(item).toString());

    static List<Bucket> collect(Map<Item, Conversion> table, Channel channel) {
        Map<BigInteger, List<Item>> bySource = new TreeMap<>();
        for (Map.Entry<Item, Conversion> entry : table.entrySet()) {
            Conversion conversion = entry.getValue();
            if (conversion.channel() != channel) {
                continue;
            }
            bySource.computeIfAbsent(conversion.trueSource(), key -> new ArrayList<>()).add(entry.getKey());
        }

        List<Bucket> buckets = new ArrayList<>(bySource.size());
        for (Map.Entry<BigInteger, List<Item>> entry : bySource.entrySet()) {
            List<Item> items = entry.getValue();
            items.sort(DISPLAY_ORDER);
            List<ItemStack> inputs = new ArrayList<>(items.size());
            for (Item item : items) {
                inputs.add(new ItemStack(item));
            }
            buckets.add(new Bucket(entry.getKey(), List.copyOf(inputs)));
        }
        return List.copyOf(buckets);
    }

    private static String typeKey(Item item) {
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        String[] tokens = path.split("_");
        for (int i = tokens.length - 1; i >= 0; i--) {
            String token = tokens[i];
            if (!token.isEmpty() && !token.chars().allMatch(Character::isDigit)) {
                return token;
            }
        }
        return path;
    }

    private SourceConversionGroups() {
    }
}
