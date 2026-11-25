package com.jorgen233.mekars.machine.converter;

import com.jorgen233.mekars.block.MekarsMachineBlock;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.tier.FactoryTier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 转化类机器在<b>物品数据组件</b>里的槽位布局（{@code mekanism:items} 的顺序）。
 *
 * <p>组件的顺序就是方块实体创建槽位的顺序（{@code ContainerType.ITEM} 收集的是
 * {@code getInventorySlots(null)} 的原序）。两类机器的顺序不同，所以工作台升级时不能按下标照搬，
 * 必须按「主输入 / 魔源罐 / 电力槽」的角色映射：</p>
 *
 * <ul>
 *   <li>单方块转化机（{@code SourceConverterTile#getInitialInventory}）：主输入 → 电力 → 魔源罐，共 3 格；</li>
 *   <li>转化工厂（{@code TileEntityFactory#getInitialInventory} + {@code SourceConverterFactoryTile#addSlots}）：
 *       并行主输入 × N → 魔源罐 → 电力槽，共 {@code processes + 2} 格（电力槽由基类最后加）。</li>
 * </ul>
 */
public final class ConverterItemSlots {

    /** 单方块转化机的槽位数：主输入 + 电力 + 魔源罐 = 3。 */
    private static final int MACHINE_TOTAL = 3;

    private final List<Integer> inputs;
    private final List<Integer> jars;
    private final List<Integer> energy;
    private final int total;

    private ConverterItemSlots(List<Integer> inputs, List<Integer> jars, List<Integer> energy) {
        this.inputs = inputs;
        this.jars = jars;
        this.energy = energy;
        this.total = Math.max(MACHINE_TOTAL, maxIndex(inputs, jars, energy) + 1);
    }

    /** 单方块转化机的布局。 */
    public static ConverterItemSlots machine() {
        return new ConverterItemSlots(List.of(0), List.of(2), List.of(1));
    }

    /** 工厂布局：并行槽数决定主输入的格数。 */
    public static ConverterItemSlots factory(int processes) {
        int count = Math.max(1, processes);
        List<Integer> inputs = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            inputs.add(i);
        }
        return new ConverterItemSlots(inputs, List.of(count), List.of(count + 1));
    }

    /**
     * 按物品判断布局：方块挂 {@code AttributeTier<FactoryTier>} 就是工厂，否则按单方块转化机。
     *
     * @return 不是本模组的方块物品时返回 {@code null}
     */
    @Nullable
    public static ConverterItemSlots forItem(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)
                || !(blockItem.getBlock() instanceof MekarsMachineBlock<?, ?>)) {
            return null;
        }
        FactoryTier tier = Attribute.getTier(blockItem.getBlock(), FactoryTier.class);
        return tier == null ? machine() : factory(tier.processes);
    }

    /** 该布局下的总槽位数（含电力槽）。 */
    public int total() {
        return total;
    }

    /**
     * 把 {@code from} 布局下的槽位内容按角色搬到本布局。
     *
     * @param contents {@code mekanism:items} 里的物品列表
     * @return 长度等于 {@link #total()} 的新列表，未搬到的格子为空
     */
    public List<ItemStack> remap(ConverterItemSlots from, List<ItemStack> contents) {
        List<ItemStack> mapped = new ArrayList<>(Collections.nCopies(total, ItemStack.EMPTY));
        copyRole(mapped, inputs, from.inputs, contents);
        copyRole(mapped, jars, from.jars, contents);
        copyRole(mapped, energy, from.energy, contents);
        return mapped;
    }

    /** 同一角色的格子按顺序一一对应；目标角色格数更少时多出来的内容丢弃（升级链只往上走，实际不会出现）。 */
    private static void copyRole(List<ItemStack> target, List<Integer> targetRole, List<Integer> sourceRole, List<ItemStack> contents) {
        int count = Math.min(targetRole.size(), sourceRole.size());
        for (int i = 0; i < count; i++) {
            int fromIndex = sourceRole.get(i);
            if (fromIndex < 0 || fromIndex >= contents.size()) {
                continue;
            }
            ItemStack stack = contents.get(fromIndex);
            if (!stack.isEmpty()) {
                target.set(targetRole.get(i), stack.copy());
            }
        }
    }

    @SafeVarargs
    private static int maxIndex(List<Integer>... roles) {
        int max = -1;
        for (List<Integer> role : roles) {
            for (int index : role) {
                max = Math.max(max, index);
            }
        }
        return max;
    }
}