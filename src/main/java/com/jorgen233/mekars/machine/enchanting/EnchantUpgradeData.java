package com.jorgen233.mekars.machine.enchanting;

import mekanism.api.energy.IEnergyContainer;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.common.upgrade.MachineUpgradeData;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 附魔类机器（单方块附魔室与四档附魔工厂）的安装器升级数据。
 *
 * <p>{@link MachineUpgradeData} 只装容器、能量、进度与组件，<b>不含魔源缓存、锁定开关、激活槽位数量与位图，也不含每单元的黄格物品</b>；
 * 直接用它升级会把机器的魔源清零，并把开关、激活槽位数量、各单元的黄格与锁定状态丢掉。这里把这些状态外加一份完整的
 * 单元内容（8 红格 / 黄格 / 蓝格 / 罐槽）一起带走。</p>
 *
 * <p>必须是 {@link MachineUpgradeData} 的子类：Mek 的安装器只把这类数据交给目标的
 * {@code parseUpgradeData}，换成别的 {@code IUpgradeData} 会落到基类分支只打一行「未处理」警告。</p>
 *
 * <p>槽位不按 {@code inputSlots}/{@code outputSlots} 搬：单机 1 个单元、工厂 3/5/7/9 个单元，
 * 布局不同，必须按角色映射（见 {@link EnchantItemSlots}）。</p>
 */
public class EnchantUpgradeData extends MachineUpgradeData {

    /** 整机共享的魔源缓存。 */
    public final int source;
    /** 单元锁定位图。 */
    public final int lockedMask;
    /** 整机单元锁定开关；升级后目标机器保持来源机器的开关状态。 */
    public final boolean lockEnabled;
    /** 整机共享的激活红格数量；升级后由目标机器沿用。 */
    public final int activeSlotCount;
    /** 整机强制堆叠档位；升级后由目标机器沿用。 */
    public final EnchantStackMode stackMode;
    /** 每单元 8 个红格的物品，按「单元 → 格」顺序拍平，长度 = 单元数 × 8。 */
    public final List<ItemStack> pedestals;
    /** 每单元黄格的物品，长度 = 单元数。 */
    public final List<ItemStack> reagents;
    /** 每单元蓝格的物品，长度 = 单元数。 */
    public final List<ItemStack> outputs;
    /** 罐槽里的那只罐。 */
    public final ItemStack jar;

    public EnchantUpgradeData(HolderLookup.Provider provider, boolean redstone, RedstoneControl controlType,
                              IEnergyContainer energyContainer, int[] progress, EnergyInventorySlot energySlot,
                              List<IInventorySlot> inputSlots, List<IInventorySlot> outputSlots, boolean sorting,
                              List<ITileComponent> components, int source, int lockedMask, boolean lockEnabled,
                              int activeSlotCount, EnchantStackMode stackMode,
                              List<ItemStack> pedestals, List<ItemStack> reagents, List<ItemStack> outputs,
                              ItemStack jar) {
        super(provider, redstone, controlType, energyContainer, progress, energySlot,
                inputSlots, outputSlots, sorting, components);
        this.source = source;
        this.lockedMask = lockedMask;
        this.lockEnabled = lockEnabled;
        this.activeSlotCount = activeSlotCount;
        this.stackMode = stackMode == null ? EnchantStackMode.ONE : stackMode;
        this.pedestals = copyOf(pedestals);
        this.reagents = copyOf(reagents);
        this.outputs = copyOf(outputs);
        this.jar = jar == null ? ItemStack.EMPTY : jar.copy();
    }

    private static List<ItemStack> copyOf(List<ItemStack> stacks) {
        return stacks.stream().map(ItemStack::copy).toList();
    }
}
