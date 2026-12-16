package com.jorgen233.mekars.machine.converter;

import com.hollingsworth.arsnouveau.common.datagen.BlockTagProvider;
import com.hollingsworth.arsnouveau.common.datagen.ItemTagProvider;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import com.jorgen233.mekars.machine.source.SourceInputSlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * 魔源提炼机的物品魔源值解析。
 *
 * <p>火山、菌丝两套公式来自新生魔艺的魔源通道，但这里保持为纯函数：不读取任何方块实体、
 * 不改变火山/菌丝进度，只按物品自身属性计算。魔源宝石、宝石块、富集宝石仍走
 * {@link SourceInputSlot#getConversionValue}。</p>
 *
 * <p>同一物品同时命中多条规则时取最大值；相等时按固定物品、火山、菌丝的先后顺序决定渠道。</p>
 */
public final class ConverterSourceValues {

    /** 物品最终归属的转化渠道。 */
    public enum Channel {
        FIXED,
        VOLCANIC,
        MYCELIAL
    }

    /**
     * 一件物品的最终转化结果。
     *
     * @param source       最终魔源值；0 表示不可加工
     * @param channel      胜出渠道；不可加工时为 {@code null}
     * @param hasRemainder 加工后是否会产生余料
     */
    public record Conversion(int source, @Nullable Channel channel, boolean hasRemainder) {

        /** 不可加工物品的固定结果。 */
        public static final Conversion EMPTY = new Conversion(0, null, false);
    }

    private ConverterSourceValues() {
    }

    /** 计算一件物品的最终魔源值、胜出渠道和余料属性。 */
    public static Conversion of(ItemStack stack) {
        if (stack.isEmpty()) {
            return Conversion.EMPTY;
        }
        int source = SourceInputSlot.getConversionValue(stack);
        Channel channel = source > 0 ? Channel.FIXED : null;
        int volcanic = volcanicValue(stack);
        if (volcanic > source) {
            source = volcanic;
            channel = Channel.VOLCANIC;
        }
        int mycelial = mycelialValue(stack);
        if (mycelial > source) {
            source = mycelial;
            channel = Channel.MYCELIAL;
        }
        boolean hasRemainder = !stack.getCraftingRemainingItem().isEmpty();
        return new Conversion(source, channel, hasRemainder);
    }

    /**
     * 扫描全部物品，预先算好每个物品的最终转化结果。
     *
     * <p>以默认栈计算，只保留魔源值大于 0 的物品。返回的表不可修改，可直接作为机器快照和
     * JEI 数据源。</p>
     */
    public static Map<Item, Conversion> buildTable() {
        Map<Item, Conversion> table = new HashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            Conversion conversion = of(new ItemStack(item));
            if (conversion.source() > 0) {
                table.put(item, conversion);
            }
        }
        return Map.copyOf(table);
    }

    /**
     * 消耗一件物品后输入槽应写回的物品。
     *
     * <p>单件时写回余料（无余料就是空栈）；多件时返回减一后的副本。带余料的多件堆叠不会进入这里，
     * 机器会在开工前拦截。</p>
     */
    public static ItemStack afterConsumption(ItemStack stack) {
        if (stack.isEmpty()) {
            return stack;
        }
        if (stack.getCount() == 1) {
            return stack.getCraftingRemainingItem();
        }
        ItemStack remaining = stack.copy();
        remaining.shrink(1);
        return remaining;
    }

    /** 火山魔源通道：燃烧值 ÷ 12，再叠加至高木与火焰精华的特殊值。 */
    private static int volcanicValue(ItemStack stack) {
        int value = 0;
        int burn = stack.getBurnTime(RecipeType.SMELTING);
        if (burn > 0) {
            value = burn / 12;
        }
        if (stack.getItem() == BlockRegistry.BLAZING_LOG.asItem()) {
            value += 100;
        } else if (stack.is(ItemTagProvider.ARCHWOOD_LOG_TAG)) {
            value += 50;
        }
        if (stack.getItem() == ItemsRegistry.FIRE_ESSENCE.get()) {
            value = 2000;
        }
        return value;
    }

    /** 菌丝魔源通道：营养与饱和度折算，魔法食物/魔法植物再叠乘。 */
    private static int mycelialValue(ItemStack stack) {
        FoodProperties food = stack.getFoodProperties(null);
        if (food == null) {
            return 0;
        }
        int value = 11 * food.nutrition();
        value += (int) (30.0 * food.saturation() * 2.0);
        boolean magic = stack.is(ItemTagProvider.MAGIC_FOOD)
                || stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock().defaultBlockState().is(BlockTagProvider.MAGIC_PLANTS);
        if (magic) {
            value += 10;
            value += (int) (value * 1.5F);
        }
        return value;
    }
}
