package com.jorgen233.mekars.machine.enchanting;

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
 * 附魔类机器在<b>物品数据组件</b>里的槽位布局（{@code mekanism:items} 的顺序）。
 *
 * <p>组件顺序就是方块实体建槽的顺序（{@code ContainerType.ITEM} 收集 {@code getInventorySlots(null)} 的原序）：</p>
 * <pre>
 *   每单元 10 格：8 红格 → 黄格 → 蓝格
 *   末尾 2 格：罐槽 → 能量槽
 * </pre>
 * <p>单方块附魔室是 1 个单元（共 12 格），工厂按档位是 3 / 5 / 7 / 9 个单元（共 10n+2 格），
 * 所以工作台升级、安装器升级都不能按下标照搬，必须按「第几个单元的第几个红格 / 黄格 / 蓝格」的角色映射。</p>
 */
public final class EnchantItemSlots {

    /** 每个单元占的格数：8 红格 + 黄格 + 蓝格。 */
    public static final int PER_UNIT = 10;
    /** 红格数（每单元）。 */
    public static final int REDS_PER_UNIT = 8;

    private final int units;

    private EnchantItemSlots(int units) {
        this.units = Math.max(1, units);
    }

    /** 指定单元数的布局。 */
    public static EnchantItemSlots of(int units) {
        return new EnchantItemSlots(units);
    }

    /**
     * 按物品判断布局：方块挂 {@code AttributeTier<FactoryTier>} 就是工厂，否则按单方块附魔室。
     *
     * @return 不是本模组的方块物品时返回 {@code null}
     */
    @Nullable
    public static EnchantItemSlots forItem(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)
                || !(blockItem.getBlock() instanceof MekarsMachineBlock<?, ?>)) {
            return null;
        }
        FactoryTier tier = Attribute.getTier(blockItem.getBlock(), FactoryTier.class);
        return of(tier == null ? 1 : tier.processes);
    }

    /** 单元数。 */
    public int units() {
        return units;
    }

    /** 总槽位数（含罐槽与能量槽）。 */
    public int total() {
        return units * PER_UNIT + 2;
    }

    /** 罐槽下标。 */
    public int jarIndex() {
        return units * PER_UNIT;
    }

    /** 能量槽下标。 */
    public int energyIndex() {
        return units * PER_UNIT + 1;
    }

    /** 第 {@code unit} 单元第一个红格的下标。 */
    public static int redIndex(int unit, int slot) {
        return unit * PER_UNIT + slot;
    }

    /** 第 {@code unit} 单元黄格的下标。 */
    public static int reagentIndex(int unit) {
        return unit * PER_UNIT + REDS_PER_UNIT;
    }

    /** 第 {@code unit} 单元蓝格的下标。 */
    public static int outputIndex(int unit) {
        return unit * PER_UNIT + REDS_PER_UNIT + 1;
    }

    /**
     * 把 {@code from} 布局下的槽位内容按角色搬到本布局。
     *
     * @param contents {@code mekanism:items} 里的物品列表（长度 = {@code from.total()}）
     * @return 长度等于 {@link #total()} 的新列表，未搬到的格子为空
     */
    public List<ItemStack> remap(EnchantItemSlots from, List<ItemStack> contents) {
        List<ItemStack> mapped = new ArrayList<>(Collections.nCopies(total(), ItemStack.EMPTY));
        int shared = Math.min(units, from.units);
        for (int unit = 0; unit < shared; unit++) {
            for (int slot = 0; slot < REDS_PER_UNIT; slot++) {
                copy(mapped, redIndex(unit, slot), contents, redIndex(unit, slot));
            }
            copy(mapped, reagentIndex(unit), contents, reagentIndex(unit));
            copy(mapped, outputIndex(unit), contents, outputIndex(unit));
        }
        // 罐槽与能量槽在末尾，位置随单元数变化，不能按下标照搬
        copy(mapped, jarIndex(), contents, from.jarIndex());
        copy(mapped, energyIndex(), contents, from.energyIndex());
        return mapped;
    }

    private static void copy(List<ItemStack> target, int targetIndex, List<ItemStack> contents, int fromIndex) {
        if (fromIndex < 0 || fromIndex >= contents.size()) {
            return;
        }
        ItemStack stack = contents.get(fromIndex);
        if (!stack.isEmpty()) {
            target.set(targetIndex, stack.copy());
        }
    }
}