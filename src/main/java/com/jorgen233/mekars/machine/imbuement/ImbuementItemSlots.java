package com.jorgen233.mekars.machine.imbuement;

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
 * 灌注类机器在<b>物品数据组件</b>里的槽位布局（{@code mekanism:items} 的顺序）。
 *
 * <p>组件的顺序就是方块实体创建槽位的顺序（{@code ContainerType.ITEM} 收集的是
 * {@code getInventorySlots(null)} 的原序）。两类机器的顺序不同，所以工作台升级时不能按下标照搬，
 * 必须按「魔源槽 / 主输入 / 基座 / 产物 / 电力槽」的角色映射：</p>
 *
 * <ul>
 *   <li>单方块灌注机（{@link com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile#getInitialInventory}）：
 *       魔源槽 → 主输入 → 8 基座 → 产物 → 电力槽，共 12 格；</li>
 *   <li>工厂（{@code TileEntityFactory#getInitialInventory} + {@code ImbuementFactoryTile#addSlots}）：
 *       每个并行槽先「产物」再「输入」交替 → 魔源槽 → 8 基座 → 电力槽，共 {@code processes × 2 + 10} 格。</li>
 * </ul>
 */
public final class ImbuementItemSlots {

    /** 单方块灌注机的槽位数：魔源 + 主输入 + 8 基座 + 产物 + 电力 = 12。 */
    private static final int MACHINE_TOTAL = 12;

    private final List<Integer> source;
    private final List<Integer> inputs;
    private final List<Integer> pedestals;
    private final List<Integer> outputs;
    private final List<Integer> energy;
    private final int total;

    private ImbuementItemSlots(List<Integer> source, List<Integer> inputs, List<Integer> pedestals, List<Integer> outputs, List<Integer> energy) {
        this.source = source;
        this.inputs = inputs;
        this.pedestals = pedestals;
        this.outputs = outputs;
        this.energy = energy;
        this.total = Math.max(MACHINE_TOTAL, maxIndex(outputs, inputs, pedestals, source, energy) + 1);
    }

    /** 单方块灌注机的布局。 */
    public static ImbuementItemSlots machine() {
        return new ImbuementItemSlots(
                List.of(0),
                List.of(1),
                range(2, ImbuementMachineTile.PEDESTAL_MAX),
                List.of(10),
                List.of(11));
    }

    /** 工厂布局：并行槽数决定输入 / 产物的格数。 */
    public static ImbuementItemSlots factory(int processes) {
        List<Integer> outputs = new ArrayList<>(processes);
        List<Integer> inputs = new ArrayList<>(processes);
        for (int i = 0; i < processes; i++) {
            outputs.add(i * 2);
            inputs.add(i * 2 + 1);
        }
        int sourceIndex = processes * 2;
        return new ImbuementItemSlots(
                List.of(sourceIndex),
                inputs,
                range(sourceIndex + 1, ImbuementMachineTile.PEDESTAL_MAX),
                outputs,
                List.of(sourceIndex + 1 + ImbuementMachineTile.PEDESTAL_MAX));
    }

    /**
     * 按物品判断布局：方块挂 {@code AttributeTier<FactoryTier>} 就是工厂，否则按单方块灌注机。
     *
     * @return 不是本模组的方块物品时返回 {@code null}
     */
    @Nullable
    public static ImbuementItemSlots forItem(ItemStack stack) {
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
     * @param contents {@code mekanism:items} 里的物品列表（长度 = {@code from.total()}）
     * @return 长度等于 {@link #total()} 的新列表，未搬到的格子为空
     */
    public List<ItemStack> remap(ImbuementItemSlots from, List<ItemStack> contents) {
        List<ItemStack> mapped = new ArrayList<>(Collections.nCopies(total, ItemStack.EMPTY));
        copyRole(mapped, outputs, from.outputs, contents);
        copyRole(mapped, inputs, from.inputs, contents);
        copyRole(mapped, pedestals, from.pedestals, contents);
        copyRole(mapped, source, from.source, contents);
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

    private static List<Integer> range(int start, int count) {
        List<Integer> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(start + i);
        }
        return list;
    }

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
