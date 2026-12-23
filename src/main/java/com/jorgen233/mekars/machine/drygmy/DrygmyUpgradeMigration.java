package com.jorgen233.mekars.machine.drygmy;

import mekanism.api.inventory.IInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.upgrade.IUpgradeData;
import mekanism.common.upgrade.MachineUpgradeData;
import net.minecraft.core.HolderLookup;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 安装器升级时的内容搬运：把旧机器的槽位内容、各槽进度、能量与组件塞进新机器。
 *
 * <p>搬运规则与 Mek 工厂一致：</p>
 * <ul>
 *   <li>输入罐按槽位下标一一对应，升档多出来的槽留空、降档多出来的罐子直接丢弃；</li>
 *   <li>产物格同样按下标搬运（每槽格数固定 6，所以升档时旧格落在同样的位置上）；</li>
 *   <li>进度按下标复制，长度以目标机的槽数为准；</li>
 *   <li>侧配置 / 安全 / 升级卡 / 弹出器由组件的 {@code read} 还原。</li>
 * </ul>
 */
public final class DrygmyUpgradeMigration {

    /**
     * 解析升级数据的公共头部：写控制模式与能量、搬槽位与进度、补写德格米额外字段、读组件并收尾。
     *
     * @param afterApply 搬完槽位与进度后、读组件前执行的额外写入（单机用它把包装进度写回字段），可为 {@code null}
     */
    public static void applyHeader(HolderLookup.Provider provider, IUpgradeData upgradeData,
                                   int[] progress, List<? extends IInventorySlot> jars,
                                   List<? extends IInventorySlot> outputs, EnergyInventorySlot energySlot,
                                   DrygmyUpgradeTarget target, @Nullable Runnable afterApply) {
        if (!(upgradeData instanceof MachineUpgradeData data)) {
            return;
        }
        target.setUpgradeControlType(data.controlType);
        target.setUpgradeEnergy(data.energyContainer.getEnergy());
        apply(provider, data, progress, jars, outputs, energySlot);
        if (afterApply != null) {
            afterApply.run();
        }
        if (upgradeData instanceof DrygmyUpgradeData drygmy) {
            target.setUpgradeSource(drygmy.source);
            target.setUpgradeLootNbt(drygmy.lootNbt);
        }
        for (ITileComponent component : target.upgradeComponents()) {
            component.read(data.components, provider);
        }
        target.finishUpgrade();
    }

    /** 把升级数据搬进目标机器；{@code progress} / {@code jars} / {@code outputs} 都是目标机自己的数组与槽列表。 */
    public static void apply(HolderLookup.Provider provider, MachineUpgradeData data, int[] progress,
                             List<? extends IInventorySlot> jars, List<? extends IInventorySlot> outputs,
                             EnergyInventorySlot energySlot) {
        for (int i = 0; i < Math.min(progress.length, data.progress.length); i++) {
            progress[i] = data.progress[i];
        }
        for (int i = 0; i < Math.min(jars.size(), data.inputSlots.size()); i++) {
            jars.get(i).deserializeNBT(provider, data.inputSlots.get(i).serializeNBT(provider));
        }
        for (int i = 0; i < Math.min(outputs.size(), data.outputSlots.size()); i++) {
            outputs.get(i).setStack(data.outputSlots.get(i).getStack().copy());
        }
        energySlot.deserializeNBT(provider, data.energySlot.serializeNBT(provider));
    }

    private DrygmyUpgradeMigration() {
    }
}
