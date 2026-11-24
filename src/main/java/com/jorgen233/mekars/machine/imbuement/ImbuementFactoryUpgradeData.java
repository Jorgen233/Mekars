package com.jorgen233.mekars.machine.imbuement;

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
 * 灌注类机器（单方块灌注机与灌注工厂）的安装器升级数据。
 *
 * <p>{@link MachineUpgradeData} 只装并行槽的输入输出，基座槽不在它的搬运范围内，
 * 直接用它升级会让基座上的物品消失。这里在原数据之外多带一份基座格内容，
 * 升级后由目标机器的 {@code parseUpgradeData} 按槽位下标放回；单方块灌注机只有一个进度，
 * 用长度 1 的进度数组表示即可。</p>
 *
 * <p>必须是 {@link MachineUpgradeData} 的子类：{@code TileEntityFactory#parseUpgradeData} 只认这个类型，
 * 换成别的 {@code IUpgradeData} 会落到基类分支，只打一行未处理警告，能量、进度、输入输出全都不会迁移。</p>
 */
public class ImbuementFactoryUpgradeData extends MachineUpgradeData {

    /** 基座格内容（按槽位下标排列）。 */
    public final List<ItemStack> pedestals;
    /** 选中的配方 id（空串 = 未选择）；{@link MachineUpgradeData} 不带这个字段。 */
    public final String selectedRecipeId;
    /** 魔源缓存；同样不在 {@link MachineUpgradeData} 的范围内。 */
    public final int source;

    public ImbuementFactoryUpgradeData(HolderLookup.Provider provider, boolean redstone, RedstoneControl controlType, IEnergyContainer energyContainer,
          int[] progress, EnergyInventorySlot energySlot, List<IInventorySlot> inputSlots, List<IInventorySlot> outputSlots, boolean sorting,
          List<ITileComponent> components, List<ItemStack> pedestals, String selectedRecipeId, int source) {
        super(provider, redstone, controlType, energyContainer, progress, energySlot, inputSlots, outputSlots, sorting, components);
        this.pedestals = List.copyOf(pedestals);
        this.selectedRecipeId = selectedRecipeId == null ? "" : selectedRecipeId;
        this.source = Math.max(0, source);
    }
}