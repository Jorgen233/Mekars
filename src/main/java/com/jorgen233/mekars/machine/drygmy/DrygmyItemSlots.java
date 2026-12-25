package com.jorgen233.mekars.machine.drygmy;

import com.jorgen233.mekars.machine.slot.SlotRoleMapper;
import com.jorgen233.mekars.registry.ModBlockTypes;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.tier.FactoryTier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * 德格米机器的 {@code mekanism:items} 槽位角色映射（工作台升级配方搬运内容物用）。
 *
 * <p><b>两类机器的槽位顺序并不一样</b>，所以这里按「角色 → 下标」显式列出，不能按顺序照搬：</p>
 * <ul>
 *   <li>模拟仓：魔源槽 → 输入罐 → 6 个产物格 → 电力槽（共 9 格）；</li>
 *   <li>工厂：N 个输入罐 → 6N 个产物格 → 魔源槽 → 电力槽（共 7N + 2 格）。</li>
 * </ul>
 *
 * <p>角色之间的对应关系：第 i 个罐对第 i 个罐、第 i 个产物格对第 i 个产物格、魔源槽对魔源槽、
 * 能量槽对能量槽。升档时新多出来的格子留空；降档时多出来的内容丢弃。</p>
 */
public final class DrygmyItemSlots {

    /** 每槽的产物格数（2 列 × 3 行）。 */
    private static final int OUTPUTS_PER_SLOT = DrygmySimulatorFactoryTile.OUTPUT_ROWS * 2;

    private final int total;
    private final List<Integer> source;
    private final List<Integer> jars;
    private final List<Integer> outputs;
    private final List<Integer> energy;

    private DrygmyItemSlots(int total, List<Integer> source, List<Integer> jars, List<Integer> outputs,
                            List<Integer> energy) {
        this.total = total;
        this.source = source;
        this.jars = jars;
        this.outputs = outputs;
        this.energy = energy;
    }

    /** 单方块模拟仓：魔源槽 0、罐 1、产物 2..7、电力槽 8。 */
    public static DrygmyItemSlots simulator() {
        return new DrygmyItemSlots(9, List.of(0), List.of(1), SlotRoleMapper.range(2, OUTPUTS_PER_SLOT), List.of(8));
    }

    /** 工厂：罐 0..N-1、产物 N..7N-1、魔源槽 7N、电力槽 7N+1。 */
    public static DrygmyItemSlots factory(int processes) {
        int jarCount = processes;
        int outputCount = processes * OUTPUTS_PER_SLOT;
        int sourceIndex = jarCount + outputCount;
        return new DrygmyItemSlots(
                jarCount + outputCount + 2,
                List.of(sourceIndex),
                SlotRoleMapper.range(0, jarCount),
                SlotRoleMapper.range(jarCount, outputCount),
                List.of(sourceIndex + 1));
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
        for (FactoryTier tier : ModBlockTypes.DRYGMY_FACTORY_TIERS) {
            BlockRegistryObject<?, ?> factory = ModBlocks.getDrygmyFactory(tier);
            if (factory != null && factory.get() == block) {
                return factory(tier.processes);
            }
        }
        return null;
    }

    /** 该布局下的总槽位数。 */
    public int total() {
        return total;
    }

    /**
     * 把源布局的内容物搬到本布局。
     *
     * @param contents 源物品 {@code mekanism:items} 的各格；长度与源布局对不上时按空处理
     * @return 长度等于 {@link #total()} 的新列表
     */
    public List<ItemStack> remap(DrygmyItemSlots from, List<ItemStack> contents) {
        return SlotRoleMapper.remapExact(total, from.total, List.of(
                new SlotRoleMapper.Role(jars, from.jars),
                new SlotRoleMapper.Role(outputs, from.outputs),
                new SlotRoleMapper.Role(source, from.source),
                new SlotRoleMapper.Role(energy, from.energy)), contents);
    }
}
