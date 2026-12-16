package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.machine.converter.ConverterSourceValues;
import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Conversion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 「魔源提炼」页的数据源。
 *
 * <p>每次收集都先用 {@link ConverterSourceValues#buildTable()} 算好每个物品的最终结果，
 * 再把常见分类的同值物品合并成多候选输入槽。页面顺序为固定宝石 → 火山分类分组 →
 * 火山单条 → 菌丝食物；固定宝石、火山单条和菌丝食物都按魔源值从低到高排列，值相同时按
 * 物品注册 ID。</p>
 */
public final class SourceConversionJeiRecipes {

    public static List<SourceConversionJeiRecipe> collect() {
        Map<Item, Conversion> table = ConverterSourceValues.buildTable();
        SourceConversionGroups.Result grouped = SourceConversionGroups.collect(table);
        List<SourceConversionJeiRecipe> recipes = new ArrayList<>(table.size());
        addSingles(recipes, table, grouped.groupedItems(), Channel.FIXED);
        for (SourceConversionGroups.Group group : grouped.groups()) {
            recipes.add(new SourceConversionJeiRecipe(group.inputs(), group.source(), group.channel(), group.tag()));
        }
        addSingles(recipes, table, grouped.groupedItems(), Channel.VOLCANIC);
        addSingles(recipes, table, grouped.groupedItems(), Channel.MYCELIAL);
        return recipes;
    }

    private static void addSingles(List<SourceConversionJeiRecipe> recipes, Map<Item, Conversion> table,
                                   Set<Item> groupedItems, Channel channel) {
        List<Item> items = new ArrayList<>();
        for (Map.Entry<Item, Conversion> entry : table.entrySet()) {
            if (entry.getValue().channel() != channel || groupedItems.contains(entry.getKey())) {
                continue;
            }
            items.add(entry.getKey());
        }
        items.sort(bySourceThenId(table));
        for (Item item : items) {
            Conversion conversion = table.get(item);
            recipes.add(new SourceConversionJeiRecipe(List.of(new ItemStack(item)), conversion.source(), channel, null));
        }
    }

    private static Comparator<Item> bySourceThenId(Map<Item, Conversion> table) {
        return Comparator
                .comparingInt((Item item) -> table.get(item).source())
                .thenComparing(SourceConversionJeiRecipes::idString);
    }

    private static String idString(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    private SourceConversionJeiRecipes() {
    }
}
