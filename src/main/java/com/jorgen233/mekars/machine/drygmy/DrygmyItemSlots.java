package com.jorgen233.mekars.machine.drygmy;

import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.tier.FactoryTier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 德格米机器的 {@code mekanism:items} 槽位角色映射（工作台升级配方搬运内容物用）。
 *
 * <p>槽位创建顺序（也就是组件里的顺序）是：**输入罐 → 产物格 → 魔源槽 → 能量槽**。
 * 模拟仓是 1 罐 + 6 产物，工厂是 N 罐 + 6N 产物，所以两类机器不能按下标照搬，只能按角色映射。</p>
 *
 * <p>角色之间的对应关系：第 i 个罐对第 i 个罐、第 i 个产物格对第 i 个产物格、魔源槽对魔源槽、
 * 能量槽对能量槽。升档时新多出来的格子留空；降档（安装器不走这条路，仅防御）时多出来的内容丢弃。</p>
 */
public final class DrygmyItemSlots {

    /** 每槽的产物格数（2 列 × 3 行）。 */
    private static final int OUTPUTS_PER_SLOT = DrygmySimulatorFactoryTile.OUTPUT_ROWS * 2;

    private final int jarCount;
    private final int outputCount;

    private DrygmyItemSlots(int jarCount, int outputCount) {
        this.jarCount = jarCount;
        this.outputCount = outputCount;
    }

    /** 单方块模拟仓的布局。 */
    public static DrygmyItemSlots simulator() {
        return new DrygmyItemSlots(1, OUTPUTS_PER_SLOT);
    }

    /** 工厂布局：并行槽数决定罐数与产物格数。 */
    public static DrygmyItemSlots factory(int processes) {
        return new DrygmyItemSlots(processes, processes * OUTPUTS_PER_SLOT);
    }

    /**
     * 按方块物品认布局：没有 {@code AttributeTier} 的德格米机器就是模拟仓，有档位的就是工厂。
     *
     * @return {@code null} 表示不是德格米机器
     */
    public static DrygmyItemSlots forItem(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
            return null;
        }
        Block block = blockItem.getBlock();
        if (block == ModBlocks.DRYGMY_SIMULATOR.get()) {
            return simulator();
        }
        for (FactoryTier tier : FactoryTier.values()) {
            BlockRegistryObject<?, ?> factory = ModBlocks.getDrygmyFactory(tier);
            if (factory != null && factory.get() == block) {
                return factory(tier.processes);
            }
        }
        return null;
    }

    /** 该布局下的总槽位数（罐 + 产物 + 魔源 + 能量）。 */
    public int total() {
        return jarCount + outputCount + 2;
    }

    /**
     * 把源布局的内容物搬到本布局。
     *
     * @param contents 源物品 {@code mekanism:items} 的各格
     * @return 长度等于 {@link #total()} 的新列表
     */
    public List<ItemStack> remap(DrygmyItemSlots from, List<ItemStack> contents) {
        List<ItemStack> mapped = new ArrayList<>(Collections.nCopies(total(), ItemStack.EMPTY));
        copyRole(mapped, range(0, jarCount), range(0, from.jarCount), contents);
        copyRole(mapped, range(jarCount, outputCount), range(from.jarCount, from.outputCount), contents);
        copyRole(mapped, List.of(jarCount + outputCount), List.of(from.jarCount + from.outputCount), contents);
        copyRole(mapped, List.of(jarCount + outputCount + 1), List.of(from.jarCount + from.outputCount + 1), contents);
        return mapped;
    }

    /** 同一角色的格子按顺序一一对应；目标角色格数更少时多出来的内容丢弃。 */
    private static void copyRole(List<ItemStack> target, List<Integer> targetRole, List<Integer> sourceRole,
                                List<ItemStack> contents) {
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

    private static List<Integer> range(int start, int count) {
        List<Integer> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(start + i);
        }
        return list;
    }
}