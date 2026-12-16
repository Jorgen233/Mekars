package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Conversion;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 魔源提炼 JEI 的分类分组。
 *
 * <p>只对火山渠道、没有食物属性的物品，按常见分类标签和最终魔源值分组。同一标签下同值的
 * 物品合并为一个多候选输入槽；食物、固定宝石以及未进入任何分类的物品仍由调用方生成单条。
 * 标签只决定分类归属与展示顺序，不参与数值计算。</p>
 */
final class SourceConversionGroups {

    /** 一个分类分组：标签、共同魔源值和按标签成员顺序排列的输入。 */
    record Group(TagKey<Item> tag, int source, Channel channel, List<ItemStack> inputs) {
    }

    /** 分组结果：已排序的分组，以及已经进入分组的物品集合。 */
    record Result(List<Group> groups, Set<Item> groupedItems) {
    }

    private static final TagKey<Item> LOGS = tag("minecraft", "logs");
    private static final TagKey<Item> ARCHWOOD = tag("c", "logs/archwood");
    private static final TagKey<Item> PLANKS = tag("minecraft", "planks");
    private static final TagKey<Item> WOODEN_STAIRS = tag("minecraft", "wooden_stairs");
    private static final TagKey<Item> WOODEN_SLABS = tag("minecraft", "wooden_slabs");
    private static final TagKey<Item> WOODEN_FENCES = tag("c", "fences/wooden");
    private static final TagKey<Item> FENCE_GATES = tag("c", "fence_gates");
    private static final TagKey<Item> WOODEN_DOORS = tag("minecraft", "wooden_doors");
    private static final TagKey<Item> WOODEN_TRAPDOORS = tag("minecraft", "wooden_trapdoors");
    private static final TagKey<Item> WOODEN_BUTTONS = tag("minecraft", "wooden_buttons");
    private static final TagKey<Item> WOODEN_PRESSURE_PLATES = tag("minecraft", "wooden_pressure_plates");
    private static final TagKey<Item> SIGNS = tag("minecraft", "signs");
    private static final TagKey<Item> HANGING_SIGNS = tag("minecraft", "hanging_signs");
    private static final TagKey<Item> BOATS = tag("minecraft", "boats");
    private static final TagKey<Item> LEAVES = tag("minecraft", "leaves");
    private static final TagKey<Item> SAPLINGS = tag("minecraft", "saplings");
    private static final TagKey<Item> WOOL = tag("minecraft", "wool");
    private static final TagKey<Item> WOOL_CARPETS = tag("minecraft", "wool_carpets");
    private static final TagKey<Item> BANNERS = tag("minecraft", "banners");
    private static final TagKey<Item> BAMBOO_BLOCKS = tag("minecraft", "bamboo_blocks");
    private static final TagKey<Item> COALS = tag("minecraft", "coals");
    private static final TagKey<Item> WOODEN_RODS = tag("c", "rods/wooden");
    private static final TagKey<Item> TOOLS = tag("c", "tools");
    private static final TagKey<Item> WOODEN_BARRELS = tag("c", "barrels/wooden");
    private static final TagKey<Item> WOODEN_CHESTS = tag("c", "chests/wooden");
    private static final TagKey<Item> BOOKSHELVES = tag("c", "bookshelves");

    /** 分类展示顺序；同时是分组结果的排序依据。 */
    private static final List<TagKey<Item>> CATEGORY_ORDER = List.of(
            LOGS,
            ARCHWOOD,
            PLANKS,
            WOODEN_STAIRS,
            WOODEN_SLABS,
            WOODEN_FENCES,
            FENCE_GATES,
            WOODEN_DOORS,
            WOODEN_TRAPDOORS,
            WOODEN_BUTTONS,
            WOODEN_PRESSURE_PLATES,
            SIGNS,
            HANGING_SIGNS,
            BOATS,
            LEAVES,
            SAPLINGS,
            WOOL,
            WOOL_CARPETS,
            BANNERS,
            BAMBOO_BLOCKS,
            COALS,
            WOODEN_RODS,
            TOOLS,
            WOODEN_BARRELS,
            WOODEN_CHESTS,
            BOOKSHELVES
    );

    /**
     * 归属判断顺序。至高木同时属于原木标签，必须先按至高木标签收走，
     * 避免和普通原木进入同一标签判断。
     */
    private static final List<TagKey<Item>> CLAIM_ORDER = claimOrder();

    private SourceConversionGroups() {
    }

    static Result collect(Map<Item, Conversion> table) {
        List<Group> groups = new ArrayList<>();
        Set<Item> grouped = new HashSet<>();

        for (TagKey<Item> tag : CLAIM_ORDER) {
            Map<Integer, List<ItemStack>> bySource = new LinkedHashMap<>();
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
                Item item = holder.value();
                if (grouped.contains(item)) {
                    continue;
                }
                Conversion conversion = table.get(item);
                if (conversion == null || conversion.channel() != Channel.VOLCANIC) {
                    continue;
                }
                ItemStack stack = new ItemStack(item);
                if (stack.getFoodProperties(null) != null) {
                    continue;
                }
                bySource.computeIfAbsent(conversion.source(), key -> new ArrayList<>()).add(stack);
            }

            for (Map.Entry<Integer, List<ItemStack>> entry : bySource.entrySet()) {
                List<ItemStack> inputs = entry.getValue();
                if (inputs.size() < 2) {
                    continue;
                }
                groups.add(new Group(tag, entry.getKey(), Channel.VOLCANIC, List.copyOf(inputs)));
                for (ItemStack stack : inputs) {
                    grouped.add(stack.getItem());
                }
            }
        }

        groups.sort(Comparator
                .comparingInt((Group group) -> categoryRank(group.tag()))
                .thenComparingInt(Group::source));
        return new Result(List.copyOf(groups), Set.copyOf(grouped));
    }

    private static List<TagKey<Item>> claimOrder() {
        List<TagKey<Item>> order = new ArrayList<>(CATEGORY_ORDER);
        order.remove(ARCHWOOD);
        order.add(0, ARCHWOOD);
        return List.copyOf(order);
    }

    private static int categoryRank(TagKey<Item> tag) {
        int index = CATEGORY_ORDER.indexOf(tag);
        return index >= 0 ? index : CATEGORY_ORDER.size();
    }

    private static TagKey<Item> tag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }
}
