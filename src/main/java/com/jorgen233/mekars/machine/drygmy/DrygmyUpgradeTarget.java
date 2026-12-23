package com.jorgen233.mekars.machine.drygmy;

import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;

import java.util.List;

/**
 * 德格米机器解析安装器升级数据时所需的机器操作。
 *
 * <p>单机模拟仓与模拟工厂共用 {@link DrygmyUpgradeMigration#applyHeader}，由实现类提供
 * 控制模式、能量、魔源、NBT 开关、组件列表以及收尾动作。</p>
 */
public interface DrygmyUpgradeTarget {

    /** 写入红石控制模式。 */
    void setUpgradeControlType(RedstoneControl controlType);

    /** 写入能量缓存。 */
    void setUpgradeEnergy(long energy);

    /** 写入魔源缓存。 */
    void setUpgradeSource(int source);

    /** 写入「产出带 NBT 战利品」开关。 */
    void setUpgradeLootNbt(boolean lootNbt);

    /** 需要从升级数据还原的机器组件。 */
    List<ITileComponent> upgradeComponents();

    /** 升级解析收尾：失效生物罐档案缓存并标脏。 */
    void finishUpgrade();
}
