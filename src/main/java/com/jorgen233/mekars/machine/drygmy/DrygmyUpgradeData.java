package com.jorgen233.mekars.machine.drygmy;

import mekanism.api.energy.IEnergyContainer;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.common.upgrade.MachineUpgradeData;
import net.minecraft.core.HolderLookup;

import java.util.List;

/**
 * 德格米机器的安装器升级数据。
 *
 * <p>在 Mek 的 {@link MachineUpgradeData} 之上多带两样本机自有状态：魔源缓存与「产出 NBT 战利品」开关。
 * 其余（能量、红石、各槽进度、输入 / 输出槽内容、侧配置 / 安全 / 升级卡组件）都走基类字段，
 * 装回时由 {@link DrygmyUpgradeMigration} 统一搬运。</p>
 *
 * <p>进度按槽位下标搬运：升档多出来的槽从 0 开始，降档多出来的进度直接丢弃——与 Mek 工厂的
 * {@code System.arraycopy} 行为一致。</p>
 */
public class DrygmyUpgradeData extends MachineUpgradeData {

    /** 魔源缓存。 */
    public final int source;
    /** 是否产出带 NBT 的战利品。 */
    public final boolean lootNbt;
    /** 亚刻顺延额度。 */
    public final int pendingOps;

    public DrygmyUpgradeData(HolderLookup.Provider provider, boolean redstone, RedstoneControl controlType,
                             IEnergyContainer energyContainer, int[] progress, EnergyInventorySlot energySlot,
                             List<IInventorySlot> inputSlots, List<IInventorySlot> outputSlots,
                             List<ITileComponent> components, int source, boolean lootNbt, int pendingOps) {
        super(provider, redstone, controlType, energyContainer, progress, energySlot, inputSlots, outputSlots,
                false, components);
        this.source = source;
        this.lootNbt = lootNbt;
        this.pendingOps = pendingOps;
    }
}