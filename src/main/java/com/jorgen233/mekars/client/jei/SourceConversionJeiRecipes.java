package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.machine.converter.ConverterSourceValues;
import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Conversion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 「魔源提炼」页的数据源。
 *
 * <p>每次收集都先用 {@link ConverterSourceValues#buildTable()} 算好每个物品的最终结果，
 * 再按渠道分三组交给 JEI：三种魔源宝石 → 火山条目 → 菌丝条目。动态组内按物品注册 ID 排序，
 * 每个物品只生成一条。</p>
 */
public final class SourceConversionJeiRecipes {

    /** 固定 gems 的注册键，顺序即页面上最前面的排列顺序。 */
    private static final List<ResourceLocation> FIXED_GEMS = List.of(
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem"),
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem_block"),
            ResourceLocation.fromNamespaceAndPath("mekars", "enriched_source_gem"));

    /** 三组在 JEI 页上的先后顺序。 */
    private static final List<Channel> GROUP_ORDER = List.of(Channel.FIXED, Channel.VOLCANIC, Channel.MYCELIAL);

    public static List<SourceConversionJeiRecipe> collect() {
        Map<Item, Conversion> table = ConverterSourceValues.buildTable();
        Map<Channel, List<Item>> groups = new EnumMap<>(Channel.class);
        for (Channel channel : GROUP_ORDER) {
            groups.put(channel, new ArrayList<>());
        }

        Set<Item> seen = new HashSet<>();
        for (ResourceLocation id : FIXED_GEMS) {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item == null) {
                continue;
            }
            Conversion conversion = table.get(item);
            if (conversion == null || conversion.source() <= 0 || conversion.channel() != Channel.FIXED) {
                continue;
            }
            groups.get(Channel.FIXED).add(item);
            seen.add(item);
        }

        for (Item item : BuiltInRegistries.ITEM) {
            if (seen.contains(item)) {
                continue;
            }
            Conversion conversion = table.get(item);
            if (conversion == null || conversion.source() <= 0 || conversion.channel() == null) {
                continue;
            }
            groups.get(conversion.channel()).add(item);
        }

        groups.get(Channel.FIXED).sort(byFixedOrderThenId());
        groups.get(Channel.VOLCANIC).sort(byId());
        groups.get(Channel.MYCELIAL).sort(byId());

        List<SourceConversionJeiRecipe> recipes = new ArrayList<>(table.size());
        for (Channel channel : GROUP_ORDER) {
            for (Item item : groups.get(channel)) {
                Conversion conversion = table.get(item);
                if (conversion == null || conversion.channel() != channel) {
                    continue;
                }
                recipes.add(new SourceConversionJeiRecipe(new ItemStack(item), conversion.source(), channel));
            }
        }
        return recipes;
    }

    private static Comparator<Item> byFixedOrderThenId() {
        return Comparator
                .comparingInt(SourceConversionJeiRecipes::fixedRank)
                .thenComparing(SourceConversionJeiRecipes::idString);
    }

    private static Comparator<Item> byId() {
        return Comparator.comparing(SourceConversionJeiRecipes::idString);
    }

    private static int fixedRank(Item item) {
        int index = FIXED_GEMS.indexOf(BuiltInRegistries.ITEM.getKey(item));
        return index >= 0 ? index : FIXED_GEMS.size();
    }

    private static String idString(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    private SourceConversionJeiRecipes() {
    }
}
