package com.jorgen233.mekars.machine.converter;

import mekanism.api.energy.IEnergyContainer;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.common.upgrade.MachineUpgradeData;
import net.minecraft.core.HolderLookup;

import java.util.List;

/**
 * 转化类机器（单方块转化机与转化工厂）的安装器升级数据。
 *
 * <p>{@link MachineUpgradeData} 装的是容器、能量、进度与组件，**不含魔源缓存**；
 * 直接用它升级会把机器里的魔源清空。这里在原数据之外多带一份魔源：单方块转化机是长度 1 的数组，
 * 转化工厂是每列一项。</p>
 *
 * <p>必须是 {@link MachineUpgradeData} 的子类：{@code TileEntityFactory#parseUpgradeData} 只认这个类型，
 * 换成别的 {@code IUpgradeData} 会落到基类分支，只打一行未处理警告，能量、进度、输入输出全都不会迁移。</p>
 */
public class ConverterUpgradeData extends MachineUpgradeData {

    /** 魔源缓存：单方块转化机长度 1，转化工厂长度 = 并行列数。 */
    public final int[] source;

    public ConverterUpgradeData(HolderLookup.Provider provider, boolean redstone, RedstoneControl controlType,
                                IEnergyContainer energyContainer, int[] progress, EnergyInventorySlot energySlot,
                                List<IInventorySlot> inputSlots, List<IInventorySlot> outputSlots, boolean sorting,
                                List<ITileComponent> components, int[] source) {
        super(provider, redstone, controlType, energyContainer, progress, energySlot, inputSlots, outputSlots, sorting, components);
        this.source = source == null ? new int[0] : source.clone();
    }
}