package com.jorgen233.mekars.machine;

import mekanism.api.energy.IEnergyContainer;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.common.upgrade.MachineUpgradeData;
import net.minecraft.core.HolderLookup;

import java.util.List;

/**
 * 携带单份魔源缓存的机器安装器升级数据基类。
 *
 * <p>转发 {@link MachineUpgradeData} 的公共参数，并额外保存 {@code source}。数值夹紧由各子类
 * 在传入前自行决定，本类原样保存。</p>
 */
public class SourceMachineUpgradeData extends MachineUpgradeData {

    /** 魔源缓存。 */
    public final int source;

    public SourceMachineUpgradeData(HolderLookup.Provider provider, boolean redstone, RedstoneControl controlType,
                                    IEnergyContainer energyContainer, int[] progress, EnergyInventorySlot energySlot,
                                    List<IInventorySlot> inputSlots, List<IInventorySlot> outputSlots, boolean sorting,
                                    List<ITileComponent> components, int source) {
        super(provider, redstone, controlType, energyContainer, progress, energySlot, inputSlots, outputSlots,
                sorting, components);
        this.source = source;
    }
}
