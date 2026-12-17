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

/**
 * 「魔源提炼」页的数据源。
 *
 * <p>每次收集都先用 {@link ConverterSourceValues#buildTable()} 算好每个物品的最终结果。
 * 固定魔源物品每件一条，按魔源值升序、同值按注册 ID；火山、菌丝分别按最终魔源值归桶，
 * 桶内同类型物品排在一起，同类型再按物品注册 ID 排列。一个桶至少两件物品时合并成多候选
 * 输入槽，只有一件时退回普通单条。页面顺序为固定单条 → 火山桶 → 菌丝桶，同一渠道内分组和
 * 单条都按魔源值升序。</p>
 */
public final class SourceConversionJeiRecipes {

    public static List<SourceConversionJeiRecipe> collect() {
        Map<Item, Conversion> table = ConverterSourceValues.buildTable();
        List<SourceConversionJeiRecipe> recipes = new ArrayList<>();
        addSingles(recipes, table, Channel.FIXED);
        addChannelRecipes(recipes, table, Channel.VOLCANIC);
        addChannelRecipes(recipes, table, Channel.MYCELIAL);
        return recipes;
    }

    private static void addChannelRecipes(List<SourceConversionJeiRecipe> recipes, Map<Item, Conversion> table,
                                          Channel channel) {
        for (SourceConversionGroups.Bucket bucket : SourceConversionGroups.collect(table, channel)) {
            List<ItemStack> inputs = bucket.inputs();
            if (inputs.size() >= 2) {
                recipes.add(new SourceConversionJeiRecipe(inputs, bucket.source(), channel));
            } else {
                recipes.add(new SourceConversionJeiRecipe(List.of(inputs.getFirst()), bucket.source(), channel));
            }
        }
    }

    private static void addSingles(List<SourceConversionJeiRecipe> recipes, Map<Item, Conversion> table,
                                   Channel channel) {
        List<Item> items = new ArrayList<>();
        for (Map.Entry<Item, Conversion> entry : table.entrySet()) {
            if (entry.getValue().channel() == channel) {
                items.add(entry.getKey());
            }
        }
        items.sort(bySourceThenId(table));
        for (Item item : items) {
            Conversion conversion = table.get(item);
            recipes.add(new SourceConversionJeiRecipe(List.of(new ItemStack(item)), conversion.source(), channel));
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
